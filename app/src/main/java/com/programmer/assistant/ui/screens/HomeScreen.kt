package com.programmer.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.programmer.assistant.ui.MainUiState
import com.programmer.assistant.ui.components.ResponseView
import com.programmer.assistant.ui.theme.AmberContainer
import com.programmer.assistant.ui.theme.AmberWarning
import com.programmer.assistant.ui.theme.BorderSlate
import com.programmer.assistant.ui.theme.CardWhite
import com.programmer.assistant.ui.theme.EmeraldContainer
import com.programmer.assistant.ui.theme.EmeraldSuccess
import com.programmer.assistant.ui.theme.RoseContainer
import com.programmer.assistant.ui.theme.RoseError
import com.programmer.assistant.ui.theme.SkyAccent
import com.programmer.assistant.ui.theme.SkyContainer

@Composable
fun HomeScreen(
    state: MainUiState,
    onPromptChange: (String) -> Unit,
    onSend: () -> Unit,
    onOpenSettings: () -> Unit,
    onClearAttachedFile: () -> Unit,
    onUploadCodeBlock: (com.programmer.assistant.data.ResponseBlock.CodeBlock) -> Unit,
    onRequestCodeFix: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!state.settings.hasAnyAiKey()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AmberWarning.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = AmberContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = AmberWarning
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "أضف مفتاح Gemini أو Groq أو OpenRouter من الإعدادات للبدء.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberWarning,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = AmberWarning)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("الإعدادات", color = AmberWarning, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Attached GitHub file context chip
        state.attachedFile?.let { file ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SkyContainer)
                    .border(1.dp, SkyAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ملف مرفق: ${file.path}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SkyAccent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onClearAttachedFile) {
                    Text("إزالة", color = RoseError, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Large prompt box
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderSlate, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = SkyAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "اكتب طلبك البرمجي بالعربية",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                OutlinedTextField(
                    value = state.prompt,
                    onValueChange = onPromptChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    placeholder = {
                        Text(
                            text = "مثال: اكتب دالة Kotlin لحساب المتوسط الحسابي مع شرح مختصر...",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SkyAccent,
                        unfocusedBorderColor = BorderSlate
                    )
                )

                Button(
                    onClick = onSend,
                    enabled = !state.isSending,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyAccent)
                ) {
                    if (state.isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "جاري الإرسال...",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "إرسال الطلب",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Upload status banner
        state.uploadNotice?.let { notice ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(EmeraldContainer)
                    .border(1.dp, EmeraldSuccess.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodyLarge,
                    color = EmeraldSuccess
                )
            }
        }

        // Error card
        state.errorMessage?.let { error ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, RoseError.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = RoseContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = RoseError,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyLarge,
                        color = RoseError
                    )
                }
            }
        }

        // Provider answered badge & fallback trace
        state.lastProvider?.let { provider ->
            val failedPrior = state.lastAttempts.filter { !it.succeeded }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(EmeraldContainer)
                    .border(1.dp, EmeraldSuccess.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "الخدمة التي أجابت: ${provider.arabicLabel}" +
                            (state.lastModel?.let { " ($it)" } ?: ""),
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldSuccess
                    )
                }
                if (failedPrior.isNotEmpty()) {
                    val skippedNames = failedPrior.joinToString(" ← ") { it.provider.displayName }
                    Text(
                        text = "تم الانتقال تلقائياً بعد تعذر: $skippedNames",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldSuccess.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Response content
        state.lastResponseText?.let { response ->
            Text(
                text = "الرد",
                style = MaterialTheme.typography.titleLarge
            )
            ResponseView(
                markdown = response,
                onUploadToGitHub = onUploadCodeBlock,
                onRequestCodeFix = onRequestCodeFix
            )
        } ?: run {
            if (!state.isSending && state.errorMessage == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SkyContainer.copy(alpha = 0.55f))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ترتيب الخدمات التلقائي",
                        style = MaterialTheme.typography.titleMedium,
                        color = SkyAccent
                    )
                    Text(
                        text = "يرسل التطبيق طلبك إلى Gemini أولاً، وإذا نفد الحد أو تعذر الاتصال ينتقل تلقائياً إلى Groq ثم إلى OpenRouter.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
