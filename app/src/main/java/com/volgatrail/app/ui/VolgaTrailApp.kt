package com.volgatrail.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volgatrail.app.R
import com.volgatrail.app.expensesForTrip
import com.volgatrail.app.ui.components.BrandedSplashScreen
import com.volgatrail.app.ui.components.ConfirmDeleteTripDialog
import com.volgatrail.app.ui.components.ErrorBanner
import com.volgatrail.app.ui.components.ExpenseEditorDialog
import com.volgatrail.app.ui.components.LoadingStateView
import com.volgatrail.app.ui.components.isReducedMotionEnabled
import com.volgatrail.app.ui.components.PackingItemDialog
import com.volgatrail.app.ui.components.TripEditorDialog
import com.volgatrail.app.ui.components.VolgaTrailBottomBar
import com.volgatrail.app.ui.components.VolgaTrailNavigationRail
import com.volgatrail.app.ui.components.VolgaTrailTopBar
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.screens.AccessibilitySettingsScreen
import com.volgatrail.app.ui.screens.AccessibilityStatementScreen
import com.volgatrail.app.ui.screens.AppearanceScreen
import com.volgatrail.app.ui.screens.ExpensesScreen
import com.volgatrail.app.ui.screens.GuidesScreen
import com.volgatrail.app.ui.screens.HomeScreen
import com.volgatrail.app.ui.screens.PackingScreen
import com.volgatrail.app.ui.screens.PrivacyPolicyScreen
import com.volgatrail.app.ui.screens.TripDetailScreen
import com.volgatrail.app.ui.screens.TripModuleScreen
import com.volgatrail.app.ui.screens.TripsScreen
import com.volgatrail.app.ui.state.AppDestination
import com.volgatrail.app.ui.state.UiFeedback
import com.volgatrail.app.ui.state.VolgaTrailViewModel
import com.volgatrail.app.ui.theme.LocalReducedMotion

