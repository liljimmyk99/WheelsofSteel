package com.wheelsofsteel.jukebox.HostSettings.View.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * A value line with minus and plus buttons (48 dp each). [onChange] gets -1 or 1; a button is disabled when
 * [canDecrease] / [canIncrease] is false. [lessLabel] and [moreLabel] are the TalkBack labels.
 */
@Composable
fun StepperRowView(
    valueText: String,
    lessLabel: String,
    moreLabel: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.heightIn(min = 48.dp).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { onChange(-1) }, enabled = canDecrease, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).semantics { contentDescription = lessLabel }, contentPadding = PaddingValues(0.dp)) {
            Text("\u2212", style = MaterialTheme.typography.titleLarge) // minus sign
        }
        Text(valueText, style = MaterialTheme.typography.bodyLarge)
        OutlinedButton(onClick = { onChange(1) }, enabled = canIncrease, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).semantics { contentDescription = moreLabel }, contentPadding = PaddingValues(0.dp)) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}
