package com.loc.benimdunyam.feature.character

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loc.benimdunyam.data.ai.AiException
import com.loc.benimdunyam.data.ai.AiRepository
import com.loc.benimdunyam.data.ai.AiTask
import com.loc.benimdunyam.data.character.CharacterSource
import com.loc.benimdunyam.data.character.CharacterSpec
import com.loc.benimdunyam.data.character.OpenPeepsCatalog
import com.loc.benimdunyam.data.character.PersonCharacterRepository
import com.loc.benimdunyam.domain.usecase.GetPersonByIdUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CharacterPart { HEAD, FACE, FACIAL_HAIR, ACCESSORY, COLORS }

data class CharacterEditorUiState(
    val loading: Boolean = true,
    val personName: String = "",
    val spec: CharacterSpec? = null,
    val description: String = "",
    val source: CharacterSource = CharacterSource.RANDOM,
    /** Kayıtlı bir karakter var mı (yoksa ilk açılışta tohumlu rastgele taslak gösterilir). */
    val hasSaved: Boolean = false,
    val dirty: Boolean = false,
    val aiEnabled: Boolean = false,
    val aiBusy: Boolean = false,
    val message: String? = null,
    val selectedPart: CharacterPart = CharacterPart.HEAD
)

@HiltViewModel
class CharacterEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val repository: PersonCharacterRepository,
    private val getPerson: GetPersonByIdUseCase,
    private val ai: AiRepository
) : ViewModel() {

    private val personId: String = checkNotNull(savedStateHandle.get<String>(PERSON_ID)) { "Kişi kimliği eksik." }
    private val _state = MutableStateFlow(CharacterEditorUiState())
    val state: StateFlow<CharacterEditorUiState> = _state.asStateFlow()
    private var randomCounter = 0L

    private suspend fun catalog() = withContext(Dispatchers.IO) { OpenPeepsCatalog.get(context) }

    init {
        viewModelScope.launch {
            val catalog = catalog()
            val person = runCatching { getPerson(personId) }.getOrNull()
            val saved = runCatching { repository.observe(personId).first() }.getOrNull()
            _state.update {
                it.copy(
                    loading = false,
                    personName = person?.name.orEmpty(),
                    // İlk taslak kişi kimliğinden türetilir: kaydedilmese de her açılışta aynıdır.
                    spec = saved?.spec?.let(catalog::normalize) ?: catalog.random(personId.hashCode().toLong()),
                    description = saved?.description.orEmpty(),
                    source = saved?.source ?: CharacterSource.RANDOM,
                    hasSaved = saved != null,
                    dirty = saved == null,
                    aiEnabled = ai.consent.value.isValid
                )
            }
        }
    }

    fun selectPart(part: CharacterPart) = _state.update { it.copy(selectedPart = part) }

    fun onDescription(text: String) = _state.update {
        it.copy(description = text.take(PersonCharacterRepository.MAX_DESCRIPTION), message = null)
    }

    private fun edit(block: (CharacterSpec) -> CharacterSpec) = _state.update { s ->
        s.spec?.let { s.copy(spec = block(it), dirty = true, source = CharacterSource.MANUAL, message = null) } ?: s
    }

    fun setHead(v: String) = edit { it.copy(head = v) }
    fun setFace(v: String) = edit { it.copy(face = v) }
    fun setFacialHair(v: String?) = edit { it.copy(facialHair = v) }
    fun setAccessory(v: String?) = edit { it.copy(accessory = v) }
    fun setSkin(v: String) = edit { it.copy(skin = v) }
    fun setHair(v: String) = edit { it.copy(hair = v) }
    fun setClothing(v: String) = edit { it.copy(clothing = v) }

    fun randomize() {
        viewModelScope.launch {
            val catalog = catalog()
            randomCounter++
            val spec = catalog.random(personId.hashCode().toLong() * 31 + randomCounter * 7919 + System.nanoTime() % 1000)
            _state.update { it.copy(spec = spec, dirty = true, source = CharacterSource.RANDOM, message = null) }
        }
    }

    /** Yazılı tarifi Claude'a gönderir, dönen parça seçimini uygular (kaydetmez; kullanıcı önce görür). */
    fun fromDescription() {
        val text = _state.value.description.trim()
        if (text.isEmpty() || _state.value.aiBusy) return
        viewModelScope.launch {
            _state.update { it.copy(aiBusy = true, message = null) }
            try {
                val catalog = catalog()
                val response = ai.run(
                    AiTask.CHARACTER_FROM_DESCRIPTION,
                    mapOf("tarif" to text, "secenekler" to CharacterAiMapper.options(catalog))
                )
                val spec = CharacterAiMapper.toSpec(response.json.orEmpty(), catalog)
                _state.update {
                    it.copy(aiBusy = false, spec = spec, dirty = true, source = CharacterSource.AI,
                        message = "Tarife göre karakter hazırlandı. Beğenmediğin parçayı aşağıdan değiştirebilirsin.")
                }
            } catch (c: CancellationException) {
                _state.update { it.copy(aiBusy = false) }
                throw c
            } catch (e: AiException) {
                _state.update { it.copy(aiBusy = false, message = e.message) }
            } catch (e: Exception) {
                _state.update { it.copy(aiBusy = false, message = "Karakter tariften oluşturulamadı.") }
            }
        }
    }

    fun save(onSaved: () -> Unit) {
        val s = _state.value
        val spec = s.spec ?: return
        viewModelScope.launch {
            val ok = runCatching { repository.save(personId, catalog().normalize(spec), s.description, s.source) }.isSuccess
            _state.update {
                if (ok) it.copy(dirty = false, hasSaved = true, message = "Karakter kaydedildi.")
                else it.copy(message = "Karakter kaydedilemedi.")
            }
            if (ok) onSaved()
        }
    }

    fun remove(onRemoved: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.delete(personId) }
            onRemoved()
        }
    }

    companion object {
        const val PERSON_ID = "personId"
    }
}

/** Claude'un seçtiği parçaları güvenle karaktere çevirir. */
object CharacterAiMapper {
    fun options(catalog: OpenPeepsCatalog): Map<String, List<String>> = mapOf(
        "head" to catalog.heads,
        "face" to catalog.restingFaces,
        "facialHair" to catalog.facialHairs,
        "accessories" to catalog.accessories,
        "skin" to catalog.skinColors,
        "hair" to catalog.hairColors,
        "clothing" to catalog.clothingColors
    )

    fun toSpec(json: Map<String, Any?>, catalog: OpenPeepsCatalog): CharacterSpec {
        fun str(key: String) = (json[key] as? String)?.trim()
        fun optional(key: String) = str(key)?.takeUnless { it.isEmpty() || it == "yok" }
        return catalog.normalize(
            CharacterSpec(
                head = str("head").orEmpty(),
                face = str("face").orEmpty(),
                facialHair = optional("facialHair"),
                accessory = optional("accessory"),
                skin = str("skin").orEmpty(),
                hair = str("hair").orEmpty(),
                clothing = str("clothing").orEmpty()
            )
        )
    }
}
