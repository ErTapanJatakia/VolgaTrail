package com.volgatrail.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.SettingsAccessibility
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.volgatrail.app.R
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.AppDestination

fun AppDestination.navLabel(english: Boolean): String = when (this) {
    AppDestination.HOME -> tr(english, "Главная", "Home")
    AppDestination.TRIPS -> tr(english, "Поездки", "Trips")
    AppDestination.PACKING -> tr(english, "Список", "Packing")
    AppDestination.EXPENSES -> tr(english, "Расходы", "Expenses")
    AppDestination.GUIDES -> tr(english, "Гид", "Guides")
    AppDestination.APPEARANCE -> tr(english, "Оформление", "Appearance")
    AppDestination.PRIVACY_POLICY -> tr(english, "Приватность", "Privacy Policy")
    AppDestination.ACCESSIBILITY_STATEMENT -> tr(english, "Доступность", "Accessibility")
    AppDestination.ACCESSIBILITY_SETTINGS -> tr(english, "Настройки доступности", "Accessibility settings")
    AppDestination.TRIP_DETAIL -> tr(english, "Поездка", "Trip")
    AppDestination.TRIP_MODULE -> tr(english, "Раздел", "Module")
}

fun AppDestination.screenTitle(english: Boolean): String = when (this) {
    AppDestination.HOME -> "VolgaTrail"
    AppDestination.TRIPS -> tr(english, "Мои поездки", "My trips")
    AppDestination.PACKING -> tr(english, "Список вещей", "Packing list")
    AppDestination.EXPENSES -> tr(english, "Расходы", "Expenses")
    AppDestination.GUIDES -> tr(english, "Путеводитель", "Destination guides")
    AppDestination.APPEARANCE -> tr(english, "Оформление", "Appearance")
    AppDestination.PRIVACY_POLICY -> tr(
        english,
        "Как VolgaTrail обрабатывает ваши данные?",
        "How VolgaTrail processes your Data?"
    )
    AppDestination.ACCESSIBILITY_STATEMENT -> tr(
        english,
        "Заявление о доступности",
        "Accessibility Statement"
    )
    AppDestination.ACCESSIBILITY_SETTINGS -> tr(
        english,
        "Настройки доступности",
        "Accessibility Settings"
    )
    AppDestination.TRIP_DETAIL -> tr(english, "Обзор поездки", "Trip overview")
    AppDestination.TRIP_MODULE -> tr(english, "Раздел поездки", "Trip module")
}

fun AppDestination.screenSubtitle(english: Boolean): String = when (this) {
    AppDestination.HOME -> tr(english, "Личный журнал путешествий", "Offline travel journal")
    AppDestination.TRIPS -> tr(english, "Маршруты, даты и заметки", "Routes, dates and notes")
    AppDestination.PACKING -> tr(english, "Сборы под рукой без сети", "Checklist ready offline")
    AppDestination.EXPENSES -> tr(english, "Учёт бюджета в рублях", "Spending tracked in RUB")
    AppDestination.GUIDES -> tr(english, "Справки по городам России", "Offline guides across Russia")
    AppDestination.APPEARANCE -> tr(english, "Темы, язык и приватность", "Themes, language and privacy")
    AppDestination.PRIVACY_POLICY -> tr(
        english,
        "Раскрытие информации о локальных данных и приватности",
        "Local-First Travel Data & Privacy Disclosure"
    )
    AppDestination.ACCESSIBILITY_STATEMENT -> tr(
        english,
        "Проектный и инженерный ориентир WCAG 2.2 AA",
        "WCAG 2.2 AA Design and Engineering Target"
    )
    AppDestination.ACCESSIBILITY_SETTINGS -> tr(
        english,
        "Масштаб текста, контраст, фокус и движение",
        "Text scaling, contrast, focus and motion"
    )
    AppDestination.TRIP_DETAIL -> tr(english, "Рабочее пространство поездки", "SQLite trip workspace")
    AppDestination.TRIP_MODULE -> tr(english, "Локальные данные поездки", "Saved locally in SQLite")
}

