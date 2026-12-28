package co.gorkem.namaz.ui.screens.zikirmatik

data class NamazTesbihatiStep(
    val title: String,
    val textArabic: String,
    val textTurkish: String,
    val meaning: String,
    val type: StepType,
    val targetCount: Int = 0,
    val handGesture: String? = null,
    val source: String? = null
)

enum class StepType {
    PRAYER,     // Text-based prayer step
    COUNTER,    // Counter step
    COMPLETED   // End screen
}

enum class TesbihatMode(val displayName: String) {
    KISA("Kısa"),
    UZUN("Uzun")
}

enum class TesbihatPrayerTime(val displayName: String) {
    SABAH("Sabah"),
    OGLE("Öğle"),
    IKINDI("İkindi"),
    AKSAM("Akşam"),
    YATSI("Yatsı")
}

object NamazTesbihatiSteps {
    val steps = listOf(
        NamazTesbihatiStep(
            title = "1. İstiğfar ve Selam",
            textArabic = "أَسْتَغْفِرُ اللّٰهَ (٣) — اَللّٰهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ ذَا الْجَلَالِ وَالْإِكْرَامِ",
            textTurkish = "Estağfirullah, estağfirullah, estağfirullah. Allâhümme ente’s-selâmü ve minke’s-selâm, tebârekte ze’l-celâli ve’l-ikrâm.",
            meaning = "Allah’tan bağışlanma dilerim (3 kez). Allah’ım! Selâm sensin, selâmet de sendendir. Ey celâl ve ikram sahibi, sen ne yücesin.",
            type = StepType.PRAYER,
            source = "Müslim, Mesâcid, 591"
        ),
        NamazTesbihatiStep(
            title = "2. Tevhid ve Teslimiyet Zikri",
            textArabic = "لَا إِلٰهَ إِلَّا اللّٰهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اَللّٰهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ",
            textTurkish = "Lâ ilâhe illallâhü vahdehû lâ şerîke leh, lehü’l-mülkü ve lehü’l-hamdü ve hüve alâ külli şey’in kadîr. Allâhümme lâ mânia limâ a‘tayte ve lâ mu‘tıye limâ mena‘te ve lâ yenfeu ze’l-ceddi minke’l-cedd.",
            meaning = "Allah’tan başka ilah yoktur; O tektir, ortağı yoktur. Mülk O’nundur, hamd O’nadır; O her şeye gücü yetendir. Allah’ım! Senin verdiğine engel olacak, engel olduğunu da verecek yoktur. Varlık sahibine varlığı senin katında fayda vermez.",
            type = StepType.PRAYER,
            source = "Buhârî, Ezân, 844"
        ),
        NamazTesbihatiStep(
            title = "3. Sübhânallah",
            textArabic = "سُبْحَانَ اللّٰهِ",
            textTurkish = "Sübhânallah",
            meaning = "Allah her türlü noksandan uzaktır.",
            type = StepType.COUNTER,
            targetCount = 33,
            source = "Müslim, Mesâcid, 597"
        ),
        NamazTesbihatiStep(
            title = "4. Elhamdülillâh",
            textArabic = "اَلْحَمْدُ لِلّٰهِ",
            textTurkish = "Elhamdülillâh",
            meaning = "Hamd Allah’a mahsustur.",
            type = StepType.COUNTER,
            targetCount = 33,
            source = "Müslim, Mesâcid, 597"
        ),
        NamazTesbihatiStep(
            title = "5. Allâhu Ekber",
            textArabic = "اَللّٰهُ أَكْبَرُ",
            textTurkish = "Allâhu ekber",
            meaning = "Allah en büyüktür.",
            type = StepType.COUNTER,
            targetCount = 33,
            source = "Müslim, Mesâcid, 597"
        ),
        NamazTesbihatiStep(
            title = "6. Yüzü Tamamlama (Tevhid)",
            textArabic = "لَا إِلٰهَ إِلَّا اللّٰهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            textTurkish = "Lâ ilâhe illallâhü vahdehû lâ şerîke leh, lehü’l-mülkü ve lehü’l-hamdü ve hüve alâ külli şey’in kadîr.",
            meaning = "Allah’tan başka ilah yoktur; O tektir, ortağı yoktur. Mülk O’nundur, hamd O’nadır; O her şeye gücü yetendir.",
            type = StepType.PRAYER,
            source = "Müslim, Mesâcid, 597"
        ),
        NamazTesbihatiStep(
            title = "7. Namaz Sonrası Dua",
            textArabic = "اَللّٰهُمَّ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً، وَفِي الْآخِرَةِ حَسَنَةً، وَقِنَا عَذَابَ النَّارِ",
            textTurkish = "Allâhümme rabbenâ âtinâ fi’d-dünyâ haseneten ve fi’l-âhirati haseneten ve kınâ azâbe’n-nâr.",
            meaning = "Allah’ım, Rabbimiz! Bize dünyada iyilik ver, âhirette de iyilik ver ve bizi cehennem azabından koru.",
            type = StepType.PRAYER,
            source = "Buhârî, Daavât, 6389"
        ),
        NamazTesbihatiStep(
            title = "8. Tamamlandı",
            textArabic = "",
            textTurkish = "Kabûl Olsun",
            meaning = "Namaz tesbihatınız tamamlanmıştır. Allah dualarınızı ve tesbihatınızı kabul eylesin.",
            type = StepType.COMPLETED
        )
    )
}
