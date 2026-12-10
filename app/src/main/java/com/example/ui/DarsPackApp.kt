/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.entity.StudyFileEntity
import com.example.domain.model.ContentType
import com.example.domain.util.PersianTextUtils
import com.example.ui.components.BatchEditDialog
import com.example.ui.components.FileEditDialog
import com.example.ui.components.ImportFilesBottomSheet
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.FilePreviewScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.RecentScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.theme.DarsPackTheme
import com.example.ui.viewmodel.DarsPackViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val COURSES = "courses"
    const val SEARCH = "search"
    const val RECENT = "recent"
    const val TRASH = "trash"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val PREVIEW = "preview/{fileId}"

    fun preview(fileId: Long) = "preview/$fileId"
}

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private data class PendingImportConfig(
    val courseId: Long? = null,
    val chapterId: Long? = null,
    val contentType: ContentType = ContentType.OTHER,
    val gradeLevel: String = "",
    val academicYear: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DarsPackApp(viewModel: DarsPackViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredFiles by viewModel.filteredFiles.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedFileIds.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val integrityReport by viewModel.integrityReport.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var showImportSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showBatchEditDialog by remember { mutableStateOf(false) }
    var editingFile by remember { mutableStateOf<StudyFileEntity?>(null) }
    var pendingImportConfig by remember { mutableStateOf(PendingImportConfig()) }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importFiles(
                uris = uris,
                courseId = pendingImportConfig.courseId,
                chapterId = pendingImportConfig.chapterId,
                contentType = pendingImportConfig.contentType,
                gradeLevel = pendingImportConfig.gradeLevel,
                academicYear = pendingImportConfig.academicYear.ifBlank { uiState.settings.defaultAcademicYear }
            )
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importFiles(
                uris = uris,
                courseId = pendingImportConfig.courseId,
                chapterId = pendingImportConfig.chapterId,
                contentType = pendingImportConfig.contentType,
                gradeLevel = pendingImportConfig.gradeLevel,
                academicYear = pendingImportConfig.academicYear.ifBlank { uiState.settings.defaultAcademicYear }
            )
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let { viewModel.exportBackup(it) }
    }

    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importBackup(it) }
    }

    val allDestinations = remember {
        listOf(
            NavDestination(Routes.HOME, "خانه", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            NavDestination(Routes.LIBRARY, "کتابخانه", Icons.Filled.FolderOpen, Icons.Outlined.FolderOpen, "nav_library"),
            NavDestination(Routes.COURSES, "درس‌ها", Icons.Filled.Book, Icons.Outlined.Book, "nav_courses"),
            NavDestination(Routes.SEARCH, "جست‌وجو", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
            NavDestination(Routes.RECENT, "موارد اخیر", Icons.Filled.History, Icons.Outlined.History, "nav_recent"),
            NavDestination(Routes.TRASH, "سطل زباله", Icons.Filled.DeleteSweep, Icons.Outlined.DeleteSweep, "nav_trash"),
            NavDestination(Routes.STATS, "آمار", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_stats"),
            NavDestination(Routes.SETTINGS, "تنظیمات", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    val compactPrimaryDestinations = remember(allDestinations) {
        allDestinations.take(4)
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME
    val isPreviewScreen = currentRoute.startsWith("preview/")

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openFilePreview(file: StudyFileEntity) {
        viewModel.recordFileOpened(file.id)
        navController.navigate(Routes.preview(file.id))
    }

    fun shareFile(file: StudyFileEntity) {
        val intent = viewModel.createShareIntent(file) ?: return
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری فایل"))
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        DarsPackTheme(themeMode = uiState.settings.themeMode) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp

                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (!isPreviewScreen) {
                            val title = allDestinations.firstOrNull { it.route == currentRoute }?.label ?: "درسپک"
                            TopAppBar(
                                title = { Text(title) },
                                actions = {
                                    if (currentRoute != Routes.SEARCH) {
                                        IconButton(
                                            onClick = { navigateTopLevel(Routes.SEARCH) },
                                            modifier = Modifier.testTag("topbar_search_button")
                                        ) {
                                            Icon(Icons.Filled.Search, contentDescription = "جست‌وجو")
                                        }
                                    }
                                    if (!isWideScreen) {
                                        IconButton(
                                            onClick = { navigateTopLevel(Routes.SETTINGS) },
                                            modifier = Modifier.testTag("topbar_settings_button")
                                        ) {
                                            Icon(Icons.Filled.Settings, contentDescription = "تنظیمات")
                                        }
                                    }
                                }
                            )
                        }
                    },
                    bottomBar = {
                        if (!isWideScreen && !isPreviewScreen) {
                            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                compactPrimaryDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                                NavigationBarItem(
                                    selected = currentRoute in setOf(Routes.RECENT, Routes.TRASH, Routes.STATS, Routes.SETTINGS),
                                    onClick = { showMoreSheet = true },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (uiState.deletedFiles.isNotEmpty()) {
                                                    Badge { Text(PersianTextUtils.toPersianDigits(uiState.deletedFiles.size)) }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (currentRoute in setOf(Routes.RECENT, Routes.TRASH, Routes.STATS, Routes.SETTINGS)) Icons.Filled.Apps else Icons.Outlined.Apps,
                                                contentDescription = "بیشتر"
                                            )
                                        }
                                    },
                                    label = { Text("بیشتر") },
                                    modifier = Modifier.testTag("nav_more")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isWideScreen && !isPreviewScreen) {
                            NavigationRail(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                allDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            if (dest.route == Routes.TRASH && uiState.deletedFiles.isNotEmpty()) {
                                                BadgedBox(badge = { Badge { Text(PersianTextUtils.toPersianDigits(uiState.deletedFiles.size)) } }) {
                                                    Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.label)
                                                }
                                            } else {
                                                Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.label)
                                            }
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (isBusy) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }

                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .widthIn(max = 960.dp)
                            ) {
                                composable(Routes.HOME) {
                                    HomeScreen(
                                        state = uiState,
                                        resolveFile = viewModel::resolveStoredFile,
                                        onOpenSearch = { navigateTopLevel(Routes.SEARCH) },
                                        onOpenAddFiles = { showImportSheet = true },
                                        onOpenCourseFilter = { courseId ->
                                            viewModel.clearFilters()
                                            viewModel.updateFilterCourse(courseId)
                                            navigateTopLevel(Routes.LIBRARY)
                                        },
                                        onOpenContentTypeFilter = { type ->
                                            viewModel.clearFilters()
                                            viewModel.updateFilterContentType(type)
                                            navigateTopLevel(Routes.LIBRARY)
                                        },
                                        onOpenFile = ::openFilePreview,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onEditFile = { editingFile = it },
                                        onDeleteFile = { viewModel.moveToTrash(listOf(it)) },
                                        onAcceptSuggestion = viewModel::acceptSuggestion,
                                        onRejectSuggestion = viewModel::rejectSuggestion,
                                        onNavigateRecent = { navigateTopLevel(Routes.RECENT) },
                                        onNavigateTrash = { navigateTopLevel(Routes.TRASH) },
                                        onNavigateStats = { navigateTopLevel(Routes.STATS) },
                                        onNavigateSettings = { navigateTopLevel(Routes.SETTINGS) }
                                    )
                                }

                                composable(Routes.LIBRARY) {
                                    LibraryScreen(
                                        files = filteredFiles,
                                        courses = uiState.courses,
                                        chapters = uiState.chapters,
                                        filter = searchFilter,
                                        selectedIds = selectedIds,
                                        resolveFile = viewModel::resolveStoredFile,
                                        onOpenAddFiles = { showImportSheet = true },
                                        onFilterFormat = viewModel::updateFilterCategory,
                                        onToggleFavoritesFilter = viewModel::toggleFavoritesFilter,
                                        onClearFilters = viewModel::clearFilters,
                                        onToggleSelect = viewModel::toggleFileSelection,
                                        onSelectAll = { viewModel.selectAllFiltered(filteredFiles) },
                                        onClearSelection = viewModel::clearSelection,
                                        onBatchEdit = { showBatchEditDialog = true },
                                        onBatchDelete = { viewModel.moveToTrash(selectedIds.toList()) },
                                        onOpenFile = ::openFilePreview,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onEditFile = { editingFile = it },
                                        onDeleteFile = { viewModel.moveToTrash(listOf(it)) },
                                        onAcceptSuggestion = viewModel::acceptSuggestion,
                                        onRejectSuggestion = viewModel::rejectSuggestion
                                    )
                                }

                                composable(Routes.COURSES) {
                                    CoursesScreen(
                                        state = uiState,
                                        onCreateCourse = viewModel::createCourse,
                                        onDeleteCourse = viewModel::deleteCourse,
                                        onCreateChapter = viewModel::createChapter,
                                        onDeleteChapter = viewModel::deleteChapter,
                                        onOpenCourseFiles = { cid ->
                                            viewModel.clearFilters()
                                            viewModel.updateFilterCourse(cid)
                                            navigateTopLevel(Routes.LIBRARY)
                                        },
                                        onOpenChapterFiles = { cid, chId ->
                                            viewModel.clearFilters()
                                            viewModel.updateFilterCourse(cid)
                                            viewModel.updateFilterChapter(chId)
                                            navigateTopLevel(Routes.LIBRARY)
                                        }
                                    )
                                }

                                composable(Routes.SEARCH) {
                                    SearchScreen(
                                        files = filteredFiles,
                                        courses = uiState.courses,
                                        chapters = uiState.chapters,
                                        filter = searchFilter,
                                        resolveFile = viewModel::resolveStoredFile,
                                        onQueryChange = viewModel::updateSearchQuery,
                                        onFilterCourse = viewModel::updateFilterCourse,
                                        onFilterChapter = viewModel::updateFilterChapter,
                                        onFilterContentType = viewModel::updateFilterContentType,
                                        onFilterFormat = viewModel::updateFilterCategory,
                                        onClearFilters = viewModel::clearFilters,
                                        onOpenFile = ::openFilePreview,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onEditFile = { editingFile = it },
                                        onDeleteFile = { viewModel.moveToTrash(listOf(it)) }
                                    )
                                }

                                composable(Routes.RECENT) {
                                    RecentScreen(
                                        state = uiState,
                                        resolveFile = viewModel::resolveStoredFile,
                                        onOpenFile = ::openFilePreview,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onEditFile = { editingFile = it },
                                        onDeleteFile = { viewModel.moveToTrash(listOf(it)) }
                                    )
                                }

                                composable(Routes.TRASH) {
                                    TrashScreen(
                                        deletedFiles = uiState.deletedFiles,
                                        onRestore = viewModel::restoreFromTrash,
                                        onPermanentDelete = viewModel::permanentlyDelete,
                                        onEmptyTrash = viewModel::emptyTrash
                                    )
                                }

                                composable(Routes.STATS) {
                                    StatsScreen(
                                        state = uiState,
                                        integrityReport = integrityReport,
                                        onRunIntegrityCheck = viewModel::verifyLibraryIntegrity,
                                        onOpenFile = ::openFilePreview,
                                        onMoveToTrash = { viewModel.moveToTrash(listOf(it)) }
                                    )
                                }

                                composable(Routes.SETTINGS) {
                                    SettingsScreen(
                                        state = uiState,
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onAcademicYearSave = viewModel::setDefaultAcademicYear,
                                        onAutoSuggestToggle = viewModel::setAutoSuggestEnabled,
                                        onExportZip = {
                                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                            exportZipLauncher.launch("DarsPack_Backup_$stamp.zip")
                                        },
                                        onImportZip = {
                                            importZipLauncher.launch(
                                                arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                                            )
                                        },
                                        onShareTransferZip = {
                                            viewModel.shareBackupZip { intent ->
                                                context.startActivity(Intent.createChooser(intent, "انتقال کتابخانه به گوشی دیگر"))
                                            }
                                        }
                                    )
                                }

                                composable(
                                    route = Routes.PREVIEW,
                                    arguments = listOf(navArgument("fileId") { type = NavType.LongType })
                                ) { entry ->
                                    val fileId = entry.arguments?.getLong("fileId") ?: -1L
                                    val fileEntity by viewModel.repository.observeFile(fileId).collectAsStateWithLifecycle(initialValue = null)
                                    val physical = fileEntity?.let { viewModel.resolveStoredFile(it.storedRelativePath) }
                                    FilePreviewScreen(
                                        file = fileEntity,
                                        physicalFile = physical,
                                        courses = uiState.courses,
                                        chapters = uiState.chapters,
                                        onBack = { navController.popBackStack() },
                                        onShare = ::shareFile,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onDelete = { viewModel.moveToTrash(listOf(it)) },
                                        onAcceptSuggestion = viewModel::acceptSuggestion,
                                        onRejectSuggestion = viewModel::rejectSuggestion,
                                        onSaveMetadata = viewModel::updateFileMetadata
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showImportSheet) {
                ImportFilesBottomSheet(
                    courses = uiState.courses,
                    chapters = uiState.chapters,
                    defaultAcademicYear = uiState.settings.defaultAcademicYear,
                    onDismiss = { showImportSheet = false },
                    onPickDocuments = { cid, chId, type, grade, year ->
                        pendingImportConfig = PendingImportConfig(cid, chId, type, grade, year)
                        docPickerLauncher.launch(
                            arrayOf(
                                "application/pdf",
                                "application/msword",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "text/*",
                                "image/*",
                                "*/*"
                            )
                        )
                    },
                    onPickImages = { cid, chId, type, grade, year ->
                        pendingImportConfig = PendingImportConfig(cid, chId, type, grade, year)
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }

            if (showMoreSheet) {
                ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "بخش‌های تکمیلی درسپک",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                        allDestinations.drop(4).forEach { dest ->
                            ListItem(
                                headlineContent = { Text(dest.label) },
                                leadingContent = { Icon(dest.selectedIcon, contentDescription = null) },
                                trailingContent = {
                                    if (dest.route == Routes.TRASH && uiState.deletedFiles.isNotEmpty()) {
                                        Badge { Text(PersianTextUtils.toPersianDigits(uiState.deletedFiles.size)) }
                                    }
                                },
                                modifier = Modifier
                                    .clickable {
                                        showMoreSheet = false
                                        navigateTopLevel(dest.route)
                                    }
                                    .testTag("${dest.testTag}_sheet")
                            )
                        }
                    }
                }
            }

            editingFile?.let { target ->
                FileEditDialog(
                    file = target,
                    courses = uiState.courses,
                    chapters = uiState.chapters,
                    onDismiss = { editingFile = null },
                    onSave = { name, cid, chId, type, grade, year, notes, tags ->
                        viewModel.updateFileMetadata(target.id, name, cid, chId, type, grade, year, notes, tags)
                    }
                )
            }

            if (showBatchEditDialog) {
                BatchEditDialog(
                    selectedCount = selectedIds.size,
                    courses = uiState.courses,
                    chapters = uiState.chapters,
                    onDismiss = { showBatchEditDialog = false },
                    onApply = { cid, chId, type, grade, year, tag ->
                        viewModel.batchEditSelected(cid, chId, type, grade, year, tag)
                    }
                )
            }
        }
    }
}
