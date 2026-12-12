package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserGender(val labelAr: String) {
    MALE("ذكر"),
    FEMALE("أنثى");

    companion object {
        fun fromRaw(raw: String?): UserGender =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class SavedCategory(val labelAr: String) {
    QURAN("القرآن الكريم"),
    DUA("الأدعية"),
    HADITH("الأحاديث"),
    DAILY_INFO("المعلومة اليومية"),
    CORRECTION("تصحيح المفاهيم"),
    SHEIKH("قسم الشيخ"),
    SCHEDULE("الجدول اليومي");

    companion object {
        fun fromRaw(raw: String?): SavedCategory =
            entries.firstOrNull { it.name == raw } ?: DAILY_INFO
    }
}

enum class HighlightColor(val labelAr: String) {
    NONE("بدون تمييز"),
    BLUE("خط أزرق"),
    GOLD("ذهبي ملكي"),
    GREEN("أخضر زمردي"),
    RUBY("ياقوتي داكن");

    companion object {
        fun fromRaw(raw: String?): HighlightColor =
            entries.firstOrNull { it.name == raw } ?: BLUE
    }
}

enum class QuranFontStyle(val labelAr: String) {
    AMIRI("الخط الأميري (مصحفي)"),
    NOTO_NASKH("خط النسخ الواضح"),
    TAJAWAL("خط تجوال الحديث");

    companion object {
        fun fromRaw(raw: String?): QuranFontStyle =
            entries.firstOrNull { it.name == raw } ?: AMIRI
    }
}

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: String = "local_user",
    val displayName: String = "",
    val gender: String = UserGender.MALE.name,
    val locationCity: String = "مكة المكرمة",
    val locationCountry: String = "المملكة العربية السعودية",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val notifyPrayer: Boolean = true,
    val notifyDailyInfo: Boolean = true,
    val notifyDhikr: Boolean = true,
    val ambientSoundEnabled: Boolean = false,
    val preferredReciterId: String = "minshawi",
    val preferredAdhanVoiceId: String = "makkah",
    val quranFontStyle: String = QuranFontStyle.AMIRI.name,
    val quranFontSizeSp: Long = 22L,
    val onboardingCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_items")
data class SavedItem(
    @PrimaryKey val id: String = "",
    val category: String = SavedCategory.DAILY_INFO.name,
    val title: String = "",
    val content: String = "",
    val reference: String = "",
    val highlightColor: String = HighlightColor.GOLD.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quran_bookmarks")
data class QuranBookmark(
    @PrimaryKey val id: String = "",
    val surahNumber: Long = 1L,
    val ayahNumber: Long = 1L,
    val surahName: String = "",
    val ayahText: String = "",
    val highlightColor: String = HighlightColor.BLUE.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_schedules")
data class DailySchedule(
    @PrimaryKey val id: String = "",
    val dateKey: String = "",
    val summary: String = "",
    val tasks: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CityLocation(
    val cityAr: String,
    val countryAr: String,
    val lat: Double,
    val lon: Double,
    val timezoneOffsetHours: Double
)

data class ReciterInfo(
    val id: String,
    val nameAr: String,
    val originAr: String,
    val styleAr: String,
    val everyAyahFolder: String
)

data class AdhanVoiceInfo(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val streamUrl: String
)

data class SurahMeta(
    val number: Int,
    val nameAr: String,
    val ayahCount: Int,
    val revelationTypeAr: String,
    val startPage: Int
)

data class QuranAyah(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val text: String,
    val page: Int
)

data class PrayerTimeEntry(
    val id: String,
    val nameAr: String,
    val timeFormatted: String,
    val hour: Int,
    val minute: Int,
    val isNext: Boolean,
    val rakaatInfo: String
)

data class ConceptCorrectionItem(
    val id: String,
    val commonMistake: String,
    val correctConcept: String,
    val evidence: String,
    val categoryAr: String
)

data class DailyFactItem(
    val id: String,
    val title: String,
    val explanation: String,
    val reward: String,
    val evidence: String
)

data class HadithEntry(
    val id: String,
    val categoryId: String,
    val text: String,
    val narrator: String,
    val grade: String,
    val rewardOrLesson: String,
    val briefExplanation: String
)

data class HadithCategory(
    val id: String,
    val titleAr: String,
    val subtitleAr: String
)

enum class VisualTafsirMode(val labelAr: String) {
    FULL_SURAH("تفسير مرئي للسورة كاملة"),
    SPECIFIC_AYAH("تفسير مرئي لآية معينة")
}

data class VisualTafsirScene(
    val sceneIndex: Int,
    val ayahRange: String,
    val ayahArabicText: String,
    val sceneTitle: String,
    val backdropMood: String,
    val visualMotif: String = "CREATION_COSMOS",
    val durationSeconds: Int = 12,
    val narrationScript: String = "",
    val prophetLightSymbolism: String,
    val elementLabels: List<String>,
    val characterDialogues: List<DialogueBubble>,
    val tafsirSummary: String
)

data class DialogueBubble(
    val speakerLabel: String,
    val line: String,
    val isPropheticLight: Boolean = false
)

data class DuaRecommendationResult(
    val situationSummary: String,
    val duas: List<RecommendedDua>,
    val askTimingPrompt: String
)

data class RecommendedDua(
    val title: String,
    val arabicText: String,
    val source: String,
    val virtue: String
)

data class DuaTimingGuidance(
    val bestTimes: List<String>,
    val etiquette: String,
    val encouragement: String
)

data class SheikhChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isOutOfScopeWarning: Boolean = false
)

enum class VoiceJudgingMode(val titleAr: String, val subtitleAr: String) {
    TAJWEED("التجويد", "أحكام النون والميم والمدود والقلقلة ومخارج الحروف"),
    TARTEEL("الترتيل", "التأني، وضوح الحروف، الوقف والابتداء، وتوازن النفس"),
    TAJWEED_AND_TARTEEL("التجويد والترتيل", "تحكيم شامل لأحكام التجويد وجمال الترتيل والوقف"),
    MAQAMAT("المقامات", "تحليل المقام الصوتي (البياتي، الرست، الحجاز، الصبا) وجودة الأداء")
}

data class RecitationMistake(
    val ayahNumber: Int,
    val expectedText: String,
    val userSaidText: String,
    val correctionNote: String
)

data class RecitationTestResult(
    val surahName: String,
    val ayahRangeLabel: String,
    val overallScore: Int,
    val gradeLabel: String,
    val transcribedRecitation: String,
    val correctCount: Int,
    val mistakesCount: Int,
    val mistakes: List<RecitationMistake>,
    val sheikhFeedback: String
)

data class VoiceQualityMistake(
    val locationInAyah: String,
    val ruleOrAspect: String,
    val issueDescription: String,
    val howToFix: String
)

data class VoiceQualityResult(
    val surahName: String,
    val ayahNumber: Int,
    val mode: VoiceJudgingMode,
    val overallScore: Int,
    val detectedMaqamOrStyle: String,
    val strengths: List<String>,
    val mistakes: List<VoiceQualityMistake>,
    val expertAdvice: String
)

data class CuratedDua(
    val id: String,
    val categoryAr: String,
    val title: String,
    val arabicText: String,
    val source: String,
    val virtue: String
)

data class SweetVoiceTrack(
    val id: String,
    val titleAr: String,
    val reciterName: String,
    val maqamAr: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val durationLabel: String
)

enum class AppSection(
    val route: String,
    val titleAr: String,
    val shortDescAr: String
) {
    QURAN("quran", "القرآن الكريم", "قراءة وتلاوة وتفسير صفحات المصحف بسهولة"),
    VISUAL_TAFSIR("visual_tafsir", "التفسير المرئي", "مشاهدة شرح مرئي للسور والآيات المختارة"),
    CONCEPT_CORRECTION("concept_correction", "تصحيح المفاهيم", "تصحيح العادات اليومية بدليلها الصحيح"),
    DAILY_INFO("daily_info", "المعلومات اليومية", "معلومات وأجور متجددة يومياً بدليلها"),
    SHEIKH("sheikh", "قسم الشيخ", "أسئلة وأجوبة شرعية مشروحة بوضوح"),
    HADITH("hadith", "قسم الأحاديث", "أحاديث نبوية مختارة ومسموعة مع شرحها"),
    DUA("dua", "الدعاء", "أدعية مناسبة لحاجتك وأوقاتها المستحبة"),
    DAILY_GROWTH("daily_growth", "الازدياد المعلوماتي", "تنظيم يومك ومواعيدك مع أوقات الصلاة"),
    PRAYERS("prayers", "قسم الصلوات", "مواقيت الصلاة والتنبيهات والأذكار وأحكامها"),
    VOICE_QUALITY("voice_quality", "الصوت العذب", "تلاوات هادئة وتحكيم التجويد والمقامات"),
    RECITATION_TEST("recitation_test", "التسميع للشيخ", "اختبر حفظك للقرآن مع تصحيح فوري دقيق"),
    SAVED("saved", "التقييم والحفظ", "تقييم الأصوات وخزانة المفضلة والمحفوظات")
}

