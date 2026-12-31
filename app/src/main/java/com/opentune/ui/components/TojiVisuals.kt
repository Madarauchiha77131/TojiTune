package com.opentune.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.opentune.R

private var cachedDeck: ImageBitmap? = null

@Composable
internal fun turntableBitmap(): ImageBitmap {
    val res = LocalContext.current.resources
    return remember {
        cachedDeck ?: BitmapFactory.decodeResource(res, R.drawable.toji_turntable,
            BitmapFactory.Options().apply { inSampleSize = 4 }).asImageBitmap().also { cachedDeck = it }
    }
}

@Composable
internal fun Turntable(modifier: Modifier, description: String? = null) {
    Image(turntableBitmap(), description, modifier)
}

@Composable
internal fun oceanSurface(): Brush {
    val base = MaterialTheme.colorScheme.background
    return remember(base) {
        Brush.linearGradient(listOf(lerp(base, Color(0xFF0FB7CD), .19f), base,
            lerp(base, Color(0xFF6466DE), .13f)))
    }
}

@Composable
internal fun WaterFill(target: Float, modifier: Modifier, tint: Color = Color(0xFF007C9C)) {
    val fill by animateFloatAsState(target.coerceIn(0f,1f), tween(420), label = "Water level")
    WaterLevel(fill, modifier, tint)
}

@Composable
internal fun LikeFill(liked: Boolean) {
    val level = remember { Animatable(if (liked) 1f else 0f) }
    LaunchedEffect(liked) { level.animateTo(if (liked) 1f else 0f, tween(680)) }
    if (level.isRunning) WaterLevel(level.value, Modifier.size(42.dp), Color(0xFFCA366E))
}

@Composable
private fun WaterLevel(fill: Float, modifier: Modifier, tint: Color) {
    Box(modifier.clip(CircleShape).background(Color(0xFF142235)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val y = h * (1f-fill)
            val a = h * .10f * kotlin.math.sin(fill * 12.566f)
            val wave = Path().apply {
                moveTo(0f,y)
                cubicTo(w*.33f,y-a,w*.66f,y+a,w,y)
                lineTo(w,h); lineTo(0f,h); close()
            }
            drawPath(wave, Brush.verticalGradient(listOf(tint.copy(alpha=.65f),tint)))
        }
        androidx.compose.material3.Text("${(fill*100).toInt()}%", color = Color.White,
            fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
