package com.volgatrail.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContactMail
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.volgatrail.app.ui.localization.AppStrings.tr

/**
 * Single source of truth for VolgaTrail publisher contact details used across
 * the Privacy Policy and Accessibility Statement screens.
 */
object PublisherContactInfo {
    const val NAME = "Er. Tapan Jatakia (C.Eng.)"
    const val SUPPORT_EMAIL_RU = "ertapanjatakia@yandex.com"
    const val SUPPORT_EMAIL_INTL = "tapan_ditu_17.20@outlook.com"
    const val DPO_EMAIL = "cyber.litigation.advisor@gmail.com"
    const val PHONE_DISPLAY = "+91 9664332984"
    const val PHONE_DIAL = "+919664332984"
    const val WEBSITE = "https://linktr.ee/ertapanjatakia"
}

fun launchExternalIntentWithClipboardFallback(
    context: Context,
    clipboard: ClipboardManager,
    intent: Intent,
    fallbackText: String,
    fallbackLabel: String,
    english: Boolean,
    onNotify: (String) -> Unit
) {
    val launched = runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.isSuccess
    if (!launched) {
        clipboard.setText(AnnotatedString(fallbackText))
        onNotify(
            tr(
                english,
                "Нет подходящего приложения. Скопировано: $fallbackLabel",
                "No compatible app found. Copied: $fallbackLabel"
            )
        )
    }
}

fun launchPublisherEmail(
    context: Context,
    clipboard: ClipboardManager,
    address: String,
    english: Boolean,
    onNotify: (String) -> Unit
) {
    launchExternalIntentWithClipboardFallback(
        context = context,
        clipboard = clipboard,
        intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")),
        fallbackText = address,
        fallbackLabel = address,
        english = english,
        onNotify = onNotify
    )
}

fun launchPublisherDialer(
    context: Context,
    clipboard: ClipboardManager,
    english: Boolean,
    onNotify: (String) -> Unit
) {
    launchExternalIntentWithClipboardFallback(
        context = context,
        clipboard = clipboard,
        intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${PublisherContactInfo.PHONE_DIAL}")),
        fallbackText = PublisherContactInfo.PHONE_DISPLAY,
        fallbackLabel = PublisherContactInfo.PHONE_DISPLAY,
        english = english,
        onNotify = onNotify
    )
}

fun launchPublisherWebsite(
    context: Context,
    clipboard: ClipboardManager,
    english: Boolean,
    onNotify: (String) -> Unit
) {
    launchExternalIntentWithClipboardFallback(
        context = context,
        clipboard = clipboard,
        intent = Intent(Intent.ACTION_VIEW, Uri.parse(PublisherContactInfo.WEBSITE)),
        fallbackText = PublisherContactInfo.WEBSITE,
        fallbackLabel = PublisherContactInfo.WEBSITE,
        english = english,
        onNotify = onNotify
    )
}

data class PublisherEmailEntry(
    val label: String,
    val address: String,
    val testTag: String
)

@Composable
fun SharedPublisherContactCard(
    tag: String,
    english: Boolean,
    roleTitle: String,
    emails: List<PublisherEmailEntry>,
    phoneTestTag: String,
    websiteTestTag: String,
    onSendEmail: (String) -> Unit,
    onDialPhone: () -> Unit,
    onOpenWebsite: () -> Unit,
    modifier: Modifier = Modifier,
    name: String = PublisherContactInfo.NAME,
    phone: String = PublisherContactInfo.PHONE_DISPLAY,
    website: String = PublisherContactInfo.WEBSITE
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContactMail,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = roleTitle,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            HairlineDivider()

            emails.forEach { entry ->
                PublisherContactRow(
                    icon = Icons.Outlined.Email,
                    label = entry.label,
                    value = entry.address,
                    contentDescriptionText = tr(
                        english,
                        "Отправить письмо (${entry.label}): ${entry.address}",
                        "Send email (${entry.label}): ${entry.address}"
                    ),
                    testTag = entry.testTag,
                    onClick = { onSendEmail(entry.address) }
                )
            }

            PublisherContactRow(
                icon = Icons.Outlined.Phone,
                label = tr(english, "Телефон", "Phone"),
                value = phone,
                contentDescriptionText = tr(
                    english,
                    "Открыть набор номера: $phone",
                    "Open dialer for phone number: $phone"
                ),
                testTag = phoneTestTag,
                onClick = onDialPhone
            )

            PublisherContactRow(
                icon = Icons.Outlined.Language,
                label = tr(english, "Веб-сайт", "Website"),
                value = website,
                contentDescriptionText = tr(
                    english,
                    "Открыть веб-сайт: $website",
                    "Open website: $website"
                ),
                testTag = websiteTestTag,
                onClick = onOpenWebsite
            )
        }
    }
}

@Composable
private fun PublisherContactRow(
    icon: ImageVector,
    label: String,
    value: String,
    contentDescriptionText: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .accessibleFocusRing()
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = contentDescriptionText
            }
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDecoration = TextDecoration.Underline
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
