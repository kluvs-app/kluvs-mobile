package com.ivangarzab.kluvs.designsystem.components.pills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * Both states of a labelled pill ([label], or a leading check and [activeLabel]), laid out in the
 * same centered box. The inactive one is invisible but still measured, so the pill never changes
 * width when it switches (design-system/docs/buttons.md § Pills).
 */
@Composable
internal fun PillLabels(active: Boolean, label: String, activeLabel: String, tint: Color) {
    // component.button.pill.font-*: 12px, medium, +0.04em
    val textStyle = KluvsTheme.typography.finePrint.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.04.em)
    val hidden = Modifier.alpha(0f).clearAndSetSemantics {}

    Row(
        modifier = (if (active) hidden else Modifier).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = textStyle, color = tint)
    }
    Row(
        modifier = (if (active) Modifier else hidden).padding(start = 12.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(type = IconType.Check, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(text = activeLabel, style = textStyle, color = tint)
    }
}
