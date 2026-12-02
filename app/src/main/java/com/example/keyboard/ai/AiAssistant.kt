package com.example.keyboard.ai

import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend

/** Ações deliberadas que o agente pode executar sobre um texto confirmado pelo usuário. */
enum class AiAction(val label: String, val instruction: String) {
    CORRECT("Corrigir", "Corrija ortografia e gramática sem mudar o sentido nem o tom."),
    POLISH("Melhorar", "Reescreva para ficar mais claro, natural e bem organizado, preservando o sentido."),
    FORMAL("Formal", "Reescreva em tom profissional, educado e objetivo."),
    CASUAL("Casual", "Reescreva em tom natural, amigável e curto."),
    SHORTEN("Resumir", "Resuma mantendo apenas as informações essenciais."),
    TRANSLATE_EN("Inglês", "Traduza para inglês americano natural. Retorne somente a tradução."),
    TRANSLATE_PT("Português", "Traduza para português brasileiro natural. Retorne somente a tradução.")
}

data class AiRequest(
    val text: String,
    val action: AiAction,
    val language: String
)

class AiAssistant {
    private val model by lazy {
        Firebase.ai(
            backend = GenerativeBackend.googleAI(),
            useLimitedUseAppCheckTokens = true
        ).generativeModel(BuildConfig.AI_MODEL)
    }

    suspend fun transform(request: AiRequest): String {
        require(request.text.isNotBlank()) { "Digite ou selecione um texto primeiro." }
        require(request.text.length <= MAX_INPUT_CHARS) { "O texto é grande demais para esta ação." }

        val prompt = buildString {
            appendLine("Você é o assistente de escrita de um teclado Android.")
            appendLine("Responda em ${request.language}.")
            appendLine("Nunca invente informações, nunca explique o processo e retorne somente o texto final.")
            appendLine("Ação: ${request.action.instruction}")
            appendLine("Texto do usuário entre marcadores:")
            appendLine("<<<")
            appendLine(request.text)
            appendLine(">>>")
        }

        return model.generateContent(prompt).text?.trim().orEmpty().ifBlank {
            throw IllegalStateException("A IA não retornou um texto.")
        }
    }

    companion object {
        const val MAX_INPUT_CHARS = 4000
    }
}
