package com.volgatrail.app.ui.components

import android.content.Context
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.volgatrail.app.R
import com.volgatrail.app.ui.localization.AppStrings.tr
import kotlinx.coroutines.delay
import kotlin.math.ceil

const val BRANDED_SPLASH_DURATION_MS: Long = 5_000L
const val BRANDED_SPLASH_TICK_MS: Long = 100L

/**
 * Checks Android's system animator duration scale so reduced-motion users
 * receive non-animated entrance and dismissal transitions.
 */
fun isReducedMotionEnabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1.0f
    ) == 0f
}.getOrDefault(false)

fun wcagBadgeAccessibilityDescription(english: Boolean): String = tr(
    english,
    "Целевой уровень доступности WCAG 2.2 AA. См. заявление о доступности.",
    "WCAG 2.2 AA accessibility design target. See Accessibility Statement."
)

/**
 * Five-second branded cold-launch experience for VolgaTrail.
 *
 * - Runs a single lifecycle-aware countdown keyed only on start state & duration
 *   so ordinary recompositions never restart the timer.
 * - Supports immediate dismissal via full-screen tap or the accessible continue button.
 * - Displays the unmodified Blue WCAG 2.2 AA artwork when [wcagBadgeResId] is supplied;
 *   otherwise renders a restrained, honest text caption without fabricating a graphic badge.
 */
