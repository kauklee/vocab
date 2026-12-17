package com.example.chinesepractice.data

import com.example.chinesepractice.model.PracticeType
import com.example.chinesepractice.model.StudyItem

/**
 * Validates and parses `.words`, `.sentences`, and `.csv` files.
 *
 * Supported line formats:
 * - Caret-dot separated (2 fields): `你好^.hello`
 * - Caret-dot separated (3 fields): `你好^.nǐ hǎo^.hello`
 * - Caret (`^`), pipe (`|`), or tab (`\t`) separated (2 or 3 fields)
 * - Plain text (1 field): `你好` or `今天天气很好。`
 *
 * Blank lines and `#` comment lines are ignored.
 */
object StudyFileParser {

    private val DELIMITERS = listOf("^.", "^", "|", "\t")

    /**
     * Checks whether [fileName] ends with an accepted extension for [practiceType]
     * (`.words`/`.csv` for words, `.sentences`/`.csv` for sentences).
     */
    fun hasValidExtension(fileName: String, practiceType: PracticeType): Boolean {
        val trimmed = fileName.trim()
        return practiceType.acceptedExtensions.any { ext ->
            trimmed.endsWith(ext, ignoreCase = true) && trimmed.length > ext.length
        }
    }

    /**
     * Parses raw text [content] into a non-empty list of [StudyItem]s, or returns failure.
     */
    fun parse(content: String): Result<List<StudyItem>> {
        val normalized = content.removePrefix("\uFEFF")
        val items = normalized
            .lineSequence()
            .mapIndexedNotNull { index, rawLine ->
                val line = if (index == 0) rawLine.removePrefix("\uFEFF").trim() else rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) {
                    null
                } else {
                    parseLine(line)
                }
            }
            .toList()

        return if (items.isEmpty()) {
            Result.failure(IllegalArgumentException("The selected file does not contain any entries."))
        } else {
            Result.success(items)
        }
    }

    private fun parseLine(line: String): StudyItem? {
        val delimiter = DELIMITERS.firstOrNull { it in line }
        val parts = (delimiter?.let { line.split(it) } ?: listOf(line))
            .map { it.trim() }

        val text = parts.getOrNull(0)?.takeIf { it.isNotEmpty() } ?: return null
        return when (parts.size) {
            1 -> StudyItem(text = text)
            2 -> StudyItem(
                text = text,
                meaning = parts[1].takeIf { it.isNotEmpty() },
            )
            else -> StudyItem(
                text = text,
                pinyin = parts[1].takeIf { it.isNotEmpty() },
                meaning = parts[2].takeIf { it.isNotEmpty() },
            )
        }
    }
}
