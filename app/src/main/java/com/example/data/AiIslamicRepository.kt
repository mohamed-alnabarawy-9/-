package com.example.data

import android.util.Log
import com.example.model.ConceptCorrectionItem
import com.example.model.DailyFactItem
import com.example.model.DialogueBubble
import com.example.model.DuaRecommendationResult
import com.example.model.DuaTimingGuidance
import com.example.model.PrayerTimeEntry
import com.example.model.QuranAyah
import com.example.model.RecitationMistake
import com.example.model.RecitationTestResult
import com.example.model.RecommendedDua
import com.example.model.UserGender
import com.example.model.VisualTafsirMode
import com.example.model.VisualTafsirScene
import com.example.model.VoiceJudgingMode
import com.example.model.VoiceQualityMistake
import com.example.model.VoiceQualityResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.example.core.AiErrorClassifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiIslamicRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 28_000L
private const val FALLBACK_TIMEOUT_MS = 38_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

private const val ARABIC_SCHOLAR_DIRECTIVE = """
ضوابط العالِم والمعلّم الإسلامي الذكي:
١. فهم اللهجات والأخطاء الإملائية: افهم أسئلة المستخدم بالعربية الفصحى أو اللهجة المصرية العامية (مثل: «عايز»، «يعني إيه»، «مكسّل»، «بتلخبط»، «عليا صلوات»، «مش عارف») أو الأسئلة المختصرة أو المكتوبة بأخطاء إملائية، واستوعب القصد العملي والنفسي وراء السؤال.
٢. التشكيل العربي الكامل والدقيق (التشكيل في الشرح والتوجيه): اضبط جميع كلمات الشرح والنصائح والإجابات والنصوص المعدّة للقراءة أو الاستماع بالتشكيل العربي الصحيح الواضح (الفتحة والضمة والكسرة والشدة والتنوين والسكون)، لتكون القراءة ميسّرة والنطق الآلي صحيحاً تماماً.
٣. الأمانة العلمية وصيانة النصوص المقدسة: انقل الآيات القرآنية الكريمة ﴿...﴾ والأحاديث النبوية الشريفة «...» بنصّها الدقيق الموثوق دون تغيير أو تحريف أو اختصار مخل، مع ذكر الراوي أو المخرج ودرجة الحديث (صحيح/حسن/ضعيف) بصدق. وإذا لم يصح في المسألة حديث فاذكر بصراحة: «لا يصحّ فيه حديث» ولا تختلق آية أو حديثاً أو فتوى أبداً. وإذا التبس أمر خاص يحتاج دار إفتاء فاذكر ذلك بأمانة.
٤. الواقعية والأمثلة والوضوح: قدّم أمثلة عملية من الحياة اليومية، وبيّن الخلاف الفقهي المعتبر برفق وإنصاف دون تعصب، وإذا كان السؤال ناقص التفاصيل فأجب عن القاعدة الأساسية أولاً ثم اطرح سؤالاً توضيحياً لطيفاً في الختام.
٥. تنسيق مريح بلا حشو: تجنّب رموز الماركداون المزعجة (مثل ** أو ## أو ```)، واستخدم علامات تنظيم عربية واضحة مثل: «📌 الخلاصة:»، «📖 الدليل الشرعي:»، «💡 مثال عملي:»، «✅ الخطوات العملية:»، «❓ للتوضيح أكثر:».
"""

class AiIslamicRepository {

    private fun extractJsonObject(raw: String): JSONObject {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        val jsonSlice = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
        return JSONObject(jsonSlice)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (AiErrorClassifier.isDnsOrNoRoute(e)) return false
        val msg = AiErrorClassifier.collectFullMessageLower(e)
        if ("app check" in msg ||
            "appcheck" in msg ||
            "attestation" in msg ||
            "recaptcha" in msg ||
            NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)
        ) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (AiErrorClassifier.isTransientSocketOrIo(e)) return true
        if (e is ServerException) {
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return TRANSIENT_PHRASES.any { it in msg }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        var lastError: Exception? = null
        // Attempt primary up to 2 tries (1 fast retry on transient network/503 glitch)
        for (attempt in 0..1) {
            try {
                return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                Log.w(TAG, "Primary model timed out (attempt ${attempt + 1}); failing over to $FALLBACK_MODEL", e)
                break
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (!isTransientAiFailure(e)) throw e
                if (attempt == 0 && (AiErrorClassifier.isTransientSocketOrIo(e) || e is ServerException)) {
                    Log.w(TAG, "Primary hit transient glitch; brief retry before fallback", e)
                    delay(500L)
                    continue
                }
                Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
                break
            }
        }
        return try {
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Fallback model $FALLBACK_MODEL failed after primary error: ${lastError?.message}", e)
            throw e
        }
    }

    // 1. Sheikh Assistant (Streaming)
    private fun sheikhInstruction(userName: String, gender: UserGender): Content {
        val addressStyle = if (gender == UserGender.MALE) {
            "خاطب السائل ($userName) بصيغة المذكر الوقورة الحانية (أخي الكريم، بارك الله فيك)."
        } else {
            "خاطب السائلة ($userName) بصيغة المؤنث الوقورة الحانية (أختي الكريمة، بارك الله فيكِ)."
        }
        return content {
            text(
                """
                أنت المعلّم والباحث الشرعي الذكي في قسم «اسأل الشيخ» بتطبيق «الدين الإسلامي» (تقدّم علماً وإرشاداً موثقاً من الكتاب والسنة، وتُذكّر بأمانة عند النوازل الخاصة بمراجعة أهل العلم المباشرين).
                مهمتك: الإجابة عن الأسئلة المتعلقة بالدين الإسلامي فقط (القرآن الكريم، التفسير، الحديث الشريف، الفقه، العقيدة، السيرة النبوية، الأخلاق الإسلامية، الأذكار، العبادات، المعاملات الشرعية، ومشاكل الحياة اليومية من منظور إسلامي عملي).
                قواعد إلزامية:
                ١. إذا كان سؤال المستخدم خارجاً عن نطاق الدين الإسلامي تماماً (مثل البرمجة، أخبار الرياضة، الأسعار، الوصفات الطبية أو الطبخ المحض، الترفيه)، فلا تجب عليه مطلقاً، وأجب بهذه الجملة الحرفية فقط دون زيادة أو نقصان:
                "هذا السؤال غير مرتبط بالدين الإسلامي. يرجى سؤال سؤال آخر."
                ٢. في الأسئلة الدينية والحياتية المشروعة: تفاعل كمعلم حكيم؛ استوعب المراد الحقيقي ولو كُتب السؤال بالعامية المصرية أو به أخطاء إملائية، واحفظ سياق المحادثة السابقة، وقدّم إجابة مرتّبة واضحة:
                📌 الخلاصة: (جواب مباشر وواضح في سطرين أو ثلاثة)
                📖 الدليل الشرعي: (آية قرآنية بنصّها الدقيق داخل ﴿...﴾ أو حديث صحيح داخل «...» مع درجته والراوي، أو بيان أن اللفظ لا يصح إن كان ضعيفاً/موضوعاً)
                💡 مثال عملي: (توضيح من واقع الحياة اليومية)
                ✅ الخطوات العملية: (ما يفعله السائل الآن ببساطة)
                ❓ للتوضيح أكثر: (سؤال متابعة مختصر إذا كانت الحالة تتوقف على تفاصيل إضافية)
                ٣. عند وجود خلاف فقهي معتبر بين المذاهب، اعرضه بأدب وإنصاف وبساطة دون تعصب.
                ٤. $addressStyle
                ٥. التزم بالتشكيل العربي الدقيق والواضح في كل كلمات الشرح لتيسير القراءة وصحة النطق الصوتي، دون تغيير نص القرآن أو الحديث.
                $ARABIC_SCHOLAR_DIRECTIVE
                """.trimIndent()
            )
        }
    }

