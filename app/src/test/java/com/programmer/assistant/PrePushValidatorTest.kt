package com.programmer.assistant

import com.programmer.assistant.data.PrePushValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrePushValidatorTest {

    private val validator = PrePushValidator()

    @Test
    fun testManifestPackageCheck() {
        const val badManifest = "<manifest xmlns:android='http://schemas.android.com/apk/res/android' package='com.example'></manifest>"
        val result = validator.validateBeforePush(
            mapOf("app/src/main/AndroidManifest.xml" to badManifest),
            emptyMap(),
            emptyMap()
        )
        assertFalse(result.isValid)
    }

    @Test
    fun testWorkflowVersionCheck() {
        const val badWorkflow = "uses: actions/upload-artifact@v3"
        val result = validator.validateBeforePush(
            emptyMap(),
            mapOf(".github/workflows/build.yml" to badWorkflow),
            emptyMap()
        )
        assertFalse(result.isValid)
    }
}