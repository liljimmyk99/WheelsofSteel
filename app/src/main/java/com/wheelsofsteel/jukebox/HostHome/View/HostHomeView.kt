package com.wheelsofsteel.jukebox.HostHome.View

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wheelsofsteel.jukebox.R

/** Host landing screen. Placeholder until "Start jukebox" arrives with sessions (issue #3). */
@Composable
fun HostHomeView() {
    MaterialTheme {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.host_home_title), style = MaterialTheme.typography.displayMedium)
        }
    }
}
