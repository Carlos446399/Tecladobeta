package com.example.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.model.KeyboardThemeColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private fun readClipboard(context: Context): String = try {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
} catch (_: Exception) { "" }

private fun copyToClipboard(context: Context, text: String) {
    try {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("IA", text))
        Toast.makeText(context, "Copiado", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {}
}

@Composable
fun AiPanelView(
    colors: KeyboardThemeColors,
    promptText: String,
    onPromptChange: (String) -> Unit,
    startTool: AiTool? = null,
    isBlocked: Boolean,
    getFieldText: () -> String,
    onReplaceFieldText: (String) -> Unit,
    onInsertText: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasKey by remember { mutableStateOf(AiAgent.getKey(context).isNotBlank()) }
    var selectedTool by remember { mutableStateOf(startTool ?: AiTool.CORRIGIR) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<String>>(emptyList()) }
    var canReplace by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun run(tool: AiTool) {
        selectedTool = tool
        error = null
        results = emptyList()
        val typed = promptText.trim()
        var instruction = ""
        val text: String
        when (tool.source) {
            AiSource.FIELD -> {
                text = typed.ifBlank { getFieldText().trim() }
                canReplace = typed.isBlank()
                if (text.isBlank()) { error = "Escreva algo no campo (ou digite na caixa acima) e toque de novo."; return }
            }
            AiSource.CLIPBOARD -> {
                text = typed.ifBlank { readClipboard(context).trim() }
                canReplace = false
                if (text.isBlank()) { error = "Copie a mensagem primeiro (segure nela e toque em Copiar) e toque de novo."; return }
            }
            AiSource.PROMPT -> {
                if (typed.isBlank()) {
                    error = if (tool == AiTool.CRIAR) "Digite na caixa o que quer escrever. Ex.: mensagem de bom dia para minha mãe."
                    else "Digite na caixa o comando. Ex.: transforme em lista, deixe mais romântico..."
                    return
                }
                if (tool == AiTool.COMANDO) {
                    instruction = typed
                    text = getFieldText().trim()
                    canReplace = text.isNotBlank()
                } else {
                    text = typed
                    canReplace = false
                }
            }
        }
        job?.cancel()
        isLoading = true
        job = scope.launch {
            when (val r = AiAgent.run(context, tool, text, instruction)) {
                is AiResult.Ok -> results = r.options
                is AiResult.Error -> error = r.message
            }
            isLoading = false
        }
    }

    // Aberto por um botão do escudo: já executa a função escolhida
    LaunchedEffect(Unit) {
        val tool = startTool ?: return@LaunchedEffect
        if (!hasKey || isBlocked) return@LaunchedEffect
        if (tool.source == AiSource.PROMPT && promptText.isBlank()) selectedTool = tool else run(tool)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
            .background(colors.background)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        // Cabeçalho
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "✨ Agente IA",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.accentKeyBackground,
                modifier = Modifier.weight(1f)
            )
            if (hasKey && !isBlocked) {
                Text(
                    text = "Remover chave",
                    fontSize = 10.sp,
                    color = colors.keySecondaryTextColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            AiAgent.setKey(context, null)
                            hasKey = false
                            results = emptyList()
                            error = null
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp).testTag("ai_close_btn")) {
                Icon(Icons.Default.Close, contentDescription = "Fechar IA", tint = colors.keySecondaryTextColor, modifier = Modifier.size(18.dp))
            }
        }

        when {
            isBlocked -> InfoBox(colors, "🔒 A IA fica desligada em campos de senha e no modo incógnito, para proteger seus dados.")

            !hasKey -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoBox(
                    colors,
                    "Para ativar a IA grátis:\n1. Abra aistudio.google.com/apikey\n2. Crie e copie sua chave\n3. Toque no botão abaixo"
                )
                ActionButton(colors, "📋 Colar chave do Gemini", primary = true) {
                    val clip = readClipboard(context).replace(Regex("\\s+"), "")
                    if (AiAgent.looksLikeKey(clip)) {
                        AiAgent.setKey(context, clip)
                        hasKey = true
                        error = null
                        Toast.makeText(context, "IA ativada!", Toast.LENGTH_SHORT).show()
                    } else {
                        error = "Não achei uma chave copiada. Copie a chave (começa com AQ. ou AIza) e toque de novo."
                    }
                }
                error?.let { Text(it, fontSize = 11.sp, color = colors.accentKeyBackground) }
            }

            else -> {
                // Ferramentas (cada uma é um recurso separado)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AiTool.entries.forEach { tool ->
                        val selected = tool == selectedTool
                        Text(
                            text = "${tool.emoji} ${tool.label}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) colors.accentTextColor else colors.keyTextColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.accentKeyBackground else colors.keyBackground)
                                .clickable(enabled = !isLoading) {
                                    // ferramentas de pedido só selecionam se a caixa estiver vazia
                                    if (tool.source == AiSource.PROMPT && promptText.isBlank()) {
                                        selectedTool = tool
                                        results = emptyList()
                                        error = null
                                    } else run(tool)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("ai_tool_${tool.name}")
                        )
                    }
                }

                // Caixa de texto do painel (digitada pelo teclado abaixo)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, colors.accentKeyBackground.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .background(colors.keyBackground.copy(alpha = 0.5f))
                        .padding(start = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = promptText.ifEmpty { hintFor(selectedTool) },
                        fontSize = 12.sp,
                        color = if (promptText.isEmpty()) colors.keySecondaryTextColor else colors.keyTextColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(vertical = 6.dp)
                    )
                    if (promptText.isNotEmpty()) {
                        IconButton(onClick = { onPromptChange("") }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Limpar", tint = colors.keySecondaryTextColor, modifier = Modifier.size(14.dp))
                        }
                    }
                    IconButton(
                        onClick = { if (!isLoading) run(selectedTool) },
                        modifier = Modifier.size(36.dp).testTag("ai_send_btn")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Executar", tint = colors.accentKeyBackground, modifier = Modifier.size(18.dp))
                    }
                }

                // Resultado
                Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp)) {
                    when {
                        isLoading -> Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accentKeyBackground)
                            Text("${selectedTool.emoji} Pensando…", fontSize = 12.sp, color = colors.keySecondaryTextColor)
                        }
                        error != null -> Text(error!!, fontSize = 12.sp, color = colors.keyTextColor, modifier = Modifier.align(Alignment.Center))
                        results.isEmpty() -> Text(
                            "Toque num recurso acima. Ele usa o texto do campo, a mensagem copiada ou o que você digitar na caixa.",
                            fontSize = 11.sp,
                            color = colors.keySecondaryTextColor,
                            modifier = Modifier.align(Alignment.Center)
                        )
                        else -> Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            results.forEach { option ->
                                ResultCard(
                                    colors = colors,
                                    text = option,
                                    canReplace = canReplace,
                                    onReplace = { onReplaceFieldText(option); onPromptChange(""); onClose() },
                                    onInsert = { onInsertText(option); onPromptChange(""); onClose() },
                                    onCopy = { copyToClipboard(context, option) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun hintFor(tool: AiTool): String = when (tool.source) {
    AiSource.FIELD -> "${tool.emoji} ${tool.label}: usa o texto do campo (ou digite aqui)"
    AiSource.CLIPBOARD -> "${tool.emoji} ${tool.label}: usa a mensagem que você copiou"
    AiSource.PROMPT -> if (tool == AiTool.CRIAR) "📝 O que quer escrever? Ex.: convite de aniversário"
    else "🤖 Seu comando para o texto do campo. Ex.: transforme em lista"
}

@Composable
private fun InfoBox(colors: KeyboardThemeColors, text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = colors.keyTextColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.keyBackground)
            .padding(10.dp)
    )
}

@Composable
private fun ActionButton(colors: KeyboardThemeColors, label: String, primary: Boolean = false, onClick: () -> Unit) {
    Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = if (primary) colors.accentTextColor else colors.keyTextColor,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (primary) colors.accentKeyBackground else colors.actionKeyBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

@Composable
private fun ResultCard(
    colors: KeyboardThemeColors,
    text: String,
    canReplace: Boolean,
    onReplace: () -> Unit,
    onInsert: () -> Unit,
    onCopy: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.keyBackground)
            .padding(8.dp)
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            color = colors.keyTextColor,
            modifier = Modifier.heightIn(max = 120.dp).verticalScroll(rememberScrollState())
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
        ) {
            ActionButton(colors, "Copiar", onClick = onCopy)
            if (canReplace) ActionButton(colors, "Substituir", primary = true, onClick = onReplace)
            ActionButton(colors, "Inserir", primary = !canReplace, onClick = onInsert)
        }
    }
}
