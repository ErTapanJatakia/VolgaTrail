package com.volgatrail.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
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
    AppDestination.TRIP_DETAIL -> tr(english, "Рабочее пространство поездки", "SQLite trip workspace")
    AppDestination.TRIP_MODULE -> tr(english, "Локальные данные поездки", "Saved locally in SQLite")
}

fun AppDestination.icon(selected: Boolean): ImageVector = when (this) {
    AppDestination.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    AppDestination.TRIPS -> if (selected) Icons.Filled.Luggage else Icons.Outlined.Luggage
    AppDestination.PACKING -> if (selected) Icons.Filled.Checklist else Icons.Outlined.Checklist
    AppDestination.EXPENSES -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    AppDestination.GUIDES -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
    AppDestination.APPEARANCE -> Icons.Outlined.Palette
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
                            modifier = Modifier.testTag("top_bar_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr(english, "Назад", "Back")
                            )
                        }
                    } else if (showBrandMark) {
                        Image(
                            painter = painterResource(R.drawable.img_volgatrail_logo),
                            contentDescription = tr(english, "Логотип VolgaTrail", "VolgaTrail logo"),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .padding(start = 16.dp, end = 4.dp)
                                .size(34.dp)
                                .testTag("topbar_brand_logo")
                        )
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
                                .semantics {
                                    contentDescription = if (english) {
                                        "Switch language to Russian"
                                    } else {
                                        "Переключить язык на английский"
                                    }
                                }
                                .testTag("language_toggle_button")
                        ) {
                            Text(
                                text = if (english) "RU" else "EN",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        IconButton(
                            onClick = onOpenAppearance,
                            modifier = Modifier.testTag("appearance_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = tr(
                                    english,
                                    "Настройки оформления и языка",
                                    "Appearance and language settings"
                                )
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
    Row {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            windowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Vertical + WindowInsetsSides.Start
            ),
            header = {
                Column(
                    modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_volgatrail_logo),
                        contentDescription = tr(english, "Логотип VolgaTrail", "VolgaTrail logo"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("rail_brand_logo")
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
                NavigationRailItem(
                    selected = currentDestination == AppDestination.APPEARANCE,
                    onClick = { onSelect(AppDestination.APPEARANCE) },
                    modifier = Modifier.testTag("rail_appearance"),
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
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
