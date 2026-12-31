package com.opentune.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import kotlin.math.exp
import kotlin.math.ln

/** Plays once per launch of the app, not each time the screen is rebuilt. */
object Opening {
    var played = false
}

/** The splash's black, which the system splash screen and the icon use too. */
val OPENING_FIELD = Color.Black

/** Reveal Home behind the turntable, preserving the launch gate and timing callbacks. */
@Composable
internal fun OpeningReveal(onDive: (Float) -> Unit, onDone: () -> Unit, icon: com.opentune.ui.settings.AppIcon? = null, settleAtElapsedMs: Long? = null, gateOwnedByCaller: Boolean = false) {
    LaunchedEffect(Unit) { com.opentune.data.OpeningTrace.noteReveal() }
    val settle = remember { Animatable(0f) }
    val dive = remember { Animatable(0f) }
    val done by rememberUpdatedState(onDone)
    val report by rememberUpdatedState(onDive)
    LaunchedEffect(Unit) {
        // No wait for a splash-gone signal: that signal, its timeout and the
        // animation all run on the main thread, so any heavy work queued
        // there stretches the "capped" wait without bound and the mark stands
        // as a second splash. The splash fades over this same mark at the
        // same size, so the handover is one picture either way.
        //
        // The settle hold is different in kind: it is a deadline on the
        // elapsed-realtime clock, not a signal that can be lost and not
        // a frame count. Nothing mounts on the main thread ahead of it
        // on a launch — the app mounts after landing, onto the shell —
        // so no composition can queue in front of the deadline and
        // stretch it; a first frame that arrives after the deadline
        // settles at once.
        settleAtElapsedMs?.let { awaitSettleDeadline(it) }
        com.opentune.data.OpeningTrace.mark(com.opentune.data.OpeningTrace.SETTLE_START)
        runPhase(settle, SETTLE_MS, CubicBezierEasing(0.2f, 0f, 0f, 1f))
        // Through the mark the camera gathers speed.
        com.opentune.data.OpeningTrace.mark(com.opentune.data.OpeningTrace.DIVE_START)
        runPhase(dive, DIVE_MS, CubicBezierEasing(0.6f, 0f, 0.85f, 0.35f)) { report(it) }
        report(1f)
        com.opentune.data.OpeningTrace.mark(com.opentune.data.OpeningTrace.LANDING)
        if (!gateOwnedByCaller) com.opentune.data.OpeningGate.open()
        done()
    }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().graphicsLayer {
        alpha = 1f - dive.value
    }.background(OPENING_FIELD), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Turntable(Modifier.size(128.dp).graphicsLayer {
            rotationZ = -12f * (1f - settle.value) + 24f * dive.value
            scaleX = .92f + .08f * settle.value + .42f * dive.value
            scaleY = scaleX
        })
    }
}

private suspend fun runPhase(target: Animatable<Float, AnimationVector1D>, ms: Int, easing: Easing, onProgress: (Float) -> Unit = {}) {
    var startNanos = -1L
    while (true) {
        val frameNanos = withFrameNanos { it }
        if (startNanos < 0L) startNanos = frameNanos
        val progress = ((frameNanos - startNanos).toFloat() / (ms * 1_000_000f)).coerceIn(0f, 1f)
        target.snapTo(easing.transform(progress))
        onProgress(target.value)
        if (progress >= 1f) break
    }
    target.snapTo(1f)
}

/**
 * Holds the mark motionless until [deadlineElapsedMs] on the
 * elapsed-realtime clock, and not a frame longer: the wait is a plain
 * timed delay of the remaining wall-clock time, so frame delivery —
 * or a busy main thread elsewhere — cannot stretch it by counting.
 * A deadline already past returns at once.
 */
private suspend fun awaitSettleDeadline(deadlineElapsedMs: Long) {
    val remainingMs = deadlineElapsedMs - android.os.SystemClock.elapsedRealtime()
    if (remainingMs > 0) delay(remainingMs)
}

private const val SETTLE_MS = 220
private const val DIVE_MS = 310