fun AppDestination.icon(selected: Boolean): ImageVector = when (this) {
    AppDestination.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    AppDestination.TRIPS -> if (selected) Icons.Filled.Luggage else Icons.Outlined.Luggage
    AppDestination.PACKING -> if (selected) Icons.Filled.Checklist else Icons.Outlined.Checklist
    AppDestination.EXPENSES -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    AppDestination.GUIDES -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
    AppDestination.APPEARANCE -> if (selected) Icons.Filled.Palette else Icons.Outlined.Palette
    AppDestination.PRIVACY_POLICY -> if (selected) Icons.Filled.PrivacyTip else Icons.Outlined.PrivacyTip
    AppDestination.ACCESSIBILITY_STATEMENT -> Icons.Outlined.AccessibilityNew
    AppDestination.ACCESSIBILITY_SETTINGS -> Icons.Outlined.SettingsAccessibility
    AppDestination.TRIP_DETAIL -> if (selected) Icons.Filled.Luggage else Icons.Outlined.Luggage
    AppDestination.TRIP_MODULE -> if (selected) Icons.Filled.Luggage else Icons.Outlined.Luggage
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolgaTrailTopBar(
    destination: AppDestination,
    english: Boolean,
    showBackButton: Boolean,
    showBrandMark: Boolean,
    windowInsets: WindowInsets,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenAppearance: () -> Unit,
    titleOverride: String? = null,
    subtitleOverride: String? = null
) {
    val fontScale = LocalDensity.current.fontScale
    val expandedHeight = if (fontScale > 1.3f) {
        (64f * (1f + (fontScale - 1.3f) * 0.7f)).dp
    } else {
        TopAppBarDefaults.TopAppBarExpandedHeight
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column {
            TopAppBar(
                expandedHeight = expandedHeight,
                windowInsets = windowInsets,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("top_bar_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr(english, "Назад", "Back")
                            )
                        }
                    } else if (showBrandMark) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_volgatrail_logo),
                                    contentDescription = tr(english, "Логотип VolgaTrail", "VolgaTrail logo"),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("topbar_brand_logo")
                                )
                            }
                        }
                    }
                },
                title = {
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(
                            text = titleOverride ?: destination.screenTitle(english),
                            modifier = Modifier.semantics { heading() },
                            style = if (destination == AppDestination.HOME) {
                                MaterialTheme.typography.headlineSmall
                            } else {
                                MaterialTheme.typography.titleLarge
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleOverride ?: destination.screenSubtitle(english),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (destination != AppDestination.APPEARANCE) {
                        TextButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = if (english) {
                                        "Switch language to Russian"
                                    } else {
                                        "Переключить язык на английский"
                                    }
                                }
                                .testTag("language_toggle_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                )
                            ) {
                                Text(
                                    text = if (english) "RU" else "EN",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenAppearance,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("appearance_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = tr(
                                    english,
                                    "Настройки оформления и языка",
                                    "Appearance and language settings"
                                ),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
            HairlineDivider()
        }
    }
}

@Composable
fun VolgaTrailBottomBar(
    currentDestination: AppDestination,
    english: Boolean,
    onSelect: (AppDestination) -> Unit
) {
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Column {
        HairlineDivider()
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
            )
        ) {
            AppDestination.primaryItems.forEach { destination ->
                val selected = destination == currentDestination
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(destination) },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_${destination.name.lowercase()}"),
                    icon = {
                        Icon(
                            imageVector = destination.icon(selected),
                            contentDescription = null
                        )
                    },
                    label = {
                        Text(
                            text = destination.navLabel(english),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    alwaysShowLabel = true
                )
            }
        }
    }
}

@Composable
fun VolgaTrailNavigationRail(
    currentDestination: AppDestination,
    english: Boolean,
    onSelect: (AppDestination) -> Unit
) {
    val itemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            windowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Vertical + WindowInsetsSides.Start
            ),
            header = {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 8.dp)
                        .size(48.dp)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = tr(english, "На главную", "Go to Home"),
                            onClick = { onSelect(AppDestination.HOME) }
                        )
                        .testTag("rail_brand_logo"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_volgatrail_logo),
                        contentDescription = tr(english, "Логотип VolgaTrail", "VolgaTrail logo"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppDestination.primaryItems.forEach { destination ->
                    val selected = destination == currentDestination
                    NavigationRailItem(
                        selected = selected,
                        onClick = { onSelect(destination) },
                        colors = itemColors,
                        modifier = Modifier.testTag("rail_${destination.name.lowercase()}"),
                        icon = {
                            Icon(
                                imageVector = destination.icon(selected),
                                contentDescription = null
                            )
                        },
                        label = {
                            Text(
                                text = destination.navLabel(english),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                val appearanceSelected = currentDestination == AppDestination.APPEARANCE
                NavigationRailItem(
                    selected = appearanceSelected,
                    onClick = { onSelect(AppDestination.APPEARANCE) },
                    colors = itemColors,
                    modifier = Modifier.testTag("rail_appearance"),
                    icon = {
                        Icon(
                            imageVector = AppDestination.APPEARANCE.icon(appearanceSelected),
                            contentDescription = null
                        )
                    },
                    label = {
                        Text(
                            text = tr(english, "Темы", "Themes"),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
        ) {
            Spacer(Modifier.size(width = 1.dp, height = 1.dp))
        }
    }
}