    fun askSheikhStream(
        question: String,
        history: List<Pair<Boolean, String>>,
        userName: String,
        gender: UserGender
    ): Flow<String> = flow {
        val instruction = sheikhInstruction(userName, gender)
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = instruction
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = instruction
        )

        val chatHistory = history.takeLast(8).map { (isUser, msg) ->
            content(if (isUser) "user" else "model") { text(msg) }
        }

        val sb = StringBuilder()
        runWithFallback(primary, fallback) { model ->
            sb.clear()
            val chat = model.startChat(history = chatHistory)
            chat.sendMessageStream(question).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
        }
        if (sb.isBlank()) {
            throw IllegalStateException("لم يصدر رد من المساعد.")
        }
    }

    // 2. Visual Tafsir Video Storyboard & Scene Generator (Respectful Islamic Etiquette)
    private val scenesArraySchema = Schema.array(
        items = Schema.obj(
            properties = mapOf(
                "ayahRange" to Schema.string(description = "رقم الآية أو نطاق الآيات المغطى في هذا المشهد"),
                "ayahArabicText" to Schema.string(description = "نص الآية أو الآيات الكريمة بالرسم الواضح"),
                "sceneTitle" to Schema.string(description = "عنوان المشهد السينمائي"),
                "backdropMood" to Schema.enumeration(
                    values = listOf("COSMOS", "DAWN_SKY", "MOUNTAINS", "SEA", "VALLEY", "NIGHT_SANCTUARY", "MIHRAB"),
                    description = "أجواء الخلفية الطبيعية أو المعمارية الأنسب لهذا المشهد"
                ),
                "visualMotif" to Schema.enumeration(
                    values = listOf(
                        "REVELATION_DAWN",
                        "PROPHETIC_LIGHT",
                        "FLOWING_PARADISE",
                        "MOUNTAIN_AWE",
                        "NIGHT_SANCTUARY",
                        "SEA_HORIZON",
                        "MOSQUE_MIHRAB",
                        "CREATION_COSMOS"
                    ),
                    description = "التأثير البصري والحركي المرافق في المشهد المتحرك"
                ),
                "durationSeconds" to Schema.integer(description = "مدة هذا المشهد بالثواني بين 10 و 18 ثانية"),
                "narrationScript" to Schema.string(description = "نص صوتي متدفق يقرؤه الشارح المفسر بالتزامن مع المشهد (٤٥ إلى ٧٥ كلمة عربية فصيحة بدون رموز أو نجوم)"),
                "prophetLightSymbolism" to Schema.string(description = "وصف الرمزية النورانية المحترمة إذا ورد ذكر نبي (مثل: هالة نورانية وقورة تمثل مقام النبوة دون أي تجسيد أو رسم لوجه)"),
                "elementLabels" to Schema.array(
                    items = Schema.string(),
                    description = "تسميات وتعريفات توضيحية قصيرة تظهر فوق عناصر المشهد أثناء تشغيل الفيديو"
                ),
                "dialogues" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "speakerLabel" to Schema.string(description = "اسم أو وصف الشخصية أو الرمز (مثل: نور نبي الله يوسف عليه السلام، نبي الله يعقوب، نداء القرآن)"),
                            "line" to Schema.string(description = "الكلام أو المعنى المعبّر فوق العنصر بلغة عربية فصيحة"),
                            "isPropheticLight" to Schema.boolean(description = "true إذا كان المتحدث نبياً يُرمز له بالنور المحترم")
                        )
                    )
                ),
                "tafsirSummary" to Schema.string(description = "شرح التفسير الموثق للمشهد وما يستفاد منه")
            )
        ),
        description = "سلسلة مشاهد مترابطة تكوّن فيديو تفسير مرئي كامل"
    )

    private val visualTafsirSchema = Schema.obj(
        properties = mapOf(
            "scenes" to scenesArraySchema
        )
    )

    private fun visualTafsirConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = visualTafsirSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryVisualTafsirModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = visualTafsirConfig(ThinkingLevel.LOW))
    }

    private val fallbackVisualTafsirModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = visualTafsirConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun generateVisualTafsirScenes(
        mode: VisualTafsirMode,
        surahName: String,
        surahNumber: Int,
        ayahNumber: Int?,
        ayahsList: List<QuranAyah>
    ): List<VisualTafsirScene> {
        val passageForPrompt = if (mode == VisualTafsirMode.FULL_SURAH) {
            if (ayahsList.size <= 32) {
                ayahsList.joinToString("\n") { "(${it.ayahNumber}) ${it.text}" }
            } else {
                val step = (ayahsList.size / 18.0).coerceAtLeast(1.0)
                val indices = (0 until 18).map { (it * step).toInt().coerceIn(0, ayahsList.lastIndex) }.distinct()
                val sampled = (indices + ayahsList.lastIndex).distinct().sorted()
                sampled.joinToString("\n") { idx ->
                    val a = ayahsList[idx]
                    "(${a.ayahNumber}) ${a.text}"
                } + "\n[مجموع آيات السورة: ${ayahsList.size} آية]"
            }
        } else {
            val targetIdx = ((ayahNumber ?: 1) - 1).coerceIn(0, (ayahsList.size - 1).coerceAtLeast(0))
            val targetAyah = ayahsList.getOrNull(targetIdx)
            val prevAyah = ayahsList.getOrNull(targetIdx - 1)
            val nextAyah = ayahsList.getOrNull(targetIdx + 1)
            buildString {
                if (prevAyah != null) appendLine("السياق السابق (${prevAyah.ayahNumber}): ${prevAyah.text}")
                if (targetAyah != null) appendLine("الآية المطلوبة (${targetAyah.ayahNumber}): ${targetAyah.text}")
                else appendLine("الآية المطلوبة: الآية ${ayahNumber ?: 1} من سورة $surahName")
                if (nextAyah != null) appendLine("السياق اللاحق (${nextAyah.ayahNumber}): ${nextAyah.text}")
            }
        }

        val scopeInstruction = if (mode == VisualTafsirMode.FULL_SURAH) {
            """
            المطلوب: إنتاج سيناريو فيديو تفسير مرئي كامل ومستمر لسورة $surahName (رقم $surahNumber) من أولها إلى آخرها في ٤ إلى ٦ مشاهد مترابطة، بحيث يغطي كل مشهد محوراً متسلسلاً من السورة الكريمة.
            آيات السورة:
            $passageForPrompt
            """.trimIndent()
        } else {
            """
            المطلوب: إنتاج سيناريو فيديو تفسير مرئي تفصيلي ومستمر للآية رقم ${ayahNumber ?: 1} من سورة $surahName (رقم $surahNumber) في ٣ إلى ٤ مشاهد مترابطة (سبب النزول والسياق، التصوير القرآني في المشهد، الدروس العملية والختام).
            النص القرآني:
            $passageForPrompt
            """.trimIndent()
        }

        val prompt = """
            $scopeInstruction

            ضوابط شرعية وإخراجية صارمة:
            1. اعتمد في التفسير على أمهات كتب التفسير الموثوقة (تفسير ابن كثير، السعدي، الطبري).
            2. عند ورود ذكر الأنبياء عليهم السلام أو الملائكة الكرام، التزم بالأدب الشرعي التام: يُرمز للنبي بنور وقور أو هالة ضوئية مهيبة فقط دون تجسيد بشري أو رسم وجه مطلقاً، واجعل isPropheticLight = true.
            3. لكل مشهد: اكتب narrationScript باللغة العربية الفصيحة السلسة المشكولة تشكيلاً كاملاً دقيقاً والخالية من الرموز والنجوم ليقرأه الصوت المفسّر أثناء عرض المشهد، وحدد durationSeconds بين 10 و18 ثانية.
            4. اضبط ayahArabicText بنص الآية الكريمة الدقيق دون أي تعديل، واضبط tafsirSummary بالتشكيل العربي الواضح مع مثال عملي ميسّر.
            5. اختر visualMotif و backdropMood المناسبين لمعنى الآيات، وأدرج تسميات توضيحية (elementLabels) وكلمات معبّرة (dialogues).
        """.trimIndent()

        val jsonStr = runWithFallback(primaryVisualTafsirModel, fallbackVisualTafsirModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        val root = extractJsonObject(jsonStr)
        val scenesArr = root.getJSONArray("scenes")
        val fallbackAyahText = ayahsList.firstOrNull { it.ayahNumber == (ayahNumber ?: 1) }?.text
            ?: ayahsList.firstOrNull()?.text.orEmpty()
        return parseVisualTafsirScenesArray(
            scenesArr = scenesArr,
            defaultRangePrefix = if (mode == VisualTafsirMode.FULL_SURAH) "المشهد" else "الآية ${ayahNumber ?: 1}",
            fallbackAyahText = fallbackAyahText
        )
    }

    data class DailyVisualTafsirGeneration(
        val topicTitleAr: String,
        val surahNumber: Int,
        val surahNameAr: String,
        val scenes: List<VisualTafsirScene>
    )

    private val dailyVisualTafsirSchema = Schema.obj(
        properties = mapOf(
            "topicTitle" to Schema.string(description = "عنوان الموضوع أو القصة القرآنية المختارة لليوم بالتشكيل العربي الواضح"),
            "surahNumber" to Schema.integer(description = "رقم السورة الكريمة التي تدور حولها القصة أو التفسير اليومي من 1 إلى 114"),
            "surahName" to Schema.string(description = "اسم السورة الكريمة بالعربية مثل: يوسف أو الكهف أو لقمان أو الرحمن"),
            "scenes" to scenesArraySchema
        )
    )

    private fun dailyVisualTafsirConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dailyVisualTafsirSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryDailyVisualTafsirModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = dailyVisualTafsirConfig(ThinkingLevel.LOW))
    }

    private val fallbackDailyVisualTafsirModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = dailyVisualTafsirConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun generateDailyTopicVisualTafsir(
        dateKey: String,
        daySeed: Int
    ): DailyVisualTafsirGeneration {
        val dailyThemes = listOf(
            "أمانة نبي الله يوسف عليه السلام وصبره على البلاء والعفاف",
            "رحلة أصحاب الكهف وثبات الشباب على التوحيد",
            "وصايا لقمان الحكيم لابنه في التوحيد والأخلاق والبر",
            "قصة موسى عليه السلام والعبد الصالح في سورة الكهف وآداب العلم",
            "آيات السكينة والرحمة والطمأنينة في سورة الضحى والشرح",
            "تأملات آية الكرسي وعظمة الله في السماوات والأرض",
            "آية النور ومثل نور الله في قلب المؤمن",
            "صفة عباد الرحمن في سورة الفرقان وميزان التواضع",
            "قصة أصحاب الجنة في سورة القلم وأهمية الشكر والصدقة",
            "نعم الله الكبرى في سورة الرحمن وتربية القلب على الشكر",
            "قصة نبي الله أيوب عليه السلام في الصبر والفرج القريب",
            "مناجاة نبي الله يونس عليه السلام في الظلمات وأثر التسبيح"
        )
        val themeHint = dailyThemes[Math.floorMod(daySeed, dailyThemes.size)]
        val prompt = """
            التاريخ: $dateKey.
            أنت مخرج وعالم بالتفسير الموثوق. اختر بنفسك لليوم موضوعاً أو قصةً قرآنية ملهمة ومناسبة للتدبر البصري (مثل: $themeHint أو ما تختاره من قصص القرآن وآياته العظيمة)، وقدّمها في ٤ إلى ٥ مشاهد فيديو توضيحية مترابطة ومتسلسلة.
            
            ضوابط شرعية وعلمية صارمة:
            1. اختر سورة كريمة صحيحة (surahNumber بين 1 و 114 واسمها الدقيق في surahName) واكتب topicTitle بالعربية الفصحى المشكولة.
            2. اعتمد في التفسير على أمهات كتب التفسير الموثوقة (تفسير ابن كثير، السعدي، الطبري) دون أي حشو أو اختلاق.
            3. التزم بالأدب الشرعي التام عند ذكر الأنبياء عليهم السلام أو الملائكة: يُرمز للنبي بهالة نورانية وقورة فقط دون تجسيد أو رسم لوجه مطلقاً، واجعل isPropheticLight = true.
            4. اضبط ayahArabicText بنص الآية الكريمة الدقيق دون تحريف، واضبط narrationScript و tafsirSummary بالتشكيل العربي الكامل السليم ليُنطق بصوت واضح صحيح، مع durationSeconds بين 10 و18 ثانية لكل مشهد.
            5. اختر backdropMood و visualMotif و elementLabels و dialogues بما يعكس معاني الآيات بخشوع ووضوح.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryDailyVisualTafsirModel, fallbackDailyVisualTafsirModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        val root = extractJsonObject(jsonStr)
        val surahNum = root.optInt("surahNumber", 18).coerceIn(1, 114)
        val catalogSurah = IslamicStaticCatalog.surahs.firstOrNull { it.number == surahNum }
        val surahName = catalogSurah?.nameAr ?: root.optString("surahName", "الكهف").ifBlank { "الكهف" }
        val topicTitle = root.optString("topicTitle", "تدبّر سورة $surahName")
            .ifBlank { "تدبّر سورة $surahName" }
        val scenesArr = root.getJSONArray("scenes")
        val fallbackAyahText = QuranNetworkRepository.getSurahAyahs(surahNum).firstOrNull()?.text.orEmpty()
        val scenes = parseVisualTafsirScenesArray(
            scenesArr = scenesArr,
            defaultRangePrefix = "المشهد",
            fallbackAyahText = fallbackAyahText
        )
        return DailyVisualTafsirGeneration(
            topicTitleAr = topicTitle,
            surahNumber = surahNum,
            surahNameAr = surahName,
            scenes = scenes
        )
    }

    private fun parseVisualTafsirScenesArray(
        scenesArr: org.json.JSONArray,
        defaultRangePrefix: String,
        fallbackAyahText: String
    ): List<VisualTafsirScene> = (0 until scenesArr.length()).map { i ->
        val obj = scenesArr.getJSONObject(i)
        val labelsArr = obj.optJSONArray("elementLabels")
        val labels = if (labelsArr != null) {
            (0 until labelsArr.length()).map { labelsArr.getString(it) }
        } else emptyList()

        val dlgArr = obj.optJSONArray("dialogues")
        val dialogues = if (dlgArr != null) {
            (0 until dlgArr.length()).map { d ->
                val dObj = dlgArr.getJSONObject(d)
                DialogueBubble(
                    speakerLabel = dObj.optString("speakerLabel", ""),
                    line = dObj.optString("line", ""),
                    isPropheticLight = dObj.optBoolean("isPropheticLight", false)
                )
            }
        } else emptyList()

        val summary = obj.optString("tafsirSummary", "")
        val narration = obj.optString("narrationScript", "").ifBlank { summary }

        VisualTafsirScene(
            sceneIndex = i + 1,
            ayahRange = obj.optString("ayahRange", "$defaultRangePrefix ${i + 1}"),
            ayahArabicText = obj.optString("ayahArabicText", fallbackAyahText),
            sceneTitle = obj.optString("sceneTitle", "مشهد التفسير ${i + 1}"),
            backdropMood = obj.optString("backdropMood", "COSMOS"),
            visualMotif = obj.optString("visualMotif", "CREATION_COSMOS"),
            durationSeconds = obj.optInt("durationSeconds", 12).coerceIn(8, 22),
            narrationScript = narration,
            prophetLightSymbolism = obj.optString("prophetLightSymbolism", ""),
            elementLabels = labels,
            characterDialogues = dialogues,
            tafsirSummary = summary
        )
    }

    // 3. Concept Correction Checker
    private val correctionSchema = Schema.obj(
        properties = mapOf(
            "commonMistake" to Schema.string(description = "صياغة العادة أو المفهوم كما يقع فيه الناس"),
            "correctConcept" to Schema.string(description = "التصحيح الشرعي والعلمي الدقيق"),
            "evidence" to Schema.string(description = "الدليل من القرآن الكريم أو السنة الصحيحة وأقوال العلماء"),
            "categoryAr" to Schema.string(description = "التصنيف مثل العبادات أو المعاملات أو الأخلاق")
        )
    )

    private fun correctionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = correctionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCorrectionModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = correctionConfig(ThinkingLevel.LOW))
    }
    private val fallbackCorrectionModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = correctionConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun verifyDailyConcept(userHabitOrQuestion: String): ConceptCorrectionItem {
        val prompt = """
            يستفسر المسلم (قد يكون سؤاله بالعامية المصرية أو الفصحى أو مختصراً) عن هذه العادة أو المقولة أو المفهوم اليومي:
            "$userHabitOrQuestion"
            وضّح:
            - commonMistake: صياغة واضحة ومشكولة للخطأ أو اللبس الشائع كما يقع فيه الناس.
            - correctConcept: التصحيح الشرعي والعملي الدقيق بالتشكيل العربي الكامل مع مثال تطبيقي في الحياة اليومية، وإن كان هناك خلاف فقهي معتبر أو لم يصح حديث فاذكره بأمانة.
            - evidence: الدليل الموثق من القرآن الكريم (بنصّه الدقيق) أو السنة الصحيحة مع ذكر الراوي ودرجة الحديث.
            - categoryAr: التصنيف المناسب (العبادات، الأخلاق، المعاملات، العقيدة).
            تجنّب رموز الماركداون، واضبط الشرح بالتشكيل الواضح.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryCorrectionModel, fallbackCorrectionModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val obj = extractJsonObject(jsonStr)
        return ConceptCorrectionItem(
            id = "ai_${System.currentTimeMillis()}",
            commonMistake = obj.optString("commonMistake", userHabitOrQuestion),
            correctConcept = obj.optString("correctConcept", ""),
            evidence = obj.optString("evidence", ""),
            categoryAr = obj.optString("categoryAr", "تصحيح عملي")
        )
    }

    // 4. Daily 3 Facts Generator
    private val dailyFactsSchema = Schema.obj(
        properties = mapOf(
            "facts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "explanation" to Schema.string(),
                        "reward" to Schema.string(description = "الأجر المترتب على هذه المعلومة أو العمل"),
                        "evidence" to Schema.string(description = "الدليل الموثق من القرآن أو السنة الصحيحة")
                    )
                )
            )
        )
    )

    private fun dailyFactsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dailyFactsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryDailyFactsModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = dailyFactsConfig(ThinkingLevel.LOW))
    }
    private val fallbackDailyFactsModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = dailyFactsConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun generateThreeDailyFacts(dateLabel: String): List<DailyFactItem> {
        val prompt = """
            قدّم ٣ معلومات إسلامية يومية موثقة ومؤثرة لتاريخ $dateLabel، مناسبة لتجديد الإيمان وتصحيح المسار اليومي، مع مثال عملي لتطبيق كل معلومة اليوم.
            لكل معلومة اذكر بالتشكيل العربي الدقيق (مع حفظ نص الآيات والأحاديث حرفياً دون تغيير): العنوان، الشرح الواضح المشكول، الأجر الثابت، والدليل الصحيح من الكتاب أو السنة مع الراوي والدرجة.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryDailyFactsModel, fallbackDailyFactsModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val arr = extractJsonObject(jsonStr).getJSONArray("facts")
        return (0 until arr.length()).take(3).map { i ->
            val o = arr.getJSONObject(i)
            DailyFactItem(
                id = "ai_df_${dateLabel}_$i",
                title = o.optString("title", ""),
                explanation = o.optString("explanation", ""),
                reward = o.optString("reward", ""),
                evidence = o.optString("evidence", "")
            )
        }
    }

    // 5. Hadith Query & Explanation (Streaming text)
    fun queryOrExplainHadithStream(queryPrompt: String): Flow<String> = flow {
        val sys = content {
            text(
                """
                أنت باحث متخصص في الحديث النبوي الشريف وعلومه، تخاطب المستخدم بالعربية المشكولة تشكيلاً كاملاً دقيقاً مع حفظ نصوص القرآن الكريم والأحاديث النبوية verbatim دون أي تبديل أو زيادة.
                افهم السؤال سواء كُتب بالعامية المصرية أو الفصحى أو به خطأ إملائي.
                التزم بذكر الأحاديث الصحيحة والحسنة فقط وتجنّب الموضوعة والضعيفة (وإن سُئلت عن حديث مشهور ضعيف أو لا أصل له فنبّه بأمانة: «لا يصح فيه حديث» وبيّن البديل الصحيح).
                رتّب إجابتك بالعلامات العربية الواضحة:
                📌 الخلاصة والحديث: (الحديث داخل «...» مع الراوي والمخرج والدرجة)
                📖 الشرح الميسّر: (توضيح المعنى بالتشكيل الكامل)
                💡 مثال عملي اليوم: (كيف نطبّق الحديث في حياتنا)
                ✅ الأجر والثمرة: (الفوائد التربوية والأجر المترتب)
                $ARABIC_SCHOLAR_DIRECTIVE
                """.trimIndent()
            )
        }
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = sys
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = sys
        )

        val sb = StringBuilder()
        runWithFallback(primary, fallback) { model ->
            sb.clear()
            model.generateContentStream(queryPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
        }
    }

    // 6. Dua Recommendation + Timing Guidance
    private val duaSchema = Schema.obj(
        properties = mapOf(
            "situationSummary" to Schema.string(description = "كلمة طيبة مواسية موجزة لحالة الداعي"),
            "duas" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "arabicText" to Schema.string(description = "نص الدعاء المأثور الصحيح المشكول"),
                        "source" to Schema.string(description = "المصدر من القرآن أو السنة الصحيحة"),
                        "virtue" to Schema.string(description = "أثر الدعاء وفضله"),
                        "duaMeaning" to Schema.string(description = "شرح مختصر لمقصد الدعاء ومعناه"),
                        "relatedHadith" to Schema.string(description = "حديث نبوي صحيح ذو صلة بالموضوع أو تركه فارغاً إن لم يصح"),
                        "hadithGrade" to Schema.string(description = "درجة الحديث بأمانة مثل صحيح البخاري أو صحيح مسلم أو لا يصح فيه حديث"),
                        "relatedAyah" to Schema.string(description = "آية قرآنية كريمة مطمئنة ذات صلة"),
                        "disclaimerNote" to Schema.string(description = "تنبيه علمي عند الحاجة مثل: لا يصح حديث مخصص بهذا اللفظ ولكن يشرع الدعاء الجامع")
                    )
                )
            ),
            "askTimingPrompt" to Schema.string(description = "سؤال لطيف للمستخدم إن كان يرغب في معرفة الأوقات المستحبة لإجابة هذا الدعاء")
        )
    )

    private val duaTimingSchema = Schema.obj(
        properties = mapOf(
            "bestTimes" to Schema.array(items = Schema.string(), description = "أفضل الأوقات والأحوال المستحبة لهذا الدعاء"),
            "etiquette" to Schema.string(description = "آداب الدعاء وأسباب الإجابة"),
            "encouragement" to Schema.string(description = "توجيه إيماني يبعث الأمل واليقين")
        )
    )

    private val primaryDuaModel by lazy {
        Firebase.ai.generativeModel(
            PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = duaSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }
    private val fallbackDuaModel by lazy {
        Firebase.ai.generativeModel(
            FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = duaSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val primaryDuaTimingModel by lazy {
        Firebase.ai.generativeModel(
            PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = duaTimingSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }
    private val fallbackDuaTimingModel by lazy {
        Firebase.ai.generativeModel(
            FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = duaTimingSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    suspend fun recommendDuas(problemOrNeed: String, userName: String, gender: UserGender): DuaRecommendationResult {
        val tone = if (gender == UserGender.MALE) "بصيغة المذكر للأخ $userName" else "بصيغة المؤنث للأخت $userName"
        val prompt = """
            يعرض المستخدم حاجته أو مشكلته بالعامية المصرية أو الفصحى:
            "$problemOrNeed"
            خاطب المستخدم $tone بأسلوب حانٍ حكيم ومشكول تشكيلاً عربياً واضحاً في situationSummary و duaMeaning و virtue.
            رشّح ٢ إلى ٣ أدعية مأثورة من القرآن والسنة الصحيحة تناسب هذه الحاجة أو الشعور تماماً (مثل القلق، النوم، الرزق، المرض، السفر، الصلاة، التوبة)، مع حفظ نص الآية والدعاء والحديث verbatim دون تعديل، وبيان معنى كل دعاء، وآية قرآنية مناسبة، وحديث صحيح مع درجته — وإذا لم يصح حديث مخصص في مسألة معينة فاذكر بصراحة في disclaimerNote أو hadithGrade عبارة "لا يصح فيه حديث مخصص، والأفضل الدعاء المأثور الجامع" ولا تخترع حديثاً أبداً.
            ثم اختم بسؤال واضح في askTimingPrompt مثل: "هل ترغب في معرفة الأوقات المستحبة لإجابة هذا الدعاء الخاص؟"
        """.trimIndent()

        val jsonStr = runWithFallback(primaryDuaModel, fallbackDuaModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val root = extractJsonObject(jsonStr)
        val arr = root.getJSONArray("duas")
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            RecommendedDua(
                title = o.optString("title", "دعاء مأثور"),
                arabicText = o.optString("arabicText", ""),
                source = o.optString("source", ""),
                virtue = o.optString("virtue", ""),
                duaMeaning = o.optString("duaMeaning", ""),
                relatedHadith = o.optString("relatedHadith", ""),
                hadithGrade = o.optString("hadithGrade", ""),
                relatedAyah = o.optString("relatedAyah", ""),
                disclaimerNote = o.optString("disclaimerNote", "")
            )
        }
        return DuaRecommendationResult(
            situationSummary = root.optString("situationSummary", ""),
            duas = list,
            askTimingPrompt = root.optString("askTimingPrompt", "هل ترغب في معرفة الوقت المستحب لهذا الدعاء؟")
        )
    }

    suspend fun getDuaPreferredTimings(problemOrNeed: String, duaTitles: List<String>): DuaTimingGuidance {
        val prompt = """
            بخصوص هذه الحاجة: "$problemOrNeed"
            وهذه الأدعية المرشحة: ${duaTitles.joinToString("، ")}
            اذكر بدقة وتشكيل عربي كامل الأوقات والأحوال المستحبة لإجابة هذا الدعاء (مثل الثلث الأخير من الليل، بين الأذان والإقامة، في السجود، ساعة الاستجابة يوم الجمعة، إلخ) مع بيان سبب تناسبها وآداب الدعاء وأمثلة عملية.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryDuaTimingModel, fallbackDuaTimingModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val root = extractJsonObject(jsonStr)
        val arr = root.optJSONArray("bestTimes")
        val times = if (arr != null) (0 until arr.length()).map { arr.getString(it) } else emptyList()
        return DuaTimingGuidance(
            bestTimes = times,
            etiquette = root.optString("etiquette", ""),
            encouragement = root.optString("encouragement", "")
        )
    }

    // 7. Daily Growth ("ازدياد المعلومية"): Questions -> Full Prayer-Aligned Schedule
    private val questionsSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(items = Schema.string(), description = "٣ إلى ٤ أسئلة ذكية مختصرة لفهم أولويات يوم المستخدم وطاقته")
        )
    )

    private val scheduleSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "ملخص تشجيعي متوازن لليوم"),
            "slots" to Schema.array(
                items = Schema.string(),
                description = "قائمة مرتبة زمنياً من بداية اليوم حتى النوم، كل عنصر بصيغة: الوقت | المحور أو الصلاة | المهمة أو العبادة"
            )
        )
    )

    private val primaryQuestionsModel by lazy {
        Firebase.ai.generativeModel(
            PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = questionsSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }
    private val fallbackQuestionsModel by lazy {
        Firebase.ai.generativeModel(
            FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = questionsSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val primaryScheduleModel by lazy {
        Firebase.ai.generativeModel(
            PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scheduleSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }
    private val fallbackScheduleModel by lazy {
        Firebase.ai.generativeModel(
            FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scheduleSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    suspend fun generateClarifyingDayQuestions(
        userGoals: String,
        userName: String,
        gender: UserGender
    ): List<String> {
        val tone = if (gender == UserGender.MALE) "المستخدم الأخ $userName" else "المستخدمة الأخت $userName"
        val prompt = """
            أخبرك $tone بما لديه وما يريد إنجازه اليوم:
            "$userGoals"
            اطرح ٣ أسئلة ذكية ومحددة (مثل وقت استيقاظه، المهام ذات الأولوية، هل لديه التزامات ثابتة أو وقت للقرآن والرياضة) لتتمكن من بناء جدول يومي عملي متكامل حول مواقيت الصلاة.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryQuestionsModel, fallbackQuestionsModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val arr = extractJsonObject(jsonStr).getJSONArray("questions")
        return (0 until arr.length()).map { arr.getString(it) }
    }

    suspend fun buildPrayerAlignedSchedule(
        userGoals: String,
        questionsAndAnswers: String,
        prayers: List<PrayerTimeEntry>,
        city: String,
        userName: String,
        gender: UserGender
    ): Pair<String, List<String>> {
        val prayerSummary = prayers.joinToString("\n") { "${it.nameAr}: ${it.timeFormatted}" }
        val tone = if (gender == UserGender.MALE) "بصيغة المذكر للأخ $userName" else "بصيغة المؤنث للأخت $userName"
        val prompt = """
            رتّب جدول اليوم الكامل بدقة واحترافية وتشكيل عربي واضح $tone في مدينة $city.
            مواقيت اليوم:
            $prayerSummary

            ما يريد إنجازه (قد يكون مكتوباً بالعامية المصرية):
            $userGoals

            إجاباته التفصيلية:
            $questionsAndAnswers

            أخرج الجدول متكاملاً (slots) يربط كل فترة بالصلاة القريبة منها، ويشمل الورد القرآني والأذكار والمهام العملية والراحة، بصيغة واضحة: "الوقت | الصلاة/المحور | النشاط".
        """.trimIndent()

        val jsonStr = runWithFallback(primaryScheduleModel, fallbackScheduleModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val root = extractJsonObject(jsonStr)
        val summary = root.optString("summary", "جدول يومك المبارك")
        val arr = root.getJSONArray("slots")
        val slots = (0 until arr.length()).map { arr.getString(it) }
        return summary to slots
    }

    // 8. Spoken Prayer Benefit ("فائدة الصلاة بالتحدث")
    suspend fun generatePrayerBenefitNarration(
        userName: String,
        gender: UserGender,
        selectedPrayerName: String
    ): String {
        val call = if (gender == UserGender.MALE) "أخي الفاضل $userName" else "أختي الفاضلة $userName"
        val prompt = """
            اكتب نصاً صوتياً مؤثراً وطبيعياً ودافئاً (معدّاً للقراءة الصوتية المباشرة ومضبوطاً بالتشكيل العربي الكامل الدقيق، دون رموز أو نجوم أو تنسيق ماركداون) يخاطب $call حول:
            فوائد الصلاة في الإسلام، وفضل صلاة $selectedPrayerName خاصة، وحكمة وفضل كل ركعة من ركعاتها (القيام، قراءة الفاتحة، الركوع، السجود، والتشهد)، وكيف تمنح الصلاة السكينة والانضباط والبركة في اليوم مع مثال عملي ملموس.
            اجعل الأسلوب إنسانياً سلساً وقوراً ومريحاً للأذن في حدود ١٨٠ إلى ٢٥٠ كلمة، مع حفظ أي آية أو حديث بنصّه الصحيح.
        """.trimIndent()

        val primary = Firebase.ai.generativeModel(
            PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
        val fallback = Firebase.ai.generativeModel(
            FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )

        val sb = StringBuilder()
        runWithFallback(primary, fallback) { model ->
            sb.clear()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
        }
        val resultText = sb.toString().trim()
        if (resultText.isBlank()) {
            throw IllegalStateException("لم يصدر رد من المساعد حول فوائد الصلاة.")
        }
        return resultText
    }

    // 9. Surah Memorization / Recitation Test ("التسميع للشيخ")
    private val recitationTestSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "درجة التسميع من 0 إلى 100"),
            "gradeLabel" to Schema.string(description = "التقدير مثل: ممتاز حفظ متقن، جيد جداً، يحتاج مراجعة"),
            "transcribedRecitation" to Schema.string(description = "النص الذي تلاه المستخدم فعلياً كما سُمع"),
            "correctCount" to Schema.integer(description = "عدد المواضع أو الكلمات الصحيحة تقريباً"),
            "mistakesCount" to Schema.integer(description = "عدد الأخطاء أو النقص أو الزيادة"),
            "mistakes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "ayahNumber" to Schema.integer(description = "رقم الآية التي وقع فيها الخطأ"),
                        "expectedText" to Schema.string(description = "النص القرآني الصحيح"),
                        "userSaidText" to Schema.string(description = "ما قرأه المستخدم أو الموضع الناقص"),
                        "correctionNote" to Schema.string(description = "توضيح الشيخ للخطأ وطريقة تثبيته")
                    )
                )
            ),
            "sheikhFeedback" to Schema.string(description = "توجيه ختامي وقور ومشجع من الشيخ حول مستوى التسميع وما ينبغي مراجعته")
        )
    )

    private fun recitationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recitationTestSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryRecitationModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = recitationConfig(ThinkingLevel.LOW))
    }
    private val fallbackRecitationModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = recitationConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun evaluateSurahRecitation(
        surahName: String,
        surahNumber: Int,
        ayahRangeLabel: String,
        expectedTextWithNumbers: String,
        audioBytes: ByteArray?,
        typedText: String?,
        userName: String,
        gender: UserGender
    ): RecitationTestResult {
        if (audioBytes != null && audioBytes.size >= 18 * 1024 * 1024) {
            throw IllegalArgumentException("حجم التسجيل الصوتي كبير جداً، يُرجى التسميع في مقاطع أقصر.")
        }
        val tone = if (gender == UserGender.MALE) "خاطب الأخ $userName بصيغة المذكر الوقورة" else "خاطب الأخت $userName بصيغة المؤنث الوقورة"
        val promptText = """
            أنت الشيخ المحفّظ المتقن في تطبيق "الدين الإسلامي".
            يقوم $tone بتسميع غيبي من سورة $surahName (رقم $surahNumber) — $ayahRangeLabel.
            النص القرآني الصحيح المرجعي:
            $expectedTextWithNumbers

            ${if (!typedText.isNullOrBlank()) "نص التسميع المكتوب من المستخدم (إن وُجد):\n\"$typedText\"\n" else ""}
            المطلوب بدقة عالية:
            1. ${if (audioBytes != null) "استمع إلى التلاوة الصوتية المرفقة كلمة بكلمة، واستخرج ما قرأه المستخدم بدقة في transcribedRecitation." else "قارن ما كتبه المستخدم بالنص القرآني المرجعي كلمة بكلمة."}
            2. افحص كل آية وكلمة: هل هناك كلمة ناقصة، زائدة، مبدلة، أو لحن جلي يغير الإعراب أو المعنى، أو توقف غير مكتمل.
            3. إذا كان الصوت غير واضح أو صامتاً أو لا يحتوي على قراءة للآيات المطلوبة، وضّح ذلك بأمانة في النتيجة واذكر النقص بدقة ولا تجامل على حساب النص القرآني.
            4. أعطِ الدرجة العادلة (0-100) والتقدير وقائمة الأخطاء التفصيلية وتوجيه الشيخ الختامي المشجّع.
        """.trimIndent()

        val multimodalContent = content {
            if (audioBytes != null) {
                inlineData(audioBytes, "audio/mp4")
            }
            text(promptText)
        }

        val jsonStr = runWithFallback(primaryRecitationModel, fallbackRecitationModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(multimodalContent).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val root = extractJsonObject(jsonStr)
        val arr = root.optJSONArray("mistakes")
        val mistakes = if (arr != null) {
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                RecitationMistake(
                    ayahNumber = o.optInt("ayahNumber", 1),
                    expectedText = o.optString("expectedText", ""),
                    userSaidText = o.optString("userSaidText", ""),
                    correctionNote = o.optString("correctionNote", "")
                )
            }
        } else emptyList()

        return RecitationTestResult(
            surahName = surahName,
            ayahRangeLabel = ayahRangeLabel,
            overallScore = root.optInt("overallScore", 0).coerceIn(0, 100),
            gradeLabel = root.optString("gradeLabel", "تقييم التسميع"),
            transcribedRecitation = root.optString("transcribedRecitation", typedText.orEmpty()),
            correctCount = root.optInt("correctCount", 0),
            mistakesCount = root.optInt("mistakesCount", mistakes.size),
            mistakes = mistakes,
            sheikhFeedback = root.optString("sheikhFeedback", "")
        )
    }

    // 10. Voice & Recitation Quality Evaluation ("الصوت والجودة": Tajweed / Tarteel / Both / Maqamat)
    private val voiceQualitySchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "التقييم الإجمالي للأداء من 0 إلى 100"),
            "detectedMaqamOrStyle" to Schema.string(description = "المقام الصوتي الملاحظ أو وصف الأداء وطابع الترتيل"),
            "strengths" to Schema.array(
                items = Schema.string(),
                description = "نقاط القوة والإتقان في التلاوة"
            ),
            "mistakes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "locationInAyah" to Schema.string(description = "الكلمة أو الموضع في الآية"),
                        "ruleOrAspect" to Schema.string(description = "الحكم التجويدي أو جانب الترتيل أو المقام"),
                        "issueDescription" to Schema.string(description = "وصف دقيق للملاحظة أو الخطأ المسموع"),
                        "howToFix" to Schema.string(description = "كيف يصحح القارئ هذا الموضع عملياً")
                    )
                )
            ),
            "expertAdvice" to Schema.string(description = "نصيحة خبير الإقراء والمقامات لتحسين جودة الصوت والأداء")
        )
    )

    private fun voiceQualityConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = voiceQualitySchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryVoiceQualityModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = voiceQualityConfig(ThinkingLevel.LOW))
    }
    private val fallbackVoiceQualityModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = voiceQualityConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun evaluateAyahVoiceQuality(
        surahName: String,
        surahNumber: Int,
        ayahNumber: Int,
        ayahText: String,
        mode: VoiceJudgingMode,
        audioBytes: ByteArray,
        userName: String,
        gender: UserGender
    ): VoiceQualityResult {
        if (audioBytes.size >= 18 * 1024 * 1024) {
            throw IllegalArgumentException("حجم التسجيل الصوتي كبير جداً.")
        }
        val tone = if (gender == UserGender.MALE) "خاطب القارئ الأخ $userName بصيغة المذكر" else "خاطب القارئة الأخت $userName بصيغة المؤنث"
        val modeFocus = when (mode) {
            VoiceJudgingMode.TAJWEED ->
                "التحكيم في (التجويد فقط): دقّق في مخارج الحروف وصفاتها، الغنة بمقدار حركتين، أحكام النون الساكنة والتنوين والميم الساكنة، المدود الطبيعية والفرعية، القلقلة، التفخيم والترقيق."
            VoiceJudgingMode.TARTEEL ->
                "التحكيم في (الترتيل فقط): دقّق في التمهّل والتؤدة، وضوح النطق، حسن الوقف والابتداء، توازن النفس، والخشوع وتجنّب العجلة."
            VoiceJudgingMode.TAJWEED_AND_TARTEEL ->
                "التحكيم الشامل في (التجويد والترتيل معاً): قيّم أحكام التجويد ومخارج الحروف جنباً إلى جنب مع جودة الترتيل والوقف والابتداء وتدبر المعنى."
            VoiceJudgingMode.MAQAMAT ->
                "التحكيم في (المقامات الصوتية وجودة الصوت): حدد المقام الصوتي الغالب (البياتي، الرست، الصبا، الحجاز، السيكاه، النهاوند، العجم، إلخ) أو الخلط بينها، وقيّم ثبات الطبقة الصوتية، سلاسة الانتقالات، التحكم في النفس، وحسن توظيف النبرة لمعنى الآية."
        }

        val promptText = """
            أنت شيخ مُقْرئ وخبير في علم التجويد والترتيل والمقامات الصوتية في تطبيق "الدين الإسلامي".
            $tone.
            الآية المختارة: سورة $surahName (رقم $surahNumber)، الآية ($ayahNumber):
            "$ayahText"

            معيار التحكيم المختار: ${mode.titleAr}
            $modeFocus

            استمع بدقة عالية للتسجيل الصوتي المرفق للآية، ثم قدّم تحكيماً احترافياً عالي الدقة:
            1. إذا كان الصوت غير مطابق للآية أو صامتاً أو مشوشاً جداً، نبّه بأمانة ولا تخترع مجاملة.
            2. حدد نقاط القوة الحقيقية والأخطاء أو الملاحظات المحددة مع ذكر موضعها من الآية والحكم وكيفية تصحيحها عملياً.
            3. قدّم نصيحة عملية راقية لرفع جودة الصوت والأداء.
        """.trimIndent()

        val multimodalContent = content {
            inlineData(audioBytes, "audio/mp4")
            text(promptText)
        }

        val jsonStr = runWithFallback(primaryVoiceQualityModel, fallbackVoiceQualityModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(multimodalContent).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val root = extractJsonObject(jsonStr)
        val strengthsArr = root.optJSONArray("strengths")
        val strengths = if (strengthsArr != null) {
            (0 until strengthsArr.length()).map { strengthsArr.getString(it) }
        } else emptyList()

        val mistakesArr = root.optJSONArray("mistakes")
        val mistakes = if (mistakesArr != null) {
            (0 until mistakesArr.length()).map { i ->
                val o = mistakesArr.getJSONObject(i)
                VoiceQualityMistake(
                    locationInAyah = o.optString("locationInAyah", ""),
                    ruleOrAspect = o.optString("ruleOrAspect", mode.titleAr),
                    issueDescription = o.optString("issueDescription", ""),
                    howToFix = o.optString("howToFix", "")
                )
            }
        } else emptyList()

        return VoiceQualityResult(
            surahName = surahName,
            ayahNumber = ayahNumber,
            mode = mode,
            overallScore = root.optInt("overallScore", 0).coerceIn(0, 100),
            detectedMaqamOrStyle = root.optString("detectedMaqamOrStyle", mode.titleAr),
            strengths = strengths,
            mistakes = mistakes,
            expertAdvice = root.optString("expertAdvice", "")
        )
    }

    // 11. Contextual AI Q&A for «صلِّ صح» (Prayer Situational Guidance)
    fun askPrayerSituationalGuidance(
        question: String,
        prayerContext: String,
        history: List<Pair<Boolean, String>>,
        userName: String,
        gender: UserGender
    ): Flow<String> = flow {
        val tone = if (gender == UserGender.MALE) "أخي الكريم $userName" else "أختي الكريمة $userName"
        val sys = content {
            text(
                """
                أنت معلّم فقه الصلاة والعبادات في قسم «صلِّ صح» بتطبيق «الدين الإسلامي».
                تخاطب $tone بلطف وصبر، وتجيب عن مواقف الصلاة العملية (مثل: قضاء الفوائت، سجود السهو، صلاة المريض جالساً، قصر وجمع السفر، الشك في الوضوء أو عدد الركعات، الخشوع في الصلاة).
                السياق الحالي الذي يتصفّحه المستخدم: $prayerContext.
                رتّب إجابتك بالعلامات العربية الواضحة (📌 الخلاصة:، 📖 الدليل الشرعي:، 💡 مثال عملي:، ✅ الخطوات العملية:، ❓ للتوضيح أكثر:) وبالتشكيل العربي الكامل، مع الحفاظ على الآيات والأحاديث بنصّها الدقيق.
                $ARABIC_SCHOLAR_DIRECTIVE
                """.trimIndent()
            )
        }
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = sys
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = sys
        )
        val chatHistory = history.takeLast(6).map { (isUser, msg) ->
            content(if (isUser) "user" else "model") { text(msg) }
        }
        val sb = StringBuilder()
        runWithFallback(primary, fallback) { model ->
            sb.clear()
            model.startChat(history = chatHistory).sendMessageStream(question).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
        }
        if (sb.isBlank()) throw IllegalStateException("لم يصدر رد من المساعد.")
    }

    // 12. Contextual AI Coach for «الازدياد المعلوماتي» (Habit & Time Problem-Solving)
    fun askGrowthCoachFollowUp(
        question: String,
        currentGoals: String,
        prayers: List<PrayerTimeEntry>,
        userName: String,
        gender: UserGender
    ): Flow<String> = flow {
        val tone = if (gender == UserGender.MALE) "أخي الكريم $userName" else "أختي الكريمة $userName"
        val prayersSummary = prayers.joinToString(" • ") { "${it.nameAr}: ${it.timeFormatted}" }
        val sys = content {
            text(
                """
                أنت مستشار التخطيط الإيماني وتنظيم الوقت والهمّة في قسم «الازدياد المعلوماتي».
                تخاطب $tone بأسلوب عملي مشجّع ومشكول تشكيلاً عربياً واضحاً.
                مواقيت اليوم الحالية: $prayersSummary.
                أهداف اليوم الحالية: ${currentGoals.ifBlank { "لم تُحدد بعد" }}.
                ساعد المستخدم على حل عقباته الواقعية (التسويف، الكسل عن الفجر، ضغط العمل والدراسة، التشتت، قلة الخشوع) بخطوات صغيرة مجرّبة ومثال عملي، واختم بسؤال متابعة إذا احتاج تفصيلاً.
                $ARABIC_SCHOLAR_DIRECTIVE
                """.trimIndent()
            )
        }
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = sys
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = sys
        )
        val sb = StringBuilder()
        runWithFallback(primary, fallback) { model ->
            sb.clear()
            model.generateContentStream(question).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
        }
        if (sb.isBlank()) throw IllegalStateException("لم يصدر رد من المستشار.")
    }

    // 13. Contextual AI Coach for «الصوت العذب» & «التسميع» (Tajweed / Voice Coaching Q&A)
    fun askVoiceCoachFollowUp(
        question: String,
        surahName: String,
        ayahNumber: Int,
        lastFeedback: String,
        userName: String,
        gender: UserGender
    ): Flow<String> = flow {
        val tone = if (gender == UserGender.MALE) "أخي الكريم $userName" else "أختي الكريمة $userName"
        val sys = content {
            text(
                """
                أنت معلم التجويد والمقامات الصوتية وتحفيظ القرآن في تطبيق «الدين الإسلامي».
                تخاطب $tone بوضوح وتشكيل عربي دقيق، مع حفظ الآيات القرآنية بنصّها العثماني الصحيح.
                السياق: سورة $surahName، الآية $ayahNumber.
                ${if (lastFeedback.isNotBlank()) "آخر تقييم للمستخدم:\n$lastFeedback\n" else ""}
                اشرح كيف يحسّن القارئ أداءه عملياً (الغنة، المدود، القلقلة، التفخيم والترقيق، التحكم بالنفس، الوقف والابتداء، أو المقام الصوتي) مع مثال تطبيقي وتمرين صوتي قصير.
                $ARABIC_SCHOLAR_DIRECTIVE
                """.trimIndent()
            )
        }
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = sys
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = sys
        )
        val sb = StringBuilder()
        runWithFallback(primary, fallback) { model ->
            sb.clear()
            model.generateContentStream(question).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
        }
        if (sb.isBlank()) throw IllegalStateException("لم يصدر رد من معلم التجويد.")
    }
}
