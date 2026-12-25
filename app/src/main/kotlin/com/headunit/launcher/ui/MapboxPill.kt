package com.headunit.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.headunit.launcher.NavEngine

/**
 * Mapbox's logo, theirs unchanged, in a small dark pill of the app's own. It has to stay on the map with the credits a tap away: a
 * tap here opens what Mapbox's (i) opens. While it shows, the map's own logo and (i) step aside.
 */
@Composable
internal fun MapboxPill(engine: NavEngine, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    // (from Mapbox's own library)
    val logo = remember { ctx.resources.getIdentifier("mapbox_logo_icon", "drawable", ctx.packageName) }
    if (logo == 0) return
    DisposableEffect(Unit) { engine.map.brandPill(true); onDispose { engine.map.brandPill(false) } }
    val s = LocalVw.current.surface.copy(alpha = 1f)
    Box(modifier.panel(6.dp, CircleShape, if (s.luminance() < 0.1f) s else Color(0xFF1F2133)).clickable { engine.map.showCredits(ctx) }.height(27.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
        Image(painterResource(logo), "Mapbox", Modifier.height(17.dp), contentScale = ContentScale.FillHeight)
    }
}