@Composable
fun BrandedSplashScreen(
    english: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    autoDismissDelayMillis: Long = BRANDED_SPLASH_DURATION_MS,
    initialElapsedMillis: Long = 0L,
    onElapsedMillisChange: (Long) -> Unit = {},
    tickIntervalMillis: Long = BRANDED_SPLASH_TICK_MS,
    delayFn: suspend (Long) -> Unit = { delay(it) },
    reducedMotion: Boolean = isReducedMotionEnabled(LocalContext.current),
    @DrawableRes wcagBadgeResId: Int? = null,
    onOpenAccessibilityStatement: (() -> Unit)? = null
) {
    val safeDuration = autoDismissDelayMillis.coerceAtLeast(0L)
    val safeTick = tickIntervalMillis.coerceAtLeast(10L)

    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnElapsedChange by rememberUpdatedState(onElapsedMillisChange)
    val currentDelayFn by rememberUpdatedState(delayFn)

    var elapsedMillis by remember(safeDuration) {
        mutableLongStateOf(initialElapsedMillis.coerceIn(0L, safeDuration))
    }
    var hasDismissed by remember { mutableStateOf(false) }

    val dismissOnce = remember {
        {
            if (!hasDismissed) {
                hasDismissed = true
                currentOnElapsedChange(safeDuration)
                currentOnDismiss()
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isStarted, safeDuration, safeTick) {
        if (!isStarted || hasDismissed) return@LaunchedEffect
        if (safeDuration == 0L || elapsedMillis >= safeDuration) {
            dismissOnce()
            return@LaunchedEffect
        }
        while (elapsedMillis < safeDuration && !hasDismissed) {
            val step = minOf(safeTick, safeDuration - elapsedMillis)
            currentDelayFn(step)
            if (hasDismissed) return@LaunchedEffect
            elapsedMillis = (elapsedMillis + step).coerceAtMost(safeDuration)
            currentOnElapsedChange(elapsedMillis)
        }
        dismissOnce()
    }

    val entranceProgress = remember(reducedMotion) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            entranceProgress.snapTo(1f)
        } else {
            entranceProgress.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 220))
        }
    }

    val remainingMillis = (safeDuration - elapsedMillis).coerceAtLeast(0L)
    val remainingSeconds = if (remainingMillis == 0L) 0 else ceil(remainingMillis / 1000.0).toInt()
    val progressFraction = if (safeDuration == 0L) 1f else (elapsedMillis.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.14f),
            MaterialTheme.colorScheme.background
        )
    )

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("branded_splash_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
        ) {
            val isLandscapeOrShort = maxHeight < 460.dp || maxWidth > maxHeight * 1.15f
            val isCompactLandscape = maxHeight < 420.dp && maxWidth > maxHeight * 1.15f
            val availableWidth = (maxWidth - 48.dp).coerceAtLeast(80.dp)
            val availableHeight = (maxHeight - if (isCompactLandscape) 72.dp else 120.dp).coerceAtLeast(80.dp)
            val logoSize = if (isCompactLandscape) {
                min(availableWidth * 0.34f, availableHeight * 0.76f).coerceIn(104.dp, 200.dp)
            } else if (isLandscapeOrShort) {
                min(availableWidth * 0.34f, availableHeight * 0.44f).coerceIn(96.dp, 200.dp)
            } else {
                min(availableWidth * 0.62f, availableHeight * 0.40f).coerceIn(120.dp, 268.dp)
            }

            // Subtle nature-inspired horizon ridge silhouette anchored at the lower edge.
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("branded_splash_backdrop")
            ) {
                val w = size.width
                val h = size.height
                val farRidge = Path().apply {
                    moveTo(0f, h * 0.78f)
                    cubicTo(w * 0.22f, h * 0.68f, w * 0.40f, h * 0.80f, w * 0.62f, h * 0.71f)
                    cubicTo(w * 0.78f, h * 0.65f, w * 0.90f, h * 0.74f, w, h * 0.69f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                val nearRidge = Path().apply {
                    moveTo(0f, h * 0.85f)
                    cubicTo(w * 0.28f, h * 0.79f, w * 0.50f, h * 0.89f, w * 0.76f, h * 0.81f)
                    cubicTo(w * 0.88f, h * 0.78f, w * 0.95f, h * 0.82f, w, h * 0.80f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path = farRidge, color = tertiaryColor.copy(alpha = 0.055f))
                drawPath(path = nearRidge, color = primaryColor.copy(alpha = 0.06f))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = dismissOnce
                    )
                    .padding(horizontal = 24.dp, vertical = if (isCompactLandscape) 10.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                val scaleValue = if (reducedMotion) 1f else 0.96f + (0.04f * entranceProgress.value)
                val alphaValue = if (reducedMotion) 1f else 0.88f + (0.12f * entranceProgress.value)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompactLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .verticalScroll(rememberScrollState())
                                .graphicsLayer {
                                    scaleX = scaleValue
                                    scaleY = scaleValue
                                    alpha = alphaValue
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
                        ) {
                            SplashLogoBox(english = english, logoSize = logoSize)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                SplashBrandingTextAndControls(
                                    english = english,
                                    isCompact = true,
                                    remainingSeconds = remainingSeconds,
                                    progressFraction = progressFraction,
                                    onContinue = dismissOnce
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .verticalScroll(rememberScrollState())
                                .graphicsLayer {
                                    scaleX = scaleValue
                                    scaleY = scaleValue
                                    alpha = alphaValue
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            SplashLogoBox(english = english, logoSize = logoSize)
                            Spacer(Modifier.height(if (isLandscapeOrShort) 12.dp else 22.dp))
                            SplashBrandingTextAndControls(
                                english = english,
                                isCompact = isLandscapeOrShort,
                                remainingSeconds = remainingSeconds,
                                progressFraction = progressFraction,
                                onContinue = dismissOnce
                            )
                        }
                    }
                }

                Spacer(Modifier.height(if (isCompactLandscape) 4.dp else 10.dp))

                WcagDesignTargetFooter(
                    english = english,
                    badgeResId = wcagBadgeResId,
                    compact = isCompactLandscape,
                    onOpenAccessibilityStatement = onOpenAccessibilityStatement?.let { open ->
                        {
                            if (!hasDismissed) {
                                hasDismissed = true
                                currentOnElapsedChange(safeDuration)
                                open()
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SplashLogoBox(
    english: Boolean,
    logoSize: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .size(logoSize)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_volgatrail_logo),
            contentDescription = tr(english, "Логотип VolgaTrail", "VolgaTrail logo"),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .testTag("branded_splash_logo")
        )
    }
}

@Composable
private fun SplashBrandingTextAndControls(
    english: Boolean,
    isCompact: Boolean,
    remainingSeconds: Int,
    progressFraction: Float,
    onContinue: () -> Unit
) {
    Text(
        text = "VolgaTrail",
        modifier = Modifier.semantics { heading() },
        style = if (isCompact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
    )

    Spacer(Modifier.height(6.dp))

    Text(
        text = tr(
            english,
            "Личный офлайн-журнал путешествий по России",
            "Calm offline travel journal across Russia"
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    Spacer(Modifier.height(if (isCompact) 10.dp else 18.dp))

    LinearProgressIndicator(
        progress = { progressFraction },
        modifier = Modifier
            .fillMaxWidth(0.55f)
            .widthIn(max = 180.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(99.dp))
            .semantics {
                contentDescription = tr(
                    english,
                    "Прогресс экрана запуска",
                    "Launch screen progress"
                )
            }
            .testTag("branded_splash_progress"),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )

    Spacer(Modifier.height(if (isCompact) 6.dp else 10.dp))

    val continueLabel = if (remainingSeconds > 0) {
        tr(english, "Продолжить · $remainingSeconds с", "Tap to continue · ${remainingSeconds}s")
    } else {
        tr(english, "Продолжить", "Tap to continue")
    }
    val continueDescription = tr(
        english,
        "Продолжить в VolgaTrail. Автоматический переход через $remainingSeconds секунд.",
        "Continue to VolgaTrail. Automatically continues in $remainingSeconds seconds."
    )

    TextButton(
        onClick = onContinue,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = continueDescription }
            .testTag("branded_splash_continue_button")
    ) {
        Text(
            text = continueLabel,
            style = MaterialTheme.typography.labelLarge.tabular(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WcagDesignTargetFooter(
    english: Boolean,
    @DrawableRes badgeResId: Int?,
    compact: Boolean,
    onOpenAccessibilityStatement: (() -> Unit)?
) {
    val description = wcagBadgeAccessibilityDescription(english)
    val interactiveModifier = if (onOpenAccessibilityStatement != null) {
        Modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onOpenAccessibilityStatement)
            .semantics {
                role = Role.Button
                contentDescription = description
            }
            .padding(horizontal = 12.dp, vertical = 4.dp)
    } else {
        Modifier
            .semantics { contentDescription = description }
            .padding(horizontal = 12.dp, vertical = 4.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp),
        contentAlignment = Alignment.Center
    ) {
        if (badgeResId != null) {
            Box(
                modifier = interactiveModifier.testTag("branded_splash_wcag_footer"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = badgeResId),
                    contentDescription = description,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(if (compact) 30.dp else 38.dp)
                        .testTag("branded_splash_wcag_badge")
                )
            }
        } else {
            Box(
                modifier = interactiveModifier.testTag("branded_splash_wcag_footer"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr(
                        english,
                        "Целевой уровень доступности WCAG 2.2 AA",
                        "WCAG 2.2 AA accessibility design target"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("branded_splash_wcag_badge")
                )
            }
        }
    }
}
