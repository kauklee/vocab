package com.example.chinesepractice.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.chinesepractice.model.ChineseFont
import com.example.chinesepractice.model.ImportedDeck
import com.example.chinesepractice.model.OrderMode
import com.example.chinesepractice.model.PracticeType
import com.example.chinesepractice.model.StudyItem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists user settings and imported `.words` / `.sentences` decks locally.
 */
class PracticeRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadOrderMode(): OrderMode {
        val raw = prefs.getString(KEY_ORDER_MODE, null)
        return OrderMode.entries.firstOrNull { it.name == raw } ?: OrderMode.FILE_ORDER
    }

    fun saveOrderMode(orderMode: OrderMode) {
        prefs.edit().putString(KEY_ORDER_MODE, orderMode.name).apply()
    }

    fun loadSelectedPracticeType(): PracticeType {
        val raw = prefs.getString(KEY_PRACTICE_TYPE, null)
        return PracticeType.entries.firstOrNull { it.name == raw } ?: PracticeType.WORDS
    }

    fun saveSelectedPracticeType(type: PracticeType) {
        prefs.edit().putString(KEY_PRACTICE_TYPE, type.name).apply()
    }

    fun loadSelectedFont(): ChineseFont {
        val raw = prefs.getString(KEY_CHINESE_FONT, null)
        return ChineseFont.entries.firstOrNull { it.name == raw } ?: ChineseFont.DEFAULT
    }

    fun saveSelectedFont(font: ChineseFont) {
        prefs.edit().putString(KEY_CHINESE_FONT, font.name).apply()
    }

    fun loadDeck(type: PracticeType): ImportedDeck? {
        val rawJson = prefs.getString(deckKey(type), null) ?: return null
        return runCatching { decodeDeck(rawJson) }.getOrNull()
    }

    fun saveDeck(type: PracticeType, deck: ImportedDeck) {
        prefs.edit().putString(deckKey(type), encodeDeck(deck)).apply()
    }

    fun clearDeck(type: PracticeType) {
        prefs.edit().remove(deckKey(type)).apply()
    }

    /**
     * Reads, validates extension, parses, and saves a `.words` or `.sentences` file from [uri].
     */
    fun importFromUri(uri: Uri, type: PracticeType): Result<ImportedDeck> {
        val fileName = resolveDisplayName(uri)
            ?: return Result.failure(IllegalArgumentException("Unable to determine the selected file name."))

        if (!StudyFileParser.hasValidExtension(fileName, type)) {
            return Result.failure(
                IllegalArgumentException(
                    "Invalid file \"$fileName\". Please choose a file ending with ${type.acceptedExtensions.joinToString(" or ")}."
                )
            )
        }

        val content = runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IllegalStateException("Unable to open the selected file.")
        }.getOrElse { error ->
            return Result.failure(error)
        }

        return StudyFileParser.parse(content).map { items ->
            ImportedDeck(fileName = fileName, items = items).also { deck ->
                saveDeck(type, deck)
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        if (uri.scheme == "file") {
            return uri.lastPathSegment
        }
        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    return cursor.getString(index)
                }
            }
        }
        return uri.lastPathSegment
    }

    private fun deckKey(type: PracticeType): String = "deck_${type.name}"

    private fun encodeDeck(deck: ImportedDeck): String {
        val root = JSONObject()
        root.put("fileName", deck.fileName)
        val itemsArray = JSONArray()
        deck.items.forEach { item ->
            itemsArray.put(
                JSONObject().apply {
                    put("text", item.text)
                    item.pinyin?.let { put("pinyin", it) }
                    item.meaning?.let { put("meaning", it) }
                }
            )
        }
        root.put("items", itemsArray)
        return root.toString()
    }

    private fun decodeDeck(rawJson: String): ImportedDeck {
        val root = JSONObject(rawJson)
        val fileName = root.getString("fileName")
        val itemsArray = root.getJSONArray("items")
        val items = buildList(itemsArray.length()) {
            for (i in 0 until itemsArray.length()) {
                val obj = itemsArray.getJSONObject(i)
                add(
                    StudyItem(
                        text = obj.getString("text"),
                        pinyin = obj.optString("pinyin").takeIf { it.isNotEmpty() },
                        meaning = obj.optString("meaning").takeIf { it.isNotEmpty() },
                    )
                )
            }
        }
        return ImportedDeck(fileName = fileName, items = items)
    }

    companion object {
        private const val PREFS_NAME = "chinese_practice_prefs"
        private const val KEY_ORDER_MODE = "order_mode"
        private const val KEY_PRACTICE_TYPE = "practice_type"
        private const val KEY_CHINESE_FONT = "chinese_font"
    }
}
