package com.programmer.assistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.programmer.assistant.data.ResponseBlock
import com.programmer.assistant.data.ResponseParser
import com.programmer.assistant.ui.theme.BorderSlate
import com.programmer.assistant.ui.theme.CardWhite
import com.programmer.assistant.ui.theme.CodeAccent
import com.programmer.assistant.ui.theme.CodeBackground
import com.programmer.assistant.ui.theme.CodeHeaderBackground
import com.programmer.assistant.ui.theme.CodeLineNumberColor
import com.programmer.assistant.ui.theme.CodeTextColor
import com.programmer.assistant.ui.theme.CodeTextStyle
import com.programmer.assistant.ui.theme.EmeraldSuccess
import com.programmer.assistant.ui.theme.SkyAccent
import kotlinx.coroutines.delay

@Composable
fun ResponseView(
    markdown: String,
    onUploadToGitHub: ((ResponseBlock.CodeBlock) -> Unit)? = null,
    onRequestCodeFix: ((String, String, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { ResponseParser.parse(markdown) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        for (block in blocks) {
            when (block) {
                is ResponseBlock.TextBlock -> ExplanationCard(text = block.text)
                is ResponseBlock.CodeBlock -> CodeBlockCard(
                    block = block,
                    onUploadToGitHub = onUploadToGitHub٫
                    onRequestCodeFix = onRequestCodeFix 
                )
            }
        }
    }
}

@Composable
private fun ExplanationCard(text: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderSlate, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite)
    ) {
        SelectionContainer {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Composable
fun CodeBlockCard(
    block: ResponseBlock.CodeBlock,
    onUploadToGitHub: ((ResponseBlock.CodeBlock) -> Unit)? = null ٫
    onRequestCodeFix: ((String, String, String) -> Unit)? = null
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    
    var showFixDialog by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2000)
            copied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CodeBackground)
            .border(1.dp, Color(0xFF30363D), RoundedCornerShape(14.dp))
    ) {
        // Header bar (RTL controls with LTR file path/language label)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CodeHeaderBackground)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Code,
                    contentDescription = null,
                    tint = CodeAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = block.filePath ?: block.language,
                        color = CodeTextColor,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = {
                    clipboard.setText(AnnotatedString(block.code))
                    copied = true
                },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (copied) EmeraldSuccess else Color(0xFF21262D),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = "نسخ الكود",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (copied) "تم النسخ" else "نسخ الكود",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Code body explicitly LTR with line numbers
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val hScroll = rememberScrollState()
            val lines = remember(block.code) { block.code.split("\n") }
            SelectionContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(hScroll)
                        .padding(14.dp)
                ) {
                    lines.forEachIndexed { index, line ->
                        Row {
                            Text(
                                text = "${index + 1}".padStart(3, ' '),
                                style = CodeTextStyle.copy(color = CodeLineNumberColor),
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Text(
                                text = line.ifEmpty { " " },
                                style = CodeTextStyle
                            )
                        }
                    }
                }
            }
        }

        // Upload to GitHub bar
        if (onUploadToGitHub != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeHeaderBackground)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(
                    onClick = { onUploadToGitHub(block) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (block.filePath != null) SkyAccent else Color(0xFF21262D),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (block.filePath != null) "رفع إلى GitHub" else "رفع كملف إلى GitHub",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
            if (onRequestCodeFix != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeHeaderBackground)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(
                    onClick = { showFixDialog = true },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "إصلاح خطأ", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (showFixDialog) {
            AlertDialog(
                onDismissRequest = { showFixDialog = false },
                title = { Text(text = "الصق رسالة الخطأ") },
                text = {
                    OutlinedTextField(
                        value = errorText,
                        onValueChange = { errorText = it },
                        placeholder = { Text(text = "e: file.kt:10:5 ...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = errorText.isNotBlank(),
                        onClick = {
                            onRequestCodeFix?.invoke(block.filePath ?: "", block.code, errorText)
                            showFixDialog = false
                            errorText = ""
                        }
                    ) { Text(text = "إرسال للإصلاح") }
                },
                dismissButton = {
                    TextButton(onClick = { showFixDialog = false }) { Text(text = "إلغاء") }
                }
            )
        }
}
