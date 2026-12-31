package com.programmer.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.programmer.assistant.ui.MainViewModel
import com.programmer.assistant.ui.components.DiffApprovalDialog
import com.programmer.assistant.ui.screens.HistoryScreen
import com.programmer.assistant.ui.screens.HomeScreen
import com.programmer.assistant.ui.screens.RepoScreen
import com.programmer.assistant.ui.screens.SettingsScreen
import com.programmer.assistant.ui.theme.CardWhite
import com.programmer.assistant.ui.theme.NavyPrimary
import com.programmer.assistant.ui.theme.ProgrammerTheme

enum class AppTab(val label: String) {
    HOME("الرئيسية"),
    REPO("المستودع"),
    HISTORY("السجل"),
    SETTINGS("الإعدادات")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ProgrammerTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ProgrammerRoot()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgrammerRoot(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }

    state.pendingUpload?.let { pending ->
        DiffApprovalDialog(
            pending = pending,
            isUploading = state.isUploadingFile,
            onApprove = viewModel::confirmPendingUpload,
            onDismiss = viewModel::dismissPendingUpload
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Programmer — مساعد البرمجة",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardWhite)
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == AppTab.HOME,
                    onClick = { currentTab = AppTab.HOME },
                    icon = { Icon(Icons.Default.Code, contentDescription = null) },
                    label = { Text(AppTab.HOME.label, fontWeight = FontWeight.SemiBold) }
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.REPO,
                    onClick = { currentTab = AppTab.REPO },
                    icon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                    label = { Text(AppTab.REPO.label, fontWeight = FontWeight.SemiBold) }
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.HISTORY,
                    onClick = { currentTab = AppTab.HISTORY },
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text(AppTab.HISTORY.label, fontWeight = FontWeight.SemiBold) }
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.SETTINGS,
                    onClick = {
                        viewModel.clearSettingsNotice()
                        currentTab = AppTab.SETTINGS
                    },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(AppTab.SETTINGS.label, fontWeight = FontWeight.SemiBold) }
                )
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            AppTab.HOME -> HomeScreen(
                state = state,
                onPromptChange = viewModel::onPromptChanged,
                onSend = viewModel::sendPrompt,
                onOpenSettings = {
                    viewModel.clearSettingsNotice()
                    currentTab = AppTab.SETTINGS
                },
                onClearAttachedFile = viewModel::clearAttachedFile,
                onUploadCodeBlock = viewModel::prepareUploadForCodeBlock,
                onRequestCodeFix = viewModel::requestCodeFix,
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.REPO -> RepoScreen(
                state = state,
                onLoadFiles = viewModel::loadRepoFiles,
                onOpenItem = viewModel::openRepoItem,
                onCloseFile = viewModel::closeOpenedRepoFile,
                onUseFileAsContext = { file ->
                    viewModel.attachFileToPrompt(file)
                    currentTab = AppTab.HOME
                },
                onTriggerBuild = viewModel::triggerApkBuild,
                onRefreshBuildStatus = viewModel::refreshBuildStatus,
                onDownloadAndInstallApk = viewModel::downloadAndInstallApk,
                onReinstallDownloadedApk = viewModel::reinstallDownloadedApk,
                onOpenSettings = {
                    viewModel.clearSettingsNotice()
                    currentTab = AppTab.SETTINGS
                },
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.HISTORY -> HistoryScreen(
                entries = state.history,
                onOpenEntry = { entry ->
                    viewModel.openHistoryEntry(entry)
                    currentTab = AppTab.HOME
                },
                onDeleteEntry = viewModel::deleteHistoryEntry,
                onClearAll = viewModel::clearHistory,
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.SETTINGS -> SettingsScreen(
                currentSettings = state.settings,
                testingProviders = state.testingProviders,
                keyTestResults = state.keyTestResults,
                isTestingGitHub = state.isTestingGitHub,
                githubTestResult = state.githubTestResult,
                savedNotice = state.settingsSavedNotice,
                onSave = viewModel::saveSettings,
                onTestKey = viewModel::testProviderKey,
                onTestGitHub = viewModel::testGitHubConnection,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
