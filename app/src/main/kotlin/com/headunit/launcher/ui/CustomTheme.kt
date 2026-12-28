package com.headunit.launcher.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The settings' map preview's light ("day", "night" or "now"): the Custom theme's Day / Night tabs set it, so you see what you edit. */
object PreviewLight {
    var mode by mutableStateOf("now")
}
