package com.volgatrail.app.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AssistWalker
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.SettingsAccessibility
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.volgatrail.app.ui.components.HeroJournalCard
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.PublisherContactInfo
import com.volgatrail.app.ui.components.PublisherEmailEntry
import com.volgatrail.app.ui.components.SharedPublisherContactCard
import com.volgatrail.app.ui.components.launchPublisherDialer
import com.volgatrail.app.ui.components.launchPublisherEmail
import com.volgatrail.app.ui.components.launchPublisherWebsite
import com.volgatrail.app.ui.components.wcagBadgeAccessibilityDescription
import com.volgatrail.app.ui.localization.AppStrings.tr

private data class StatementSection(
    val number: Int,
    val tag: String,
    val icon: ImageVector,
    val title: String,
    val paragraphs: List<String>
)

@Composable
fun AccessibilityStatementScreen(
    english: Boolean,
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAccessibilitySettings: (() -> Unit)? = null,
    @DrawableRes wcagBadgeResId: Int? = null
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    fun sendEmail(address: String) =
        launchPublisherEmail(context, clipboard, address, english, onNotify)

    fun dialPhone() =
        launchPublisherDialer(context, clipboard, english, onNotify)

    fun openWebsite() =
        launchPublisherWebsite(context, clipboard, english, onNotify)

    fun openSystemAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        val opened = runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.isSuccess
        if (!opened) {
            onNotify(
                tr(
                    english,
                    "Не удалось открыть настройки доступности устройства",
                    "Could not open device accessibility settings"
                )
            )
        }
    }

    val sections = listOf(
        StatementSection(
            number = 1,
            tag = "accessibility_section_1",
            icon = Icons.Outlined.AccessibilityNew,
            title = tr(english, "Обязательство по доступности", "Accessibility Commitment"),
            paragraphs = listOf(
                tr(
                    english,
                    "VolgaTrail стремится сделать планирование поездок и ведение личных путевых заметок удобным для людей с разными возможностями, предпочтениями чтения и вспомогательными технологиями.",
                    "VolgaTrail is committed to making travel planning and personal travel records usable for people with diverse abilities, reading preferences, and assistive technology needs."
                )
            )
        ),
        StatementSection(
            number = 2,
            tag = "accessibility_section_2",
            icon = Icons.Outlined.Verified,
            title = tr(english, "Проектный ориентир WCAG 2.2 AA", "WCAG 2.2 AA Design Target"),
            paragraphs = listOf(
                tr(
                    english,
                    "VolgaTrail проектируется и разрабатывается с критериями WCAG 2.2 уровня AA в качестве целевого ориентира доступности.",
                    "VolgaTrail is designed and engineered with WCAG 2.2 Level AA criteria as an accessibility target."
                ),
                tr(
                    english,
                    "Значок отражает проектные намерения и инженерную работу, а не независимую стороннюю сертификацию, завершённый внешний аудит или гарантию полного соответствия.",
                    "The badge is a statement of design intent and engineering work, not an independent third-party certification, a completed external audit, or a guarantee of complete conformance."
                )
            )
        ),
        StatementSection(
            number = 3,
            tag = "accessibility_section_3",
            icon = Icons.Outlined.CheckCircle,
            title = tr(english, "Функции доступности", "Accessibility Features"),
            paragraphs = listOf(
                tr(
                    english,
                    "Реализованы локальные настройки доступности (не включаются в резервные копии поездок): масштаб текста от 50% до 200% с шагом 5% и сбросом к системному значению без двойного масштабирования, режим высокой контрастности, уменьшение движения (совместно с системной настройкой Android), усиленные рамки фокуса для клавиатуры/Switch Access и явные текстовые подписи статусов для TalkBack.",
                    "Device-local accessibility controls (excluded from exported trip backups): text scaling from 50% to 200% in 5% increments with reset to system default and no double-scaling, high-contrast theme override, reduced motion (combined with Android's system setting), enhanced focus outlines for keyboard/Switch Access, and explicit status labels for TalkBack."
                ),
                tr(
                    english,
                    "По всему приложению используются семантические описания TalkBack, заголовки разделов, зоны нажатия не менее 48 dp, проверка контраста (не ниже 4,5:1 для текста и 3:1 для ключевых границ во всех 10 светлых и тёмных темах), адаптивные макеты для телефонов, планшетов и альбомной ориентации, понятные ошибки и полная русско-английская локализация.",
                    "Throughout the app: TalkBack-compatible semantic labels, section headings, minimum 48 dp interactive touch targets, checked colour contrast (at least 4.5:1 for text and 3:1 for key component boundaries across all 10 light and dark themes), responsive phone/tablet/landscape layouts, readable inline errors, and English/Russian localization."
                )
            )
        ),
        StatementSection(
            number = 4,
            tag = "accessibility_section_4",
            icon = Icons.Outlined.AssistWalker,
            title = tr(english, "Поддержка вспомогательных технологий", "Assistive Technology Support"),
            paragraphs = listOf(
                tr(
                    english,
                    "Автоматическая проверка выполнена (CI / Robolectric): размеры зон нажатия, описания изображений и кнопок, контраст 10 тем (светлых и тёмных) и режима высокой контрастности, границы и шаг масштабирования текста 50–200%, стабильность макета при 200%, сохранение настроек, уменьшение движения, паритет RU/EN и семантика экранов политики приватности и доступности.",
                    "Automated verification completed (CI / Robolectric): touch-target sizes, content descriptions and labels, contrast across all 10 light/dark themes and high-contrast mode, text-scale boundaries and 5% increments (50–200%), 200% layout stability, settings persistence, reduced motion, RU/EN parity, and Privacy/Accessibility Statement semantics."
                ),
                tr(
                    english,
                    "Базовая проверка приложения на реальном устройстве подтверждена пользователем. Специализированные проверки доступности на физических устройствах ещё не завершены: полный проход TalkBack, навигация Switch Access, системное увеличение экрана Android и обход фокуса с физической клавиатуры.",
                    "Core physical-device acceptance has been confirmed by the user. Specialised accessibility assessments on physical devices are not yet complete: end-to-end TalkBack walkthrough, Switch Access navigation, Android magnification usability, and physical keyboard focus traversal."
                )
            )
        ),
        StatementSection(
            number = 5,
            tag = "accessibility_section_5",
            icon = Icons.Outlined.Info,
            title = tr(english, "Известные ограничения", "Known Limitations"),
            paragraphs = listOf(
                tr(
                    english,
                    "Автоматические тесты не доказывают полное соответствие WCAG 2.2 AA. Независимая сторонняя сертификация или внешний аудит доступности не проводились. Известные ограничения: специализированные проверки со вспомогательными технологиями (TalkBack, Switch Access, системное увеличение экрана и обход фокуса с физической клавиатуры) ещё требуются.",
                    "Automated tests do not prove complete WCAG 2.2 AA conformance. No independent third-party certification or external accessibility audit has been completed. Known limitations: specialised assistive-technology assessments (TalkBack, Switch Access, Android magnification, and physical keyboard focus traversal) are still required."
                )
            )
        ),
        StatementSection(
            number = 6,
            tag = "accessibility_section_6",
            icon = Icons.Outlined.Feedback,
            title = tr(english, "Обратная связь и поддержка", "Accessibility Feedback and Support"),
            paragraphs = listOf(
                tr(
                    english,
                    "Если вы столкнулись с барьером доступности в VolgaTrail, сообщите о нём по указанным ниже контактам издателя — желательно указать экран, версию Android и используемую вспомогательную технологию.",
                    "If you encounter an accessibility barrier in VolgaTrail, please report it using the publisher contact details below, ideally noting the screen, Android version, and assistive technology used."
                )
            )
        )
    )

    val wcagDescription = wcagBadgeAccessibilityDescription(english)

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
                .testTag("accessibility_statement_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HeroJournalCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.AccessibilityNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(english, "Заявление о доступности", "Accessibility Statement"),
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tr(
                                english,
                                "Проектный и инженерный ориентир WCAG 2.2 AA",
                                "WCAG 2.2 AA Design and Engineering Target"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                FilledTonalButton(
                    onClick = {
                        if (onOpenAccessibilitySettings != null) {
                            onOpenAccessibilitySettings()
                        } else {
                            openSystemAccessibilitySettings()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_accessibility_settings_button")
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
                            "Открыть настройки доступности",
                            "Open Accessibility Settings"
                        )
                    )
                }
            }

            sections.forEach { section ->
                JournalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(section.tag),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = section.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "${section.number}. ${section.title}",
                            modifier = Modifier
                                .weight(1f)
                                .semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        section.paragraphs.forEach { paragraph ->
                            Text(
                                text = paragraph,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Publisher Contact Card (shared component)
            SharedPublisherContactCard(
                tag = "accessibility_publisher_card",
                english = english,
                roleTitle = tr(english, "Контакты издателя", "Publisher Contact"),
                emails = listOf(
                    PublisherEmailEntry(
                        label = tr(english, "Эл. почта", "Email"),
                        address = PublisherContactInfo.DPO_EMAIL,
                        testTag = "accessibility_contact_email"
                    )
                ),
                phoneTestTag = "accessibility_contact_phone",
                websiteTestTag = "accessibility_contact_website",
                onSendEmail = ::sendEmail,
                onDialPhone = ::dialPhone,
                onOpenWebsite = ::openWebsite
            )

            // Final visual element: original Blue WCAG 2.2 AA badge (design target, not certification).
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .testTag("accessibility_wcag_final_badge_container"),
                contentAlignment = Alignment.Center
            ) {
                if (wcagBadgeResId != null) {
                    Image(
                        painter = painterResource(id = wcagBadgeResId),
                        contentDescription = wcagDescription,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("accessibility_wcag_final_badge")
                    )
                } else {
                    Text(
                        text = tr(
                            english,
                            "Целевой уровень доступности WCAG 2.2 AA (не является сертификацией)",
                            "WCAG 2.2 AA accessibility design target (not third-party certification)"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .semantics { contentDescription = wcagDescription }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("accessibility_wcag_final_badge")
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
