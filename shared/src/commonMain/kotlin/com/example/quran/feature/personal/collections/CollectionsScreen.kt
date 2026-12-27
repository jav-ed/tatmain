package com.example.quran.feature.personal.collections

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.fields.NameEditor
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PersonalSavedText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.personal.AyahCollection
import com.example.quran.core.personal.placesText
import com.example.quran.feature.personal.EmptyState

/**
 * The collections the reader made (feature P2), the oldest first. A tap on a collection opens the places in it, and the plus on top opens the one field that names a new one
 * (it is open from the start while there is no collection, so the first one is one step away). Only the reader's own names and a count are shown here.
 */
@Composable
fun CollectionsScreen(collections: List<AyahCollection>, onOpen: (id: String) -> Unit, onCreate: (name: String) -> Unit, onBack: () -> Unit) {
    var naming by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()
    LazyPageScaffold(
        state = list,
        title = SharedPagesText.collections,
        onBack = onBack,
        actions = {
            if (collections.isNotEmpty() && !naming) {
                IconSymbolButton(LucideIcons.Plus, PersonalSavedText.newCollection, { list.requestScrollToItem(0); naming = true }, tint = QuranTheme.colors.text)
            }
        },
    ) {
        if (collections.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    LucideIcons.FolderPlus, PersonalSavedText.noCollections,
                    PersonalSavedText.noCollectionsLine,
                    Modifier.padding(bottom = Spacing.xl),
                )
            }
        }
        if (naming || collections.isEmpty()) {
            item(key = "create") {
                NameEditor(
                    PersonalSavedText.nameOfCollection, PersonalSavedText.create,
                    onSave = { naming = false; onCreate(it) },
                    modifier = Modifier.padding(bottom = Spacing.l),
                    focused = naming,
                    onCancel = if (collections.isEmpty()) null else ({ naming = false }),
                )
            }
        }
        items(collections, key = { it.id }) { collection ->
            Column(rowMotion().fillMaxWidth()) {
                MenuRow(
                    title = collection.name,
                    subtitle = collection.placesText(),
                    onClick = { onOpen(collection.id) },
                    icon = LucideIcons.Folder,
                    titleStyle = QuranTheme.typography.entry,
                )
                HairlineDivider()
            }
        }
    }
}
