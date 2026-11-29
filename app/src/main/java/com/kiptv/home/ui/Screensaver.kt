package com.kiptv.home.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiptv.home.KHomeApp
import com.kiptv.home.design.KhText
import com.kiptv.home.design.KhType
import com.kiptv.home.design.PageMesh
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** How long a picture stays, and how long two pictures cross. */
private const val SLIDE_MS = 11_000
private const val CROSS_MS = 1_800
/** How much a picture grows while it is shown (the slow push of an aerial). */
private const val ZOOM = 0.07f

/** One picture of the screensaver, with what it is. */
private class Slide(val image: ImageBitmap, val title: String, val app: String, val drift: Int)

/**
 * KHome's screensaver, Apple TV's aerials made of what the apps on this TV publish for the Home (the Top Shelf's
 * wide pictures): one at a time, full screen, slowly moving closer and drifting, crossing into the next; its
 * title and the app it comes from low on the left, the time high on the right. With no picture to show (the apps
 * publish none, or KHome may not read them), Apple TV's dark page with the time.
 *
 * Two pictures at most in memory (the one shown and the next). Drawn straight with their alpha: no layers.
 */
@Composable
fun Screensaver() {
    val context = LocalContext.current
    val app = context.applicationContext as KHomeApp
    val sections by app.shelf.sections.collectAsState()
    val labels = remember { HashMap<String, String>() }
    val cards = remember(sections) {
        sections.values.flatten().flatMap { it.cards }
            .filter { it.image != null && it.ratio >= 1.3f }
            .distinctBy { it.image }
            .shuffled()
            .take(40)
    }
    var current by remember { mutableStateOf<Slide?>(null) }
    var previous by remember { mutableStateOf<Slide?>(null) }
    val life = remember { Animatable(0f) }
    val cross = remember { Animatable(1f) }
    var turn by remember { mutableIntStateOf(0) }

    LaunchedEffect(cards) {
        if (cards.isEmpty()) return@LaunchedEffect
        var i = 0
        var misses = 0
        while (true) {
            val card = cards[i % cards.size]
            i++
            val image = card.image?.let { app.shelfImages.load(it, 1280, 720) }
            if (image == null) {
                if (++misses >= cards.size) return@LaunchedEffect
                continue
            }
            misses = 0
            val name = labels.getOrPut(card.packageName) {
                runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(card.packageName, 0)).toString() }.getOrDefault("")
            }
            previous = current
            current = Slide(image, card.title, name, turn++ % 4)
            coroutineScope {
                launch { cross.snapTo(0f); cross.animateTo(1f, tween(CROSS_MS, easing = LinearEasing)) }
                launch { life.snapTo(0f); life.animateTo(1f, tween(SLIDE_MS + CROSS_MS, easing = LinearEasing)) }
                delay(SLIDE_MS.toLong())
            }
            previous = null
        }
    }

    Box(
        Modifier.fillMaxSize().drawBehind {
            val now = current
            if (now == null) {
                drawImage(PageMesh.image, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Low)
                return@drawBehind
            }
            drawRect(Color.Black)
            // The one leaving keeps moving the way it was going, under the one arriving.
            previous?.let { slide(it, 1f + life.value * 0.12f, 1f) }
            slide(now, life.value, cross.value)
        },
    ) {
        val now = current
        // The words move from one side to the other with each picture: nothing stays on the same pixels.
        val left = (turn % 2) == 0
        if (now != null) {
            Column(
                Modifier
                    .align(if (left) Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(horizontal = 56.dp, vertical = 44.dp)
                    .graphicsLayer {
                        // In after the picture has crossed, out before the next one comes.
                        val t = life.value * (SLIDE_MS + CROSS_MS)
                        alpha = (((t - CROSS_MS) / 700f).coerceIn(0f, 1f) * ((SLIDE_MS - t) / 700f).coerceIn(0f, 1f))
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    },
                horizontalAlignment = if (left) Alignment.Start else Alignment.End,
            ) {
                KhText(now.title, KhType.title.copy(fontSize = 22.sp, shadow = Shadow(Color(0x99000000), blurRadius = 12f)), color = Color.White, maxLines = 1)
                if (now.app.isNotEmpty()) KhText(now.app, KhType.label.copy(fontSize = 14.sp, shadow = Shadow(Color(0x99000000), blurRadius = 10f)), color = Color(0xCCFFFFFF), maxLines = 1)
            }
        }
        Clock(
            Modifier
                .align(if (now == null) Alignment.Center else if (left) Alignment.TopEnd else Alignment.TopStart)
                .padding(horizontal = 56.dp, vertical = 40.dp),
            color = Color(0xE6FFFFFF),
            style = if (now == null) KhType.title.copy(fontSize = 64.sp) else KhType.title.copy(fontSize = 26.sp, shadow = Shadow(Color(0x99000000), blurRadius = 12f)),
        )
    }
}

/** A picture filling the screen, [t] of the way through its slow push and drift, at [alpha]. */
private fun DrawScope.slide(slide: Slide, t: Float, alpha: Float) {
    val scale = 1f + ZOOM * t
    // Four ways to drift, one after the other: right, left, up, down — a few dp over the whole picture.
    val reach = size.width * 0.025f * t
    val (dx, dy) = when (slide.drift) {
        0 -> reach to 0f
        1 -> -reach to 0f
        2 -> 0f to -reach * 0.6f
        else -> 0f to reach * 0.6f
    }
    withTransform({
        scale(scale, scale, center)
        translate(dx, dy)
    }) {
        drawImage(slide.image, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha = alpha, filterQuality = FilterQuality.Low)
    }
}
