package com.programmer.assistant.data

enum class AiProvider(val displayName: String, val arabicLabel: String) {
    GEMINI("Gemini", "Gemini"),
    GROQ("Groq", "Groq"),
    OPENROUTER("OpenRouter", "OpenRouter")
}

data class ApiSettings(
    val geminiKey: String = "",
    val groqKey: String = "",
    val openRouterKey: String = "",
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val groqModel: String = DEFAULT_GROQ_MODEL,
    val openRouterModel: String = DEFAULT_OPENROUTER_MODEL,
    val githubToken: String = "",
    val githubRepo: String = "",
    val githubBranch: String = ""
) {
    fun keyFor(provider: AiProvider): String = when (provider) {
        AiProvider.GEMINI -> geminiKey.trim()
        AiProvider.GROQ -> groqKey.trim()
        AiProvider.OPENROUTER -> openRouterKey.trim()
    }

    fun modelFor(provider: AiProvider): String = when (provider) {
        AiProvider.GEMINI -> geminiModel.trim().ifEmpty { DEFAULT_GEMINI_MODEL }
        AiProvider.GROQ -> groqModel.trim().ifEmpty { DEFAULT_GROQ_MODEL }
        AiProvider.OPENROUTER -> openRouterModel.trim().ifEmpty { DEFAULT_OPENROUTER_MODEL }
    }

    fun hasAnyAiKey(): Boolean =
        geminiKey.isNotBlank() || groqKey.isNotBlank() || openRouterKey.isNotBlank()

    fun hasGitHubConfig(): Boolean =
        githubToken.isNotBlank() && parseRepo(githubRepo) != null

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
        const val DEFAULT_GROQ_MODEL = "openai/gpt-oss-120b"
        const val DEFAULT_OPENROUTER_MODEL = "openrouter/auto"

        fun parseRepo(raw: String): Pair<String, String>? {
            val cleaned = raw.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removeSuffix(".git")
                .trim('/')
            val parts = cleaned.split('/')
            if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null
            return parts[0] to parts[1]
        }
    }
}

data class GitHubItem(
    val name: String,
    val path: String,
    val type: String, // "file" or "dir"
    val size: Long = 0L,
    val sha: String = ""
) {
    val isDirectory: Boolean get() = type == "dir"
}

data class GitHubFileContent(
    val path: String,
    val name: String,
    val content: String,
    val sha: String,
    val exists: Boolean = true
)

data class GitHubRepoInfo(
    val fullName: String,
    val defaultBranch: String,
    val isPrivate: Boolean
)

data class PendingUpload(
    val filePath: String,
    val newContent: String,
    val oldContent: String,
    val existingSha: String?,
    val isNewFile: Boolean,
    val commitMessage: String,
    val targetBranch: String? = null
)

sealed interface ResponseBlock {
    data class TextBlock(val text: String) : ResponseBlock
    data class CodeBlock(
        val language: String,
        val code: String,
        val filePath: String? = null
    ) : ResponseBlock
}

data class ProviderAttempt(
    val provider: AiProvider,
    val succeeded: Boolean,
    val errorMessage: String? = null
)

sealed interface AiResponse {
    data class Success(
        val provider: AiProvider,
        val model: String,
        val text: String,
        val attempts: List<ProviderAttempt>
    ) : AiResponse

    data class Failure(
        val message: String,
        val attempts: List<ProviderAttempt>
    ) : AiResponse
}

data class KeyTestResult(
    val provider: AiProvider,
    val isSuccess: Boolean,
    val message: String
)

data class HistoryEntry(
    val id: String,
    val prompt: String,
    val response: String,
    val provider: AiProvider,
    val model: String,
    val timestampMillis: Long
)

// Phase 3: GitHub Actions Build & APK download models
data class WorkflowInfo(
    val id: Long,
    val name: String,
    val path: String,
    val state: String
)

enum class BuildStatus(val arabicLabel: String) {
    IDLE("لا يوجد بناء نشط"),
    TRIGGERING("جاري تشغيل البناء..."),
    QUEUED("جاري الانتظار في الطابور"),
    IN_PROGRESS("جاري البناء"),
    SUCCESS("نجح البناء"),
    FAILED("فشل البناء"),
    CANCELLED("أُلغي البناء")
}

data class BuildArtifact(
    val id: Long,
    val name: String,
    val sizeBytes: Long,
    val expired: Boolean
)

data class WorkflowRunState(
    val runId: Long,
    val runNumber: Int,
    val workflowName: String,
    val status: BuildStatus,
    val htmlUrl: String = "",
    val createdAt: String = "",
    val failedJobName: String? = null,
    val failedStepName: String? = null,
    val failureReason: String? = null,
    val apkArtifact: BuildArtifact? = null
)