@Composable
fun VolgaTrailApp(
    viewModel: VolgaTrailViewModel,
    showSplashOnLaunch: Boolean = true
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val appContext = LocalContext.current
    val reducedMotion = LocalReducedMotion.current || isReducedMotionEnabled(appContext)
    var showSplash by rememberSaveable(showSplashOnLaunch) { mutableStateOf(showSplashOnLaunch) }
    var splashElapsedMillis by rememberSaveable(showSplashOnLaunch) { mutableLongStateOf(0L) }
    val snackbarHostState = remember { SnackbarHostState() }
    var contentBottomY by remember { mutableFloatStateOf(0f) }
    var snackbarTopY by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(state.feedback?.id) {
        val feedback = state.feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = feedback.message,
            duration = SnackbarDuration.Short
        )
        viewModel.clearFeedback()
    }
    LaunchedEffect(snackbarHostState.currentSnackbarData) {
        if (snackbarHostState.currentSnackbarData == null) {
            snackbarTopY = null
        }
    }

    // Primary tabs other than Home return to Home cleanly before exiting.
    if (state.currentDestination.isPrimary && state.currentDestination != AppDestination.HOME) {
        BackHandler { viewModel.navigateBack() }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(state.currentDestination, state.selectedTripId, state.selectedTripModule) {
        scrollState.scrollTo(0)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        val topBarInsets = if (useNavigationRail) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End)
        } else {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        }

        // Keep all phone content inside Android's safe drawing area. The top bar
        // consumes the top inset itself; Scaffold applies bottom and horizontal
        // insets to the content viewport, including secondary screens without a
        // bottom navigation bar. This avoids drawing behind gesture/navigation
        // controls and display cutouts on edge-to-edge devices.
        val scaffoldInsets = if (useNavigationRail) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
        } else {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
        }

        val isSecondaryScreen = !state.currentDestination.isPrimary
        val showFab = !state.isLoading && state.loadError == null &&
            state.currentDestination == AppDestination.HOME && state.trips.isNotEmpty()

        val titleOverride = when (state.currentDestination) {
            AppDestination.TRIP_DETAIL -> state.selectedTrip?.name
            AppDestination.TRIP_MODULE -> state.selectedTripModule?.title(state.english)
            else -> null
        }
        val subtitleOverride = when (state.currentDestination) {
            AppDestination.TRIP_DETAIL -> state.selectedTrip?.destination
            AppDestination.TRIP_MODULE -> state.selectedTrip?.name
            else -> null
        }

        val contentBlock: @Composable (Modifier) -> Unit = { contentModifier ->
            Column(
                modifier = contentModifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(scrollState)
            ) {
                when {
                    state.isLoading -> LoadingStateView(
                        message = tr(state.english, "Загрузка журнала...", "Loading your journal...")
                    )
                    state.loadError != null -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        ErrorBanner(
                            message = state.loadError.orEmpty(),
                            retryLabel = tr(state.english, "Повторить", "Retry"),
                            onRetry = viewModel::reloadAll
                        )
                    }
                    else -> AnimatedContent(
                        targetState = Triple(
                            state.currentDestination,
                            state.selectedTripId,
                            state.selectedTripModule
                        ),
                        transitionSpec = {
                            if (reducedMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                fadeIn(animationSpec = tween(durationMillis = 180)) togetherWith
                                    fadeOut(animationSpec = tween(durationMillis = 120))
                            }
                        },
                        label = "screen_transition"
                    ) { (destination, _, _) ->
                        when (destination) {
                        AppDestination.HOME -> HomeScreen(
                            state = state,
                            onCreateTrip = { destinationPrefill -> viewModel.openNewTripDialog(destinationPrefill) },
                            onOpenTrip = { trip -> viewModel.openTripDetail(trip.id) },
                            onAddExpense = { tripId -> viewModel.openNewExpenseDialog(tripId) },
                            onNavigate = viewModel::navigateTo,
                            onNavigateTripsWithFilter = { filter ->
                                viewModel.setTripFilter(filter)
                                viewModel.navigateTo(AppDestination.TRIPS)
                            }
                        )
                        AppDestination.TRIPS -> TripsScreen(
                            state = state,
                            onSearchQueryChange = viewModel::setTripSearchQuery,
                            onSelectFilter = viewModel::setTripFilter,
                            onAddTrip = { viewModel.openNewTripDialog() },
                            onOpenTrip = { trip -> viewModel.openTripDetail(trip.id) },
                            onEditTrip = viewModel::openEditTripDialog,
                            onRequestDeleteTrip = viewModel::requestDeleteTrip,
                            onAddExpenseForTrip = { tripId -> viewModel.openNewExpenseDialog(tripId) }
                        )
                        AppDestination.TRIP_DETAIL -> TripDetailScreen(
                            state = state,
                            onEditTrip = viewModel::openEditTripDialog,
                            onDeleteTrip = viewModel::requestDeleteTrip,
                            onOpenModule = viewModel::openTripModule,
                            onOpenExpenses = viewModel::openExpensesForTrip,
                            onOpenPacking = { viewModel.navigateTo(AppDestination.PACKING) },
                            onAddExpense = { tripId -> viewModel.openNewExpenseDialog(tripId) },
                            onShareItinerary = { content ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_SUBJECT,
                                        tr(
                                            state.english,
                                            "Маршрут поездки: " + state.selectedTrip?.name.orEmpty(),
                                            "Trip itinerary: " + state.selectedTrip?.name.orEmpty()
                                        )
                                    )
                                    putExtra(Intent.EXTRA_TEXT, content)
                                }
                                appContext.startActivity(
                                    Intent.createChooser(
                                        shareIntent,
                                        tr(state.english, "Поделиться маршрутом", "Share itinerary")
                                    )
                                )
                            },
                            onCopyItinerary = { content ->
                                appContext.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(
                                    ClipData.newPlainText("VolgaTrail itinerary", content)
                                )
                                Toast.makeText(
                                    appContext,
                                    tr(state.english, "Маршрут скопирован", "Itinerary copied"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onBack = viewModel::navigateBack
                        )
                        AppDestination.TRIP_MODULE -> TripModuleScreen(
                            state = state,
                            onSaveEvent = viewModel::saveItineraryEvent,
                            onDeleteEvent = viewModel::deleteItineraryEvent,
                            onSaveSegment = viewModel::saveTravelSegment,
                            onDeleteSegment = viewModel::deleteTravelSegment,
                            onSaveAccommodation = viewModel::saveAccommodation,
                            onDeleteAccommodation = viewModel::deleteAccommodation,
                            onSaveDocument = viewModel::saveTravelDocument,
                            onDeleteDocument = viewModel::deleteTravelDocument,
                            onSaveContact = viewModel::saveEmergencyContact,
                            onDeleteContact = viewModel::deleteEmergencyContact,
                            onSaveBudget = viewModel::saveTripBudget,
                            onClearBudget = viewModel::clearTripBudget,
                            onOpenExpenses = viewModel::openExpensesForTrip,
                            onAddExpense = { tripId -> viewModel.openNewExpenseDialog(tripId) },
                            onNotifyCopied = viewModel::showInfoMessage,
                            onDialPhone = { phone ->
                                appContext.startActivity(
                                    Intent(Intent.ACTION_DIAL).apply {
                                        data = Uri.fromParts("tel", phone, null)
                                    }
                                )
                            },
                            onExportCalendar = { content ->
                                val calendarIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/calendar"
                                    putExtra(
                                        Intent.EXTRA_SUBJECT,
                                        tr(
                                            state.english,
                                            "Календарь поездки: " + state.selectedTrip?.name.orEmpty(),
                                            "Trip calendar: " + state.selectedTrip?.name.orEmpty()
                                        )
                                    )
                                    putExtra(Intent.EXTRA_TEXT, content)
                                }
                                appContext.startActivity(
                                    Intent.createChooser(
                                        calendarIntent,
                                        tr(state.english, "Экспорт календаря", "Export calendar")
                                    )
                                )
                            },
                            onBack = viewModel::navigateBack
                        )
                        AppDestination.PACKING -> PackingScreen(
                            state = state,
                            onToggleItem = viewModel::togglePackingItem,
                            onEditItem = viewModel::openEditPackingDialog,
                            onRemoveItem = viewModel::removePackingItem,
                            onAddItem = viewModel::openPackingDialog,
                            onSelectFilter = viewModel::setPackingFilter,
                            onSharePackingList = { content ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_SUBJECT,
                                        tr(state.english, "Список вещей VolgaTrail", "VolgaTrail packing list")
                                    )
                                    putExtra(Intent.EXTRA_TEXT, content)
                                }
                                appContext.startActivity(
                                    Intent.createChooser(
                                        shareIntent,
                                        tr(state.english, "Поделиться списком вещей", "Share packing list")
                                    )
                                )
                            }
                        )
                        AppDestination.EXPENSES -> ExpensesScreen(
                            state = state,
                            onAddExpense = { viewModel.openNewExpenseDialog() },
                            onEditExpense = viewModel::openEditExpenseDialog,
                            onDeleteExpense = viewModel::deleteExpense,
                            onClearTripFilter = viewModel::clearExpenseTripFilter
                        )
                        AppDestination.GUIDES -> GuidesScreen(
                            state = state,
                            onQueryChange = viewModel::setGuideQuery,
                            onPlanTripHere = { destination -> viewModel.openNewTripDialog(destination) }
                        )
                        AppDestination.APPEARANCE -> {
                            val context = androidx.compose.ui.platform.LocalContext.current
                            AppearanceScreen(
                                state = state,
                                onSelectTheme = viewModel::setThemeId,
                                onSelectAppearanceMode = viewModel::setAppearanceMode,
                                onSelectLanguage = viewModel::setLanguage,
                                onExportBackup = { uri, password ->
                                    viewModel.exportBackup(context.contentResolver, uri, password)
                                },
                                onImportBackup = { uri, password ->
                                    viewModel.importBackup(context.contentResolver, uri, password)
                                },
                                onRunIntegrityCheck = viewModel::runDatabaseIntegrityCheck,
                                onOpenPrivacyPolicy = viewModel::openPrivacyPolicy,
                                onOpenAccessibilityStatement = viewModel::openAccessibilityStatement,
                                onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                                onNotify = viewModel::showInfoMessage,
                                onBack = viewModel::navigateBack
                            )
                        }
                        AppDestination.PRIVACY_POLICY -> PrivacyPolicyScreen(
                            english = state.english,
                            onNotify = viewModel::showInfoMessage,
                            onBack = viewModel::navigateBack
                        )
                        AppDestination.ACCESSIBILITY_STATEMENT -> AccessibilityStatementScreen(
                            english = state.english,
                            onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                            onNotify = viewModel::showInfoMessage,
                            onBack = viewModel::navigateBack,
                            wcagBadgeResId = R.drawable.img_wcag_2_2_aa_blue
                        )
                        AppDestination.ACCESSIBILITY_SETTINGS -> AccessibilitySettingsScreen(
                            english = state.english,
                            settings = state.accessibilitySettings,
                            onStepTextScale = viewModel::stepTextScale,
                            onResetTextScale = viewModel::resetTextScaleToSystem,
                            onUpdateSettings = viewModel::updateAccessibilitySettings,
                            onOpenAccessibilityStatement = viewModel::openAccessibilityStatement,
                            onNotify = viewModel::showInfoMessage,
                            onBack = viewModel::navigateBack
                        )
                    }
                    }
                }
            }
        }

        val scaffoldContent: @Composable (Modifier) -> Unit = { scaffoldModifier ->
            Scaffold(
                modifier = scaffoldModifier,
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = scaffoldInsets,
                topBar = {
                    VolgaTrailTopBar(
                        destination = state.currentDestination,
                        english = state.english,
                        showBackButton = isSecondaryScreen,
                        showBrandMark = !useNavigationRail && state.currentDestination == AppDestination.HOME,
                        windowInsets = topBarInsets,
                        onBack = viewModel::navigateBack,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onOpenAppearance = { viewModel.navigateTo(AppDestination.APPEARANCE) },
                        titleOverride = titleOverride,
                        subtitleOverride = subtitleOverride
                    )
                },
                bottomBar = {
                    if (!useNavigationRail && state.currentDestination.isPrimary) {
                        VolgaTrailBottomBar(
                            currentDestination = state.currentDestination,
                            english = state.english,
                            onSelect = viewModel::navigateTo
                        )
                    }
                },
                floatingActionButton = {
                    if (showFab) {
                        if (useNavigationRail) {
                            ExtendedFloatingActionButton(
                                onClick = { viewModel.openNewTripDialog() },
                                modifier = Modifier.testTag("home_new_trip_fab"),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null
                                    )
                                },
                                text = {
                                    Text(tr(state.english, "Новая поездка", "New trip"))
                                }
                            )
                        } else {
                            FloatingActionButton(
                                onClick = { viewModel.openNewTripDialog() },
                                modifier = Modifier.testTag("home_new_trip_fab"),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = tr(state.english, "Создать поездку", "New trip")
                                )
                            }
                        }
                    }
                },
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        val isError = state.feedback is UiFeedback.Error
                        Box(
                            modifier = Modifier.onGloballyPositioned { coords ->
                                snackbarTopY = coords.boundsInRoot().top
                            }
                        ) {
                            Snackbar(
                                snackbarData = data,
                                containerColor = if (isError) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.inverseSurface
                                },
                                contentColor = if (isError) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.inverseOnSurface
                                }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                val density = LocalDensity.current
                val snackbarBottomClearance = if (
                    snackbarHostState.currentSnackbarData != null &&
                    snackbarTopY != null &&
                    contentBottomY > 0f
                ) {
                    val overlapPx = (contentBottomY - snackbarTopY!!).coerceAtLeast(0f)
                    if (overlapPx > 0f) with(density) { overlapPx.toDp() } + 8.dp else 0.dp
                } else {
                    0.dp
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("scaffold_safe_content")
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .onGloballyPositioned { coords ->
                            contentBottomY = coords.boundsInRoot().bottom
                        }
                ) {
                    contentBlock(Modifier.padding(bottom = snackbarBottomClearance))
                }
            }
        }

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                VolgaTrailNavigationRail(
                    currentDestination = when {
                        state.currentDestination.isPrimary ||
                            state.currentDestination == AppDestination.APPEARANCE -> state.currentDestination
                        state.currentDestination == AppDestination.PRIVACY_POLICY ||
                            state.currentDestination == AppDestination.ACCESSIBILITY_STATEMENT ||
                            state.currentDestination == AppDestination.ACCESSIBILITY_SETTINGS -> AppDestination.APPEARANCE
                        else -> state.previousPrimaryDestination
                    },
                    english = state.english,
                    onSelect = viewModel::navigateTo
                )
                scaffoldContent(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            scaffoldContent(Modifier.fillMaxSize())
        }
    }

    if (state.showTripDialog) {
        TripEditorDialog(
            english = state.english,
            initial = state.editingTrip,
            initialDestination = state.plannedDestination,
            onDismiss = viewModel::dismissTripDialog,
            onSave = viewModel::saveTrip
        )
    }

    state.tripPendingDelete?.let { trip ->
        ConfirmDeleteTripDialog(
            english = state.english,
            trip = trip,
            linkedExpensesCount = expensesForTrip(state.expenses, trip.id).size,
            onDismiss = viewModel::dismissDeleteTrip,
            onConfirm = viewModel::confirmDeleteTrip
        )
    }

    if (state.showExpenseDialog) {
        ExpenseEditorDialog(
            english = state.english,
            trips = state.trips,
            initial = state.editingExpense,
            preselectedTripId = state.preselectedExpenseTripId,
            onDismiss = viewModel::dismissExpenseDialog,
            onSave = viewModel::saveExpense
        )
    }

    if (state.showPackingDialog) {
        PackingItemDialog(
            english = state.english,
            initial = state.editingPackingItem,
            onDismiss = viewModel::dismissPackingDialog,
            onSave = viewModel::savePackingItem
        )
    }

    AnimatedVisibility(
        visible = showSplash,
        exit = fadeOut(animationSpec = tween(durationMillis = if (reducedMotion) 0 else 260))
    ) {
        BrandedSplashScreen(
            english = state.english,
            initialElapsedMillis = splashElapsedMillis,
            onElapsedMillisChange = { splashElapsedMillis = it },
            reducedMotion = reducedMotion,
            wcagBadgeResId = R.drawable.img_wcag_2_2_aa_blue,
            onDismiss = { showSplash = false },
            onOpenAccessibilityStatement = {
                showSplash = false
                viewModel.openAccessibilityStatement()
            }
        )
    }
}
