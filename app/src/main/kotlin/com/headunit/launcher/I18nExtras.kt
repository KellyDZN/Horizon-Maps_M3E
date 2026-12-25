package com.headunit.launcher

/** The page for what only this version has, and the animation switch. */
internal object I18nExtras {
    private val en: List<String> = listOf("My M3E extras", "Everything only this version has", "Animations", "Springy Material 3 Expressive movement")

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("Mijn M3E-extra's", "Alles wat alleen deze versie heeft", "Animaties", "Verende Material 3 Expressive-bewegingen"),
        "de" to listOf("Meine M3E-Extras", "Alles, was nur diese Version kann", "Animationen", "Federnde Bewegungen im Material 3 Expressive-Stil"),
        "fr" to listOf("Mes extras M3E", "Tout ce que seule cette version propose", "Animations", "Mouvements souples Material 3 Expressive"),
        "es" to listOf("Mis extras M3E", "Todo lo que solo tiene esta versión", "Animaciones", "Movimiento elástico Material 3 Expressive"),
        "it" to listOf("I miei extra M3E", "Tutto ciò che ha solo questa versione", "Animazioni", "Movimenti elastici Material 3 Expressive"),
        "pt" to listOf("Os meus extras M3E", "Tudo o que só esta versão tem", "Animações", "Movimento elástico Material 3 Expressive"),
        "ptbr" to listOf("Meus extras M3E", "Tudo que só esta versão tem", "Animações", "Movimento elástico Material 3 Expressive"),
        "pl" to listOf("Moje dodatki M3E", "Wszystko, co ma tylko ta wersja", "Animacje", "Sprężyste ruchy w stylu Material 3 Expressive"),
        "th" to listOf("ส่วนเสริม M3E ของฉัน", "ทุกอย่างที่มีเฉพาะในเวอร์ชันนี้", "ภาพเคลื่อนไหว", "การเคลื่อนไหวเด้งแบบ Material 3 Expressive"),
        "ja" to listOf("M3E 追加機能", "このバージョンだけの機能すべて", "アニメーション", "弾むような Material 3 Expressive の動き"),
        "id" to listOf("Ekstra M3E saya", "Semua yang hanya ada di versi ini", "Animasi", "Gerakan lentur Material 3 Expressive"),
        "bg" to listOf("Моите M3E добавки", "Всичко, което има само тази версия", "Анимации", "Пружиниращи движения Material 3 Expressive"),
        "sl" to listOf("Moji dodatki M3E", "Vse, kar ima samo ta različica", "Animacije", "Prožni gibi Material 3 Expressive"),
        "ro" to listOf("Extrasele mele M3E", "Tot ce are doar această versiune", "Animații", "Mișcări elastice Material 3 Expressive"),
        "eu" to listOf("Nire M3E gehigarriak", "Bertsio honek bakarrik duen guztia", "Animazioak", "Material 3 Expressive mugimendu malguak"),
        "zh" to listOf("我的 M3E 附加功能", "僅此版本擁有的所有功能", "動畫", "彈性的 Material 3 Expressive 動態效果"),
        "zhhk" to listOf("我的 M3E 附加功能", "只有此版本才有的所有功能", "動畫", "彈性的 Material 3 Expressive 動態效果"),
        "zhs" to listOf("我的 M3E 附加功能", "仅此版本拥有的所有功能", "动画", "弹性的 Material 3 Expressive 动态效果"),
        "el" to listOf("Τα M3E πρόσθετά μου", "Όλα όσα έχει μόνο αυτή η έκδοση", "Κινήσεις", "Ελαστική κίνηση Material 3 Expressive"),
        "cs" to listOf("Moje doplňky M3E", "Vše, co má jen tato verze", "Animace", "Pružné pohyby Material 3 Expressive"),
        "sk" to listOf("Moje doplnky M3E", "Všetko, čo má len táto verzia", "Animácie", "Pružné pohyby Material 3 Expressive"),
        "fi" to listOf("Omat M3E-lisät", "Kaikki, mitä vain tässä versiossa on", "Animaatiot", "Joustava Material 3 Expressive -liike"),
        "da" to listOf("Mine M3E-ekstraer", "Alt, som kun denne version har", "Animationer", "Fjedrende Material 3 Expressive-bevægelser"),
        "nb" to listOf("Mine M3E-tillegg", "Alt som bare denne versjonen har", "Animasjoner", "Spretne Material 3 Expressive-bevegelser"),
        "sv" to listOf("Mina M3E-extrafunktioner", "Allt som bara den här versionen har", "Animationer", "Fjädrande Material 3 Expressive-rörelser"),
        "hr" to listOf("Moji M3E dodaci", "Sve što ima samo ova verzija", "Animacije", "Elastični pokreti Material 3 Expressive"),
        "bs" to listOf("Moji M3E dodaci", "Sve što ima samo ova verzija", "Animacije", "Elastični pokreti Material 3 Expressive"),
        "sr" to listOf("Моји M3E додаци", "Све што има само ова верзија", "Анимације", "Еластични покрети Material 3 Expressive"),
        "mk" to listOf("Мои M3E додатоци", "Сè што има само оваа верзија", "Анимации", "Еластични движења Material 3 Expressive"),
        "ms" to listOf("Ekstra M3E saya", "Semua yang hanya ada dalam versi ini", "Animasi", "Gerakan anjal Material 3 Expressive"),
        "hu" to listOf("Saját M3E extrák", "Minden, ami csak ebben a verzióban van", "Animációk", "Rugalmas Material 3 Expressive mozgás"),
        "tr" to listOf("M3E ekstralarım", "Yalnızca bu sürümde olan her şey", "Animasyonlar", "Yaylanan Material 3 Expressive hareketleri"),
        "ar" to listOf("إضافات M3E الخاصة بي", "كل ما يميز هذا الإصدار وحده", "الرسوم المتحركة", "حركة مرنة بأسلوب Material 3 Expressive"),
        "he" to listOf("התוספות M3E שלי", "כל מה שיש רק בגרסה הזו", "הנפשות", "תנועה קפיצית בסגנון Material 3 Expressive"),
        "ur" to listOf("میرے M3E اضافے", "وہ سب کچھ جو صرف اس ورژن میں ہے", "اینیمیشنز", "لچکدار Material 3 Expressive حرکت"),
        "ru" to listOf("Мои дополнения M3E", "Всё, что есть только в этой версии", "Анимации", "Пружинящие движения Material 3 Expressive"),
        "uk" to listOf("Мої додатки M3E", "Усе, що є лише в цій версії", "Анімації", "Пружні рухи Material 3 Expressive"),
        "vi" to listOf("Phần bổ sung M3E của tôi", "Mọi thứ chỉ phiên bản này có", "Hiệu ứng chuyển động", "Chuyển động đàn hồi Material 3 Expressive"),
        "kn" to listOf("ನನ್ನ M3E ಹೆಚ್ಚುವರಿಗಳು", "ಈ ಆವೃತ್ತಿಯಲ್ಲಿ ಮಾತ್ರ ಇರುವ ಎಲ್ಲವೂ", "ಅನಿಮೇಷನ್‌ಗಳು", "ಪುಟಿಯುವ Material 3 Expressive ಚಲನೆ"),
        "mr" to listOf("माझे M3E अतिरिक्त", "फक्त या आवृत्तीत असलेले सर्व काही", "अॅनिमेशन", "उसळती Material 3 Expressive हालचाल"),
        "ml" to listOf("എന്റെ M3E അധികങ്ങൾ", "ഈ പതിപ്പിൽ മാത്രമുള്ളതെല്ലാം", "ആനിമേഷനുകൾ", "സ്പ്രിംഗ് പോലുള്ള Material 3 Expressive ചലനം"),
        "ta" to listOf("என் M3E கூடுதல்கள்", "இந்தப் பதிப்பில் மட்டும் உள்ள அனைத்தும்", "அசைவூட்டங்கள்", "துள்ளலான Material 3 Expressive அசைவு"),
        "te" to listOf("నా M3E అదనాలు", "ఈ వెర్షన్‌లో మాత్రమే ఉన్నవన్నీ", "యానిమేషన్లు", "స్ప్రింగ్ లాంటి Material 3 Expressive కదలిక"),
        "ko" to listOf("내 M3E 추가 기능", "이 버전에만 있는 모든 것", "애니메이션", "통통 튀는 Material 3 Expressive 움직임"),
        "ca" to listOf("Els meus extres M3E", "Tot el que només té aquesta versió", "Animacions", "Moviment elàstic Material 3 Expressive"),
        "sq" to listOf("Shtesat e mia M3E", "Gjithçka që ka vetëm ky version", "Animacione", "Lëvizje elastike Material 3 Expressive"),
        "esar" to listOf("Mis extras M3E", "Todo lo que solo tiene esta versión", "Animaciones", "Movimiento elástico Material 3 Expressive"),
        "esmx" to listOf("Mis extras M3E", "Todo lo que solo tiene esta versión", "Animaciones", "Movimiento elástico Material 3 Expressive"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
