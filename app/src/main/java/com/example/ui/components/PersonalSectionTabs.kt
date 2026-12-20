package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun PersonalSectionTabs(labels: List<String>, tags: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val effectiveScale = LocalDensity.current.fontScale * (MaterialTheme.typography.bodyLarge.fontSize.value / 16f)
        val stacked = maxWidth < 300.dp || effectiveScale > 1.25f
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                labels.forEachIndexed { index, label ->
                    SectionButton(label, tags[index], index == selectedIndex, { onSelect(index) }, Modifier.fillMaxWidth())
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                labels.forEachIndexed { index, label ->
                    SectionButton(label, tags[index], index == selectedIndex, { onSelect(index) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SectionButton(label: String, tag: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val target = modifier.heightIn(min = 48.dp).testTag(tag).semantics { selected = isSelected }
    if (isSelected) {
        Button(onClick = onClick, modifier = target) { Text(label, textAlign = TextAlign.Center) }
    } else {
        OutlinedButton(onClick = onClick, modifier = target) { Text(label, textAlign = TextAlign.Center) }
    }
}
