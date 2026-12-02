package com.example.keyboard.data

import android.content.Context

/** Offline emoji catalogue derived from Unicode Emoji 18.0 emoji-test.txt. */
data class EmojiCategory(
    val id: String,
    val name: String,
    val icon: String,
    val emojis: List<String>
)

object EmojiData {
    private const val ASSET_NAME = "emoji-test-18.0.txt"
    private const val PREFS = "emoji_preferences"
    private const val RECENT_KEY = "recent_emojis"
    private const val FAVORITES_KEY = "favorite_emojis"
    private const val SEPARATOR = "\u0001"
    private const val MAX_RECENT = 48

    private val groupInfo = linkedMapOf(
        "Smileys & Emotion" to Triple("smileys", "Rostos", "😀"),
        "People & Body" to Triple("people", "Pessoas", "👋"),
        "Animals & Nature" to Triple("animals", "Animais", "🐶"),
        "Food & Drink" to Triple("food", "Comidas", "🍔"),
        "Travel & Places" to Triple("travel", "Viagem", "🚗"),
        "Activities" to Triple("activities", "Atividades", "⚽"),
        "Objects" to Triple("objects", "Objetos", "💡"),
        "Symbols" to Triple("symbols", "Símbolos", "❤️"),
        "Flags" to Triple("flags", "Bandeiras", "🏳️")
    )

    fun load(context: Context): List<EmojiCategory> {
        val base = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).useLines(::parseLines)
        return buildList {
            getRecent(context).takeIf { it.isNotEmpty() }?.let { add(EmojiCategory("recent", "Recentes", "🕘", it)) }
            getFavorites(context).takeIf { it.isNotEmpty() }?.let { add(EmojiCategory("favorites", "Favoritos", "⭐", it)) }
            addAll(base)
        }
    }

    fun search(context: Context, query: String): List<String> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return emptyList()
        return load(context).flatMap { it.emojis }.distinct().filter { emoji ->
            emoji.contains(normalized) || emoji.codePoints().anyMatch { it.toString(16).contains(normalized) }
        }
    }

    fun recordUse(context: Context, emoji: String) {
        val values = getRecent(context).filterNot { it == emoji }.toMutableList()
        values.add(0, emoji)
        save(context, RECENT_KEY, values.take(MAX_RECENT))
    }

    fun toggleFavorite(context: Context, emoji: String): Boolean {
        val values = getFavorites(context).toMutableList()
        val isNowFavorite = if (values.remove(emoji)) false else {
            values.add(0, emoji)
            true
        }
        save(context, FAVORITES_KEY, values)
        return isNowFavorite
    }

    fun getRecent(context: Context): List<String> = read(context, RECENT_KEY)

    fun getFavorites(context: Context): List<String> = read(context, FAVORITES_KEY)

    private fun read(context: Context, key: String): List<String> = context
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(key, "")
        .orEmpty()
        .split(SEPARATOR)
        .filter { it.isNotBlank() }

    private fun save(context: Context, key: String, values: List<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(key, values.distinct().joinToString(SEPARATOR))
            .apply()
    }

    internal fun parseLines(lines: Sequence<String>): List<EmojiCategory> {
        val grouped = linkedMapOf<String, LinkedHashSet<String>>()
        var group: String? = null
        for (line in lines) {
            if (line.startsWith("# group: ")) {
                group = line.substringAfter("# group: ").trim()
                continue
            }
            if (!line.contains("; fully-qualified")) continue
            val currentGroup = group ?: continue
            val emoji = line.substringAfter("#", "").trim().substringBefore(' ')
            if (emoji.isNotEmpty() && currentGroup in groupInfo) {
                grouped.getOrPut(currentGroup) { linkedSetOf() }.add(emoji)
            }
        }
        return groupInfo.mapNotNull { (sourceGroup, metadata) ->
            val emojis = grouped[sourceGroup].orEmpty().toList()
            if (emojis.isEmpty()) null else EmojiCategory(
                id = metadata.first,
                name = metadata.second,
                icon = metadata.third,
                emojis = emojis
            )
        }
    }
}
