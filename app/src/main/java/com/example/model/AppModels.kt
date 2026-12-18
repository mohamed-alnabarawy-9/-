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

enum class VoiceGenderMode(val labelAr: String, val descriptionAr: String) {
    MALE("صوت رجولي", "نبرة رجولية وقورة للقراءة والشرح الصوتي"),
    FEMALE("صوت نسائي", "نبرة نسائية هادئة وواضحة للقراءة والشرح الصوتي");

    companion object {
        fun fromRaw(raw: String?): VoiceGenderMode =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class SavedCategory(val labelAr: String) {
    QURAN("القرآن الكريم"),
    DUA("الأدعية"),
    HADITH("الأحاديث"),
    DAILY_INFO("المعلومة اليومية"),
    CORRECTION("تصحيح المفاهيم"),
    SHEIKH("اسأل الشيخ"),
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

enum class QuranReadMode(val labelAr: String, val descriptionAr: String) {
    ORIGINAL_MUSHAF_PAGE(
        "صفحة المصحف الأصلية",
        "تنسيق ثابت مطابق لرقم الصفحة والجزء والحزب (لا يتغير فيه حجم الخط للحفاظ على رسم الصفحة)"
    ),
    FLEXIBLE_TEXT(
        "القراءة المرنة",
        "تكبير وتصغير الخط بحرية واختيار نوع الخط والتمرير المريح للعين"
    );

    companion object {
        fun fromRaw(raw: String?): QuranReadMode =
            entries.firstOrNull { it.name == raw } ?: FLEXIBLE_TEXT
    }
}

enum class PrayerCalcMethod(
    val labelAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null,
    val disclaimerAr: String
) {
    EGYPTIAN_SURVEY(
        "الهيئة المصرية العامة للمساحة",
        19.5,
        17.5,
        null,
        "حساب فلكي تقديري محلي وفق معايير الهيئة المصرية العامة للمساحة، وليس جدولاً رسمياً منشوراً مباشرة من الهيئة."
    ),
    UMM_AL_QURA(
        "تقويم أم القرى",
        18.5,
        0.0,
        90,
        "حساب فلكي تقديري محلي وفق معايير تقويم أم القرى (90 دقيقة بعد المغرب)."
    ),
    MUSLIM_WORLD_LEAGUE(
        "رابطة العالم الإسلامي",
        18.0,
        17.0,
        null,
        "حساب فلكي تقديري محلي وفق زوايا رابطة العالم الإسلامي."
    ),
    ISNA(
        "الجمعية الإسلامية بأمريكا الشمالية",
        15.0,
        15.0,
        null,
        "حساب فلكي تقديري محلي وفق معايير ISNA."
    );

    companion object {
        fun fromRaw(raw: String?): PrayerCalcMethod =
            entries.firstOrNull { it.name == raw } ?: EGYPTIAN_SURVEY
    }
}

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: String = "local_user",
    val displayName: String = "",
    val gender: String = UserGender.MALE.name,
    val locationCity: String = "القاهرة",
    val locationCountry: String = "جمهورية مصر العربية",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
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
    val updatedAt: Long = System.currentTimeMillis(),
    val locationTimeZoneId: String = "Africa/Cairo",
    val prayerCalcMethod: String = PrayerCalcMethod.EGYPTIAN_SURVEY.name,
    val prayerOffsetsCsv: String = "0,0,0,0,0,0",
    val signedInEmail: String = "",
    val signedInName: String = "",
    val quranReadMode: String = QuranReadMode.FLEXIBLE_TEXT.name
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
    val timezoneOffsetHours: Double,
    val governorateAr: String = "",
    val timeZoneId: String = ""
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
    val streamUrl: String,
    val attributionAr: String = ""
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
    val page: Int,
    val juz: Int = 1,
    val hizbQuarter: Int = 1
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
    val virtue: String,
    val duaMeaning: String = "",
    val relatedHadith: String = "",
    val hadithGrade: String = "",
    val relatedAyah: String = "",
    val disclaimerNote: String = ""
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
    val isOutOfScopeWarning: Boolean = false,
    val isLocalKnowledgeBase: Boolean = false,
    val sourceBadgeAr: String = ""
)

data class EncyclopediaArticle(
    val id: String,
    val pillarId: String,
    val pillarAr: String,
    val titleAr: String,
    val summaryAr: String,
    val bodyAr: String,
    val evidenceAr: String,
    val sourceAr: String,
    val fiqhDifferenceNoteAr: String = ""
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
    val virtue: String,
    val meaningAr: String = "",
    val relatedHadith: String = "",
    val hadithGrade: String = "",
    val relatedAyah: String = "",
    val keywords: List<String> = emptyList()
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

data class TafsirEntry(
    val surahNumber: Int,
    val ayahNumber: Int,
    val ayahText: String,
    val tafsirText: String,
    val sourceAr: String = "التفسير الميسّر — مجمع الملك فهد لطباعة المصحف الشريف"
)

enum class PrayerLessonGroup(val labelAr: String) {
    ALL("الكل"),
    CONDITIONS_WUDU("الشروط والوضوء"),
    PILLARS_WORDS("الأركان والأذكار"),
    CASES_MISTAKES("جماعة ومسافر ومريض وأخطاء")
}

data class PrayerLessonStep(
    val id: Int,
    val group: PrayerLessonGroup,
    val titleAr: String,
    val shortCueAr: String,
    val explanationAr: String,
    val exactAdhkarAr: List<String>,
    val checklistAr: List<String>,
    val fiqhNoteAr: String,
    val sourceAr: String,
    val illustrationKey: String,
    val spokenScriptAr: String,
    val imageCaptionAr: String = "",
    val commonMistakesAr: List<String> = emptyList()
)

data class OfflineSemanticSearchResult(
    val queryAr: String,
    val matchedTopicAr: String,
    val duas: List<CuratedDua>,
    val hadiths: List<HadithEntry>,
    val relatedAyahAr: String,
    val honestyNoteAr: String
)

enum class AiDeliveryMode(val labelAr: String) {
    READ("قراءة"),
    LISTEN("استماع")
}

enum class ObligatoryPrayerGuide(
    val id: String,
    val nameAr: String,
    val rakaatCount: Int,
    val rakaatSummaryAr: String
) {
    FAJR("fajr", "صلاة الفجر", 2, "ركعتان جهريتان (وقبلهما ركعتا الفجر سنة مؤكدة)"),
    DHUHR("dhuhr", "صلاة الظهر", 4, "أربع ركعات سرية بتشهد أوسط وتشهد أخير"),
    ASR("asr", "صلاة العصر", 4, "أربع ركعات سرية بتشهد أوسط وتشهد أخير"),
    MAGHRIB("maghrib", "صلاة المغرب", 3, "ثلاث ركعات (الأوليان جهريتان والثالثة سرية)"),
    ISHA("isha", "صلاة العشاء", 4, "أربع ركعات (الأوليان جهريتان والثالثة والرابعة سريتان)")
}

enum class AppSection(
    val route: String,
    val titleAr: String,
    val shortDescAr: String
) {
    LEARN_PRAYER("learn_prayer", "صلِّ صح", "تعلم الوضوء والصلاة والسنن خطوة بخطوة"),
    QURAN("quran", "القرآن الكريم", "قراءة وتلاوة وتفسير صفحات المصحف بسهولة"),
    VISUAL_TAFSIR("visual_tafsir", "التفسير المرئي", "التفسير الميسّر الموثق مع مشاهد توضيحية"),
    CONCEPT_CORRECTION("concept_correction", "تصحيح المفاهيم", "تصحيح العادات اليومية بدليلها الصحيح"),
    DAILY_INFO("daily_info", "المعلومات اليومية", "معلومات وأجور متجددة يومياً بدليلها"),
    SHEIKH("sheikh", "اسأل الشيخ", "أسئلة وأجوبة شرعية موثقة بالدليل"),
    HADITH("hadith", "قسم الأحاديث", "أحاديث نبوية صحيحة ومسموعة مع شرحها"),
    DUA("dua", "الدعاء", "أدعية مناسبة لحالتك وأوقاتها المستحبة"),
    DAILY_GROWTH("daily_growth", "الازدياد المعلوماتي", "تنظيم يومك ومواعيدك مع أوقات الصلاة"),
    PRAYERS("prayers", "قسم الصلوات", "مواقيت الصلاة والتنبيهات والأذان والأذكار"),
    VOICE_QUALITY("voice_quality", "التلاوة والتسميع", "تلاوات هادئة، تحكيم التجويد، وتسميع الحفظ"),
    RECITATION_TEST("recitation_test", "التلاوة والتسميع", "تسميع الحفظ وتحكيم التجويد في مكان واحد"),
    ENCYCLOPEDIA("encyclopedia", "الموسوعة الإسلامية", "مقالات ومراجع موثّقة في علوم الدين")
}


