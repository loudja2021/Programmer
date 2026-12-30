package com.programmer.assistant.data

import org.w3c.dom.Document
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource

class PrePushValidator {

    data class ValidationResult(val isValid: Boolean, val errorMessage: String)

    fun validateBeforePush(
        files: Map<String, String>, // path -> content
        workflowFiles: Map<String, String>,
        diffs: Map<String, String> // path -> diff
    ): ValidationResult {

        // 1. فحص صياغة XML
        for ((path, content) in files) {
            if (path.endsWith(".xml")) {
                try {
                    val dbf = DocumentBuilderFactory.newInstance()
                    val db = dbf.newDocumentBuilder()
                    db.parse(InputSource(StringReader(content)))
                } catch (e: Exception) {
                    return ValidationResult(false, "ملف XML غير سليم الصياغة في: $path. الخطأ: ${e.localizedMessage}")
                }
            }
        }

        // 2. فحص خاصية package في AndroidManifest.xml
        files["app/src/main/AndroidManifest.xml"]?.let { manifest ->
            if (manifest.contains("package=")) {
                return ValidationResult(false, "ملف AndroidManifest.xml يحتوي على خاصية package الممنوعة.")
            }
        }

        // 3. فحص ملفات الـ workflow
        for ((path, content) in workflowFiles) {
            if (content.contains("actions/upload-artifact@v3")) {
                return ValidationResult(false, "ملف الـ workflow في $path يستعمل نسخة مهجورة actions/upload-artifact@v3.")
            }
            if (!content.contains("workflow_dispatch")) {
                return ValidationResult(false, "ملف الـ workflow في $path ينقصه workflow_dispatch.")
            }
        }

        // 4. محتوى عبارات الاختصار
        for ((path, content) in files) {
            if (content.contains("يبقى كما هو") || content.contains("بقية الكود") || content.contains("...")) {
                return ValidationResult(false, "الملف $path يحتوي على عبارات اختصار ممنوعة.")
            }
        }

        // 5. فحص الفروق (Diffs) لحذف أكثر من نصف الأسطر
        for ((path, diff) in diffs) {
            val lines = diff.lines()
            val deletedLines = lines.count { it.startsWith("-") && !it.startsWith("---") }
            val addedLines = lines.count { it.startsWith("+") && !it.startsWith("+++") }
            if (deletedLines > 50 && deletedLines > (addedLines * 2)) {
                return ValidationResult(false, "تحذير: الفارق في الملف $path يحذف أكثر من نصف أسطر الملف.")
            }
        }

        return ValidationResult(true, "")
    }
}