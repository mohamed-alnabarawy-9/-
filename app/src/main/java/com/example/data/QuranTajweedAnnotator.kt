package com.example.data

import androidx.compose.ui.graphics.Color

enum class TajweedRuleType(
    val labelAr: String,
    val descriptionAr: String,
    val colorLightPaper: Color,
    val colorDarkPaper: Color
) {
    MADD_TABII(
        labelAr = "مد طبيعي",
        descriptionAr = "يُمد بمقدار حركتين عند الألف المفتوح ما قبلها أو الواو المضموم ما قبلها أو الياء المكسور ما قبلها، وكذلك الألف الخنجرية وصلة الصغرى.",
        colorLightPaper = Color(0xFF0E8A44),
        colorDarkPaper = Color(0xFF4ADE80)
    ),
    MADD_WAJIB(
        labelAr = "مد واجب",
        descriptionAr = "المد الواجب المتصل والمد الجائز المنفصل (٤ إلى ٥ حركات) عند اجتماع حرف المد وعلامة المد مع الهمز.",
        colorLightPaper = Color(0xFF0369A1),
        colorDarkPaper = Color(0xFF38BDF8)
    ),
    MADD_LAZIM(
        labelAr = "مد لازم",
        descriptionAr = "يُمد ٦ حركات لزوماً عند تلاقي حرف المد بسكون أصلي أو حرف مشدّد، أو في الحروف المقطّعة بأوائل السور.",
        colorLightPaper = Color(0xFFC26D05),
        colorDarkPaper = Color(0xFFFBBF24)
    ),
    GHUNNAH(
        labelAr = "غنة",
        descriptionAr = "صوت رنّان يخرج من الخيشوم بمقدار حركتين في النون والميم المشددتين، والإدغام بغنة، والإخفاء، والإقلاب.",
        colorLightPaper = Color(0xFF7B1FA2),
        colorDarkPaper = Color(0xFFD8B4FE)
    ),
    WAQF(
        labelAr = "وقف",
        descriptionAr = "علامات الوقف والوصل المعتمدة في مصحف المدينة المنورة لضبط مواضع الوقف اللازم والجائز والممنوع.",
        colorLightPaper = Color(0xFFC62828),
        colorDarkPaper = Color(0xFFF87171)
    )
}

data class TajweedSpan(
    val start: Int,
    val end: Int,
    val rule: TajweedRuleType
)

/**
 * Verified Uthmani Tajweed analyzer working directly over Madinah Uthmani Unicode text
 * without modifying a single character or diacritic of the Quranic text.
 */
object QuranTajweedAnnotator {

    private const val FATHATAN = '\u064B'
    private const val DAMMATAN = '\u064C'
    private const val KASRATAN = '\u064D'
    private const val FATHA = '\u064E'
    private const val DAMMA = '\u064F'
    private const val KASRA = '\u0650'
    private const val SHADDA = '\u0651'
    private const val SUKUN = '\u0652'
    private const val MADDAH = '\u0653'
    private const val HAMZA_ABOVE = '\u0654'
    private const val SUPERSCRIPT_ALEF = '\u0670'
    private const val ALEF_WASLA = '\u0671'
    private const val SMALL_HIGH_ZERO = '\u06DF'
    private const val SMALL_RECT_ZERO = '\u06E0'
    private const val SMALL_HIGH_MEEM = '\u06E2'
    private const val SMALL_WAW = '\u06E5'
    private const val SMALL_YEH = '\u06E6'
    private const val SMALL_LOW_MEEM = '\u06ED'

    private val WAQF_MARKS = setOf(
        '\u06D6', // ۖ
        '\u06D7', // ۗ
        '\u06D8', // ۘ
        '\u06D9', // ۙ
        '\u06DA', // ۚ
        '\u06DB', // ۛ
        '\u06DC', // ۜ
        '\u06E9'  // ۩
    )

    private val TANWEEN_MARKS = setOf(FATHATAN, DAMMATAN, KASRATAN)
    private val VOWEL_MARKS = setOf(FATHA, DAMMA, KASRA, FATHATAN, DAMMATAN, KASRATAN)
    private val MADD_LETTERS = setOf('ا', 'و', 'ى', 'ي', SUPERSCRIPT_ALEF, SMALL_WAW, SMALL_YEH)
    private val IDGHAM_GHUNNAH_LETTERS = setOf('ي', 'ن', 'م', 'و')
    private val IKHFA_LETTERS = setOf(
        'ت', 'ث', 'ج', 'د', 'ذ', 'ز', 'س', 'ش', 'ص', 'ض', 'ط', 'ظ', 'ف', 'ق', 'ك'
    )

