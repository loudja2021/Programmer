package com.programmer.assistant

import com.programmer.assistant.network.RepoReader
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

class RepoReaderTest {

    private val reader = RepoReader(OkHttpClient(), "owner", "repo", "token")

    @Test
    fun testExtractBuildFailureReason() {
        val log = """
            > Task :app:compileDebugJavaWithJavac FAILED
            What went wrong:
            Execution failed for task ':app:compileDebugJavaWithJavac'.
            > Compilation error
            Try:
            Run with --stacktrace option.
        """.trimIndent()

        val reason = reader.extractBuildFailureReason(log)
        assert(reason.contains("What went wrong:"))
        assert(reason.contains("Execution failed"))
    }
}