package com.loc.benimdunyam.feature.character

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loc.benimdunyam.data.character.CharacterSpec
import com.loc.benimdunyam.data.character.OpenPeepsCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Kişinin sabit karakterini oluşturma/düzenleme. Bitmoji benzeri: üstte canlı önizleme,
 * altta sekmeli parça seçimi. Her seçenek, karakterin o parçayla hâli olarak gösterilir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterEditorScreen(
    onNavigateBack: () -> Unit,
    viewModel: CharacterEditorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Katalog (~250 KB) ana iş parçacığını bekletmesin diye arka planda okunur; sonra önbellekten gelir.
    val loadedCatalog by produceState<OpenPeepsCatalog?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { runCatching { OpenPeepsCatalog.get(context) }.getOrNull() }
    }
    var confirmLeave by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }

    BackHandler(enabled = state.dirty && state.hasSaved) { confirmLeave = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.personName.isBlank()) "Karakter" else "${state.personName} · karakter") },
                navigationIcon = {
                    IconButton(onClick = { if (state.dirty && state.hasSaved) confirmLeave = true else onNavigateBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.save(onSaved = {}) }, enabled = state.spec != null && state.dirty) {
                        Text("Kaydet")
                    }
                }
            )
        }
    ) { padding ->
        val spec = state.spec
        val catalog = loadedCatalog
        if (state.loading || spec == null || catalog == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            // Önizleme
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(150.dp).clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                ) {
                    CharacterAvatar(spec = spec, modifier = Modifier.fillMaxSize(), contentDescription = "${state.personName} karakteri")
                }
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = viewModel::randomize) { Text("🎲 Rastgele") }
                    if (state.hasSaved) {
                        TextButton(onClick = { confirmRemove = true }) { Text("Karakteri kaldır") }
                    }
                }
            }

            // Tariften oluşturma
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::onDescription,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Görünüş tarifi") },
                placeholder = { Text("Ör. kısa gri saçlı, bıyıklı, gözlüklü; hep yeşil kazak giyer") },
                minLines = 1,
                maxLines = 3
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                if (state.aiEnabled) {
                    Button(onClick = viewModel::fromDescription, enabled = state.description.isNotBlank() && !state.aiBusy) {
                        Text(if (state.aiBusy) "Hazırlanıyor…" else "✨ Tariften oluştur")
                    }
                } else {
                    Text(
                        "Yapay zekâ açıksa bu tariften karakter de oluşturabilirsin. Parçaları aşağıdan elle de seçebilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            state.message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp))
            }

            // Parçalar
            ScrollableTabRow(selectedTabIndex = state.selectedPart.ordinal, edgePadding = 0.dp,
                modifier = Modifier.padding(top = 8.dp)) {
                CharacterPart.entries.forEach { part ->
                    Tab(selected = state.selectedPart == part, onClick = { viewModel.selectPart(part) },
                        text = { Text(part.label) })
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (state.selectedPart) {
                    CharacterPart.HEAD -> OptionGrid(catalog.heads, spec.head, { spec.copy(head = it) }, viewModel::setHead)
                    CharacterPart.FACE -> OptionGrid(catalog.restingFaces, spec.face, { spec.copy(face = it) }, viewModel::setFace)
                    CharacterPart.FACIAL_HAIR -> OptionGrid(
                        listOf(NONE) + catalog.facialHairs, spec.facialHair ?: NONE,
                        { spec.copy(facialHair = it.takeUnless { v -> v == NONE }) }
                    ) { viewModel.setFacialHair(it.takeUnless { v -> v == NONE }) }
                    CharacterPart.ACCESSORY -> OptionGrid(
                        listOf(NONE) + catalog.accessories, spec.accessory ?: NONE,
                        { spec.copy(accessory = it.takeUnless { v -> v == NONE }) }
                    ) { viewModel.setAccessory(it.takeUnless { v -> v == NONE }) }
                    CharacterPart.COLORS -> ColorPanel(catalog, spec, viewModel)
                }
            }
            Text(
                OpenPeepsCatalog.LICENSE + " · Karakter bir temsildir, portre değildir.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Değişiklikler kaydedilmedi") },
            text = { Text("Karakterde yaptığın değişiklikler kaybolacak.") },
            confirmButton = { TextButton(onClick = { confirmLeave = false; viewModel.save(onSaved = onNavigateBack) }) { Text("Kaydet ve çık") } },
            dismissButton = { TextButton(onClick = { confirmLeave = false; onNavigateBack() }) { Text("Kaydetmeden çık") } }
        )
    }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Karakter kaldırılsın mı?") },
            text = { Text("Bu kişinin karakteri silinir. Kişi ve anıları etkilenmez; istediğin zaman yeni karakter oluşturabilirsin.") },
            confirmButton = { TextButton(onClick = { confirmRemove = false; viewModel.remove(onNavigateBack) }) { Text("Kaldır") } },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Vazgeç") } }
        )
    }
}

private const val NONE = "__yok__"

private val CharacterPart.label: String
    get() = when (this) {
        CharacterPart.HEAD -> "Saç"
        CharacterPart.FACE -> "Yüz"
        CharacterPart.FACIAL_HAIR -> "Sakal / bıyık"
        CharacterPart.ACCESSORY -> "Aksesuar"
        CharacterPart.COLORS -> "Renkler"
    }

/** Her seçenek, karakterin o parçayla hâli olarak çizilir (hareketsiz, önbellekli). */
@Composable
private fun OptionGrid(
    options: List<String>,
    selected: String,
    preview: (String) -> CharacterSpec,
    onSelect: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(76.dp),
        contentPadding = PaddingValues(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(options, key = { it }) { option ->
            val isSelected = option == selected
            Surface(
                onClick = { onSelect(option) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(if (isSelected) 2.dp else 1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surface
            ) {
                if (option == NONE) {
                    Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                        Text("Yok", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                    }
                } else {
                    CharacterAvatar(spec = preview(option), modifier = Modifier.size(76.dp), animated = false)
                }
            }
        }
    }
}

@Composable
private fun ColorPanel(catalog: OpenPeepsCatalog, spec: CharacterSpec, viewModel: CharacterEditorViewModel) {
    Column(Modifier.fillMaxSize().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Swatches("Ten", catalog.skinColors, spec.skin, viewModel::setSkin)
        Swatches("Kıyafet", catalog.clothingColors, spec.clothing, viewModel::setClothing)
        Swatches("Saç", catalog.hairColors, spec.hair, viewModel::setHair)
        if (spec.head !in catalog.hairColorableHeads) {
            Text(
                "Bu saç modelinde saç, çizimin parçası olarak siyah çizilir; saç rengi yalnızca bazı modellerde görünür.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Swatches(title: String, colors: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.forEach { hex ->
                val isSelected = hex.equals(selected, ignoreCase = true)
                Box(
                    Modifier.size(30.dp).clip(CircleShape)
                        .background(Color(android.graphics.Color.parseColor("#$hex")))
                        .border(if (isSelected) 3.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}
