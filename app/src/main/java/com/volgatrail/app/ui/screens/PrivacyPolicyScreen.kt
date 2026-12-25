package com.volgatrail.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.volgatrail.app.ui.components.HeroJournalCard
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.MetaPill
import com.volgatrail.app.ui.components.PublisherContactInfo
import com.volgatrail.app.ui.components.PublisherEmailEntry
import com.volgatrail.app.ui.components.SharedPublisherContactCard
import com.volgatrail.app.ui.components.launchPublisherDialer
import com.volgatrail.app.ui.components.launchPublisherEmail
import com.volgatrail.app.ui.components.launchPublisherWebsite
import com.volgatrail.app.ui.localization.AppStrings.tr

private const val PRIVACY_LAST_UPDATED_EN = "24 December 2026"
private const val PRIVACY_LAST_UPDATED_RU = "24 декабря 2026 г."

private data class PolicySection(
    val number: Int,
    val tag: String,
    val icon: ImageVector,
    val title: String,
    val paragraphs: List<String>
)

@Composable
fun PrivacyPolicyScreen(
    english: Boolean,
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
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

    val sections = listOf(
        PolicySection(
            number = 1,
            tag = "privacy_section_1",
            icon = Icons.Outlined.Description,
            title = tr(english, "Какие данные вы вводите", "Information You Enter"),
            paragraphs = listOf(
                tr(
                    english,
                    "VolgaTrail сохраняет только ту информацию, которую вы сами создаёте или редактируете: названия поездок, направления, даты, заметки, остановки маршрута, события по дням, транспортные сегменты (перевозчик, номера бронирования), данные о проживании (название, адрес, телефон, код подтверждения), сведения о проездных документах (название, тип, издатель, срок действия), контакты для экстренной связи, плановые бюджеты, расходы и список вещей.",
                    "VolgaTrail stores only the information you actively create or edit: trip names, destinations, dates, notes, route stops, day-by-day itinerary events, travel segments (provider and booking reference), accommodation details (name, address, phone, confirmation code), travel document details (title, type, issuer, expiry date), emergency contacts, planned trip budgets, expenses, and packing list items."
                ),
                tr(
                    english,
                    "В приложении также сохраняются локальные настройки интерфейса и доступности: выбранная цветовая тема, режим экрана (светлый, тёмный или системный), язык интерфейса (ru-RU или en-IN), до пяти идентификаторов недавно открытых поездок, а также настройки доступности (масштаб текста 50–200%, высокая контрастность, уменьшение движения, усиленные рамки фокуса и явные подписи статусов). Настройки доступности никогда не включаются в экспортируемые резервные копии поездок.",
                    "The app also saves device-local interface and accessibility preferences: your selected theme palette, appearance mode (light, dark, or system), language setting (ru-RU or en-IN), up to five recently viewed trip IDs, and accessibility preferences (text scale 50–200%, high contrast, reduced motion, enhanced focus outlines, and explicit status labels). Accessibility preferences are never included in exported trip backups."
                )
            )
        ),
        PolicySection(
            number = 2,
            tag = "privacy_section_2",
            icon = Icons.Outlined.Storage,
            title = tr(english, "Локальное хранение и обработка", "Local Storage and Processing"),
            paragraphs = listOf(
                tr(
                    english,
                    "Все поездки и связанные разделы хранятся и обрабатываются локально на вашем устройстве в закрытой базе SQLite приложения (файл volgatrail.db, схема версии 3). Настройки внешнего вида и доступности хранятся в локальном файле SharedPreferences (volgatrail_appearance). Облачная учётная запись не требуется.",
                    "All trips and related modules are stored and processed locally on your device inside the app-private SQLite database (volgatrail.db, schema version 3). Appearance and accessibility preferences are stored in a local SharedPreferences file (volgatrail_appearance). No cloud account is required."
                ),
                tr(
                    english,
                    "Важное уточнение: основная база SQLite не шифруется самим приложением (используется стандартная изоляция хранилища Android и системное шифрование устройства). Отдельное шифрование применяется только при ручном создании защищённой паролем резервной копии.",
                    "Important clarification: the primary SQLite database is not encrypted by the app itself (it relies on Android app-private sandboxing and your device's operating-system encryption). App-level encryption applies only when you manually export a passphrase-protected backup."
                )
            )
        ),
        PolicySection(
            number = 3,
            tag = "privacy_section_3",
            icon = Icons.Outlined.CloudOff,
            title = tr(english, "Интернет, серверы и третьи лица", "Internet, Servers and Third Parties"),
            paragraphs = listOf(
                tr(
                    english,
                    "По данным манифеста приложения и зависимостей Gradle, VolgaTrail не запрашивает разрешение INTERNET, не подключается к собственным серверам и не использует облачную синхронизацию, рекламные сети, SDK аналитики или телеметрию.",
                    "Based on the app manifest and Gradle dependencies, VolgaTrail requests no INTERNET permission, connects to no backend servers, and includes no cloud sync, advertising SDKs, analytics, or telemetry."
                ),
                tr(
                    english,
                    "Однако данные могут покинуть приложение по вашей инициативе: когда вы вручную экспортируете резервную копию через системный проводник Android, копируете текст в буфер обмена или открываете внешние ссылки контактов на экранах политики приватности и доступности (почтовый клиент, набор номера, браузер) либо системные настройки доступности Android.",
                    "Data can still leave the app if you choose to act: when you manually export a backup via Android's file picker, copy details to the device clipboard, tap an external contact link on the Privacy Policy or Accessibility Statement screen (opening your email app, phone dialer, or browser), or open Android's system Accessibility settings."
                )
            )
        ),
        PolicySection(
            number = 4,
            tag = "privacy_section_4",
            icon = Icons.Outlined.Backup,
            title = tr(english, "Резервное копирование и восстановление", "Backup and Restore"),
            paragraphs = listOf(
                tr(
                    english,
                    "Резервное копирование всегда запускается вручную через системный проводник файлов Android (Storage Access Framework). Автоматическое облачное резервное копирование Android отключено (android:allowBackup=\"false\").",
                    "Backups are always triggered manually through Android's system file picker (Storage Access Framework). Android automatic cloud backup is disabled (android:allowBackup=\"false\")."
                ),
                tr(
                    english,
                    "Поддерживаются два формата: обычный файл JSON (незашифрованный, читаемый человеком) и необязательный защищённый паролем файл .vtb1 (локальное аутентифицированное шифрование PBKDF2-HMAC-SHA256, 120 000 итераций, и AES-256-GCM). Восстановление зашифрованной копии без пароля невозможно. При импорте локальные данные атомарно заменяются содержимым выбранной копии.",
                    "Two formats are supported: plain JSON (unencrypted, human-readable) and an optional passphrase-protected .vtb1 file (local authenticated encryption using PBKDF2-HMAC-SHA256 with 120,000 iterations and AES-256-GCM). An encrypted backup cannot be restored without its passphrase. Restoring a backup atomically replaces your current local data."
                ),
                tr(
                    english,
                    "Вы несёте ответственность за сохранность экспортированных файлов и паролей. После сохранения за пределами VolgaTrail (например, в загрузках, на карте памяти или в стороннем облаке) копии находятся вне контроля приложения.",
                    "You are responsible for protecting exported files and passphrases. Once saved outside VolgaTrail (such as in Downloads, external storage, or a third-party cloud folder), those copies are outside the app's direct control."
                )
            )
        ),
        PolicySection(
            number = 5,
            tag = "privacy_section_5",
            icon = Icons.Outlined.DeleteOutline,
            title = tr(english, "Хранение и удаление данных", "Data Retention and Deletion"),
            paragraphs = listOf(
                tr(
                    english,
                    "Данные хранятся на устройстве до тех пор, пока вы их не удалите. Вы можете удалять отдельные записи в разделах поездки, вещи и расходы, а также удалять целые поездки. При удалении поездки автоматически удаляются связанные события маршрута, транспорт, проживание, документы, контакты и бюджет; связанные расходы остаются без привязки к поездке, пока вы не удалите их отдельно.",
                    "Data stays on your device until you remove it. You can delete individual itinerary events, segments, accommodations, documents, contacts, budgets, packing items, expenses, or entire trips. Deleting a trip cascades to its itinerary, transport, accommodations, documents, contacts, and budget; linked expenses remain detached until you delete them separately."
                ),
                tr(
                    english,
                    "Удаление приложения или очистка его данных в настройках Android удаляет закрытую базу SQLite и локальные настройки приложения. Файлы резервных копий, сохранённые вами вне приложения, могут остаться на устройстве или в других сервисах.",
                    "Uninstalling VolgaTrail or clearing its app storage in Android Settings removes the app-private SQLite database and local preferences. Backup files you exported or copied outside the app may remain on your device or elsewhere."
                )
            )
        ),
        PolicySection(
            number = 6,
            tag = "privacy_section_6",
            icon = Icons.Outlined.Security,
            title = tr(english, "Разрешения устройства и доступ к данным", "Device Permissions and Data Access"),
            paragraphs = listOf(
                tr(
                    english,
                    "VolgaTrail не запрашивает пользовательских или сетевых разрешений Android (нет разрешений на интернет, геолокацию/GPS, камеру, микрофон, контакты, Bluetooth или широкий доступ к памяти). В итоговом манифесте присутствует только системное внутреннее разрешение AndroidX DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION.",
                    "VolgaTrail declares no user-facing or network Android permissions (no internet, GPS/location, camera, microphone, contacts, Bluetooth, or broad storage access). Only AndroidX's internal DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION appears in the merged manifest."
                ),
                tr(
                    english,
                    "Чтение и запись резервных копий выполняются только для конкретного файла, который вы явно выбрали в системном проводнике Android. Копирование текста в буфер обмена и открытие ссылок на контакты происходят только по вашему нажатию.",
                    "Backup reading and writing apply only to the specific file you choose in Android's system picker. Clipboard copy actions and external contact links run only when you tap them."
                )
            )
        ),
        PolicySection(
            number = 7,
            tag = "privacy_section_7",
            icon = Icons.Outlined.ChildCare,
            title = tr(english, "Дети и юные путешественники", "Children and Younger Travellers"),
            paragraphs = listOf(
                tr(
                    english,
                    "VolgaTrail подходит для широкой аудитории, включая юных путешественников. Приложение не собирает персональные данные, не создаёт профили, не отслеживает поведение и не проверяет возраст или личность пользователя.",
                    "VolgaTrail is designed for a broad audience, including younger travellers. It does not collect personal data for servers, build profiles, track behaviour, or independently verify age or identity."
                ),
                tr(
                    english,
                    "Если вы ребёнок или подросток, попросите родителя или опекуна помочь, прежде чем записывать в приложение номера документов, адреса, бронирования, контакты экстренной связи или отправлять файлы резервных копий.",
                    "If you are a child or teenager, please involve a parent or guardian before entering travel document details, addresses, booking codes, or emergency contacts, or before exporting backup files."
                )
            )
        ),
        PolicySection(
            number = 8,
            tag = "privacy_section_8",
            icon = Icons.Outlined.Info,
            title = tr(english, "Ограничения и контакты", "Limitations and Contact"),
            paragraphs = listOf(
                tr(
                    english,
                    "Поскольку основная база данных не имеет встроенного пароля приложения, уровень её защиты зависит от блокировки экрана и шифрования вашего устройства. Приложение не заменяет официальные документы, сейфы паролей или надлежащую защиту критически важных сведений.",
                    "Because the primary database has no in-app lock password, its protection depends on your device screen lock and operating-system encryption. VolgaTrail is not a substitute for official documents, dedicated password vaults, or formal security controls for highly sensitive records."
                ),
                tr(
                    english,
                    "Эта политика описывает фактическую работу кода VolgaTrail и не является юридической сертификацией или заключением независимого юридического аудита. По вопросам приватности используйте контакты издателя ниже.",
                    "This disclosure describes VolgaTrail's actual implementation and is not legal certification or an independent legal review. For privacy or support questions, please use the publisher contacts below."
                )
            )
        )
    )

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
                .testTag("privacy_policy_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PrivacyTip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                english,
                                "Как VolgaTrail обрабатывает ваши данные?",
                                "How VolgaTrail processes your Data?"
                            ),
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tr(
                                english,
                                "Раскрытие информации о локальных данных и приватности",
                                "Local-First Travel Data & Privacy Disclosure"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                MetaPill(
                    label = tr(
                        english,
                        "Обновлено: $PRIVACY_LAST_UPDATED_RU",
                        "Last updated: $PRIVACY_LAST_UPDATED_EN"
                    ),
                    icon = Icons.Outlined.Lock
                )
            }

            sections.forEach { section ->
                PrivacySectionCard(section = section)
            }

            // Publisher & Support Team
            SharedPublisherContactCard(
                tag = "privacy_publisher_support_card",
                english = english,
                roleTitle = tr(english, "Разработчик и служба поддержки", "Developer and Support Team"),
                emails = listOf(
                    PublisherEmailEntry(
                        label = tr(english, "Россия", "Russia"),
                        address = PublisherContactInfo.SUPPORT_EMAIL_RU,
                        testTag = "privacy_publisher_support_card_email_${PublisherContactInfo.SUPPORT_EMAIL_RU.substringBefore('@')}"
                    ),
                    PublisherEmailEntry(
                        label = tr(english, "Другие регионы", "Regions except Russia"),
                        address = PublisherContactInfo.SUPPORT_EMAIL_INTL,
                        testTag = "privacy_publisher_support_card_email_${PublisherContactInfo.SUPPORT_EMAIL_INTL.substringBefore('@')}"
                    )
                ),
                phoneTestTag = "privacy_publisher_support_card_phone",
                websiteTestTag = "privacy_publisher_support_card_website",
                onSendEmail = ::sendEmail,
                onDialPhone = ::dialPhone,
                onOpenWebsite = ::openWebsite
            )

            // Data Protection Officer (DPO)
            SharedPublisherContactCard(
                tag = "privacy_publisher_dpo_card",
                english = english,
                roleTitle = tr(
                    english,
                    "Ответственный за защиту данных (DPO)",
                    "Data Protection Officer (DPO)"
                ),
                emails = listOf(
                    PublisherEmailEntry(
                        label = tr(english, "Эл. почта", "Email"),
                        address = PublisherContactInfo.DPO_EMAIL,
                        testTag = "privacy_publisher_dpo_card_email_${PublisherContactInfo.DPO_EMAIL.substringBefore('@')}"
                    )
                ),
                phoneTestTag = "privacy_publisher_dpo_card_phone",
                websiteTestTag = "privacy_publisher_dpo_card_website",
                onSendEmail = ::sendEmail,
                onDialPhone = ::dialPhone,
                onOpenWebsite = ::openWebsite
            )
        }
    }
}

@Composable
private fun PrivacySectionCard(section: PolicySection) {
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
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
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
