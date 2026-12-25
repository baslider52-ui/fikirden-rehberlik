package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.R
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Smooth, fast sequential opening animation using the exact original Fikirden Rehberlik
 * logo geometry split into pixel-accurate transparent RGBA layers (1024x1024 aligned origin):
 *
 * 0. Bulb outline + screw base remain 100% static and visible from frame 0.
 * 1. Book left & right pages unfold smoothly outward from the center spine.
 * 2. Graduation cap (with strap & tassel) descends smoothly from above with soft landing settle.
 * 3. Human V-figure split along its exact center crease (\ and /) opens upward and outward simultaneously.
 * 4. Human head circle fades and scales in gently at its exact original position.
 * 5. Completed logo holds still for 620ms before smoothly fading into the app.
 */
@Composable
fun AnimatedLogoSplashScreen(
    onAnimationFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Stage 1: Book pages opening independently yet smoothly together
    val bookLeftProgress = remember { Animatable(0f) }
    val bookRightProgress = remember { Animatable(0f) }

    // Stage 2: Graduation cap gliding down with soft gravity deceleration + subtle settle
    val capDropProgress = remember { Animatable(0f) }
    val capSettleOffset = remember { Animatable(0f) }
    val capAlpha = remember { Animatable(0f) }

    // Stage 3: Human V-figure halves (\ and /) unfolding simultaneously from bottom center tip
    val personVProgress = remember { Animatable(0f) }

    // Stage 4: Human head appearing softly
    val headProgress = remember { Animatable(0f) }

    val bookSmoothEase = remember { CubicBezierEasing(0.38f, 0.0f, 0.22f, 1.0f) }
    val silkyEaseOut = remember { CubicBezierEasing(0.32f, 0.0f, 0.24f, 1.0f) }
    val softGravityEase = remember { CubicBezierEasing(0.24f, 0.0f, 0.22f, 1.0f) }
    val gentleRevealEase = remember { CubicBezierEasing(0.22f, 0.90f, 0.32f, 1.0f) }

    LaunchedEffect(Unit) {
        delay(60L)

        // 1. BOOK OPENING (~680ms) — graceful, unhurried unfolding from center spine
        val leftJob = launch {
            bookLeftProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = bookSmoothEase)
            )
        }
        val rightJob = launch {
            delay(25L)
            bookRightProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = bookSmoothEase)
            )
        }
        leftJob.join()
        rightJob.join()

        // 2. GRADUATION CAP (~510ms) — smooth gravity descent + whisper-soft settle
        val capFadeJob = launch {
            capAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            )
        }
        capDropProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 390, easing = softGravityEase)
        )
        capFadeJob.join()
        capSettleOffset.animateTo(
            targetValue = 0.009f,
            animationSpec = tween(durationMillis = 65, easing = FastOutSlowInEasing)
        )
        capSettleOffset.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 85, easing = silkyEaseOut)
        )

        // 3. HUMAN V-FIGURE (\ and /) (~440ms) — both halves open simultaneously from bottom tip
        personVProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 440, easing = silkyEaseOut)
        )

        // 4. HUMAN HEAD (~260ms) — soft gentle scale + fade reveal
        headProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = gentleRevealEase)
        )

        // 5. FINAL HOLD (620ms — within 600–800ms)
        delay(620L)
        onAnimationFinished()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .testTag("animated_logo_splash"),
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val logoSize = min(maxWidth * 0.72f, maxHeight * 0.44f).coerceIn(180.dp, 310.dp)
        val logoSizePx = with(density) { logoSize.toPx() }
        val capStartDistancePx = with(density) { (maxHeight * 0.48f + logoSize * 0.40f).toPx() }

        Box(
            modifier = Modifier
                .size(logoSize)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            // 0. STATIC BULB FRAME (always visible, completely fixed)
            Image(
                painter = painterResource(id = R.drawable.logo_layer_bulb),
                contentDescription = "Fikirden Rehberlik ampul çerçevesi",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("splash_layer_bulb")
            )

            // 1L. LEFT BOOK PAGES — smooth unfold from center spine (0.500, 0.762)
            Image(
                painter = painterResource(id = R.drawable.logo_layer_book_left),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = bookLeftProgress.value
                        transformOrigin = TransformOrigin(0.500f, 0.762f)
                        scaleX = 0.20f + 0.80f * p
                        scaleY = 0.86f + 0.14f * p
                        rotationZ = 20f * (1f - p)
                        alpha = (p * 1.45f).coerceIn(0f, 1f)
                    }
                    .testTag("splash_layer_book_left")
            )

            // 1R. RIGHT BOOK PAGES — smooth unfold from center spine (0.500, 0.762)
            Image(
                painter = painterResource(id = R.drawable.logo_layer_book_right),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = bookRightProgress.value
                        transformOrigin = TransformOrigin(0.500f, 0.762f)
                        scaleX = 0.20f + 0.80f * p
                        scaleY = 0.86f + 0.14f * p
                        rotationZ = -20f * (1f - p)
                        alpha = (p * 1.45f).coerceIn(0f, 1f)
                    }
                    .testTag("splash_layer_book_right")
            )

            // 3L. HUMAN V-FIGURE LEFT HALF (\) — unfolds simultaneously with right half from bottom tip (0.500, 0.719)
            Image(
                painter = painterResource(id = R.drawable.logo_layer_person_left),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = personVProgress.value
                        transformOrigin = TransformOrigin(0.500f, 0.719f)
                        scaleX = 0.35f + 0.65f * p
                        scaleY = 0.25f + 0.75f * p
                        rotationZ = 22f * (1f - p)
                        alpha = (p * 2.4f).coerceIn(0f, 1f)
                    }
                    .testTag("splash_layer_person_left")
            )

            // 3R. HUMAN V-FIGURE RIGHT HALF (/) — unfolds simultaneously with left half from bottom tip (0.500, 0.719)
            Image(
                painter = painterResource(id = R.drawable.logo_layer_person_right),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = personVProgress.value
                        transformOrigin = TransformOrigin(0.500f, 0.719f)
                        scaleX = 0.35f + 0.65f * p
                        scaleY = 0.25f + 0.75f * p
                        rotationZ = -22f * (1f - p)
                        alpha = (p * 2.4f).coerceIn(0f, 1f)
                    }
                    .testTag("splash_layer_person_right")
            )

            // 4. HUMAN HEAD — gentle scale + fade around exact center (0.5015, 0.4204)
            Image(
                painter = painterResource(id = R.drawable.logo_layer_person_head),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = headProgress.value
                        transformOrigin = TransformOrigin(0.5015f, 0.4204f)
                        val s = 0.65f + 0.35f * p
                        scaleX = s
                        scaleY = s
                        alpha = p.coerceIn(0f, 1f)
                    }
                    .testTag("splash_layer_person_head")
            )

            // 2. GRADUATION CAP — glides softly from above with subtle cushioned landing
            Image(
                painter = painterResource(id = R.drawable.logo_layer_cap),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val dropOffset = -capStartDistancePx * (1f - capDropProgress.value)
                        val settlePx = logoSizePx * capSettleOffset.value
                        translationY = dropOffset + settlePx
                        alpha = capAlpha.value
                    }
                    .testTag("splash_layer_cap")
            )
        }
    }
}
