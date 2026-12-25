package com.volgatrail.app.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.FilterCenterFocus
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.MotionPhotosOff
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SettingsAccessibility
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.volgatrail.app.ui.components.HairlineDivider
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.SectionHeader
import com.volgatrail.app.ui.components.StatusBadge
import com.volgatrail.app.ui.components.accessibleFocusRing
import com.volgatrail.app.ui.components.isReducedMotionEnabled
import com.volgatrail.app.ui.components.tabular
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.TripTimelineStatus
import com.volgatrail.app.ui.theme.AccessibilitySettings
import com.volgatrail.app.ui.theme.MAX_TEXT_SCALE_PERCENT
import com.volgatrail.app.ui.theme.MIN_TEXT_SCALE_PERCENT
import com.volgatrail.app.ui.theme.STEP_TEXT_SCALE_PERCENT

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccessibilitySettingsScreen(
    english: Boolean,
    settings: AccessibilitySettings,
    onStepTextScale: (deltaSteps: Int, systemFontScale: Float) -> Unit,
    onResetTextScale: () -> Unit,
    onUpdateSettings: ((AccessibilitySettings) -> AccessibilitySettings) -> Unit,
    onOpenAccessibilityStatement: () -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val systemReducedMotion = isReducedMotionEnabled(context)
    val currentFontScale = LocalDensity.current.fontScale
    val displayedPercent = settings.textScalePercent ?: settings.clampedPercent((currentFontScale * 100f).toInt())
    val usingSystemScale = settings.textScalePercent == null
    val canDecrease = displayedPercent > MIN_TEXT_SCALE_PERCENT
    val canIncrease = displayedPercent < MAX_TEXT_SCALE_PERCENT

    fun openDeviceAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        val launched = runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.isSuccess
        if (!launched) {
            onNotify(
                tr(
                    english,
                    "Не удалось открыть настройки доступности устройства",
                    "Could not open device accessibility settings"
                )
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 820.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isWide) 880.dp else 720.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .testTag("accessibility_settings_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Text scaling card (50%..200%, step 5%, zero double scaling)
            JournalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("accessibility_text_scale_card"),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.TextFields,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(english, "Масштаб текста", "Text scaling"),
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tr(
                                english,
                                "От $MIN_TEXT_SCALE_PERCENT% до $MAX_TEXT_SCALE_PERCENT% с шагом $STEP_TEXT_SCALE_PERCENT% (без двойного масштабирования)",
                                "$MIN_TEXT_SCALE_PERCENT% to $MAX_TEXT_SCALE_PERCENT% in $STEP_TEXT_SCALE_PERCENT% steps (no double-scaling)"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                val scaleSummary = if (usingSystemScale) {
                    tr(english, "Системный · $displayedPercent%", "System default · $displayedPercent%")
                } else {
                    "$displayedPercent%"
                }
                Text(
                    text = scaleSummary,
                    style = MaterialTheme.typography.headlineSmall.tabular(),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("accessibility_text_scale_value")
                )

                Spacer(Modifier.height(12.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onStepTextScale(-1, currentFontScale) },
                        enabled = canDecrease,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .accessibleFocusRing()
                            .semantics {
                                contentDescription = tr(
                                    english,
                                    "Уменьшить масштаб текста на 5 процентов",
                                    "Decrease text scale by 5 percent"
                                )
                            }
                            .testTag("accessibility_text_scale_decrease")
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("−$STEP_TEXT_SCALE_PERCENT%")
                    }
                    OutlinedButton(
                        onClick = { onStepTextScale(1, currentFontScale) },
                        enabled = canIncrease,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .accessibleFocusRing()
                            .semantics {
                                contentDescription = tr(
                                    english,
                                    "Увеличить масштаб текста на 5 процентов",
                                    "Increase text scale by 5 percent"
                                )
                            }
                            .testTag("accessibility_text_scale_increase")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("+$STEP_TEXT_SCALE_PERCENT%")
                    }
                    FilledTonalButton(
                        onClick = onResetTextScale,
                        enabled = !usingSystemScale,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .accessibleFocusRing()
                            .testTag("accessibility_text_scale_reset")
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(tr(english, "Системный", "Reset to system"))
                    }
                }

                Spacer(Modifier.height(14.dp))
                HairlineDivider()
                Spacer(Modifier.height(12.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accessibility_text_scale_preview"),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tr(english, "Предпросмотр текста", "Live preview"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = tr(english, "Осень на Волге", "Autumn along the Volga"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tr(
                                english,
                                "Пример читаемого описания маршрута, дат и заметок в вашем личном журнале.",
                                "Sample readable description of route stops, dates, and travel notes in your journal."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StatusBadge(
                            status = TripTimelineStatus.UPCOMING,
                            english = english
                        )
                    }
                }
            }

            // Visual, Motion & Semantics preferences card
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = tr(english, "Визуальный комфорт и движение", "Display, motion & focus"),
                    subtitle = tr(
                        english,
                        "Хранятся только на этом устройстве и не включаются в резервные копии поездок",
                        "Stored locally on this device and never included in exported trip backups"
                    )
                )
                JournalCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    AccessibilitySwitchRow(
                        icon = Icons.Outlined.Contrast,
                        title = tr(english, "Высокая контрастность", "High contrast"),
                        subtitle = tr(
                            english,
                            "Максимальный контраст текста и рамок для светлой и тёмной тем",
                            "Stronger text and border contrast across light and dark modes"
                        ),
                        checked = settings.highContrast,
                        english = english,
                        tag = "accessibility_toggle_high_contrast",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(highContrast = checked) }
                        }
                    )
                    HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    AccessibilitySwitchRow(
                        icon = Icons.Outlined.MotionPhotosOff,
                        title = tr(english, "Уменьшение движения", "Reduced motion"),
                        subtitle = if (systemReducedMotion) {
                            tr(
                                english,
                                "Включено в настройках Android; декоративные переходы отключены",
                                "Enabled in Android system settings; transitions are currently disabled"
                            )
                        } else {
                            tr(
                                english,
                                "Отключает переходы между экранами и анимации заставки",
                                "Removes screen transitions and splash animations"
                            )
                        },
                        checked = settings.reducedMotion,
                        english = english,
                        tag = "accessibility_toggle_reduced_motion",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(reducedMotion = checked) }
                        }
                    )
                    HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    AccessibilitySwitchRow(
                        icon = Icons.Outlined.FilterCenterFocus,
                        title = tr(english, "Усиленные рамки фокуса", "Enhanced focus outlines"),
                        subtitle = tr(
                            english,
                            "Более заметная рамка при навигации с клавиатуры или Switch Access",
                            "Stronger focus indicator for keyboard and Switch Access navigation"
                        ),
                        checked = settings.enhancedFocusOutlines,
                        english = english,
                        tag = "accessibility_toggle_focus_outlines",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(enhancedFocusOutlines = checked) }
                        }
                    )
                    HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    AccessibilitySwitchRow(
                        icon = Icons.Outlined.Label,
                        title = tr(english, "Явные текстовые статусы", "Explicit status labels"),
                        subtitle = tr(
                            english,
                            "Добавляет текстовое обозначение статуса для TalkBack вместо опоры только на цвет",
                            "Adds explicit status prefixes for TalkBack so meaning never relies on colour alone"
                        ),
                        checked = settings.explicitStatusLabels,
                        english = english,
                        tag = "accessibility_toggle_explicit_status",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(explicitStatusLabels = checked) }
                        }
                    )
                }
            }

            // System Settings & Statement
            JournalCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = ::openDeviceAccessibilitySettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .accessibleFocusRing()
                            .testTag("accessibility_open_system_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SettingsAccessibility,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = tr(
                                english,
                                "Настройки доступности Android",
                                "Open Android accessibility settings"
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenAccessibilityStatement,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .accessibleFocusRing()
                            .testTag("accessibility_open_statement_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessibilityNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = tr(
                                english,
                                "Заявление о доступности",
                                "Accessibility Statement"
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessibilitySwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    english: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val stateLabel = if (checked) tr(english, "Включено", "On") else tr(english, "Выключено", "Off")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(MaterialTheme.shapes.small)
            .accessibleFocusRing()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .semantics { stateDescription = stateLabel }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // onCheckedChange = null avoids nested clickables inside toggleable Row for clean TalkBack focus.
        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}
