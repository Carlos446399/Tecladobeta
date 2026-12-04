package com.example.keyboard.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Quickreply
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiTool
import com.example.keyboard.reader.FloatingReaderPreferences
import com.example.keyboard.model.KeyboardLanguage
import com.example.keyboard.model.KeyboardThemeColors

@Composable
fun SuggestionBar(
    suggestions: List<String>,
    quickPhrases: List<String> = emptyList(),
    quickPhraseCategoryBadge: String = "Geral",
    isQuickPhrasesMode: Boolean = false,
    inferredToneLabel: String? = null,
    isVoiceRecording: Boolean = false,
    currentLanguage: KeyboardLanguage,
    colors: KeyboardThemeColors,
    isSecureFieldActive: Boolean = false,
    isIncognitoActive: Boolean = false,
    onSuggestionClick: (String) -> Unit,
    onQuickPhraseClick: (String) -> Unit = {},
    onToggleQuickPhrases: () -> Unit = {},
    onToggleIncognito: () -> Unit = {},
    onToggleVoiceInput: () -> Unit = {},
    onLanguageToggle: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenTranslate: () -> Unit = {},
    onOpenAi: () -> Unit = {},
    onAiTool: (AiTool) -> Unit = {},
    onOpenOcr: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onToggleFloatingReader: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val phrasesScrollState = rememberScrollState()
    val toolsScrollState = rememberScrollState()
    val appsScrollState = rememberScrollState()
    var isShieldToolsOpen by remember { mutableStateOf(false) }
    var isFloatingReaderEnabled by remember(context) {
        mutableStateOf(FloatingReaderPreferences.isEnabled(context))
    }

    val infiniteTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isVoiceRecording) 1.25f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micPulseScale"
    )

    Column(modifier = modifier.fillMaxWidth().background(colors.suggestionBackground)) {
    // Barra de aplicativos do teclado (sempre visível)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp),
        contentAlignment = Alignment.CenterStart
    ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(appsScrollState)
                .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    BarTool(Icons.Default.AutoAwesome, "Agente IA", colors.accentKeyBackground, "bar_tool_ai", onOpenAi)
                    BarTool(Icons.Default.Translate, "Tradução", colors.keyTextColor, "bar_tool_translate", onOpenTranslate)
                    BarTool(Icons.Default.Assignment, "Área de Transferência", colors.keyTextColor, "bar_tool_clipboard", onOpenClipboard)
                    BarTool(Icons.Default.Quickreply, "Frases Rápidas", colors.keyTextColor, "bar_tool_quick_phrases", onToggleQuickPhrases)
                    BarTool(Icons.Default.DocumentScanner, "Scanner OCR", colors.keyTextColor, "bar_tool_ocr", onOpenOcr)
                    BarTool(
                        if (isIncognitoActive) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        "Modo Incógnito", colors.keyTextColor, "bar_tool_incognito", onToggleIncognito
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isFloatingReaderEnabled) colors.accentKeyBackground.copy(alpha = 0.2f) else colors.actionKeyBackground)
                            .clickable {
                                val nextEnabled = !isFloatingReaderEnabled
                                isFloatingReaderEnabled = nextEnabled
                                onToggleFloatingReader(nextEnabled)
                            }
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                            .testTag("bar_tool_floating_reader"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isFloatingReaderEnabled) "Bolha ON" else "Bolha OFF",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFloatingReaderEnabled) colors.accentKeyBackground else colors.keyTextColor
                        )
                    }
                    BarTool(Icons.Default.Settings, "Configurações", colors.keyTextColor, "bar_tool_settings", onOpenSettings)
                }
    }
    HorizontalDivider(color = colors.dividerColor, thickness = 0.5.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isShieldToolsOpen,
            modifier = Modifier.fillMaxWidth().padding(end = 38.dp),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "shieldDrawerTransition"
        ) { toolsOpen ->
            if (toolsOpen) {
                // ESCUDO: cada função de IA é um botão independente
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(toolsScrollState),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.accentKeyBackground.copy(alpha = 0.2f))
                            .border(1.dp, colors.accentKeyBackground, RoundedCornerShape(8.dp))
                            .clickable { isShieldToolsOpen = false }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("shield_drawer_header"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = colors.accentKeyBackground,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "IA",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.accentKeyBackground
                            )
                        }
                    }

                    AiTool.entries.forEach { tool ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.keyBackground)
                                .border(0.5.dp, colors.dividerColor, RoundedCornerShape(8.dp))
                                .clickable {
                                    isShieldToolsOpen = false
                                    onAiTool(tool)
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("shield_ai_${tool.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${tool.emoji} ${tool.label}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.keyTextColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                // NORMAL SUGGESTIONS & PROMINENT SHIELD / VOICE BAR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Language Badge indicator
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.actionKeyBackground)
                            .clickable { onLanguageToggle() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("suggestion_lang_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentLanguage.shortLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentKeyBackground
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                            .width(1.dp),
                        color = colors.dividerColor
                    )

                    // Center area: Voice Recording Indicator OR Secure/Incognito OR Quick Phrases OR Suggestions
                    if (isVoiceRecording) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.accentKeyBackground.copy(alpha = 0.25f))
                                    .border(1.dp, colors.accentKeyBackground, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Ouvindo...",
                                        tint = colors.accentKeyBackground,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .scale(pulseScale)
                                    )
                                    Text(
                                        text = "Ouvindo voz...",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.keyTextColor
                                    )
                                }
                            }
                        }
                    } else if (isSecureFieldActive || isIncognitoActive) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isIncognitoActive) colors.accentKeyBackground.copy(alpha = 0.2f)
                                        else colors.actionKeyBackground.copy(alpha = 0.6f)
                                    )
                                    .clickable(enabled = isIncognitoActive) { onToggleIncognito() }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isIncognitoActive) Icons.Default.VisibilityOff else Icons.Default.Lock,
                                        contentDescription = if (isIncognitoActive) "Modo Incógnito Ativo" else "Modo Seguro",
                                        tint = colors.accentKeyBackground,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isIncognitoActive) "Incógnito ativo · toque p/ sair" else "Modo seguro ativo",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.keyTextColor
                                    )
                                }
                            }
                        }
                    } else if (isQuickPhrasesMode) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .horizontalScroll(phrasesScrollState),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.accentKeyBackground.copy(alpha = 0.2f))
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "⚡ $quickPhraseCategoryBadge",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentKeyBackground
                                )
                            }

                            if (inferredToneLabel != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.actionKeyBackground)
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                    Text(
                                        text = inferredToneLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.keySecondaryTextColor
                                    )
                                }
                            }

                            quickPhrases.forEach { phrase ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.keyBackground)
                                        .border(0.5.dp, colors.dividerColor, RoundedCornerShape(8.dp))
                                        .clickable { onQuickPhraseClick(phrase) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("quick_phrase_chip"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = phrase,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.keyTextColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                        // Spacious Suggestions List
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (suggestions.isEmpty()) {
                                Text(
                                    text = "…",
                                    color = colors.keySecondaryTextColor,
                                    fontSize = 14.sp
                                )
                            } else {
                                suggestions.take(3).forEachIndexed { index, suggestion ->
                                    val isCenterPrimary = index == (suggestions.size / 2).coerceAtMost(1)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .padding(horizontal = 2.dp, vertical = 4.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (isCenterPrimary && suggestions.size > 1)
                                                    colors.keyBackground
                                                else
                                                    androidx.compose.ui.graphics.Color.Transparent
                                            )
                                            .clickable { onSuggestionClick(suggestion) }
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = suggestion,
                                            fontSize = if (isCenterPrimary) 15.sp else 14.sp,
                                            fontWeight = if (isCenterPrimary) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCenterPrimary) colors.keyTextColor else colors.keySecondaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    if (index < suggestions.take(3).size - 1) {
                                        VerticalDivider(
                                            modifier = Modifier
                                                .padding(vertical = 10.dp)
                                                .width(1.dp),
                                            color = colors.dividerColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VerticalDivider(
                        modifier = Modifier
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                            .width(1.dp),
                        color = colors.dividerColor
                    )

                    // Microphone Voice Input Button
                    IconButton(
                        onClick = onToggleVoiceInput,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("suggestion_voice_btn")
                    ) {
                        Icon(
                            imageVector = if (isVoiceRecording) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "Digitação por Voz",
                            tint = if (isVoiceRecording) colors.accentKeyBackground else colors.keySecondaryTextColor,
                            modifier = Modifier
                                .size(18.dp)
                                .scale(if (isVoiceRecording) pulseScale else 1.0f)
                        )
                    }

                }
            }
        }

        // Fixed shield: tool icons slide in/out to its left without moving this control.
        IconButton(
            onClick = { isShieldToolsOpen = !isShieldToolsOpen },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(34.dp)
                .testTag("suggestion_shield_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = if (isShieldToolsOpen) "Recolher IA" else "Ferramentas de IA",
                tint = colors.accentKeyBackground,
                modifier = Modifier.size(19.dp)
            )
        }
    }
    }
}

@Composable
private fun BarTool(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: androidx.compose.ui.graphics.Color,
    tag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(34.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}
