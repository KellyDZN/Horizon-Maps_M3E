package com.headunit.launcher

/** The texts of the trip card's pages: the short name for rest areas, and the empty list of warnings. */
internal object I18nTripCard {
    fun rows(code: String): List<Pair<String, String>> {
        val (rest, none) = when (code) {
            "nl" -> "Pauze" to "Geen meldingen op de route"
            "de" -> "Rast" to "Keine Meldungen voraus"
            "fr" -> "Pause" to "Aucune alerte devant"
            "es", "esar", "esmx" -> "Descanso" to "Sin avisos por delante"
            "it" -> "Sosta" to "Nessun avviso davanti"
            "pt", "ptbr" -> "Pausa" to "Sem alertas à frente"
            "pl" -> "Postój" to "Brak ostrzeżeń przed tobą"
            "th" -> "จุดพัก" to "ไม่มีการแจ้งเตือนข้างหน้า"
            "ja" -> "休憩" to "この先の警告はありません"
            "id" -> "Istirahat" to "Tidak ada peringatan di depan"
            "bg" -> "Почивка" to "Няма предупреждения напред"
            "sl" -> "Postanek" to "Ni opozoril na poti"
            "ro" -> "Pauză" to "Nicio avertizare în față"
            "eu" -> "Atsedena" to "Abisurik ez aurrean"
            "zh", "zhhk" -> "休息" to "前方沒有警示"
            "zhs" -> "休息" to "前方没有警示"
            "el" -> "Στάση" to "Καμία προειδοποίηση μπροστά"
            "cs" -> "Pauza" to "Žádná varování vpředu"
            "fi" -> "Tauko" to "Ei varoituksia edessä"
            "sk" -> "Pauza" to "Žiadne varovania vpredu"
            "da" -> "Pause" to "Ingen advarsler forude"
            "hr", "bs" -> "Odmor" to "Nema upozorenja na putu"
            "sr" -> "Odmor" to "Nema upozorenja na putu"
            "ms" -> "Rehat" to "Tiada amaran di hadapan"
            "hu" -> "Pihenő" to "Nincs figyelmeztetés előtted"
            "tr" -> "Mola" to "İleride uyarı yok"
            "ar" -> "استراحة" to "لا تحذيرات أمامك"
            "he" -> "הפסקה" to "אין אזהרות בהמשך"
            "ur" -> "آرام" to "آگے کوئی انتباہ نہیں"
            "sv" -> "Rast" to "Inga varningar framåt"
            "kn" -> "ವಿಶ್ರಾಂತಿ" to "ಮುಂದೆ ಎಚ್ಚರಿಕೆಗಳಿಲ್ಲ"
            "mr" -> "विश्रांती" to "पुढे कोणतीही सूचना नाही"
            "nb" -> "Pause" to "Ingen varsler forut"
            "ru" -> "Отдых" to "Впереди нет предупреждений"
            "uk" -> "Відпочинок" to "Попереду немає попереджень"
            "vi" -> "Nghỉ" to "Không có cảnh báo phía trước"
            "ml" -> "വിശ്രമം" to "മുന്നിൽ മുന്നറിയിപ്പുകളില്ല"
            "ta" -> "ஓய்வு" to "முன்னால் எச்சரிக்கைகள் இல்லை"
            "te" -> "విశ్రాంతి" to "ముందు హెచ్చరికలు లేవు"
            "ko" -> "휴식" to "앞에 경고 없음"
            "ca" -> "Descans" to "Cap avís endavant"
            "sq" -> "Pushim" to "Asnjë paralajmërim përpara"
            "mk" -> "Одмор" to "Нема предупредувања напред"
            else -> return emptyList()
        }
        return listOf("Rest" to rest, "No warnings ahead" to none)
    }
}
