package com.wheelsofsteel.jukebox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.wheelsofsteel.jukebox.HostHome.View.HostHomeView

/** Single activity of the host app; it only hosts the Compose screens. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HostHomeView() }
    }
}
