package com.example.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * De onde vem o texto que a ferramenta usa.
 * FIELD: texto selecionado (ou o campo todo).
 * CLIPBOARD: mensagem copiada (para responder).
 * PROMPT: o que o usuário digitou na caixa do painel de IA.
 */
enum class AiSource { FIELD, CLIPBOARD, PROMPT }

/** Cada recurso do agente é uma ferramenta separada, com instrução própria. */
enum class AiTool(
    val label: String,
    val emoji: String,
    val source: AiSource,
    val options: Int,
    val instruction: String
) {
    CORRIGIR("Corrigir", "✅", AiSource.FIELD, 1,
        "Corrija ortografia, acentuação, pontuação e gramática do texto. Mantenha o mesmo sentido, tom e idioma. Não acrescente nada."),
    FORMAL("Formal", "👔", AiSource.FIELD, 1,
        "Reescreva o texto em tom formal e educado, mantendo o sentido e o idioma."),
    AMIGAVEL("Amigável", "😊", AiSource.FIELD, 1,
        "Reescreva o texto em tom amigável, leve e simpático, mantendo o sentido e o idioma."),
    PROFISSIONAL("Profissional", "💼", AiSource.FIELD, 1,
        "Reescreva o texto em tom profissional, claro e objetivo, adequado para trabalho, mantendo o idioma."),
    CURTO("Encurtar", "✂️", AiSource.FIELD, 1,
        "Reescreva o texto de forma bem mais curta e direta, mantendo as informações importantes e o idioma."),
    EXPANDIR("Melhorar", "✨", AiSource.FIELD, 1,
        "Melhore o texto: deixe mais claro, completo e bem escrito, sem mudar a ideia e mantendo o idioma."),
    EMOJIS("Emojis", "🎉", AiSource.FIELD, 1,
        "Reescreva o mesmo texto acrescentando emojis adequados nos lugares certos. Não mude as palavras."),
    RESPONDER("Responder", "💬", AiSource.CLIPBOARD, 3,
        "O texto é uma mensagem que o usuário recebeu. Escreva respostas curtas e naturais que o usuário poderia enviar, no mesmo idioma da mensagem: uma positiva, uma neutra e uma negativa ou de recusa educada."),
    CRIAR("Criar texto", "📝", AiSource.PROMPT, 1,
        "O texto é um pedido do usuário. Escreva a mensagem, legenda, e-mail ou texto pedido, pronto para enviar, em português do Brasil (a menos que o pedido diga outro idioma)."),
    COMANDO("Comando", "🤖", AiSource.PROMPT, 1,
        ""), // instrução vem do usuário; aplicada ao texto do campo
    RESUMIR("Resumir", "📋", AiSource.CLIPBOARD, 1,
        "Resuma o texto em poucas frases simples, em português do Brasil."),
    INGLES("Inglês", "🇺🇸", AiSource.FIELD, 1,
        "Traduza o texto para inglês natural, como um nativo escreveria."),
    ESPANHOL("Espanhol", "🇪🇸", AiSource.FIELD, 1,
        "Traduza o texto para espanhol natural, como um nativo escreveria."),
    PORTUGUES("Português", "🇧🇷", AiSource.FIELD, 1,
        "Traduza o texto para português do Brasil natural.");
}

sealed class AiResult {
    data class Ok(val options: List<String>) : AiResult()
    data class Error(val message: String) : AiResult()
}

object AiAgent {
    private const val PREFS = "ai_agent"
    private const val KEY = "gemini_key"
    // "-latest" aponta sempre para o modelo grátis mais novo; se um falhar, tenta o próximo
    private val MODELS = listOf("gemini-flash-latest", "gemini-flash-lite-latest")
    private const val SEPARATOR = "<<<>>>"

    fun getKey(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "").orEmpty()

    fun setKey(context: Context, key: String?) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            if (key.isNullOrBlank()) remove(KEY) else putString(KEY, key.trim())
        }.apply()
    }

    fun looksLikeKey(text: String): Boolean = Regex("^[A-Za-z0-9_.\\-]{20,}$").matches(text.trim())

    private fun systemPrompt(tool: AiTool, userInstruction: String): String {
        val task = if (tool == AiTool.COMANDO)
            "Aplique ao texto o seguinte pedido do usuário: \"$userInstruction\". Se o texto estiver vazio, apenas atenda ao pedido."
        else tool.instruction
        val format = if (tool.options > 1)
            "Dê exatamente ${tool.options} opções diferentes, separadas por uma linha contendo apenas $SEPARATOR."
        else "Dê uma única versão."
        return """
            Você é o agente de escrita de um teclado de celular.
            Tarefa: $task
            $format
            Responda SOMENTE com o texto final, pronto para ser inserido no campo de digitação.
            Sem explicações, sem aspas em volta, sem títulos, sem markdown e sem asteriscos.
        """.trimIndent()
    }

    suspend fun run(context: Context, tool: AiTool, text: String, userInstruction: String = ""): AiResult =
        withContext(Dispatchers.IO) {
            val key = getKey(context)
            if (key.isBlank()) return@withContext AiResult.Error("Cole sua chave do Gemini primeiro.")

            val body = JSONObject().apply {
                put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt(tool, userInstruction)))))
                put("contents", JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", text.ifBlank { "(vazio)" })))
                }))
                put("generationConfig", JSONObject().put("temperature", if (tool.options > 1) 0.9 else 0.4))
            }.toString()

            var lastCode = 0
            var lastBody = ""
            for (model in MODELS) {
                val (code, response) = post(model, key, body)
                lastCode = code
                lastBody = response
                if (code == 200) {
                    val answer = parseText(response)
                    if (answer.isBlank()) return@withContext AiResult.Error("A IA não respondeu. Tente de novo.")
                    val options = answer.split(SEPARATOR).map { clean(it) }.filter { it.isNotBlank() }
                    return@withContext AiResult.Ok(options.take(tool.options.coerceAtLeast(1)))
                }
                if (code !in listOf(404, 429, 500, 503)) break
            }
            AiResult.Error(errorText(lastCode, lastBody))
        }

    private fun post(model: String, key: String, body: String): Pair<Int, String> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
                .openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("x-goog-api-key", key)
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code >= 400) conn.errorStream else conn.inputStream
            code to (stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: "")
        } catch (e: Exception) {
            0 to (e.message ?: "")
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseText(response: String): String = try {
        val parts = JSONObject(response).getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts")
        buildString {
            for (i in 0 until parts.length()) {
                val p = parts.getJSONObject(i)
                if (!p.optBoolean("thought", false)) append(p.optString("text"))
            }
        }.trim()
    } catch (_: Exception) { "" }

    private fun clean(s: String): String =
        s.replace(Regex("\\*\\*|__"), "").trim().removeSurrounding("\"").trim()

    private fun errorText(code: Int, raw: String): String = when {
        code == 0 -> "Sem conexão com a IA. Verifique a internet."
        raw.contains("API_KEY_INVALID") || raw.contains("API key not valid") -> "Chave inválida. Gere outra em aistudio.google.com/apikey."
        raw.contains("ACCESS_TOKEN_TYPE_UNSUPPORTED") -> "O Google recusou essa chave. Espere uns minutos ou crie outra no AI Studio."
        code == 401 || code == 403 -> "A chave não foi aceita (erro $code). Confira se copiou inteira."
        code == 429 -> "Limite grátis da IA atingido. Tente mais tarde."
        else -> "A IA teve um problema (erro $code). Tente de novo."
    }
}
