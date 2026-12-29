package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.headunit.launcher.ForkNews
import com.headunit.launcher.L

private fun drawing(k: String): Pair<ImageVector, Color> = when (k) {
    "route" -> Icons.Rounded.Route to Color(0xFF6FA8FF)
    "speed" -> Icons.Rounded.Speed to Color(0xFFFFB14A)
    "clock" -> BoldGlyphs.clock to Color(0xFF4FD18B)
    "arrow" -> Icons.Rounded.Navigation to Color(0xFF8AB6FF)
    "camera" -> Icons.Rounded.PhotoCamera to Color(0xFFFF6B6B)
    "waze" -> Icons.Rounded.Sensors to Color(0xFF35C8F5)
    "fix" -> Icons.Rounded.Build to Color(0xFF4FD18B)
    "place" -> BoldGlyphs.mark to Color(0xFFFFB14A)
    "backup" -> Icons.Rounded.Backup to Color(0xFFC9B6FF)
    "palette" -> Icons.Rounded.Palette to Color(0xFFFF9BD0)
    "search" -> Icons.Rounded.Search to Color(0xFF6FA8FF)
    "turn" -> Icons.Rounded.TurnRight to Color(0xFF6FA8FF)
    "music" -> Icons.Rounded.MusicNote to Color(0xFFFF9BD0)
    "hills" -> BoldGlyphs.hills to Color(0xFF7ED36B)
    else -> BoldGlyphs.star to Color(0xFFFFC940)
}

/** What's new, version by version; the newest is open, a tap opens the others. */
@Composable
internal fun ForkNewsDialog(dark: Boolean, close: () -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalVw provides deepVw(navVw(baseVw(dark))), androidx.compose.material3.LocalTextStyle provides androidx.compose.ui.text.TextStyle(fontFamily = AppFont)) {
            val c = LocalVw.current
            val fill = c.surface.copy(alpha = 1f)
            Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().fillMaxHeight(0.92f).padding(horizontal = 12.dp).clip(RoundedCornerShape(34.dp)).background(fill)) {
                Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 14.dp, top = 17.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Words(L.t("What's new"), 25.sp, c.text); Words(L.appName + " · " + L.t("Version {0}", ForkNews.NAME), 13.sp, c.sub) }
                    MorphBox(c.sub.copy(alpha = 0.16f).compositeOver(fill), 24.dp, Modifier.size(56.dp, 48.dp), close) { Icon(BoldGlyphs.cross, L.t("Close"), tint = c.text, modifier = Modifier.size(23.dp).turning(it, 90f)) }
                }
                LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ForkNews.all.forEachIndexed { n, r -> item(key = n) {
                        var open by remember { mutableStateOf(n == 0) }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { open = !open }.padding(horizontal = 9.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Words(r.title, 18.sp, if (n == 0) c.accent else c.text); Words((if (n == 0) L.t("Version {0}", ForkNews.NAME) + " · " else "") + r.day, 12.5.sp, c.sub) }
                                Icon(BoldGlyphs.down, null, tint = c.sub, modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = if (open) 180f else 0f })
                            }
                            Reveal(open) { Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { r.items.forEachIndexed { i, x -> NewsRow(x, i, r.items.size) } } }
                        }
                    } }
                }
                MorphBox(c.accent, 27.dp, Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp).height(54.dp), close) { Words(L.t("Let's go"), 17.sp, accentInk(c)) }
            }
        }
    }
}

@Composable
private fun NewsRow(x: ForkNews.Item, i: Int, n: Int) {
    val c = LocalVw.current
    val (icon, tint) = drawing(x.sign)
    val a = if (i == 0) 25.dp else 7.dp; val b = if (i == n - 1) 25.dp else 7.dp
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(a, a, b, b)).background(c.tile).padding(13.dp)) {
        Box(Modifier.size(42.dp).background(tint.copy(alpha = 0.2f), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint.read(), modifier = Modifier.size(24.dp)) }
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(x.title, color = c.text, fontSize = 16.sp, lineHeight = 20.sp, fontFamily = AppFont, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
            Text(x.text, color = c.sub, fontSize = 13.5.sp, lineHeight = 18.sp, fontFamily = AppFont, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
