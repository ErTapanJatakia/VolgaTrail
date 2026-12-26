package com.volgatrail.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DirectionsBoat
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DirectionsTransit
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.volgatrail.app.Accommodation
import com.volgatrail.app.EmergencyContact
import com.volgatrail.app.ItineraryEvent
import com.volgatrail.app.TravelDocument
import com.volgatrail.app.TravelSegment
import com.volgatrail.app.TravelSegmentType
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.calculateStayNights
import com.volgatrail.app.ui.state.formatReadableDateTime
import com.volgatrail.app.ui.state.isDocumentExpired

@Composable
fun WorkspaceNoticeBanner(
    text: String,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (isWarning) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            1.dp,
            if (isWarning) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp),
                tint = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun ItineraryTimelineRow(
    event: ItineraryEvent,
    isLastInDay: Boolean,
    english: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .width(56.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = event.startTime.ifBlank { "—" },
                style = MaterialTheme.typography.labelLarge.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = if (event.startTime.isNotBlank()) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
            if (event.endTime.isNotBlank()) {
                Text(
                    text = event.endTime,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
            if (!isLastInDay) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
                )
            }
        }
        JournalCard(
            modifier = Modifier
                .weight(1f)
                .testTag("itinerary_event_card_${event.id}"),
            contentPadding = PaddingValues(14.dp),
            onClick = onEdit
        ) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (event.location.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                MetaIconLine(icon = Icons.Outlined.LocationOn, text = event.location)
            }
            if (event.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = event.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ModuleCardActions(english = english, onEdit = onEdit, onDelete = onDelete)
        }
    }
}

@Composable
fun TravelSegmentCard(
    segment: TravelSegment,
    english: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val icon = segmentIcon(segment.type)
    JournalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("travel_segment_card_${segment.id}"),
        contentPadding = PaddingValues(16.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = segment.type.label(english),
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${segment.origin} → ${segment.destination}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = listOf(segment.type.label(english), segment.provider)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val schedule = listOf(
            segment.departureAt.takeIf { it.isNotBlank() }?.let(::formatReadableDateTime),
            segment.arrivalAt.takeIf { it.isNotBlank() }?.let(::formatReadableDateTime)
        ).filterNotNull().joinToString("  →  ")
        if (schedule.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = schedule,
                style = MaterialTheme.typography.bodyMedium.tabular(),
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (segment.bookingRef.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            MetaIconLine(
                icon = Icons.Outlined.ConfirmationNumber,
                text = tr(english, "Бронь: ${segment.bookingRef}", "Booking: ${segment.bookingRef}")
            )
        }
        if (segment.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = segment.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ModuleCardActions(english = english, onEdit = onEdit, onDelete = onDelete)
    }
}

@Composable
fun AccommodationCard(
    stay: Accommodation,
    english: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val nights = calculateStayNights(stay.checkInDate, stay.checkOutDate)
    JournalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("accommodation_card_${stay.id}"),
        contentPadding = PaddingValues(16.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
            ) {
                Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Hotel,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stay.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val dateLine = listOf(stay.checkInDate, stay.checkOutDate)
                    .filter { it.isNotBlank() }
                    .joinToString(" — ")
                if (dateLine.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dateLine,
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (nights != null) {
                MetaPill(label = tr(english, "$nights ноч.", "$nights n"))
            }
        }
        if (stay.address.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            MetaIconLine(icon = Icons.Outlined.LocationOn, text = stay.address)
        }
        if (stay.confirmationCode.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            MetaIconLine(
                icon = Icons.Outlined.ConfirmationNumber,
                text = tr(english, "Код: ${stay.confirmationCode}", "Code: ${stay.confirmationCode}")
            )
        }
        if (stay.phone.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            MetaIconLine(icon = Icons.Outlined.Phone, text = stay.phone)
        }
        if (stay.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stay.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ModuleCardActions(english = english, onEdit = onEdit, onDelete = onDelete)
    }
}

@Composable
fun TravelDocumentCard(
    document: TravelDocument,
    todayIso: String,
    english: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val expired = isDocumentExpired(document.expiryDate, todayIso)
    JournalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("document_card_${document.id}"),
        borderColor = if (expired) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
        },
        contentPadding = PaddingValues(16.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (expired) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                }
            ) {
                Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (expired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val meta = listOf(document.documentType, document.issuer)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (document.expiryDate.isNotBlank()) {
                MetaPill(
                    label = if (expired) {
                        tr(english, "Истёк", "Expired")
                    } else {
                        document.expiryDate
                    },
                    containerColor = if (expired) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (expired) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
        if (expired && document.expiryDate.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr(
                    english,
                    "Срок действия истёк: ${document.expiryDate}",
                    "Expiry date passed: ${document.expiryDate}"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        if (document.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = document.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ModuleCardActions(english = english, onEdit = onEdit, onDelete = onDelete)
    }
}

@Composable
fun EmergencyContactCard(
    contact: EmergencyContact,
    english: Boolean,
    onCopyPhone: (String) -> Unit,
    onDialPhone: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    JournalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("contact_card_${contact.id}"),
        contentPadding = PaddingValues(16.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
            ) {
                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    val initial = contact.name.trim().firstOrNull()?.uppercaseChar()
                    if (initial != null) {
                        Text(
                            text = initial.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (contact.relationship.isNotBlank()) {
                    Text(
                        text = contact.relationship,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = contact.phone,
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { onDialPhone(contact.phone) },
                    modifier = Modifier.testTag("contact_dial_${contact.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Call,
                        contentDescription = tr(english, "Открыть номер в телефоне", "Open number in dialer"),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { onCopyPhone(contact.phone) },
                    modifier = Modifier.testTag("contact_copy_${contact.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = tr(english, "Скопировать номер", "Copy phone number"),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (contact.notes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = contact.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ModuleCardActions(english = english, onEdit = onEdit, onDelete = onDelete)
    }
}

@Composable
private fun MetaIconLine(
    icon: ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModuleCardActions(
    english: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Spacer(Modifier.height(8.dp))
    HairlineDivider()
    Spacer(Modifier.height(2.dp))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        TextButton(
            onClick = onEdit,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(4.dp))
            Text(tr(english, "Изменить", "Edit"))
        }
        TextButton(
            onClick = onDelete,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.size(4.dp))
            Text(tr(english, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
        }
    }
}

private fun segmentIcon(type: TravelSegmentType): ImageVector = when (type) {
    TravelSegmentType.TRAIN -> Icons.Outlined.Train
    TravelSegmentType.FLIGHT -> Icons.Outlined.Flight
    TravelSegmentType.BUS -> Icons.Outlined.DirectionsBus
    TravelSegmentType.CAR -> Icons.Outlined.DirectionsCar
    TravelSegmentType.FERRY -> Icons.Outlined.DirectionsBoat
    TravelSegmentType.OTHER -> Icons.Outlined.DirectionsTransit
}
