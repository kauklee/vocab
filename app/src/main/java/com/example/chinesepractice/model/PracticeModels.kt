package com.example.chinesepractice.model

import kotlin.random.Random

/**
 * Practice mode supported by the app.
 */
enum class PracticeType(
    val displayName: String,
    val singularName: String,
    val requiredExtension: String,
    val acceptedExtensions: List<String>,
) {
    WORDS(
        displayName = "Words",
        singularName = "word",
        requiredExtension = ".words",
        acceptedExtensions = listOf(".words", ".csv"),
    ),
    SENTENCES(
        displayName = "Sentences",
        singularName = "sentence",
        requiredExtension = ".sentences",
        acceptedExtensions = listOf(".sentences", ".csv"),
    ),
    ;

    val acceptedExtensionsLabel: String
        get() = acceptedExtensions.joinToString(" / ")
}

/**
 * Order in which study items are presented during practice.
 */
enum class OrderMode(
    val title: String,
    val description: String,
) {
    FILE_ORDER(
        title = "Same order as in file",
        description = "Show items sequentially from top to bottom of the imported file",
    ),
    RANDOM(
        title = "Random order",
        description = "Shuffle items into a random sequence (supports Previous and Next)",
    ),
}

/**
 * Available Simplified Chinese fonts: the system default plus 5 widely used Chinese typefaces.
 */
enum class ChineseFont(
    val displayName: String,
    val chineseName: String,
    val styleDescription: String,
    val downloadUrl: String?,
    val cacheFileName: String?,
) {
    DEFAULT(
        displayName = "Default",
        chineseName = "系统默认",
        styleDescription = "System default Android Chinese font",
        downloadUrl = null,
        cacheFileName = null,
    ),
    NOTO_SANS_SC(
        displayName = "Noto Sans SC",
        chineseName = "思源黑体",
        styleDescription = "Clean modern sans-serif (Heiti)",
        downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/notosanssc/NotoSansSC%5Bwght%5D.ttf",
        cacheFileName = "NotoSansSC.ttf",
    ),
    NOTO_SERIF_SC(
        displayName = "Noto Serif SC",
        chineseName = "思源宋体",
        styleDescription = "Classic editorial serif (Songti)",
        downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/notoserifsc/NotoSerifSC%5Bwght%5D.ttf",
        cacheFileName = "NotoSerifSC.ttf",
    ),
    MA_SHAN_ZHENG(
        displayName = "Ma Shan Zheng",
        chineseName = "马善政毛笔体",
        styleDescription = "Expressive brush calligraphy",
        downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/mashanzheng/MaShanZheng-Regular.ttf",
        cacheFileName = "MaShanZheng-Regular.ttf",
    ),
    ZCOOL_XIAOWEI(
        displayName = "ZCOOL XiaoWei",
        chineseName = "站酷小薇体",
        styleDescription = "Elegant tapered semi-serif",
        downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/zcoolxiaowei/ZCOOLXiaoWei-Regular.ttf",
        cacheFileName = "ZCOOLXiaoWei-Regular.ttf",
    ),
    ZCOOL_KUAILE(
        displayName = "ZCOOL KuaiLe",
        chineseName = "站酷快乐体",
        styleDescription = "Playful rounded display style",
        downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/zcoolkuaile/ZCOOLKuaiLe-Regular.ttf",
        cacheFileName = "ZCOOLKuaiLe-Regular.ttf",
    ),
}

/**
 * A single Chinese vocabulary word or sentence imported from a file.
 */
data class StudyItem(
    val text: String,
    val pinyin: String? = null,
    val meaning: String? = null,
) {
    val hasHints: Boolean
        get() = !pinyin.isNullOrBlank() || !meaning.isNullOrBlank()
}

/**
 * An imported list of words or sentences along with its source file name.
 */
data class ImportedDeck(
    val fileName: String,
    val items: List<StudyItem>,
)

/**
 * Playback status for Google Translate TTS audio.
 */
sealed interface PlaybackState {
    data object Idle : PlaybackState
    data object Loading : PlaybackState
    data object Playing : PlaybackState
    data class Error(val message: String) : PlaybackState
}

/**
 * Builds the index sequence for presenting [items] according to [orderMode].
 */
fun buildPracticeSequence(
    itemCount: Int,
    orderMode: OrderMode,
    random: Random = Random.Default,
): List<Int> {
    if (itemCount <= 0) return emptyList()
    val indices = (0 until itemCount).toList()
    return when (orderMode) {
        OrderMode.FILE_ORDER -> indices
        OrderMode.RANDOM -> indices.shuffled(random)
    }
}
