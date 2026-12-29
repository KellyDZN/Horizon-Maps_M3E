package com.headunit.launcher

/** The text of the buzz on touch. */
internal object I18nTouch {
    private val keys = listOf("Vibrate on touch")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Trillen bij aanraken"
            "de" -> "Vibrieren beim Tippen"
            "fr" -> "Vibrer au toucher"
            "es", "esar", "esmx" -> "Vibrar al tocar"
            "it" -> "Vibrazione al tocco"
            "pt", "ptbr" -> "Vibrar ao tocar"
            "pl" -> "Wibracje przy dotyku"
            "th" -> "สั่นเมื่อแตะ"
            "ja" -> "タップ時に振動"
            "id" -> "Getar saat disentuh"
            "bg" -> "Вибрация при докосване"
            "sl" -> "Vibriranje ob dotiku"
            "ro" -> "Vibrare la atingere"
            "eu" -> "Dardara ukitzean"
            "zh", "zhhk" -> "觸碰時震動"
            "el" -> "Δόνηση στο άγγιγμα"
            "cs" -> "Vibrace při dotyku"
            "fi" -> "Värinä kosketettaessa"
            "zhs" -> "触摸时振动"
            "sk" -> "Vibrácie pri dotyku"
            "da" -> "Vibrer ved berøring"
            "hr", "bs" -> "Vibracija na dodir"
            "ms" -> "Bergetar apabila disentuh"
            "hu" -> "Rezgés érintéskor"
            "tr" -> "Dokununca titret"
            "sr" -> "Vibracija na dodir"
            "ar" -> "الاهتزاز عند اللمس"
            "he" -> "רטט במגע"
            "ur" -> "چھونے پر وائبریشن"
            "sv" -> "Vibrera vid tryck"
            "kn" -> "ಸ್ಪರ್ಶಿಸಿದಾಗ ಕಂಪನ"
            "mr" -> "स्पर्श केल्यावर कंपन"
            "nb" -> "Vibrer ved trykk"
            "ru" -> "Вибрация при касании"
            "uk" -> "Вібрація при дотику"
            "vi" -> "Rung khi chạm"
            "ml" -> "തൊടുമ്പോൾ വൈബ്രേഷൻ"
            "ta" -> "தொடும்போது அதிர்வு"
            "te" -> "తాకినప్పుడు వైబ్రేషన్"
            "ko" -> "터치 시 진동"
            "ca" -> "Vibra en tocar"
            "sq" -> "Dridhje në prekje"
            "mk" -> "Вибрации при допир"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
