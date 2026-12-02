package com.loc.benimdunyam.feature.character

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.loc.benimdunyam.data.character.CharacterSpec
import com.loc.benimdunyam.data.character.PersonCharacterRepository
import com.loc.benimdunyam.domain.model.Person
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn

/** kişi kimliği → karakter; listelerde ve anı detayında kullanılır. */
@HiltViewModel
class CharacterMapViewModel @Inject constructor(
    repository: PersonCharacterRepository
) : ViewModel() {
    val characters: StateFlow<Map<String, CharacterSpec>> = repository.observeAll()
        .catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
}

/** Yuvarlak, hareketsiz karakter yüzü (listeler için hafif). */
@Composable
fun CharacterBadge(spec: CharacterSpec, size: Dp, modifier: Modifier = Modifier, contentDescription: String? = null) {
    Box(
        modifier = modifier.size(size).clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center
    ) {
        CharacterAvatar(spec = spec, modifier = Modifier.size(size), animated = false, contentDescription = contentDescription)
    }
}

/**
 * Anı detayında, anıdaki kişilerin karakter yüzleri (yalnızca karakteri olanlar, en fazla 4).
 * Dokununca kişinin sayfası açılır.
 */
@Composable
fun JournalCharacterFaces(
    people: List<Person>,
    onPersonClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CharacterMapViewModel = hiltViewModel()
) {
    val characters by viewModel.characters.collectAsStateWithLifecycle()
    val shown = people.distinctBy { it.id }.mapNotNull { p -> characters[p.id]?.let { p to it } }.take(4)
    if (shown.isEmpty()) return
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
        shown.forEach { (person, spec) ->
            Box(
                Modifier.size(40.dp)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .clip(CircleShape)
                    .clickable { onPersonClick(person.id) }
            ) {
                CharacterBadge(spec, 40.dp, contentDescription = person.name)
            }
        }
    }
}
