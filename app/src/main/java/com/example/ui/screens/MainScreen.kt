package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.theme.LocalTetherDarkTheme
import com.example.data.model.DailyNutrientStats
import com.example.data.model.FoodProduct
import com.example.data.model.FoodProductType
import com.example.data.model.LoggedFood
import com.example.data.model.MealType
import com.example.data.model.WeeklyAnalytics
import com.example.ui.components.ActiveWorkoutSessionDialog
import com.example.ui.components.AddFoodBottomSheet
import com.example.ui.components.AddWorkoutBottomSheet
import com.example.ui.components.CalorieSummaryCard
import com.example.ui.components.CreateProductDialog
import com.example.ui.components.EditFoodEntryDialog
import com.example.ui.components.MealSectionCard
import com.example.ui.components.OnboardingBottomSheet
import com.example.ui.components.StepTrackerCard
import com.example.ui.components.WaterTrackerCard
import com.example.ui.viewmodel.AppSection
import com.example.ui.viewmodel.NutritionViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private data class DrawerNavItem(
    val section: AppSection,
    val label: String,
    val icon: ImageVector
)

private val DRAWER_ITEMS = listOf(
    DrawerNavItem(AppSection.HOME, "Главная", Icons.Default.Home),
    DrawerNavItem(AppSection.DIARY, "Дневник питания", Icons.AutoMirrored.Filled.EventNote),
    DrawerNavItem(AppSection.PRODUCTS, "Продукты", Icons.Default.LocalGroceryStore),
    DrawerNavItem(AppSection.WATER, "Вода", Icons.Default.LocalDrink),
    DrawerNavItem(AppSection.WEIGHT, "Вес", Icons.Default.MonitorWeight),
    DrawerNavItem(AppSection.WORKOUTS, "Тренировки", Icons.Default.FitnessCenter),
    DrawerNavItem(AppSection.TRACKING, "Трекинг", Icons.Default.Explore),
    DrawerNavItem(AppSection.ADVICE, "Советы", Icons.Default.QueryStats),
    DrawerNavItem(AppSection.KNOWLEDGE, "База знаний", Icons.AutoMirrored.Filled.MenuBook)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: NutritionViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dailyStats by viewModel.dailyStats.collectAsStateWithLifecycle()
    val workouts by viewModel.workouts.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val communityTracks by viewModel.communityTracks.collectAsStateWithLifecycle()
    val myTracks by viewModel.myTracks.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val catalogExercises by viewModel.catalogExercises.collectAsStateWithLifecycle()
    val workoutHistory by viewModel.workoutHistory.collectAsStateWithLifecycle()
    val personalRecords by viewModel.personalRecords.collectAsStateWithLifecycle()
    val weeklyAnalytics by viewModel.weeklyAnalytics.collectAsStateWithLifecycle()
    val smartInsights by viewModel.smartInsights.collectAsStateWithLifecycle()
    val healthProfile by viewModel.healthProfile.collectAsStateWithLifecycle()
    val waterEntries by viewModel.waterEntries.collectAsStateWithLifecycle()
    val weightEntries by viewModel.weightEntries.collectAsStateWithLifecycle()
    val serverAdvice by viewModel.serverAdvice.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissSnackbar()
        }
    }

    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val cal = Calendar.getInstance()
        try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(uiState.selectedDate)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) {}

        val dpd = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val sel = Calendar.getInstance()
                sel.set(year, month, dayOfMonth)
                val formatted = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(sel.time)
                viewModel.setDate(formatted)
                showDatePicker = false
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.maxDate = System.currentTimeMillis()
            setOnDismissListener { showDatePicker = false }
        }
        DisposableEffect(Unit) {
            dpd.show()
            onDispose {
                dpd.dismiss()
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(300.dp)
            ) {
                // Branded Tether Mint Header with Close/Hide button
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isDarkDrawer = LocalTetherDarkTheme.current
                        Image(
                            painter = painterResource(
                                id = if (isDarkDrawer) R.drawable.tether_logo_dark else R.drawable.tether_logo_full
                            ),
                            contentDescription = "Tether",
                            modifier = Modifier.height(28.dp),
                            contentScale = ContentScale.Fit
                        )
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Скрыть меню",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (account.isLoggedIn) account.displayName else "Локальный режим",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (account.isLoggedIn) account.email else "Войдите в профиль для синхронизации",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DRAWER_ITEMS.forEach { item ->
                        val selected = uiState.activeSection == item.section
                        NavigationDrawerItem(
                            selected = selected,
                            onClick = {
                                viewModel.setActiveSection(item.section)
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = {
                                Text(
                                    text = item.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.openAccount()
                        },
                        icon = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
                        label = { Text("Профиль и синхронизация") },
                        shape = RoundedCornerShape(14.dp)
                    )

                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.openSettings()
                        },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Настройки и тема") },
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = {
                            scope.launch {
                                if (drawerState.isOpen) drawerState.close() else drawerState.open()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Открыть меню",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    title = {
                        Text(
                            text = uiState.activeSection.titleRu,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        if (account.isLoggedIn) {
                            IconButton(onClick = { viewModel.syncNow() }) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Синхронизировать",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.openAccount() }) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Аккаунт",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            floatingActionButton = {
                if (uiState.activeSection == AppSection.DIARY) {
                    FloatingActionButton(
                        onClick = { viewModel.openAddFoodSheet(MealType.LUNCH) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Добавить продукт")
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when (uiState.activeSection) {
                    AppSection.HOME -> HomeScreen(
                        account = account,
                        healthProfile = healthProfile,
                        dailyStats = dailyStats,
                        weeklyAnalytics = weeklyAnalytics,
                        weightEntries = weightEntries,
                        workouts = workouts,
                        workoutSessions = workoutHistory,
                        onUpdateSteps = { newSteps -> viewModel.updateSteps(newSteps) },
                        onNavigateSection = { viewModel.setActiveSection(it) }
                    )

                    AppSection.DIARY -> DiaryTabContent(
                        stats = dailyStats,
                        weeklyAnalytics = weeklyAnalytics,
                        selectedDate = uiState.selectedDate,
                        dateTitle = uiState.formattedDateTitle,
                        canGoForward = viewModel.canGoForward(),
                        onPrevDay = { viewModel.changeDate(-1) },
                        onNextDay = { viewModel.changeDate(1) },
                        onSelectDate = { dateStr -> viewModel.setDate(dateStr) },
                        onJumpToday = {
                            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
                            viewModel.setDate(todayStr)
                        },
                        onOpenDatePicker = { showDatePicker = true },
                        onAddFood = { meal -> viewModel.openAddFoodSheet(meal) },
                        onEditFood = { item -> viewModel.openEditFoodEntry(item) },
                        onDeleteFood = { item -> viewModel.deleteLoggedItem(item) },
                        onAddWater = { delta -> viewModel.addWaterMl(delta) },
                        onUpdateStepGoal = { newGoal -> viewModel.updateStepGoal(newGoal) },
                        onUpdateManualSteps = { steps -> viewModel.updateSteps(steps) },
                        onOpenWeightScreen = { viewModel.setActiveSection(AppSection.WEIGHT) },
                        onOpenWaterScreen = { viewModel.setActiveSection(AppSection.WATER) }
                    )

                    AppSection.PRODUCTS -> ProductsDatabaseTabContent(
                        searchQuery = uiState.searchQuery,
                        selectedCategoryCode = uiState.selectedProductCategory,
                        searchResults = uiState.searchResults,
                        onSearchQueryChange = { viewModel.performSearch(it) },
                        onCategoryFilterChange = { viewModel.setProductCategoryFilter(it) },
                        onSelectProduct = { prod ->
                            viewModel.openAddFoodSheet(MealType.LUNCH, prod)
                        },
                        onToggleFavorite = { prod -> viewModel.toggleFavoriteProduct(prod) },
                        onOpenCreateProduct = { viewModel.openCreateProductSheet(null) },
                        onEditCustomProduct = { prod -> viewModel.openCreateProductSheet(prod) },
                        onDeleteCustomProduct = { prod -> viewModel.deleteCustomProduct(prod) }
                    )

                    AppSection.WATER -> WaterScreen(
                        consumedMl = dailyStats.waterConsumedMl,
                        goalMl = dailyStats.goals.waterGoalMl,
                        entries = waterEntries,
                        onAddWater = { delta -> viewModel.addWaterMl(delta) },
                        onDeleteEntry = { id -> viewModel.deleteWaterEntry(id) },
                        dateTitle = uiState.formattedDateTitle,
                        canGoForward = viewModel.canGoForward(),
                        onPrevDay = { viewModel.changeDate(-1) },
                        onNextDay = { viewModel.changeDate(1) },
                        onOpenDatePicker = { showDatePicker = true }
                    )

                    AppSection.WEIGHT -> WeightScreen(
                        healthProfile = healthProfile,
                        weightEntries = weightEntries,
                        selectedDate = uiState.selectedDate,
                        onSaveWeight = { dt, w -> viewModel.saveWeightForDate(dt, w) }
                    )

                    AppSection.WORKOUTS -> WorkoutScreen(
                        routines = routines,
                        catalogExercises = catalogExercises,
                        sessionsHistory = workoutHistory,
                        personalRecords = personalRecords,
                        activeSession = uiState.activeWorkoutSession,
                        onStartEmptyWorkout = { viewModel.startEmptyWorkout() },
                        onStartRoutine = { routine -> viewModel.startRoutine(routine) },
                        onResumeActiveWorkout = { viewModel.resumeActiveWorkout() },
                        onDeleteSession = { id -> viewModel.deleteWorkoutSession(id) },
                        onCreateRoutine = { name, muscles, exList ->
                            viewModel.createCustomRoutine(name, muscles, exList)
                        },
                        onCreateExercise = { name, muscle, eq, desc ->
                            viewModel.createCustomExercise(name, muscle, eq, desc)
                        },
                        quickWorkouts = workouts,
                        onOpenAddActivity = { viewModel.openAddWorkoutSheet() },
                        onDeleteQuickWorkout = { id -> viewModel.deleteWorkout(id) }
                    )

                    AppSection.TRACKING -> TrackingScreen(
                        communityTracks = communityTracks,
                        myTracks = myTracks,
                        onAddTrack = { viewModel.addTrack(it) },
                        onDeleteTrack = { viewModel.deleteTrack(it) },
                        onPublishToCommunity = { viewModel.publishTrackToCommunity(it) }
                    )

                    AppSection.ADVICE -> StatsAndAdviceScreen(
                        dailyStats = dailyStats,
                        weeklyAnalytics = weeklyAnalytics,
                        smartInsights = smartInsights,
                        healthProfile = healthProfile,
                        serverAdvice = serverAdvice
                    )

                    AppSection.KNOWLEDGE -> KnowledgeBaseScreen(
                        articles = uiState.kbArticles,
                        blocks = uiState.kbBlocks,
                        selectedCategory = uiState.kbCategory,
                        selectedBlock = uiState.kbBlock,
                        searchQuery = uiState.kbQuery,
                        currentPage = uiState.kbPage,
                        totalPages = uiState.kbTotalPages,
                        totalCount = uiState.kbTotal,
                        isLoading = uiState.kbLoading,
                        errorMessage = uiState.kbError,
                        onQueryChange = { q -> viewModel.loadKnowledgeBase(page = 1, query = q) },
                        onSelectCategory = { cat ->
                            viewModel.loadKnowledgeBase(page = 1, category = cat, block = "")
                        },
                        onSelectBlock = { blk ->
                            viewModel.loadKnowledgeBase(page = 1, block = blk)
                        },
                        onPageChange = { page -> viewModel.loadKnowledgeBase(page = page) },
                        onRetry = { viewModel.loadKnowledgeBase(page = uiState.kbPage) }
                    )
                }
            }
        }
    }

    // Modal Sheets & Dialogs
    if (uiState.showAddFoodSheet) {
        AddFoodBottomSheet(
            mealType = uiState.targetMealForAdd,
            selectedProduct = uiState.selectedFoodToLog,
            searchQuery = uiState.searchQuery,
            searchResults = uiState.searchResults,
            isSearching = uiState.isSearching,
            onSearchQueryChange = { viewModel.performSearch(it) },
            onSelectProduct = { viewModel.selectFoodToLog(it) },
            onClearSelectedProduct = { viewModel.clearSelectedFoodToLog() },
            onLogFood = { product, meal, weight ->
                viewModel.logFoodItem(product, meal, weight)
            },
            onToggleFavorite = { prod -> viewModel.toggleFavoriteProduct(prod) },
            onOpenCreateProduct = { viewModel.openCreateProductSheet(null) },
            onDismiss = { viewModel.closeAddFoodSheet() }
        )
    }

    uiState.editingFoodEntry?.let { entry ->
        EditFoodEntryDialog(
            entry = entry,
            onSave = { updated -> viewModel.updateLoggedFoodEntry(updated) },
            onDismiss = { viewModel.closeEditFoodEntry() }
        )
    }

    if (uiState.showAddWorkoutSheet) {
        AddWorkoutBottomSheet(
            onSaveWorkout = { title, cat, duration, calories, distance, notes ->
                viewModel.saveWorkout(title, cat, duration, calories, distance, notes)
            },
            onDismiss = { viewModel.closeAddWorkoutSheet() }
        )
    }

    if (uiState.showCreateProductSheet) {
        CreateProductDialog(
            initialProduct = uiState.editingCustomProduct,
            onSave = { savedProd -> viewModel.createCustomProduct(savedProd) },
            onDismiss = { viewModel.closeCreateProductSheet() }
        )
    }

    if (uiState.showOnboarding) {
        val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time) }
        OnboardingBottomSheet(
            initialProfile = healthProfile,
            onComplete = { gender, age, weight, heightM, act, goal, steps ->
                viewModel.updateHealthProfile(
                    gender = gender,
                    age = age,
                    weight = weight,
                    heightMeters = heightM,
                    activityLevel = act,
                    targetGoal = goal,
                    targetSteps = steps,
                    targetWaterMl = (weight * 33f).roundToInt()
                )
                viewModel.saveWeightForDate(todayStr, weight)
                viewModel.closeOnboarding()
            },
            onDismiss = { viewModel.closeOnboarding() }
        )
    }

    if (uiState.showSettings) {
        BackHandler { viewModel.closeSettings() }
        val themeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()
        SettingsScreen(
            themeConfig = themeConfig,
            authBaseUrl = viewModel.getAuthBaseUrl(),
            diaryBaseUrl = viewModel.getDiaryBaseUrl(),
            kbBaseUrl = viewModel.getKbBaseUrl(),
            onToggleMonet = { viewModel.setUseMonet(it) },
            onSelectPalette = { viewModel.setPalette(it) },
            onSelectDarkThemeMode = { viewModel.setDarkThemeMode(it) },
            onSaveServerUrls = { authUrl, diaryUrl, kbUrl ->
                viewModel.setServerUrls(authUrl, diaryUrl, kbUrl)
            },
            onBack = { viewModel.closeSettings() }
        )
    }

    if (uiState.showAccount) {
        BackHandler { viewModel.closeAccount() }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            AccountScreen(
                account = account,
                healthProfile = healthProfile,
                onUpdateHealthProfile = { gender, age, weight, heightMeters, actLvl, goal, steps, waterMl ->
                    viewModel.updateHealthProfile(gender, age, weight, heightMeters, actLvl, goal, steps, waterMl)
                },
                authBaseUrl = viewModel.getAuthBaseUrl(),
                diaryBaseUrl = viewModel.getDiaryBaseUrl(),
                onLogin = { email, pass -> viewModel.login(email, pass) },
                onRegister = { login, pass, email -> viewModel.register(login, pass, email) },
                onLogout = { viewModel.logout() },
                onSyncNow = { viewModel.syncNow() },
                onToggleAutoSync = { viewModel.toggleAutoSync(it) },
                onOpenOnboarding = {
                    viewModel.closeAccount()
                    viewModel.openOnboarding()
                },
                onSaveServerUrls = { authUrl, diaryUrl -> viewModel.setServerUrls(authUrl, diaryUrl) },
                onBack = { viewModel.closeAccount() }
            )
        }
    }

    uiState.activeWorkoutSession?.let { activeSession ->
        ActiveWorkoutSessionDialog(
            initialSession = activeSession,
            catalogExercises = catalogExercises,
            onCreateExercise = { name, muscle, eq, desc ->
                viewModel.createCustomExercise(name, muscle, eq, desc)
            },
            onFinishSession = { finishedSession ->
                viewModel.finishWorkoutSession(finishedSession)
            },
            onCancelSession = {
                viewModel.cancelActiveWorkout()
            }
        )
    }
}

@Composable
private fun DiaryTabContent(
    stats: DailyNutrientStats,
    weeklyAnalytics: WeeklyAnalytics,
    selectedDate: String,
    dateTitle: String,
    canGoForward: Boolean,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDate: (String) -> Unit,
    onJumpToday: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onAddFood: (MealType) -> Unit,
    onEditFood: (LoggedFood) -> Unit,
    onDeleteFood: (LoggedFood) -> Unit,
    onAddWater: (Int) -> Unit,
    onUpdateStepGoal: (Int) -> Unit,
    onUpdateManualSteps: (Int) -> Unit,
    onOpenWeightScreen: () -> Unit,
    onOpenWaterScreen: () -> Unit
) {
    val totalGoal = stats.goals.caloriesGoal.roundToInt().coerceAtLeast(1)
    val shortDateFmt = remember { SimpleDateFormat("d MMMM", Locale.forLanguageTag("ru")) }
    val isoFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CalorieSummaryCard(
                stats = stats,
                dateTitle = dateTitle,
                canGoForward = canGoForward,
                onPreviousDay = onPrevDay,
                onNextDay = onNextDay,
                onOpenDatePicker = onOpenDatePicker
            )
        }

        if (canGoForward) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Редактируется: $dateTitle",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = onJumpToday,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "К сегодняшнему",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick weight & hydration navigation strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenWeightScreen,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.MonitorWeight, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Вес дня", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onOpenWaterScreen,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.LocalDrink, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Вода подробно", fontSize = 12.sp)
                }
            }
        }

        // Meal Breakdown Cards (Завтрак, Обед, Ужин, Перекус) with edit & delete on every entry
        val mealsWithShare = listOf(
            MealType.BREAKFAST to (totalGoal * 0.30f).roundToInt(),
            MealType.LUNCH to (totalGoal * 0.40f).roundToInt(),
            MealType.DINNER to (totalGoal * 0.25f).roundToInt(),
            MealType.SNACK to (totalGoal * 0.05f).roundToInt()
        )
        mealsWithShare.forEach { (mealType, mealGoal) ->
            val mealItems = stats.mealBreakdown[mealType].orEmpty()
            item(key = "meal_${mealType.name}") {
                MealSectionCard(
                    mealType = mealType,
                    items = mealItems,
                    mealCaloriesGoal = mealGoal,
                    onAddClick = { onAddFood(mealType) },
                    onEditItem = onEditFood,
                    onDeleteItem = onDeleteFood
                )
            }
        }

        // Step Tracker Card
        item {
            StepTrackerCard(
                steps = stats.stepsCount,
                burnedCalories = stats.stepsBurnedCalories,
                goalSteps = stats.goals.stepGoal,
                onGoalStepsUpdate = onUpdateStepGoal,
                onManualStepsUpdate = onUpdateManualSteps
            )
        }

        // Water Quick Card
        item {
            WaterTrackerCard(
                consumedMl = stats.waterConsumedMl,
                goalMl = stats.goals.waterGoalMl,
                onAddWater = onAddWater
            )
        }

        // Previous Days History List (click any day to view & edit its entries)
        if (weeklyAnalytics.days.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "История по дням",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Нажмите для правки",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        weeklyAnalytics.days.reversed().forEachIndexed { idx, day ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                            val isSelectedDay = day.date == selectedDate
                            val dayLabel = try {
                                val parsed = isoFmt.parse(day.date)
                                if (parsed != null) "${day.dayOfWeek}, ${shortDateFmt.format(parsed)}" else day.date
                            } catch (_: Exception) {
                                day.date
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isSelectedDay) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else Color.Transparent
                                    )
                                    .clickable { onSelectDate(day.date) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = dayLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelectedDay) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Вода: ${day.waterMl} мл · Шаги: %,d".format(day.steps),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${day.calories.roundToInt()} ккал",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductsDatabaseTabContent(
    searchQuery: String,
    selectedCategoryCode: String,
    searchResults: List<FoodProduct>,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterChange: (String) -> Unit,
    onSelectProduct: (FoodProduct) -> Unit,
    onToggleFavorite: (FoodProduct) -> Unit,
    onOpenCreateProduct: () -> Unit,
    onEditCustomProduct: (FoodProduct) -> Unit,
    onDeleteCustomProduct: (FoodProduct) -> Unit
) {
    var activeFilterTab by remember { mutableIntStateOf(0) } // 0: Все, 1: Избранное, 2: Мои
    var displayLimit by remember(searchQuery, selectedCategoryCode, activeFilterTab) {
        mutableIntStateOf(20)
    }

    val tabFiltered = remember(searchResults, activeFilterTab) {
        when (activeFilterTab) {
            1 -> searchResults.filter { it.isFavorite }
            2 -> searchResults.filter { it.category == "Мои продукты" }
            else -> searchResults
        }
    }
    val visibleItems = tabFiltered.take(displayLimit)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Поиск продукта") },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onOpenCreateProduct,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Создать продукт",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // All / Favorites / Mine tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        0 to "Все",
                        1 to "Избранное",
                        2 to "Мои продукты"
                    )
                ) { (idx, label) ->
                    FilterChip(
                        selected = activeFilterTab == idx,
                        onClick = { activeFilterTab = idx },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // 16 Product Category Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategoryCode.isBlank(),
                        onClick = { onCategoryFilterChange("") },
                        label = { Text("Все категории") }
                    )
                }
                items(FoodProductType.entries) { cat ->
                    FilterChip(
                        selected = selectedCategoryCode == cat.code,
                        onClick = {
                            onCategoryFilterChange(if (selectedCategoryCode == cat.code) "" else cat.code)
                        },
                        label = { Text(cat.labelRu) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    )
                }
            }
        }

        item {
            Text(
                text = "Показано ${visibleItems.size} из ${tabFiltered.size}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(visibleItems) { product ->
            val isMine = product.category == "Мои продукты"
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .clickable { onSelectProduct(product) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val typeLabel = FoodProductType.labelFor(
                            product.productType.takeIf { it != "other" } ?: product.category
                        )
                        Text(
                            text = if (product.desc.isNotBlank()) "${product.desc} · $typeLabel" else typeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Б: ${product.proteinPer100g}г • Ж: ${product.fatPer100g}г • У: ${product.carbsPer100g}г (на 100г)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${product.caloriesPer100g.toInt()} ккал",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "на 100 г",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isMine) {
                            IconButton(
                                onClick = { onEditCustomProduct(product) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Редактировать продукт",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteCustomProduct(product) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Удалить продукт",
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onToggleFavorite(product) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (product.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Избранное",
                                tint = if (product.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (tabFiltered.size > displayLimit) {
            item {
                OutlinedButton(
                    onClick = { displayLimit += 20 },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Показать ещё (${tabFiltered.size - displayLimit})")
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
