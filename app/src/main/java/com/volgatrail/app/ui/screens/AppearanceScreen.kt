package com.volgatrail.app.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.SettingsAccessibility
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.volgatrail.app.ui.components.BackupPassphraseDialog
import com.volgatrail.app.ui.components.ConfirmDeleteRecordDialog
import com.volgatrail.app.ui.components.HairlineDivider
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.SectionHeader
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.VolgaTrailUiState
import com.volgatrail.app.ui.theme.AppearanceMode
import com.volgatrail.app.ui.theme.VolgaTrailThemeId

@Composable
fun AppearanceScreen(
    state: VolgaTrailUiState,
    onSelectTheme: (VolgaTrailThemeId) -> Unit,
    onSelectAppearanceMode: (AppearanceMode) -> Unit,
    onSelectLanguage: (english: Boolean) -> Unit,
    onExportBackup: (uri: Uri, password: CharArray?) -> Unit,
    onImportBackup: (uri: Uri, password: CharArray?) -> Unit,
    onRunIntegrityCheck: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenAccessibilityStatement: () -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    onNotify: (String) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val english = state.english
    val isDarkPreview = when (state.appearanceMode) {
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }

    var pendingExportPassword by remember { mutableStateOf<CharArray?>(null) }
    var pendingImportEncrypted by rememberSaveable { mutableStateOf(false) }
    var pickerInFlight by rememberSaveable { mutableStateOf(false) }
    var showEncryptExportDialog by remember { mutableStateOf(false) }
    var showDecryptImportDialog by remember { mutableStateOf(false) }
    var pendingImportPassword by remember { mutableStateOf<CharArray?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val exportPlainLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        pickerInFlight = false
        if (uri != null) {
            onExportBackup(uri, null)
        }
    }

    val exportEncryptedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        pickerInFlight = false
        val pw = pendingExportPassword
        pendingExportPassword = null
        if (uri != null && pw != null) {
            onExportBackup(uri, pw)
        } else {
            pw?.fill('\u0000')
            if (uri != null) {
                onNotify(
                    tr(
                        english,
                        "Повторите ввод пароля для завершения экспорта",
                        "Re-enter your passphrase to finish exporting"
                    )
                )
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        pickerInFlight = false
        if (uri != null) {
            if (pendingImportEncrypted) {
                pendingImportUri = uri
                showDecryptImportDialog = true
            } else {
                pendingImportPassword = null
                pendingImportUri = uri
            }
        }
    }

    val controlsEnabled = !state.isBackupBusy && !pickerInFlight

    fun launchSafSafely(action: () -> Unit, onFailure: () -> Unit = {}) {
        if (!controlsEnabled) return
        pickerInFlight = true
        runCatching(action).onFailure {
            pickerInFlight = false
            onFailure()
            onNotify(
                tr(
                    english,
                    "Не удалось открыть системный проводник файлов",
                    "Could not open the system file picker"
                )
            )
        }
    }

    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 820.dp
        val themeColumns = if (maxWidth < 360.dp || (maxWidth < 600.dp && fontScale >= 1.6f)) 1 else 2

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isWide) 960.dp else 720.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Appearance Mode
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = tr(english, "Режим экрана", "Appearance mode"),
                    subtitle = tr(
                        english,
                        "Выберите светлую, тёмную или системную тему",
                        "Choose light, dark, or follow system appearance"
                    )
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppearanceMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = state.appearanceMode == mode,
                            onClick = { onSelectAppearanceMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AppearanceMode.entries.size
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("appearance_mode_${mode.id}")
                        ) {
                            Text(
                                text = mode.label(english),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Language Switch
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = tr(english, "Язык интерфейса", "App language"),
                    subtitle = tr(
                        english,
                        "Сохраняется локально на устройстве (ru-RU / en-IN)",
                        "Saved locally on this device (ru-RU / en-IN)"
                    )
                )
                if (themeColumns == 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LanguageOptionCard(
                            title = "Русский",
                            subtitle = tr(english, "ru-RU · основной", "ru-RU · primary"),
                            selected = !english,
                            testTag = "language_option_ru",
                            onClick = { onSelectLanguage(false) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        LanguageOptionCard(
                            title = "English",
                            subtitle = tr(english, "en-IN · перевод", "en-IN · English"),
                            selected = english,
                            testTag = "language_option_en",
                            onClick = { onSelectLanguage(true) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LanguageOptionCard(
                            title = "Русский",
                            subtitle = tr(english, "ru-RU · основной", "ru-RU · primary"),
                            selected = !english,
                            testTag = "language_option_ru",
                            onClick = { onSelectLanguage(false) },
                            modifier = Modifier.weight(1f)
                        )
                        LanguageOptionCard(
                            title = "English",
                            subtitle = tr(english, "en-IN · перевод", "en-IN · English"),
                            selected = english,
                            testTag = "language_option_en",
                            onClick = { onSelectLanguage(true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Ten Russia-inspired themes
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = tr(english, "Палитры России", "Russia-inspired themes"),
                    subtitle = tr(
                        english,
                        "10 цветовых тем для светлого и тёмного режима",
                        "10 palettes tuned for both light and dark modes"
                    )
                )
                VolgaTrailThemeId.entries.chunked(themeColumns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { theme ->
                            ThemeSwatchCard(
                                theme = theme,
                                english = english,
                                previewDark = isDarkPreview,
                                selected = state.themeId == theme,
                                onClick = { onSelectTheme(theme) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size < themeColumns) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Local Backup, Restore & SQLite Integrity
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = tr(english, "Резервная копия и проверка", "Local backup & integrity"),
                    subtitle = tr(
                        english,
                        "Ручной экспорт и импорт без интернета через системный проводник",
                        "Manual offline export and import using Android's file picker"
                    )
                )
                JournalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_integrity_card"),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    if (state.isBackupBusy) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(MaterialTheme.shapes.small)
                                .semantics {
                                    contentDescription = tr(
                                        english,
                                        "Выполняется операция с резервной копией",
                                        "Backup operation in progress"
                                    )
                                }
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    Text(
                        text = tr(english, "Экспорт данных", "Export data"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showEncryptExportDialog = true },
                            enabled = controlsEnabled,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_export_encrypted_button")
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                tr(english, "С паролем", "Encrypted"),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                launchSafSafely(
                                    action = { exportPlainLauncher.launch("volgatrail-backup.json") }
                                )
                            },
                            enabled = controlsEnabled,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_export_plain_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                tr(english, "JSON", "JSON"),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HairlineDivider()
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = tr(english, "Восстановление из файла", "Restore from backup"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                pendingImportEncrypted = true
                                launchSafSafely(
                                    action = { importFileLauncher.launch(arrayOf("*/*")) }
                                )
                            },
                            enabled = controlsEnabled,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_import_encrypted_button")
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                tr(english, "С паролем", "Encrypted"),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                pendingImportEncrypted = false
                                launchSafSafely(
                                    action = { importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                                )
                            },
                            enabled = controlsEnabled,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_import_plain_button")
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                tr(english, "JSON", "JSON"),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HairlineDivider()
                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = onRunIntegrityCheck,
                        enabled = !state.isBackupBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("verify_integrity_button")
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(tr(english, "Проверить целостность базы", "Verify database integrity"))
                    }

                    state.lastIntegrityReport?.let { report ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (report.isHealthy) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite }
                                .testTag("integrity_report_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (report.isHealthy) {
                                        Icons.Outlined.CheckCircle
                                    } else {
                                        Icons.Outlined.ErrorOutline
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (report.isHealthy) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                                Text(
                                    text = if (report.isHealthy) {
                                        tr(
                                            english,
                                            "База SQLite исправна: проверка integrity_check и внешних ключей пройдена.",
                                            "SQLite database is healthy: integrity_check and foreign-key checks passed."
                                        )
                                    } else {
                                        (report.integrityMessages + report.foreignKeyViolations).joinToString("\n")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (report.isHealthy) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // About, Offline & Privacy Summary
            JournalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_privacy_card"),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(com.volgatrail.app.R.drawable.img_volgatrail_logo),
                        contentDescription = tr(english, "Логотип VolgaTrail", "VolgaTrail logo"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("about_brand_logo")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "VolgaTrail · v1.0.0",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = tr(english, "Приватность и офлайн-режим", "Privacy & offline design"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr(
                        english,
                        "VolgaTrail не запрашивает разрешение на доступ в интернет и не отправляет ваши данные на сторонние серверы. Автоматическое резервное копирование Android отключено.",
                        "VolgaTrail requests no internet permission and never sends your data to external servers. Android automatic backup is disabled."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = tr(
                            english,
                            "Хранилище: локальная база SQLite и настройки устройства",
                            "Storage: local SQLite database and device preferences"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = onOpenPrivacyPolicy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_privacy_policy_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PrivacyTip,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = tr(
                            english,
                            "Как VolgaTrail обрабатывает ваши данные?",
                            "How VolgaTrail processes your Data?"
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Accessibility Statement
            JournalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("accessibility_statement_card"),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccessibilityNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = tr(english, "Заявление о доступности", "Accessibility Statement"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr(
                        english,
                        "VolgaTrail разрабатывается с ориентацией на стандарт WCAG 2.2 AA как на целевой уровень доступности. Это внутренний ориентир проектирования, а не независимая сертификация или аудит.",
                        "VolgaTrail uses WCAG 2.2 AA as an accessibility design target. This reflects internal design goals and is not an independent audit or certification."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr(
                        english,
                        "Поддерживаются: проверенный контраст во всех 10 темах (светлых и тёмных), зоны нажатия от 48 dp, описания для TalkBack, масштаб шрифта до 200%, переключение языка и учёт настройки уменьшения движения.",
                        "Included practices: checked contrast across all 10 light and dark themes, 48 dp minimum touch targets, TalkBack labels and headings, 200% font scaling, language switching, and reduced-motion awareness."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenAccessibilitySettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_accessibility_settings_from_appearance_button")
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
                            "Настройки доступности",
                            "Accessibility Settings"
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onOpenAccessibilityStatement,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_accessibility_statement_button")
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

    if (showEncryptExportDialog) {
        BackupPassphraseDialog(
            english = english,
            isExport = true,
            onDismiss = { showEncryptExportDialog = false },
            onConfirm = { pw ->
                showEncryptExportDialog = false
                pendingExportPassword = pw
                launchSafSafely(
                    action = { exportEncryptedLauncher.launch("volgatrail-backup.vtb1") },
                    onFailure = {
                        pendingExportPassword?.fill('\u0000')
                        pendingExportPassword = null
                    }
                )
            }
        )
    }

    if (showDecryptImportDialog) {
        BackupPassphraseDialog(
            english = english,
            isExport = false,
            onDismiss = {
                showDecryptImportDialog = false
                pendingImportUri = null
            },
            onConfirm = { pw ->
                showDecryptImportDialog = false
                pendingImportPassword = pw
            }
        )
    }

    if (pendingImportUri != null && !showDecryptImportDialog) {
        val uri = pendingImportUri!!
        ConfirmDeleteRecordDialog(
            english = english,
            title = tr(english, "Заменить локальные данные?", "Replace local data?"),
            message = tr(
                english,
                "Импорт резервной копии атомарно заменит текущие поездки, расходы, списки и разделы на устройстве.",
                "Restoring this backup will atomically replace all current trips, expenses, checklist items, and modules on this device."
            ),
            confirmTag = "confirm_import_backup_button",
            confirmLabel = tr(english, "Заменить", "Replace"),
            onDismiss = {
                pendingImportPassword?.fill('\u0000')
                pendingImportPassword = null
                pendingImportUri = null
            },
            onConfirm = {
                val pw = pendingImportPassword
                pendingImportPassword = null
                pendingImportUri = null
                onImportBackup(uri, pw)
            }
        )
    }
}

@Composable
private fun LanguageOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 60.dp)
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
            }
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ThemeSwatchCard(
    theme: VolgaTrailThemeId,
    english: Boolean,
    previewDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = if (previewDark) theme.darkColors else theme.lightColors
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 96.dp)
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
            }
            .testTag("theme_swatch_${theme.id}"),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(10.dp)
                        .background(preview.primary)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .background(preview.secondary)
                )
                Box(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(10.dp)
                        .background(preview.tertiary)
                )
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(10.dp)
                        .background(preview.surfaceContainerHigh)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(preview.primary)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(preview.secondary)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(preview.tertiaryContainer)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = tr(english, "Выбрано", "Selected"),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = theme.displayName(english),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = theme.tagline(english),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
