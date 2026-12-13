package com.example.data

import com.example.model.CityLocation

internal object EgyptCitiesCatalog {
    private const val EGYPT = "جمهورية مصر العربية"
    private const val CAIRO_TZ = "Africa/Cairo"

    val allCities: List<CityLocation> = listOf(
        // 1. القاهرة
        CityLocation("القاهرة", EGYPT, 30.0444, 31.2357, 2.0, "القاهرة", CAIRO_TZ),
        CityLocation("مدينة نصر", EGYPT, 30.0561, 31.3301, 2.0, "القاهرة", CAIRO_TZ),
        CityLocation("مصر الجديدة", EGYPT, 30.0910, 31.3249, 2.0, "القاهرة", CAIRO_TZ),
        CityLocation("المعادي", EGYPT, 29.9602, 31.2569, 2.0, "القاهرة", CAIRO_TZ),
        CityLocation("حلوان", EGYPT, 29.8414, 31.3342, 2.0, "القاهرة", CAIRO_TZ),
        CityLocation("التجمع الخامس", EGYPT, 30.0074, 31.4913, 2.0, "القاهرة", CAIRO_TZ),
        // 2. الجيزة
        CityLocation("الجيزة", EGYPT, 30.0131, 31.2089, 2.0, "الجيزة", CAIRO_TZ),
        CityLocation("السادس من أكتوبر", EGYPT, 29.9285, 30.9188, 2.0, "الجيزة", CAIRO_TZ),
        CityLocation("الشيخ زايد", EGYPT, 30.0394, 30.9756, 2.0, "الجيزة", CAIRO_TZ),
        CityLocation("البدرشين", EGYPT, 29.8489, 31.2547, 2.0, "الجيزة", CAIRO_TZ),
        CityLocation("العياط", EGYPT, 29.6194, 31.2569, 2.0, "الجيزة", CAIRO_TZ),
        // 3. الإسكندرية
        CityLocation("الإسكندرية", EGYPT, 31.2001, 29.9187, 2.0, "الإسكندرية", CAIRO_TZ),
        CityLocation("برج العرب", EGYPT, 30.8481, 29.5469, 2.0, "الإسكندرية", CAIRO_TZ),
        CityLocation("العامرية", EGYPT, 31.0281, 29.7847, 2.0, "الإسكندرية", CAIRO_TZ),
        // 4. القليوبية
        CityLocation("بنها", EGYPT, 30.4660, 31.1848, 2.0, "القليوبية", CAIRO_TZ),
        CityLocation("شبرا الخيمة", EGYPT, 30.1286, 31.2422, 2.0, "القليوبية", CAIRO_TZ),
        CityLocation("القناطر الخيرية", EGYPT, 30.1939, 31.1375, 2.0, "القليوبية", CAIRO_TZ),
        CityLocation("طوخ", EGYPT, 30.3547, 31.2006, 2.0, "القليوبية", CAIRO_TZ),
        CityLocation("قليوب", EGYPT, 30.1786, 31.2064, 2.0, "القليوبية", CAIRO_TZ),
        // 5. الشرقية
        CityLocation("الزقازيق", EGYPT, 30.5877, 31.5020, 2.0, "الشرقية", CAIRO_TZ),
        CityLocation("العاشر من رمضان", EGYPT, 30.2968, 31.7418, 2.0, "الشرقية", CAIRO_TZ),
        CityLocation("بلبيس", EGYPT, 30.4203, 31.5622, 2.0, "الشرقية", CAIRO_TZ),
        CityLocation("منيا القمح", EGYPT, 30.5142, 31.3497, 2.0, "الشرقية", CAIRO_TZ),
        CityLocation("فاقوس", EGYPT, 30.7289, 31.7989, 2.0, "الشرقية", CAIRO_TZ),
        // 6. الدقهلية
        CityLocation("المنصورة", EGYPT, 31.0409, 31.3785, 2.0, "الدقهلية", CAIRO_TZ),
        CityLocation("ميت غمر", EGYPT, 30.7161, 31.2614, 2.0, "الدقهلية", CAIRO_TZ),
        CityLocation("طلخا", EGYPT, 31.0539, 31.3778, 2.0, "الدقهلية", CAIRO_TZ),
        CityLocation("السنبلاوين", EGYPT, 30.8806, 31.4664, 2.0, "الدقهلية", CAIRO_TZ),
        CityLocation("دكرنس", EGYPT, 31.0886, 31.5944, 2.0, "الدقهلية", CAIRO_TZ),
        // 7. الغربية
        CityLocation("طنطا", EGYPT, 30.7865, 31.0004, 2.0, "الغربية", CAIRO_TZ),
        CityLocation("المحلة الكبرى", EGYPT, 30.9706, 31.1669, 2.0, "الغربية", CAIRO_TZ),
        CityLocation("كفر الزيات", EGYPT, 30.8244, 30.8181, 2.0, "الغربية", CAIRO_TZ),
        CityLocation("زفتى", EGYPT, 30.7142, 31.2442, 2.0, "الغربية", CAIRO_TZ),
        // 8. المنوفية
        CityLocation("شبين الكوم", EGYPT, 30.5586, 31.0119, 2.0, "المنوفية", CAIRO_TZ),
        CityLocation("مدينة السادات", EGYPT, 30.3694, 30.5269, 2.0, "المنوفية", CAIRO_TZ),
        CityLocation("منوف", EGYPT, 30.4664, 30.9317, 2.0, "المنوفية", CAIRO_TZ),
        CityLocation("أشمون", EGYPT, 30.2981, 30.9775, 2.0, "المنوفية", CAIRO_TZ),
        CityLocation("قويسنا", EGYPT, 30.5625, 31.1475, 2.0, "المنوفية", CAIRO_TZ),
        // 9. البحيرة
        CityLocation("دمنهور", EGYPT, 31.0341, 30.4682, 2.0, "البحيرة", CAIRO_TZ),
        CityLocation("كفر الدوار", EGYPT, 31.1319, 30.1297, 2.0, "البحيرة", CAIRO_TZ),
        CityLocation("رشيد", EGYPT, 31.4044, 30.4164, 2.0, "البحيرة", CAIRO_TZ),
        CityLocation("إيتاي البارود", EGYPT, 30.8858, 30.6631, 2.0, "البحيرة", CAIRO_TZ),
        CityLocation("كوم حمادة", EGYPT, 30.7611, 30.7000, 2.0, "البحيرة", CAIRO_TZ),
        // 10. كفر الشيخ
        CityLocation("كفر الشيخ", EGYPT, 31.1107, 30.9388, 2.0, "كفر الشيخ", CAIRO_TZ),
        CityLocation("دسوق", EGYPT, 31.1326, 30.6479, 2.0, "كفر الشيخ", CAIRO_TZ),
        CityLocation("بيلا", EGYPT, 31.1753, 31.2206, 2.0, "كفر الشيخ", CAIRO_TZ),
        CityLocation("الحامول", EGYPT, 31.3081, 31.1475, 2.0, "كفر الشيخ", CAIRO_TZ),
        // 11. دمياط
        CityLocation("دمياط", EGYPT, 31.4175, 31.8144, 2.0, "دمياط", CAIRO_TZ),
        CityLocation("دمياط الجديدة", EGYPT, 31.4408, 31.6761, 2.0, "دمياط", CAIRO_TZ),
        CityLocation("فارسكور", EGYPT, 31.3292, 31.7147, 2.0, "دمياط", CAIRO_TZ),
        // 12. بورسعيد
        CityLocation("بورسعيد", EGYPT, 31.2653, 32.3019, 2.0, "بورسعيد", CAIRO_TZ),
        CityLocation("بورفؤاد", EGYPT, 31.2464, 32.3164, 2.0, "بورسعيد", CAIRO_TZ),
        // 13. الإسماعيلية
        CityLocation("الإسماعيلية", EGYPT, 30.5965, 32.2715, 2.0, "الإسماعيلية", CAIRO_TZ),
        CityLocation("فايد", EGYPT, 30.3261, 32.2975, 2.0, "الإسماعيلية", CAIRO_TZ),
        CityLocation("التل الكبير", EGYPT, 30.5453, 31.7819, 2.0, "الإسماعيلية", CAIRO_TZ),
        // 14. السويس
        CityLocation("السويس", EGYPT, 29.9668, 32.5498, 2.0, "السويس", CAIRO_TZ),
        CityLocation("العين السخنة", EGYPT, 29.6003, 32.3167, 2.0, "السويس", CAIRO_TZ),
        // 15. الفيوم
        CityLocation("الفيوم", EGYPT, 29.3084, 30.8428, 2.0, "الفيوم", CAIRO_TZ),
        CityLocation("سنورس", EGYPT, 29.4086, 30.8647, 2.0, "الفيوم", CAIRO_TZ),
        CityLocation("إطسا", EGYPT, 29.2375, 30.7897, 2.0, "الفيوم", CAIRO_TZ),
        // 16. بني سويف
        CityLocation("بني سويف", EGYPT, 29.0661, 31.0994, 2.0, "بني سويف", CAIRO_TZ),
        CityLocation("الواسطى", EGYPT, 29.3372, 31.2056, 2.0, "بني سويف", CAIRO_TZ),
        CityLocation("ببا", EGYPT, 28.9231, 30.9806, 2.0, "بني سويف", CAIRO_TZ),
        // 17. المنيا
        CityLocation("المنيا", EGYPT, 28.1099, 30.7503, 2.0, "المنيا", CAIRO_TZ),
        CityLocation("ملوي", EGYPT, 27.7314, 30.8417, 2.0, "المنيا", CAIRO_TZ),
        CityLocation("سمالوط", EGYPT, 28.3106, 30.7089, 2.0, "المنيا", CAIRO_TZ),
        CityLocation("مغاغة", EGYPT, 28.6486, 30.8403, 2.0, "المنيا", CAIRO_TZ),
        // 18. أسيوط
        CityLocation("أسيوط", EGYPT, 27.1783, 31.1859, 2.0, "أسيوط", CAIRO_TZ),
        CityLocation("ديروط", EGYPT, 27.5561, 30.8075, 2.0, "أسيوط", CAIRO_TZ),
        CityLocation("منفلوط", EGYPT, 27.3108, 30.9700, 2.0, "أسيوط", CAIRO_TZ),
        CityLocation("أبو تيج", EGYPT, 27.0442, 31.3189, 2.0, "أسيوط", CAIRO_TZ),
        // 19. سوهاج
        CityLocation("سوهاج", EGYPT, 26.5591, 31.6957, 2.0, "سوهاج", CAIRO_TZ),
        CityLocation("جرجا", EGYPT, 26.3383, 31.8917, 2.0, "سوهاج", CAIRO_TZ),
        CityLocation("أخميم", EGYPT, 26.5642, 31.7450, 2.0, "سوهاج", CAIRO_TZ),
        CityLocation("طهطا", EGYPT, 26.7686, 31.5019, 2.0, "سوهاج", CAIRO_TZ),
        // 20. قنا
        CityLocation("قنا", EGYPT, 26.1551, 32.7160, 2.0, "قنا", CAIRO_TZ),
        CityLocation("نجع حمادي", EGYPT, 26.0492, 32.2414, 2.0, "قنا", CAIRO_TZ),
        CityLocation("قوص", EGYPT, 25.9153, 32.7636, 2.0, "قنا", CAIRO_TZ),
        // 21. الأقصر
        CityLocation("الأقصر", EGYPT, 25.6872, 32.6396, 2.0, "الأقصر", CAIRO_TZ),
        CityLocation("إسنا", EGYPT, 25.2934, 32.5540, 2.0, "الأقصر", CAIRO_TZ),
        CityLocation("أرمنت", EGYPT, 25.6225, 32.5364, 2.0, "الأقصر", CAIRO_TZ),
        // 22. أسوان
        CityLocation("أسوان", EGYPT, 24.0889, 32.8998, 2.0, "أسوان", CAIRO_TZ),
        CityLocation("كوم أمبو", EGYPT, 24.4767, 32.9464, 2.0, "أسوان", CAIRO_TZ),
        CityLocation("إدفو", EGYPT, 24.9778, 32.8733, 2.0, "أسوان", CAIRO_TZ),
        // 23. البحر الأحمر
        CityLocation("الغردقة", EGYPT, 27.2579, 33.8116, 2.0, "البحر الأحمر", CAIRO_TZ),
        CityLocation("سفاجا", EGYPT, 26.7491, 33.9389, 2.0, "البحر الأحمر", CAIRO_TZ),
        CityLocation("القصير", EGYPT, 26.1042, 34.2775, 2.0, "البحر الأحمر", CAIRO_TZ),
        CityLocation("مرسى علم", EGYPT, 25.0676, 34.8790, 2.0, "البحر الأحمر", CAIRO_TZ),
        // 24. مطروح
        CityLocation("مرسى مطروح", EGYPT, 31.3543, 27.2373, 2.0, "مطروح", CAIRO_TZ),
        CityLocation("العلمين", EGYPT, 30.8301, 28.9550, 2.0, "مطروح", CAIRO_TZ),
        CityLocation("سيوة", EGYPT, 29.2032, 25.5197, 2.0, "مطروح", CAIRO_TZ),
        // 25. الوادي الجديد
        CityLocation("الخارجة", EGYPT, 25.4390, 30.5586, 2.0, "الوادي الجديد", CAIRO_TZ),
        CityLocation("الداخلة", EGYPT, 25.4950, 29.0000, 2.0, "الوادي الجديد", CAIRO_TZ),
        // 26. شمال سيناء
        CityLocation("العريش", EGYPT, 31.1321, 33.8033, 2.0, "شمال سيناء", CAIRO_TZ),
        CityLocation("بئر العبد", EGYPT, 31.0189, 33.0114, 2.0, "شمال سيناء", CAIRO_TZ),
        // 27. جنوب سيناء
        CityLocation("شرم الشيخ", EGYPT, 27.9158, 34.3300, 2.0, "جنوب سيناء", CAIRO_TZ),
        CityLocation("الطور", EGYPT, 28.2417, 33.6222, 2.0, "جنوب سيناء", CAIRO_TZ),
        CityLocation("دهب", EGYPT, 28.5091, 34.5136, 2.0, "جنوب سيناء", CAIRO_TZ),

        // مدن عربية وعالمية مختارة
        CityLocation("مكة المكرمة", "المملكة العربية السعودية", 21.4225, 39.8262, 3.0, "مكة المكرمة", "Asia/Riyadh"),
        CityLocation("المدينة المنورة", "المملكة العربية السعودية", 24.4672, 39.6111, 3.0, "المدينة المنورة", "Asia/Riyadh"),
        CityLocation("الرياض", "المملكة العربية السعودية", 24.7136, 46.6753, 3.0, "الرياض", "Asia/Riyadh"),
        CityLocation("جدة", "المملكة العربية السعودية", 21.4858, 39.1925, 3.0, "مكة المكرمة", "Asia/Riyadh"),
        CityLocation("الدمام", "المملكة العربية السعودية", 26.4207, 50.0888, 3.0, "الشرقية", "Asia/Riyadh"),
        CityLocation("دبي", "الإمارات العربية المتحدة", 25.2048, 55.2708, 4.0, "دبي", "Asia/Dubai"),
        CityLocation("أبوظبي", "الإمارات العربية المتحدة", 24.4539, 54.3773, 4.0, "أبوظبي", "Asia/Dubai"),
        CityLocation("الشارقة", "الإمارات العربية المتحدة", 25.3463, 55.4209, 4.0, "الشارقة", "Asia/Dubai"),
        CityLocation("الدوحة", "قطر", 25.2854, 51.5310, 3.0, "الدوحة", "Asia/Qatar"),
        CityLocation("مدينة الكويت", "الكويت", 29.3759, 47.9774, 3.0, "العاصمة", "Asia/Kuwait"),
        CityLocation("المنامة", "البحرين", 26.2285, 50.5860, 3.0, "العاصمة", "Asia/Bahrain"),
        CityLocation("مسقط", "عُمان", 23.5880, 58.3829, 4.0, "مسقط", "Asia/Muscat"),
        CityLocation("عمّان", "الأردن", 31.9454, 35.9284, 3.0, "العاصمة", "Asia/Amman"),
        CityLocation("القدس الشريف", "فلسطين", 31.7683, 35.2137, 2.0, "القدس", "Asia/Jerusalem"),
        CityLocation("دمشق", "سوريا", 33.5138, 36.2765, 3.0, "دمشق", "Asia/Damascus"),
        CityLocation("بيروت", "لبنان", 33.8938, 35.5018, 2.0, "بيروت", "Asia/Beirut"),
        CityLocation("بغداد", "العراق", 33.3152, 44.3661, 3.0, "بغداد", "Asia/Baghdad"),
        CityLocation("صنعاء", "اليمن", 15.3694, 44.1910, 3.0, "صنعاء", "Asia/Aden"),
        CityLocation("الخرطوم", "السودان", 15.5007, 32.5599, 2.0, "الخرطوم", "Africa/Khartoum"),
        CityLocation("تونس", "تونس", 36.8065, 10.1815, 1.0, "تونس", "Africa/Tunis"),
        CityLocation("الجزائر", "الجزائر", 36.7538, 3.0588, 1.0, "الجزائر", "Africa/Algiers"),
        CityLocation("الرباط", "المغرب", 34.0209, -6.8416, 1.0, "الرباط", "Africa/Casablanca"),
        CityLocation("الدار البيضاء", "المغرب", 33.5731, -7.5898, 1.0, "الدار البيضاء", "Africa/Casablanca"),
        CityLocation("طرابلس", "ليبيا", 32.8872, 13.1913, 2.0, "طرابلس", "Africa/Tripoli"),
        CityLocation("إسطنبول", "تركيا", 41.0082, 28.9784, 3.0, "إسطنبول", "Europe/Istanbul"),
        CityLocation("لندن", "المملكة المتحدة", 51.5072, -0.1276, 0.0, "لندن", "Europe/London"),
        CityLocation("باريس", "فرنسا", 48.8566, 2.3522, 1.0, "باريس", "Europe/Paris"),
        CityLocation("نيويورك", "الولايات المتحدة", 40.7128, -74.0060, -5.0, "نيويورك", "America/New_York"),
        CityLocation("تورونتو", "كندا", 43.6532, -79.3832, -5.0, "أونتاريو", "America/Toronto")
    )
}
