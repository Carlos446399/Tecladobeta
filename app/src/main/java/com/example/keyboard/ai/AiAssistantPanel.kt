package com.example.keyboard.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.model.KeyboardThemeColors

@Composable
fun AiAssistantPanel(
    inputText: String,
    resultText: String,
    isBusy: Boolean,
    isSecureField: Boolean,
    colors: KeyboardThemeColors,
    onAction: (AiAction) -> Unit,
    onInsert: () -> Unit,
    onClose: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.suggestionBackground)
            .border(1.dp, colors.accentKeyBackground.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.accentKeyBackground, modifier = Modifier.size(20.dp))
            Text(
                text = if (isSecureField) "IA desativada em campo seguro" else "Assistente de escrita",
                color = colors.keyTextColor,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f).padding(start = 6.dp)
            )
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Fechar IA", tint = colors.keySecondaryTextColor)
            }
        }

        if (isSecureField) {
            Text("Para sua segurança, o texto deste campo não será enviado à nuvem.", color = colors.keySecondaryTextColor, fontSize = 11.sp)
        } else {
            Text(
                text = if (inputText.isBlank()) "Selecione um texto ou digite uma mensagem." else "Texto: ${inputText.take(120)}",
                color = colors.keySecondaryTextColor,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                items(AiAction.entries) { action ->
                    Text(
                        text = action.label,
                        color = colors.keyTextColor,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .background(colors.keyBackground, RoundedCornerShape(8.dp))
                            .clickable(enabled = !isBusy && inputText.isNotBlank()) { onAction(action) }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
            if (isBusy) {
                Text("A IA está processando…", color = colors.accentKeyBackground, fontSize = 12.sp)
            } else if (resultText.isNotBlank()) {
                Text(
                    text = resultText,
                    color = colors.keyTextColor,
                    fontSize = 12.sp,
                    modifier = Modifier.heightIn(max = 100.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onInsert, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Check, contentDescription = "Inserir resultado", tint = colors.accentKeyBackground)
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copiar resultado", tint = colors.keySecondaryTextColor)
                    }
                    IconButton(onClick = { onAction(AiAction.POLISH) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Tentar novamente", tint = colors.keySecondaryTextColor)
                    }
                }
            }
        }
    }
}
