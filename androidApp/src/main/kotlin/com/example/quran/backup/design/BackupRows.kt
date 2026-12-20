package com.example.quran.backup.design

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.backup.*
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons as Icons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.settings.portable.PortableFile
import java.text.DateFormat
import java.util.Date

internal fun stamp(time: Long) = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(time))
internal fun clock(time: Long) = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(time))

internal fun packCount(size: Int) = if (size == 1) "1 pack" else "$size packs"
internal fun widgetCount(size: Int) = if (size == 1) "1 widget design" else "$size widget designs"

@Composable
internal fun Copy(text: String, center: Boolean = false) {
    QuranText(text, QuranTheme.typography.caption, Modifier.fillMaxWidth(), QuranTheme.colors.textSecondary,
        textAlign = if (center) TextAlign.Center else TextAlign.Start)
}

@Composable
internal fun Title(text: String) {
    QuranText(text, QuranTheme.typography.entry.copy(fontSize = 25.sp, lineHeight = 30.sp),
        Modifier.fillMaxWidth().semantics { heading() }, textAlign = TextAlign.Center)
}

@Composable
internal fun Choice(icon: ImageVector, label: String, note: String?, checked: Boolean? = null,
                    radio: Boolean = false, onClick: () -> Unit) {
    val c = QuranTheme.colors
    val type = QuranTheme.typography
    val mark = if (radio) RoundedCornerShape(50) else RoundedCornerShape(7.dp)
    val role = when { checked == null -> Role.Button; radio -> Role.RadioButton; else -> Role.Checkbox }
    val state = Modifier.semantics {
        if (checked != null) {
            if (radio) selected = checked else toggleableState = ToggleableState(checked)
        }
    }
    Row(Modifier.fillMaxWidth().then(state).clickable(role = role, onClick = onClick)
        .heightIn(min = if (note == null) 55.dp else 70.dp).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(13.dp), verticalAlignment = Alignment.CenterVertically) {
        LucideIcon(icon, if (checked == null) c.accent else c.ornamentText, size = 22.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            QuranText(label, type.body)
            if (note != null) Copy(note)
        }
        if (checked == null) LucideIcon(Icons.ChevronRight, c.textSecondary, size = 18.dp)
        else Box(Modifier.size(23.dp).border(1.dp, if (checked) c.accent else c.textSecondary, mark)
            .background(if (checked) c.accent else Color.Transparent, mark), contentAlignment = Alignment.Center) {
            if (checked) LucideIcon(Icons.Check, c.onAccent, size = 16.dp)
        }
    }
}

private val Group.symbol: ImageVector get() = when (this) {
    Group.Items -> Icons.Bookmark
    Group.Position -> Icons.BookOpenText
    Group.Settings -> Icons.SlidersHorizontal
    Group.Widgets -> Icons.Columns2
    Group.Library -> Icons.AudioLines
    Group.Places -> Icons.MapPin
    Group.History -> Icons.Search
}

@Composable
internal fun Selection(session: BackupSession, file: PortableFile, importing: Boolean) {
    val available = file.groups()
    Column {
        for (group in Group.entries) {
            if (group !in available) continue
            if (group == Group.Places || group == Group.History && Group.Places !in available) {
                QuranText("Private details", QuranTheme.typography.entry, Modifier.padding(top = 16.dp, bottom = 4.dp))
            }
            val chosen = group in session.selected
            val note = when (group) {
                Group.Items -> "${file.items?.countSaved()} saved · " + if (importing) "Merge newer changes" else "Includes notes and goals"
                Group.Position -> if (importing && !chosen) session.local?.position?.let { "Keep " + session.label(it) }
                    ?: "Keep this phone’s position" else session.label(checkNotNull(file.position))
                Group.Settings -> if (importing && !chosen) "Keep this phone’s choices" else "Reading, appearance, prayer and Adhan"
                Group.Widgets -> "${file.widgets?.size} to set up on the home screen"
                Group.Library -> "${packCount(checkNotNull(file.library).size)} · Files downloaded separately"
                Group.Places -> "Includes locations and adjustments"
                Group.History -> "Searches and recent reading"
            }
            HairlineDivider()
            Choice(group.symbol, group.title, note, chosen) {
                session.selected = if (chosen) session.selected - group else session.selected + group
            }
        }
    }
}
