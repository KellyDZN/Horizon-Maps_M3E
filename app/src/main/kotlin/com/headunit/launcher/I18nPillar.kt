package com.headunit.launcher

/** The texts of the lasting curve display and the rest areas switch. */
internal object I18nPillar {
    private val keys = listOf("straight", "gentle", "Look for rest areas", "Options")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "recht|flauw|Rustplaatsen zoeken|Opties"
            "de" -> "gerade|leicht|Raststätten suchen|Optionen"
            "fr" -> "droit|léger|Chercher les aires de repos|Options"
            "es", "esar", "esmx" -> "recta|suave|Buscar áreas de descanso|Opciones"
            "it" -> "dritto|lieve|Cerca aree di sosta|Opzioni"
            "pt", "ptbr" -> "reta|suave|Procurar áreas de descanso|Opções"
            "pl" -> "prosto|łagodny|Szukaj miejsc odpoczynku|Opcje"
            "th" -> "ทางตรง|โค้งเบา|ค้นหาจุดพักรถ|ตัวเลือก"
            "ja" -> "直線|緩やか|休憩施設を探す|設定"
            "id" -> "lurus|landai|Cari rest area|Opsi"
            "bg" -> "право|плавен|Търсене на места за почивка|Опции"
            "sl" -> "ravno|blag|Išči počivališča|Možnosti"
            "ro" -> "drept|lină|Caută zone de odihnă|Opțiuni"
            "eu" -> "zuzen|leuna|Bilatu atsedenlekuak|Aukerak"
            "zh", "zhhk" -> "直路|緩彎|搜尋休息站|設定"
            "zhs" -> "直路|缓弯|搜索服务区|设置"
            "el" -> "ευθεία|ήπια|Αναζήτηση χώρων στάθμευσης|Επιλογές"
            "cs" -> "rovně|mírná|Hledat odpočívadla|Možnosti"
            "fi" -> "suora|loiva|Etsi levähdysalueita|Asetukset"
            "sk" -> "rovno|mierna|Hľadať odpočívadlá|Možnosti"
            "da" -> "lige|blødt|Find rastepladser|Valg"
            "hr", "bs" -> "ravno|blagi|Traži odmorišta|Opcije"
            "sr" -> "pravo|blaga|Traži odmorišta|Opcije"
            "ms" -> "lurus|landai|Cari kawasan rehat|Pilihan"
            "hu" -> "egyenes|enyhe|Pihenőhelyek keresése|Opciók"
            "tr" -> "düz|hafif|Dinlenme tesislerini ara|Ayarlar"
            "ar" -> "مستقيم|خفيف|البحث عن استراحات|خيارات"
            "he" -> "ישר|מתון|חיפוש תחנות מנוחה|הגדרות"
            "ur" -> "سیدھا|ہلکا|آرام گاہیں تلاش کریں|اختیارات"
            "sv" -> "rakt|svag|Sök rastplatser|Val"
            "kn" -> "ನೇರ|ಸೌಮ್ಯ|ವಿಶ್ರಾಂತಿ ತಾಣ ಹುಡುಕಿ|ಆಯ್ಕೆ"
            "mr" -> "सरळ|सौम्य|विश्रांती थांबे शोधा|पर्याय"
            "nb" -> "rett|slak|Finn rasteplasser|Valg"
            "ru" -> "прямо|плавный|Искать места отдыха|Опции"
            "uk" -> "прямо|плавний|Шукати місця відпочинку|Опції"
            "vi" -> "thẳng|cong nhẹ|Tìm trạm dừng nghỉ|Cài đặt"
            "ml" -> "നേരെ|ചെറുവളവ്|വിശ്രമകേന്ദ്രങ്ങൾ തിരയുക|ഓപ്ഷൻ"
            "ta" -> "நேர்|மென்மை|ஓய்வு இடங்களைத் தேடு|அமைப்பு"
            "te" -> "నేరుగా|స్వల్పం|విశ్రాంతి ప్రదేశాలు వెతుకు|ఎంపికలు"
            "ko" -> "직선|완만|휴게소 찾기|설정"
            "ca" -> "recte|suau|Cerca àrees de descans|Opcions"
            "sq" -> "drejt|e lehtë|Kërko vende pushimi|Opsione"
            "mk" -> "право|блага|Барај одморалишта|Опции"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
