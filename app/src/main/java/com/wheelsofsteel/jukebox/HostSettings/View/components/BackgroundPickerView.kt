package com.wheelsofsteel.jukebox.HostSettings.View.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.PlayerBackground

/**
 * Lets the host replace the player background: a color from hue, saturation and brightness sliders, a photo from the system
 * photo picker, or "Reset to theme". The sliders only open on request and nothing changes until "Use this color".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackgroundPickerView(
    current: PlayerBackground,
    onColor: (Int) -> Unit,
    onPhoto: (Uri) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickingColor by remember { mutableStateOf(false) }
    var hue by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0.6f) }
    var value by remember { mutableFloatStateOf(0.8f) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onPhoto) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.settings_background), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.settings_background_help), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { pickingColor = !pickingColor }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.background_color)) }
            OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.background_photo)) }
            OutlinedButton(onClick = onReset, enabled = current != PlayerBackground.Theme, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.background_reset))
            }
        }
        if (pickingColor) {
            val picked = Color.hsv(hue, saturation, value)
            val hueLabel = stringResource(R.string.background_hue)
            val saturationLabel = stringResource(R.string.background_saturation)
            val brightnessLabel = stringResource(R.string.background_brightness)
            Slider(hue, { hue = it }, Modifier.semantics { contentDescription = hueLabel }, valueRange = 0f..360f)
            Slider(saturation, { saturation = it }, Modifier.semantics { contentDescription = saturationLabel })
            Slider(value, { value = it }, Modifier.semantics { contentDescription = brightnessLabel })
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().size(48.dp).background(picked).clearAndSetSemantics {}) // decorative preview; the sliders carry the labels
                Button(onClick = { onColor(picked.toArgb()); pickingColor = false }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.background_use_color)) }
            }
        }
    }
}
