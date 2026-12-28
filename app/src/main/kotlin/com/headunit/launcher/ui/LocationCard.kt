package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L

/** The phone's location switch is off: set by the activity, which also hears when it's turned on. */
internal object LocationAsk { var up by mutableStateOf(false) }

/** Says that location is off, with a button to Android's own switch (no app may turn it on by itself). Gone once it's on. */
@Composable
internal fun LocationCard(modifier: Modifier, turnOn: () -> Unit) {
    AnimatedVisibility(LocationAsk.up, modifier, enter = if (AppLook.anim) slideInVertically(spring(0.8f, 320f)) { it } + fadeIn(tween(160)) else fadeIn(tween(0)),
        exit = if (AppLook.anim) slideOutVertically(tween(240)) { it } + fadeOut(tween(200)) else fadeOut(tween(0))) {
        CompositionLocalProvider(LocalVw provides navVw(LocalVw.current)) {
            val c = LocalVw.current
            val fill = c.surface.copy(alpha = 1f); val amber = Color(0xFFFFB14A)
            Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().panel(12.dp, RoundedCornerShape(32.dp), fill).pointerInput(Unit) { detectTapGestures { } }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(54.dp).background(amber.copy(alpha = 0.2f).compositeOver(fill), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.LocationOff, null, tint = amber.read(), modifier = Modifier.size(30.dp)) }
                    Column(Modifier.weight(1f).padding(start = 13.dp)) {
                        Words(L.t("Location is off"), 19.5.sp, c.text)
                        Text(L.t("Without it the map can't know where you are"), color = c.sub, fontSize = 13.5.sp, lineHeight = 17.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MorphBox(c.sub.copy(alpha = 0.16f).compositeOver(fill), 26.dp, Modifier.weight(1f).height(54.dp), { LocationAsk.up = false }, endCorner = 10.dp) { Words(L.t("Later"), 16.sp, c.text) }
                    MorphBox(c.accent, 10.dp, Modifier.weight(1.7f).height(54.dp), turnOn, endCorner = 26.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.MyLocation, null, tint = accentInk(c), modifier = Modifier.size(22.dp)); Words(L.t("Turn on"), 16.sp, accentInk(c), Modifier.padding(start = 7.dp)) }
                    }
                }
            }
        }
    }
}
