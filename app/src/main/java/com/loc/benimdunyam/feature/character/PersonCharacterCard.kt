package com.loc.benimdunyam.feature.character

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loc.benimdunyam.data.character.PersonCharacter
import com.loc.benimdunyam.data.character.PersonCharacterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class PersonCharacterCardState(val personId: String? = null, val character: PersonCharacter? = null, val loaded: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PersonCharacterCardViewModel @Inject constructor(
    repository: PersonCharacterRepository
) : ViewModel() {
    private val personId = MutableStateFlow<String?>(null)

    val state: StateFlow<PersonCharacterCardState> = personId.filterNotNull()
        .flatMapLatest { id ->
            repository.observe(id).map { PersonCharacterCardState(id, it, loaded = true) }
                .catch { emit(PersonCharacterCardState(id, null, loaded = true)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PersonCharacterCardState())

    fun show(id: String) {
        if (personId.value != id) personId.value = id
    }
}

/** Kişi detayında kişinin sabit karakteri; yoksa oluşturma daveti. */
@Composable
fun PersonCharacterCard(
    personId: String,
    personName: String,
    onEdit: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PersonCharacterCardViewModel = hiltViewModel(key = "character-card-$personId")
) {
    LaunchedEffect(personId) { viewModel.show(personId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.personId != personId || !state.loaded) return
    val character = state.character

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(84.dp).clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
            ) {
                if (character != null) {
                    CharacterAvatar(character.spec, Modifier.fillMaxSize(), contentDescription = "$personName karakteri")
                } else {
                    Text("🙂", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.align(Alignment.Center))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (character != null) "$personName karakteri" else "Karakter oluştur",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold
                )
                Text(
                    character?.description
                        ?: "Hikâyelerinde $personName hep aynı çizgi karakterle görünsün. Görünüşünü tarif et ya da parçaları kendin seç.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3
                )
                TextButton(onClick = { onEdit(personId) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text(if (character != null) "Düzenle" else "Oluştur")
                }
            }
        }
    }
}