    private data class Cluster(
        val start: Int,
        val end: Int,
        val base: Char,
        val marks: String
    ) {
        val isWhitespace: Boolean get() = base.isWhitespace()
        val isWaqf: Boolean get() = base in WAQF_MARKS
        val isOrnament: Boolean get() = base == '\u06DE'
        val hasShadda: Boolean get() = SHADDA in marks
        val hasSukun: Boolean get() = SUKUN in marks
        val hasMaddah: Boolean get() = MADDAH in marks
        val hasSuperscriptAlef: Boolean get() = SUPERSCRIPT_ALEF in marks
        val hasSilentZero: Boolean get() = SMALL_HIGH_ZERO in marks || SMALL_RECT_ZERO in marks
        val hasIqlabMeem: Boolean get() = SMALL_HIGH_MEEM in marks
        val hasAnyTanween: Boolean get() = marks.any { it in TANWEEN_MARKS }
        val hasAnyVowelOrSukun: Boolean get() = marks.any { it in VOWEL_MARKS || it == SUKUN || it == SHADDA }
        val hasFatha: Boolean get() = FATHA in marks
        val hasDamma: Boolean get() = DAMMA in marks
        val hasKasra: Boolean get() = KASRA in marks
    }

    private fun isCombiningMark(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x064B..0x065F) ||
            code == 0x0670 ||
            (code in 0x06DF..0x06E8) ||
            (code in 0x06EA..0x06ED)
    }

    private fun tokenizeClusters(text: String): List<Cluster> {
        val result = ArrayList<Cluster>(text.length / 2 + 4)
        var i = 0
        while (i < text.length) {
            val base = text[i]
            val start = i
            i++
            while (i < text.length && isCombiningMark(text[i])) {
                i++
            }
            result.add(
                Cluster(
                    start = start,
                    end = i,
                    base = base,
                    marks = if (i - start > 1) text.substring(start + 1, i) else ""
                )
            )
        }
        return result
    }

    private fun nextPronouncedLetter(clusters: List<Cluster>, fromIndex: Int): Cluster? {
        for (idx in (fromIndex + 1) until clusters.size) {
            val c = clusters[idx]
            if (c.isWhitespace || c.isOrnament) continue
            if (c.isWaqf) return null // Hard stop sign separates rules
            return c
        }
        return null
    }

    private fun previousPronouncedLetter(clusters: List<Cluster>, fromIndex: Int): Cluster? {
        for (idx in (fromIndex - 1) downTo 0) {
            val c = clusters[idx]
            if (c.isWhitespace || c.isWaqf || c.isOrnament) continue
            return c
        }
        return null
    }

    fun analyzeTajweedSpans(text: String): List<TajweedSpan> {
        if (text.isBlank()) return emptyList()
        val clusters = tokenizeClusters(text)
        val spans = ArrayList<TajweedSpan>()

        for (i in clusters.indices) {
            val cur = clusters[i]
            if (cur.isWhitespace || cur.isOrnament) continue

            // 1. Waqf & Sajdah symbols
            if (cur.isWaqf) {
                spans.add(TajweedSpan(cur.start, cur.end, TajweedRuleType.WAQF))
                continue
            }

            // 2. Madd Lazim vs Madd Wajib/Jaiz (explicit U+0653 Maddah on letter or superscript alif)
            if (cur.hasMaddah) {
                val next = nextPronouncedLetter(clusters, i)
                val isLazim = if (cur.base !in MADD_LETTERS && !cur.hasSuperscriptAlef) {
                    // Muqatta'at consonant carrying Maddah (e.g. الٓمٓ، كٓهيعٓصٓ، عٓسٓقٓ، نٓ)
                    true
                } else {
                    next != null && (next.hasShadda || next.hasSukun)
                }
                spans.add(
                    TajweedSpan(
                        cur.start,
                        cur.end,
                        if (isLazim) TajweedRuleType.MADD_LAZIM else TajweedRuleType.MADD_WAJIB
                    )
                )
                continue
            }

            // 3. Ghunnah rules:
            // 3a. Mushaddad Noon or Meem (نّ / مّ)
            if ((cur.base == 'ن' || cur.base == 'م') && cur.hasShadda) {
                spans.add(TajweedSpan(cur.start, cur.end, TajweedRuleType.GHUNNAH))
                continue
            }

            // 3b. Iqlab (small high meem ۢ)
            if (cur.hasIqlabMeem) {
                spans.add(TajweedSpan(cur.start, cur.end, TajweedRuleType.GHUNNAH))
                continue
            }

            // 3c. Bare Noon Sakinah (no vowel, no sukoon, no shadda) or Tanween before Idgham bi-Ghunnah / Ikhfa
            val isBareNoon = cur.base == 'ن' && !cur.hasAnyVowelOrSukun
            if (isBareNoon || cur.hasAnyTanween) {
                val next = nextPronouncedLetter(clusters, i)
                // In Uthmani, bare Alif Maksura (ى) after fathatan (هدىً) is a carrier; skip carrier to actual next letter
                val effectiveNext = if (cur.hasAnyTanween && next != null && (next.base == 'ا' || next.base == 'ى') && !next.hasAnyVowelOrSukun) {
                    val idxOfNext = clusters.indexOf(next)
                    if (idxOfNext >= 0) nextPronouncedLetter(clusters, idxOfNext) else next
                } else next

                if (effectiveNext != null &&
                    (effectiveNext.base in IDGHAM_GHUNNAH_LETTERS || effectiveNext.base in IKHFA_LETTERS)
                ) {
                    spans.add(TajweedSpan(cur.start, cur.end, TajweedRuleType.GHUNNAH))
                    continue
                }
            }

            // 3d. Bare Meem Sakinah (no vowel, no sukoon, no shadda) before Meem (Idgham Shafawi) or Beh (Ikhfa Shafawi)
            val isBareMeem = cur.base == 'م' && !cur.hasAnyVowelOrSukun
            if (isBareMeem) {
                val next = nextPronouncedLetter(clusters, i)
                if (next != null && (next.base == 'م' || next.base == 'ب')) {
                    spans.add(TajweedSpan(cur.start, cur.end, TajweedRuleType.GHUNNAH))
                    continue
                }
            }

            // 4. Madd Tabi'i (2 harakat):
            // 4a. Superscript Alef (ٰ) on a non-silent letter, or small Waw (ۥ) / small Yeh (ۦ) not followed by Hamza/Wasl
            val next = nextPronouncedLetter(clusters, i)
            val blockedByWasl = next != null && next.base == ALEF_WASLA
            if (cur.hasSuperscriptAlef && !cur.hasSilentZero && !blockedByWasl) {
                spans.add(TajweedSpan(cur.start, cur.end, TajweedRuleType.MADD_TABII))
                continue
            }

            if ((cur.base == SMALL_WAW || cur.base == SMALL_YEH || cur.base == SUPERSCRIPT_ALEF) &&
                !cur.hasSilentZero && !blockedByWasl
            ) {
                spans.add(TajweedSpan(cur.start, cur.end, TajweedRuleType.MADD_TABII))
                continue
            }

            // 4b. Plain Alif (ا) or bare Alif Maksura (ى) preceded by Fatha (َ)
            if ((cur.base == 'ا' || cur.base == 'ى') &&
                !cur.hasAnyVowelOrSukun &&
                !cur.hasSilentZero &&
                !blockedByWasl
            ) {
                val prev = previousPronouncedLetter(clusters, i)
                if (prev != null && prev.hasFatha) {
                    val spanStart = if (cur.base == 'ا' && prev.base == 'ل' && prev.end == cur.start) {
                        prev.start
                    } else {
                        cur.start
                    }
                    spans.add(TajweedSpan(spanStart, cur.end, TajweedRuleType.MADD_TABII))
                    continue
                }
            }

            // 4c. Bare Waw (و) preceded by Damma (ُ) (excludes Waw Lin preceded by Fatha)
            if (cur.base == 'و' && !cur.hasAnyVowelOrSukun && !cur.hasSilentZero && !blockedByWasl) {
                val prev = previousPronouncedLetter(clusters, i)
                if (prev != null && prev.hasDamma) {
                    spans.add(TajweedSpan(cur.start, cur.end, TajweedRuleType.MADD_TABII))
                    continue
                }
            }

            // 4d. Bare Yeh (ي / ى) preceded by Kasra (ِ) (excludes Yeh Lin preceded by Fatha)
            if ((cur.base == 'ي' || cur.base == 'ى') && !cur.hasAnyVowelOrSukun && !cur.hasSilentZero && !blockedByWasl) {
                val prev = previousPronouncedLetter(clusters, i)
                if (prev != null && prev.hasKasra) {
                    spans.add(TajweedSpan(cur.start, cur.end, TajweedRuleType.MADD_TABII))
                    continue
                }
            }
        }

        return spans
    }

    fun toArabicIndicDigits(number: Int): String {
        val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return number.toString().map { ch ->
            if (ch in '0'..'9') digits[ch - '0'] else ch
        }.joinToString("")
    }
}
