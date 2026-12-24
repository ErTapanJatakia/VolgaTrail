package com.volgatrail.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.volgatrail.app.R
import com.volgatrail.app.ui.localization.AppStrings.tr
import kotlinx.coroutines.delay

@Composable
fun BrandedSplashScreen(
    english: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    autoDismissDelayMillis: Long = 1500L
) {
    LaunchedEffect(Unit) {
        delay(autoDismissDelayMillis)
        onDismiss()
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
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
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            val isLandscapeOrShort = maxHeight < 460.dp || maxWidth > maxHeight * 1.15f
            val availableWidth = (maxWidth - 16.dp).coerceAtLeast(80.dp)
            val availableHeight = (maxHeight - 16.dp).coerceAtLeast(80.dp)
            val logoSize = if (isLandscapeOrShort) {
                min(availableWidth * 0.34f, availableHeight * 0.46f).coerceIn(96.dp, 220.dp)
            } else {
                min(availableWidth * 0.62f, availableHeight * 0.38f).coerceIn(120.dp, 280.dp)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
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

                Spacer(Modifier.height(if (isLandscapeOrShort) 12.dp else 24.dp))

                Text(
                    text = "VolgaTrail",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineLarge,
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

                Spacer(Modifier.height(if (isLandscapeOrShort) 12.dp else 20.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("branded_splash_continue_button")
                ) {
                    Text(
                        text = tr(english, "Нажмите, чтобы продолжить", "Tap to continue"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
