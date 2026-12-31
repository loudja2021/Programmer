package com.programmer.assistant.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.programmer.assistant.data.AiProvider
import com.programmer.assistant.data.AiResponse
import com.programmer.assistant.data.ApiSettings
import com.programmer.assistant.data.BuildStatus
import com.programmer.assistant.data.GitHubFileContent
import com.programmer.assistant.data.GitHubItem
import com.programmer.assistant.data.HistoryEntry
import com.programmer.assistant.data.HistoryStore
import com.programmer.assistant.data.KeyTestResult
import com.programmer.assistant.data.PendingUpload
import com.programmer.assistant.data.ProviderAttempt
import com.programmer.assistant.data.ResponseBlock
import com.programmer.assistant.data.SettingsStore
import com.programmer.assistant.data.WorkflowRunState
import com.programmer.assistant.network.AiClient
import com.programmer.assistant.network.GitHubActionsClient
import com.programmer.assistant.network.GitHubClient
import com.programmer.assistant.utils.ApkInstaller
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.util.UUID

data class MainUiState(
    val prompt: String = "",
    val isSending: Boolean = false,
    val lastResponseText: String? = null,
    val lastProvider: AiProvider? = null,
    val lastModel: String? = null,
    val lastAttempts: List<ProviderAttempt> = emptyList(),
    val errorMessage: String? = null,
    val history: List<HistoryEntry> = emptyList(),
    val settings: ApiSettings = ApiSettings(),
    val testingProviders: Set<AiProvider> = emptySet(),
    val keyTestResults: Map<AiProvider, KeyTestResult> = emptyMap(),
    val settingsSavedNotice: String? = null,
    // Phase 2: GitHub integration
    val isTestingGitHub: Boolean = false,
    val githubTestResult: Pair<Boolean, String>? = null,
    val currentRepoPath: String = "",
    val repoItems: List<GitHubItem> = emptyList(),
    val isLoadingRepo: Boolean = false,
    val repoError: String? = null,
    val openedRepoFile: GitHubFileContent? = null,
    val attachedFile: GitHubFileContent? = null,
    val attachedFiles: List<GitHubFileContent> = emptyList(),
    val pendingUpload: PendingUpload? = null,
    val isUploadingFile: Boolean = false,
    val uploadNotice: String? = null,
    // Phase 3: GitHub Actions build & APK download
    val isTriggeringBuild: Boolean = false,
    val workflowRun: WorkflowRunState? = null,
    val buildError: String? = null,
    val buildNotice: String? = null,
    val isDownloadingApk: Boolean = false,
    val apkDownloadProgress: Int = 0,
    val downloadedApkPath: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsStore(application)
    private val historyStore = HistoryStore(File(application.filesDir, "history.json"))
    private val aiClient = AiClient()
    private val gitHubClient = GitHubClient()
    private val actionsClient = GitHubActionsClient()
    private var pollJob: Job? = null
    private var activeWorkflowId: Long? = null

    private val _uiState = MutableStateFlow(
        MainUiState(
            settings = settingsStore.load(),
            history = historyStore.loadAll()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun onPromptChanged(value: String) {
        _uiState.update { it.copy(prompt = value) }
    }
        fun requestCodeFix(filePath: String, code: String, error: String) {
        if (_uiState.value.isSending) return
        val fixPrompt = buildString {
            appendLine("أصلح خطأ البناء التالي في هذا الملف، وأعد الملف كاملا مصححا في كتلة كود واحدة مع مسار الملف، دون حذف أي جزء منه.")
            appendLine()
            appendLine("الملف: $filePath")
            appendLine()
            appendLine("رسالة الخطأ:")
            appendLine(error)
            appendLine()
            appendLine("الكود الحالي:")
            appendLine(code)
        }
        _uiState.update { it.copy(prompt = fixPrompt) }
        sendPrompt()
    }

    fun sendPrompt() {
        val currentPrompt = _uiState.value.prompt.trim()
        if (currentPrompt.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "اكتب طلبك بالعربية أولاً قبل الإرسال.") }
            return
        }
        if (_uiState.value.isSending) return

        val settings = _uiState.value.settings
        val attachedFiles = _uiState.value.attachedFiles
        val extraContext = attachedFiles.takeIf { it.isNotEmpty() }?.joinToString("\n\n") { file ->
            "المسار: ${file.path}\n```\n${file.content}\n```"
        }

        _uiState.update {
            it.copy(
                isSending = true,
                errorMessage = null,
                uploadNotice = null,
                lastAttempts = emptyList()
            )
        }

        viewModelScope.launch {
            when (val result = aiClient.askWithFallback(currentPrompt, settings, extraContext)) {
                is AiResponse.Success -> {
                    val entry = HistoryEntry(
                        id = UUID.randomUUID().toString(),
                        prompt = currentPrompt,
                        response = result.text,
                        provider = result.provider,
                        model = result.model,
                        timestampMillis = System.currentTimeMillis()
                    )
                    val updatedHistory = historyStore.add(entry)
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            lastResponseText = result.text,
                            lastProvider = result.provider,
                            lastModel = result.model,
                            lastAttempts = result.attempts,
                            errorMessage = null,
                            history = updatedHistory
                        )
                    }
                }
                is AiResponse.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            errorMessage = result.message,
                            lastAttempts = result.attempts
                        )
                    }
                }
            }
        }
    }

    fun openHistoryEntry(entry: HistoryEntry) {
        _uiState.update {
            it.copy(
                prompt = entry.prompt,
                lastResponseText = entry.response,
                lastProvider = entry.provider,
                lastModel = entry.model,
                lastAttempts = emptyList(),
                errorMessage = null,
                uploadNotice = null
            )
        }
    }
   fun requestCodeFix(language: String, code: String, output: String) {
    val fixPrompt = "صحّح الكود التالي بلغة " + language +
        ". اشرح سبب الخطأ باختصار بالعربية، ثم أعطني الكود المصحح كاملًا.\n\n" +
        "الكود:\n" + code +
        "\n\nنتيجة التشغيل أو الخطأ:\n" + output

    _uiState.update { it.copy(prompt = fixPrompt) }
    sendPrompt()
}
 
    fun deleteHistoryEntry(id: String) {
        val updated = historyStore.delete(id)
        _uiState.update { it.copy(history = updated) }
    }

    fun clearHistory() {
        val updated = historyStore.clear()
        _uiState.update { it.copy(history = updated) }
    }

    fun saveSettings(newSettings: ApiSettings) {
        settingsStore.save(newSettings)
        _uiState.update {
            it.copy(
                settings = newSettings,
                settingsSavedNotice = "تم حفظ المفاتيح وإعدادات GitHub على الهاتف فقط بنجاح."
            )
        }
    }

    fun clearSettingsNotice() {
        _uiState.update { it.copy(settingsSavedNotice = null) }
    }

    fun testProviderKey(provider: AiProvider, key: String, model: String) {
        if (provider in _uiState.value.testingProviders) return

        _uiState.update {
            it.copy(
                testingProviders = it.testingProviders + provider,
                keyTestResults = it.keyTestResults - provider
            )
        }

        viewModelScope.launch {
            val result = aiClient.testKey(provider, key, model)
            _uiState.update {
                it.copy(
                    testingProviders = it.testingProviders - provider,
                    keyTestResults = it.keyTestResults + (provider to result)
                )
            }
        }
    }

    // --- Phase 2: GitHub ---

    fun testGitHubConnection(token: String, repo: String) {
        if (_uiState.value.isTestingGitHub) return
        _uiState.update { it.copy(isTestingGitHub = true, githubTestResult = null) }

        viewModelScope.launch {
            val result = gitHubClient.getRepoInfo(token, repo)
            _uiState.update {
                it.copy(
                    isTestingGitHub = false,
                    githubTestResult = result.fold(
                        onSuccess = { info ->
                            val visibility = if (info.isPrivate) "خاص" else "عام"
                            true to "تم الاتصال بنجاح: ${info.fullName} ($visibility — الفرع: ${info.defaultBranch})"
                        },
                        onFailure = { err -> false to (err.message ?: "فشل الاتصال بـ GitHub") }
                    )
                )
            }
        }
    }

    fun loadRepoFiles(path: String = "") {
        val settings = _uiState.value.settings
        if (!settings.hasGitHubConfig()) {
            _uiState.update { it.copy(repoError = "أضف رمز GitHub واسم المستودع أولاً في الإعدادات.") }
            return
        }
        val branch = settings.githubBranch.trim().ifBlank { null }
        _uiState.update { it.copy(isLoadingRepo = true, repoError = null, openedRepoFile = null) }

        viewModelScope.launch {
            val res = gitHubClient.listContents(settings.githubToken, settings.githubRepo, path, branch)
            _uiState.update {
                res.fold(
                    onSuccess = { items ->
                        it.copy(
                            isLoadingRepo = false,
                            currentRepoPath = path.trim('/'),
                            repoItems = items,
                            repoError = null
                        )
                    },
                    onFailure = { err ->
                        it.copy(
                            isLoadingRepo = false,
                            repoError = err.message ?: "تعذر تحميل ملفات المستودع."
                        )
                    }
                )
            }
        }
    }

    fun openRepoItem(item: GitHubItem) {
        if (item.isDirectory) {
            loadRepoFiles(item.path)
            return
        }
        val settings = _uiState.value.settings
        val branch = settings.githubBranch.trim().ifBlank { null }
        _uiState.update { it.copy(isLoadingRepo = true, repoError = null) }

        viewModelScope.launch {
            val res = gitHubClient.getFileContent(settings.githubToken, settings.githubRepo, item.path, branch)
            _uiState.update {
                res.fold(
                    onSuccess = { content ->
                        it.copy(isLoadingRepo = false, openedRepoFile = content, repoError = null)
                    },
                    onFailure = { err ->
                        it.copy(
                            isLoadingRepo = false,
                            repoError = err.message ?: "تعذر قراءة الملف."
                        )
                    }
                )
            }
        }
    }

    fun closeOpenedRepoFile() {
        _uiState.update { it.copy(openedRepoFile = null) }
    }

    fun attachFileToPrompt(file: GitHubFileContent) {
        _uiState.update {
            it.copy(
                attachedFile = file,
                attachedFiles = (it.attachedFiles.filterNot { f -> f.path == file.path } + file),
                openedRepoFile = null
            )
        }
    }

    fun clearAttachedFile() {
                _uiState.update { it.copy(attachedFile = null, attachedFiles = emptyList()) }
    }

    fun prepareUploadForCodeBlock(block: ResponseBlock.CodeBlock) {
        val settings = _uiState.value.settings
        if (!settings.hasGitHubConfig()) {
            _uiState.update {
                it.copy(errorMessage = "يرجى إضافة رمز GitHub واسم المستودع في الإعدادات قبل رفع الملف.")
            }
            return
        }

        val defaultPath = block.filePath
            ?: _uiState.value.attachedFile?.path
            ?: "code.${extensionFor(block.language)}"
        val branch = settings.githubBranch.trim().ifBlank { null }

        _uiState.update { it.copy(errorMessage = null, uploadNotice = null) }

        viewModelScope.launch {
            val existing = gitHubClient.getFileContent(
                token = settings.githubToken,
                rawRepo = settings.githubRepo,
                filePath = defaultPath,
                branch = branch
            )

            existing.fold(
                onSuccess = { fileContent ->
                    val fileName = defaultPath.substringAfterLast('/')
                    val commitMsg = if (fileContent.exists) {
                        "تحديث $fileName عبر Programmer"
                    } else {
                        "إضافة $fileName عبر Programmer"
                    }
                    _uiState.update {
                        it.copy(
                            pendingUpload = PendingUpload(
                                filePath = defaultPath,
                                newContent = block.code,
                                oldContent = if (fileContent.exists) fileContent.content else "",
                                existingSha = if (fileContent.exists) fileContent.sha else null,
                                isNewFile = !fileContent.exists,
                                commitMessage = commitMsg,
                                targetBranch = branch
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(errorMessage = err.message ?: "تعذر جلب نسخة الملف الحالية للمقارنة.")
                    }
                }
            )
        }
    }

    fun dismissPendingUpload() {
        _uiState.update { it.copy(pendingUpload = null, isUploadingFile = false) }
    }

    fun confirmPendingUpload(editedPath: String, editedCommitMessage: String) {
        val pending = _uiState.value.pendingUpload ?: return
        val settings = _uiState.value.settings
        if (_uiState.value.isUploadingFile) return

        val finalPath = editedPath.trim().replace('\\', '/').trim('/')
        if (finalPath.isBlank()) {
            _uiState.update { it.copy(errorMessage = "يرجى كتابة مسار ملف صحيح.") }
            return
        }

        _uiState.update { it.copy(isUploadingFile = true, errorMessage = null) }

        viewModelScope.launch {
            val shaToUse = if (finalPath == pending.filePath) {
                pending.existingSha
            } else {
                gitHubClient.getFileContent(
                    token = settings.githubToken,
                    rawRepo = settings.githubRepo,
                    filePath = finalPath,
                    branch = pending.targetBranch
                ).getOrNull()?.takeIf { it.exists }?.sha
            }

            val uploadResult = gitHubClient.uploadFile(
                token = settings.githubToken,
                rawRepo = settings.githubRepo,
                filePath = finalPath,
                content = pending.newContent,
                commitMessage = editedCommitMessage,
                existingSha = shaToUse,
                branch = pending.targetBranch
            )

            _uiState.update {
                uploadResult.fold(
                    onSuccess = { msg ->
                        it.copy(
                            isUploadingFile = false,
                            pendingUpload = null,
                            uploadNotice = msg,
                            errorMessage = null
                        )
                    },
                    onFailure = { err ->
                        it.copy(
                            isUploadingFile = false,
                            pendingUpload = null,
                            errorMessage = err.message ?: "فشل رفع الملف إلى GitHub."
                        )
                    }
                )
            }
        }
    }

    // --- Phase 3: GitHub Actions Build & APK Install ---

    fun triggerApkBuild() {
        val settings = _uiState.value.settings
        if (!settings.hasGitHubConfig()) {
            _uiState.update { it.copy(buildError = "أضف رمز GitHub واسم المستودع أولاً في الإعدادات.") }
            return
        }
        if (_uiState.value.isTriggeringBuild) return

        pollJob?.cancel()
        _uiState.update {
            it.copy(
                isTriggeringBuild = true,
                buildError = null,
                buildNotice = null,
                downloadedApkPath = null,
                apkDownloadProgress = 0
            )
        }

        viewModelScope.launch {
            val branch = settings.githubBranch.trim().ifBlank {
                gitHubClient.getRepoInfo(settings.githubToken, settings.githubRepo)
                    .getOrNull()?.defaultBranch ?: "main"
            }

            val workflowsRes = actionsClient.listWorkflows(settings.githubToken, settings.githubRepo)
            val workflows = workflowsRes.getOrElse { err ->
                _uiState.update {
                    it.copy(
                        isTriggeringBuild = false,
                        buildError = err.message ?: "تعذر جلب workflows من GitHub."
                    )
                }
                return@launch
            }

            val targetWorkflow = actionsClient.pickBuildWorkflow(workflows)
            if (targetWorkflow == null) {
                _uiState.update {
                    it.copy(
                        isTriggeringBuild = false,
                        buildError = "لم يُعثر على أي ملف بناء (GitHub Actions workflow) فعّال داخل المستودع."
                    )
                }
                return@launch
            }

            activeWorkflowId = targetWorkflow.id
            val dispatchStartedIso = Instant.now().minusSeconds(10).toString()

            val triggerRes = actionsClient.triggerWorkflow(
                token = settings.githubToken,
                rawRepo = settings.githubRepo,
                workflowId = targetWorkflow.id,
                branch = branch
            )

            triggerRes.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isTriggeringBuild = false,
                            buildNotice = "تم تشغيل «${targetWorkflow.name}» على الفرع $branch. جاري انتظار الحالة..."
                        )
                    }
                    startPollingRun(targetWorkflow.id, dispatchStartedIso)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isTriggeringBuild = false,
                            buildError = err.message ?: "فشل تشغيل البناء."
                        )
                    }
                }
            )
        }
    }

    fun refreshBuildStatus() {
        val settings = _uiState.value.settings
        if (!settings.hasGitHubConfig()) {
            _uiState.update { it.copy(buildError = "أضف رمز GitHub واسم المستودع أولاً في الإعدادات.") }
            return
        }
        _uiState.update { it.copy(buildError = null) }

        viewModelScope.launch {
            val res = actionsClient.fetchLatestRun(
                token = settings.githubToken,
                rawRepo = settings.githubRepo,
                workflowId = activeWorkflowId
            )
            res.fold(
                onSuccess = { run ->
                    if (run == null) {
                        _uiState.update { it.copy(buildNotice = "لا توجد عمليات بناء سابقة في هذا المستودع.") }
                    } else {
                        _uiState.update { it.copy(workflowRun = run, buildNotice = null) }
                        if (run.status == BuildStatus.QUEUED || run.status == BuildStatus.IN_PROGRESS) {
                            startPollingRun(activeWorkflowId, null)
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(buildError = err.message ?: "تعذر جلب حالة البناء.")
                    }
                }
            )
        }
    }

    private fun startPollingRun(workflowId: Long?, afterIsoTime: String?) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            val settings = _uiState.value.settings
            var attempts = 0
            while (attempts < 120) { // up to ~12 minutes
                delay(if (attempts == 0) 4000L else 6000L)
                attempts++
                val res = actionsClient.fetchLatestRun(
                    token = settings.githubToken,
                    rawRepo = settings.githubRepo,
                    workflowId = workflowId,
                    afterIsoTime = afterIsoTime
                )
                val run = res.getOrNull()
                if (run != null) {
                    _uiState.update { it.copy(workflowRun = run, buildNotice = null) }
                    if (run.status == BuildStatus.SUCCESS ||
                        run.status == BuildStatus.FAILED ||
                        run.status == BuildStatus.CANCELLED
                    ) {
                        break
                    }
                } else if (res.isFailure) {
                    _uiState.update {
                        it.copy(buildError = res.exceptionOrNull()?.message)
                    }
                    break
                }
            }
        }
    }

    fun downloadAndInstallApk() {
        val artifact = _uiState.value.workflowRun?.apkArtifact ?: return
        val settings = _uiState.value.settings
        if (_uiState.value.isDownloadingApk) return

        _uiState.update {
            it.copy(
                isDownloadingApk = true,
                apkDownloadProgress = 0,
                buildError = null,
                buildNotice = null
            )
        }

        viewModelScope.launch {
            val outputDir = ApkInstaller.getApkOutputDir(getApplication())
            val res = actionsClient.downloadAndExtractApk(
                token = settings.githubToken,
                rawRepo = settings.githubRepo,
                artifactId = artifact.id,
                targetDir = outputDir,
                onProgress = { pct ->
                    _uiState.update { it.copy(apkDownloadProgress = pct) }
                }
            )

            res.fold(
                onSuccess = { apkFile ->
                    val (launched, msg) = ApkInstaller.launchInstall(getApplication(), apkFile)
                    _uiState.update {
                        it.copy(
                            isDownloadingApk = false,
                            apkDownloadProgress = 100,
                            downloadedApkPath = apkFile.absolutePath,
                            buildNotice = if (launched) msg else null,
                            buildError = if (launched) null else msg
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isDownloadingApk = false,
                            buildError = err.message ?: "فشل تحميل ملف APK."
                        )
                    }
                }
            )
        }
    }

    fun reinstallDownloadedApk() {
        val path = _uiState.value.downloadedApkPath ?: return
        val (launched, msg) = ApkInstaller.launchInstall(getApplication(), File(path))
        _uiState.update {
            it.copy(
                buildNotice = if (launched) msg else null,
                buildError = if (launched) null else msg
            )
        }
    }

    override fun onCleared() {
        pollJob?.cancel()
        super.onCleared()
    }

    private fun extensionFor(language: String): String = when (language.lowercase()) {
        "kotlin", "kt" -> "kt"
        "java" -> "java"
        "python", "py" -> "py"
        "javascript", "js" -> "js"
        "typescript", "ts" -> "ts"
        "xml" -> "xml"
        "json" -> "json"
        "yaml", "yml" -> "yml"
        "gradle" -> "gradle.kts"
        else -> "txt"
    }
}
