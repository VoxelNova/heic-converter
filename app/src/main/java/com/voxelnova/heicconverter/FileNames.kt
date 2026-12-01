package com.voxelnova.heicconverter

/** Pure helpers, covered by unit tests. */
object FileNames {

    const val OUTPUT_FOLDER = "HEIC to JPG"

    private val illegal = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

    /** "IMG_1234.HEIC" -> "IMG_1234.jpg"; empty / weird names get a fallback. */
    fun toJpgName(original: String?, fallbackIndex: Int = 1): String {
        val trimmed = original?.trim().orEmpty()
        val base = trimmed.substringBeforeLast('.', trimmed)
            .replace(illegal, "_")
            .trim('.', ' ')
            .take(120)
        val safe = base.ifEmpty { "image_$fallbackIndex" }
        return "$safe.jpg"
    }

    fun clampQuality(value: Int): Int = value.coerceIn(MIN_QUALITY, MAX_QUALITY)

    /** Sample size so the decoded image stays under [maxPixels] (protects from OOM). */
    fun sampleSizeFor(width: Int, height: Int, maxPixels: Long = MAX_PIXELS): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        while ((width.toLong() / sample) * (height.toLong() / sample) > maxPixels) sample *= 2
        return sample
    }

    const val MIN_QUALITY = 50
    const val MAX_QUALITY = 100
    const val DEFAULT_QUALITY = 92
    const val MAX_PIXELS = 64_000_000L
}
