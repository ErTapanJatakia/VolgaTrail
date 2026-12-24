package com.volgatrail.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.volgatrail.app.DestinationGuide
import com.volgatrail.app.ui.components.EmptyStateCard
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.OfflineFooterNote
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.VolgaTrailUiState

@Composable
fun GuidesScreen(
    state: VolgaTrailUiState,
    onQueryChange: (String) -> Unit,
    onPlanTripHere: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val english = state.english
    val guides = state.filteredGuides

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 820.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isWide) 1080.dp else 720.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = tr(
                    english,
                    "Краткие справки доступны без интернета. Проверяйте актуальные условия перед поездкой.",
                    "Compact guides are available offline. Check current conditions before travelling."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = state.guideQuery,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guide_search_input"),
                label = { Text(tr(english, "Поиск города или региона", "Search city or region")) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (state.guideQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("guide_search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = tr(english, "Очистить поиск", "Clear search")
                            )
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            if (guides.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Explore,
                    title = tr(english, "Ничего не найдено", "No destinations found"),
                    description = tr(
                        english,
                        "Попробуйте другое название города или региона.",
                        "Try searching for another city or region."
                    ),
                    actionLabel = tr(english, "Сбросить поиск", "Clear search"),
                    actionTestTag = "guide_reset_search_button",
                    onAction = { onQueryChange("") }
                )
            } else if (isWide) {
                guides.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        pair.forEach { guide ->
                            DestinationGuideCard(
                                guide = guide,
                                english = english,
                                onPlanTripHere = {
                                    onPlanTripHere(if (english) guide.nameEn else guide.nameRu)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                guides.forEach { guide ->
                    DestinationGuideCard(
                        guide = guide,
                        english = english,
                        onPlanTripHere = {
                            onPlanTripHere(if (english) guide.nameEn else guide.nameRu)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OfflineFooterNote(
                text = tr(
                    english,
                    "Справочная информация не заменяет проверку расписаний, цен и правил доступа.",
                    "Guide content is informational; verify schedules, prices and access rules separately."
                )
            )
        }
    }
}

@Composable
private fun DestinationGuideCard(
    guide: DestinationGuide,
    english: Boolean,
    onPlanTripHere: () -> Unit,
    modifier: Modifier = Modifier
) {
    JournalCard(
        modifier = modifier.testTag("guide_card_${guide.id}"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                text = if (english) guide.regionEn else guide.regionRu,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (english) guide.nameEn else guide.nameRu,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (english) guide.summaryEn else guide.summaryRu,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = tr(english, "Что посмотреть", "Highlights"),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            (if (english) guide.highlightsEn else guide.highlightsRu).forEach { highlight ->
                Text(
                    text = "• $highlight",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (english) guide.tipsEn else guide.tipsRu,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onPlanTripHere,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("guide_plan_trip_${guide.id}")
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.size(6.dp))
            Text(tr(english, "Запланировать поездку", "Plan a trip here"))
        }
    }
}
