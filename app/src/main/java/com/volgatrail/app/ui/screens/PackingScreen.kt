package com.volgatrail.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.volgatrail.app.PackingItem
import com.volgatrail.app.ui.components.ConfirmDeleteRecordDialog
import com.volgatrail.app.ui.components.EmptyStateCard
import com.volgatrail.app.ui.components.HairlineDivider
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.MetaPill
import com.volgatrail.app.ui.components.OfflineFooterNote
import com.volgatrail.app.ui.components.tabular
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.PackingFilter
import com.volgatrail.app.ui.state.VolgaTrailUiState
import com.volgatrail.app.ui.state.filterPackingItems
import com.volgatrail.app.ui.state.formatPackingListForSharing
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)

@Composable
fun PackingScreen(
    state: VolgaTrailUiState,
    onToggleItem: (Long, Boolean) -> Unit,
    onEditItem: (PackingItem) -> Unit,
    onRemoveItem: (PackingItem) -> Unit,
    onAddItem: () -> Unit,
    onSelectFilter: (PackingFilter) -> Unit,
    onSharePackingList: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val english = state.english
    val packing = state.packing
    val packedCount = packing.count { it.packed }
    val remainingCount = packing.size - packedCount
    val progress = if (packing.isEmpty()) 0f else packedCount.toFloat() / packing.size.toFloat()
    val percentage = (progress * 100f).roundToInt()
    val visibleItems = remember(packing, state.packingFilter) {
        filterPackingItems(packing, state.packingFilter)
    }

    var pendingDelete by remember { mutableStateOf<PackingItem?>(null) }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            JournalCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(18.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .padding(end = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = tr(english, "Сборы в дорогу", "Packing progress"),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (packing.isNotEmpty()) {
                                MetaPill(
                                    label = "$percentage%",
                                    containerColor = if (percentage == 100) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    contentColor = if (percentage == 100) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (english) {
                                "$packedCount of ${packing.size} packed"
                            } else {
                                "$packedCount из ${packing.size} собрано"
                            },
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (packing.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                onSharePackingList(
                                    formatPackingListForSharing(
                                        items = packing,
                                        english = english
                                    )
                                )
                            },
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .heightIn(min = 48.dp)
                                .testTag("packing_share_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(tr(english, "Поделиться", "Share"))
                        }
                    }
                    Button(
                        onClick = onAddItem,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .heightIn(min = 48.dp)
                            .testTag("packing_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(tr(english, "Добавить", "Add"))
                    }
                }
                if (packing.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(MaterialTheme.shapes.small)
                            .semantics {
                                stateDescription = if (english) {
                                    "$percentage percent packed"
                                } else {
                                    "Собрано $percentage процентов"
                                }
                            }
                    )
                    if (remainingCount == 0) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = tr(
                                english,
                                "Все вещи собраны — можно в путь!",
                                "All items packed — ready to travel!"
                            ),
                            modifier = Modifier
                                .semantics { liveRegion = LiveRegionMode.Polite }
                                .testTag("packing_complete_message"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (packing.isNotEmpty()) {
                val filterOptions = listOf(
                    PackingFilter.ALL to tr(english, "Все (${packing.size})", "All (${packing.size})"),
                    PackingFilter.REMAINING to tr(english, "Осталось ($remainingCount)", "Remaining ($remainingCount)"),
                    PackingFilter.PACKED to tr(english, "Собрано ($packedCount)", "Packed ($packedCount)")
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filterOptions) { (filter, label) ->
                        FilterChip(
                            selected = state.packingFilter == filter,
                            onClick = { onSelectFilter(filter) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("packing_filter_${filter.name.lowercase()}"),
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (packing.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Checklist,
                    title = tr(english, "Список пока пуст", "Checklist is empty"),
                    description = tr(
                        english,
                        "Добавьте документы, одежду и мелочи для следующей поездки.",
                        "Add documents, clothing, and essentials for your next journey."
                    ),
                    actionLabel = tr(english, "Добавить пункт", "Add item"),
                    actionTestTag = "packing_empty_add_button",
                    onAction = onAddItem
                )
            } else if (visibleItems.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Checklist,
                    title = tr(english, "В этом фильтре пусто", "No items in this filter"),
                    description = tr(
                        english,
                        "Переключитесь на «Все», чтобы увидеть весь список вещей.",
                        "Switch to All to see every item in your checklist."
                    ),
                    actionLabel = tr(english, "Показать все", "Show all"),
                    onAction = { onSelectFilter(PackingFilter.ALL) }
                )
            } else {
                JournalCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    visibleItems.forEachIndexed { index, item ->
                        Surface(
                            onClick = { onToggleItem(item.id, !item.packed) },
                            color = if (item.packed) {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("packing_row_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics(mergeDescendants = true) {
                                            role = Role.Checkbox
                                            stateDescription = if (item.packed) {
                                                tr(english, "Собрано", "Packed")
                                            } else {
                                                tr(english, "Не собрано", "Not packed")
                                            }
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = item.packed,
                                        onCheckedChange = null,
                                        modifier = Modifier.testTag("packing_check_${item.id}")
                                    )
                                    Text(
                                        text = item.label,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 4.dp),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (item.packed) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        textDecoration = if (item.packed) {
                                            TextDecoration.LineThrough
                                        } else {
                                            TextDecoration.None
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = { onEditItem(item) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("packing_edit_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = tr(english, "Изменить пункт", "Edit item"),
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDelete = item },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("packing_remove_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = tr(english, "Удалить пункт", "Remove item"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (index < visibleItems.lastIndex) {
                            HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }

            OfflineFooterNote(
                text = tr(
                    english,
                    "Общий список вещей хранится локально в SQLite на этом устройстве.",
                    "Reusable packing checklist stored locally in SQLite on this device."
                )
            )
        }
    }

    pendingDelete?.let { target ->
        ConfirmDeleteRecordDialog(
            english = english,
            title = tr(english, "Удалить пункт?", "Remove item?"),
            message = tr(
                english,
                "Удалить «${target.label}» из списка вещей?",
                "Remove \"${target.label}\" from your packing checklist?"
            ),
            confirmTag = "confirm_delete_packing_button",
            onDismiss = { pendingDelete = null },
            onConfirm = {
                onRemoveItem(target)
                pendingDelete = null
            }
        )
    }
}
