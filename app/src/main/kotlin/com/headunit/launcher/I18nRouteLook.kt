package com.headunit.launcher

/** The texts of the upright route choice with the weather on the way, and of its setting. */
internal object I18nRouteLook {
    private val keys = listOf("Less slippery", "Less rain", "Less snow", "Less wind", "Less thunder", "The whole way", "Around {0}", "Near {0}, around {1}", "Choosing a route", "The routes with the weather on the way (upright phone)")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Minder glad|Minder regen|Minder sneeuw|Minder wind|Minder onweer|De hele route|Rond {0}|Bij {0}, rond {1}|Een route kiezen|De routes met het weer onderweg (telefoon rechtop)"
            "de" -> "Weniger Glätte|Weniger Regen|Weniger Schnee|Weniger Wind|Weniger Gewitter|Auf der ganzen Strecke|Gegen {0}|Bei {0}, gegen {1}|Route auswählen|Die Routen mit dem Wetter unterwegs (Handy hochkant)"
            "fr" -> "Moins glissant|Moins de pluie|Moins de neige|Moins de vent|Moins d'orages|Sur tout le trajet|Vers {0}|Près de {0}, vers {1}|Choix de l'itinéraire|Les itinéraires avec la météo en chemin (téléphone vertical)"
            "es", "esar", "esmx" -> "Menos hielo|Menos lluvia|Menos nieve|Menos viento|Menos tormenta|Todo el trayecto|Hacia las {0}|Cerca de {0}, hacia las {1}|Elegir una ruta|Las rutas con el tiempo del camino (teléfono vertical)"
            "it" -> "Meno ghiaccio|Meno pioggia|Meno neve|Meno vento|Meno temporali|Tutto il percorso|Verso le {0}|Vicino a {0}, verso le {1}|Scelta del percorso|I percorsi con il meteo lungo la strada (telefono in verticale)"
            "pt", "ptbr" -> "Menos gelo|Menos chuva|Menos neve|Menos vento|Menos trovoada|Todo o percurso|Por volta das {0}|Perto de {0}, por volta das {1}|Escolher uma rota|As rotas com o tempo no caminho (telefone na vertical)"
            "pl" -> "Mniej ślisko|Mniej deszczu|Mniej śniegu|Mniej wiatru|Mniej burz|Cała trasa|Około {0}|Koło {0}, około {1}|Wybór trasy|Trasy z pogodą po drodze (telefon pionowo)"
            "th" -> "ลื่นน้อยกว่า|ฝนน้อยกว่า|หิมะน้อยกว่า|ลมน้อยกว่า|พายุน้อยกว่า|ตลอดเส้นทาง|ราว {0}|ใกล้ {0} ราว {1}|เลือกเส้นทาง|เส้นทางพร้อมสภาพอากาศระหว่างทาง (โทรศัพท์แนวตั้ง)"
            "ja" -> "凍結が少ない|雨が少ない|雪が少ない|風が弱い|雷雨が少ない|全区間|{0}頃|{0}付近、{1}頃|ルートの選択|途中の天気付きのルート（縦向きのスマホ）"
            "id" -> "Lebih tidak licin|Lebih sedikit hujan|Lebih sedikit salju|Lebih sedikit angin|Lebih sedikit badai|Sepanjang rute|Sekitar {0}|Dekat {0}, sekitar {1}|Memilih rute|Rute dengan cuaca di perjalanan (ponsel tegak)"
            "bg" -> "По-малко хлъзгаво|По-малко дъжд|По-малко сняг|По-малко вятър|По-малко гръмотевици|По целия път|Около {0}|Близо до {0}, около {1}|Избор на маршрут|Маршрутите с времето по пътя (изправен телефон)"
            "sl" -> "Manj poledice|Manj dežja|Manj snega|Manj vetra|Manj neviht|Vsa pot|Okoli {0}|Blizu {0}, okoli {1}|Izbira poti|Poti z vremenom med vožnjo (pokončen telefon)"
            "ro" -> "Mai puțin polei|Mai puțină ploaie|Mai puțină ninsoare|Mai puțin vânt|Mai puține furtuni|Pe tot traseul|În jur de {0}|Lângă {0}, în jur de {1}|Alegerea rutei|Rutele cu vremea de pe drum (telefon vertical)"
            "eu" -> "Izotz gutxiago|Euri gutxiago|Elur gutxiago|Haize gutxiago|Ekaitz gutxiago|Bide osoa|{0} inguruan|{0} ondoan, {1} inguruan|Ibilbidea aukeratzea|Ibilbideak bideko eguraldiarekin (telefonoa zutik)"
            "zh", "zhhk" -> "較少結冰|較少下雨|較少下雪|風較小|較少雷暴|全程|約 {0}|{0} 附近，約 {1}|選擇路線|附沿途天氣的路線（直向手機）"
            "zhs" -> "较少结冰|较少下雨|较少下雪|风较小|较少雷暴|全程|约 {0}|{0} 附近，约 {1}|选择路线|带沿途天气的路线（竖屏手机）"
            "el" -> "Λιγότερος πάγος|Λιγότερη βροχή|Λιγότερο χιόνι|Λιγότερος άνεμος|Λιγότερες καταιγίδες|Όλη η διαδρομή|Γύρω στις {0}|Κοντά σε {0}, γύρω στις {1}|Επιλογή διαδρομής|Οι διαδρομές με τον καιρό στον δρόμο (όρθιο τηλέφωνο)"
            "cs" -> "Méně náledí|Méně deště|Méně sněhu|Méně větru|Méně bouřek|Celá trasa|Kolem {0}|U {0}, kolem {1}|Výběr trasy|Trasy s počasím cestou (telefon na výšku)"
            "fi" -> "Vähemmän liukasta|Vähemmän sadetta|Vähemmän lunta|Vähemmän tuulta|Vähemmän ukkosta|Koko matka|Noin {0}|Lähellä: {0}, noin {1}|Reitin valinta|Reitit ja matkan sää (puhelin pystyssä)"
            "sk" -> "Menej poľadovice|Menej dažďa|Menej snehu|Menej vetra|Menej búrok|Celá trasa|Okolo {0}|Pri {0}, okolo {1}|Výber trasy|Trasy s počasím cestou (telefón na výšku)"
            "da" -> "Mindre glat|Mindre regn|Mindre sne|Mindre vind|Mindre torden|Hele vejen|Omkring {0}|Ved {0}, omkring {1}|Valg af rute|Ruterne med vejret undervejs (telefon på højkant)"
            "hr", "bs" -> "Manje poledice|Manje kiše|Manje snijega|Manje vjetra|Manje grmljavine|Cijeli put|Oko {0}|Blizu {0}, oko {1}|Odabir rute|Rute s vremenom na putu (uspravan telefon)"
            "sr" -> "Manje poledice|Manje kiše|Manje snega|Manje vetra|Manje grmljavine|Ceo put|Oko {0}|Blizu {0}, oko {1}|Izbor rute|Rute sa vremenom na putu (uspravan telefon)"
            "ms" -> "Kurang licin|Kurang hujan|Kurang salji|Kurang angin|Kurang ribut|Sepanjang jalan|Sekitar {0}|Dekat {0}, sekitar {1}|Memilih laluan|Laluan dengan cuaca di perjalanan (telefon menegak)"
            "hu" -> "Kevésbé csúszós|Kevesebb eső|Kevesebb hó|Kevesebb szél|Kevesebb zivatar|Az egész úton|{0} körül|{0} közelében, {1} körül|Útvonal kiválasztása|Az útvonalak az út közbeni időjárással (álló telefon)"
            "tr" -> "Daha az buz|Daha az yağmur|Daha az kar|Daha az rüzgâr|Daha az fırtına|Tüm yol|{0} civarı|{0} yakını, {1} civarı|Rota seçimi|Yol boyunca hava durumuyla rotalar (dik telefon)"
            "ar" -> "انزلاق أقل|مطر أقل|ثلج أقل|رياح أقل|عواصف أقل|طوال الطريق|نحو {0}|قرب {0}، نحو {1}|اختيار المسار|المسارات مع الطقس على الطريق (هاتف عمودي)"
            "he" -> "פחות החלקה|פחות גשם|פחות שלג|פחות רוח|פחות סופות|כל הדרך|בסביבות {0}|ליד {0}, בסביבות {1}|בחירת מסלול|המסלולים עם מזג האוויר בדרך (טלפון זקוף)"
            "ur" -> "کم پھسلن|کم بارش|کم برف|کم ہوا|کم گرج چمک|پورا راستہ|تقریباً {0}|{0} کے قریب، تقریباً {1}|راستے کا انتخاب|راستے اور سفر کا موسم (سیدھا فون)"
            "sv" -> "Mindre halka|Mindre regn|Mindre snö|Mindre vind|Mindre åska|Hela vägen|Runt {0}|Vid {0}, runt {1}|Välja rutt|Rutterna med vädret på vägen (stående telefon)"
            "kn" -> "ಕಡಿಮೆ ಜಾರು|ಕಡಿಮೆ ಮಳೆ|ಕಡಿಮೆ ಹಿಮ|ಕಡಿಮೆ ಗಾಳಿ|ಕಡಿಮೆ ಗುಡುಗು|ಇಡೀ ದಾರಿ|ಸುಮಾರು {0}|{0} ಹತ್ತಿರ, ಸುಮಾರು {1}|ಮಾರ್ಗ ಆಯ್ಕೆ|ದಾರಿಯ ಹವಾಮಾನದೊಂದಿಗೆ ಮಾರ್ಗಗಳು (ನೇರ ಫೋನ್)"
            "mr" -> "कमी निसरडे|कमी पाऊस|कमी बर्फ|कमी वारा|कमी वादळ|संपूर्ण मार्ग|सुमारे {0}|{0} जवळ, सुमारे {1}|मार्ग निवडणे|वाटेतील हवामानासह मार्ग (उभा फोन)"
            "nb" -> "Mindre glatt|Mindre regn|Mindre snø|Mindre vind|Mindre torden|Hele veien|Rundt {0}|Ved {0}, rundt {1}|Velge rute|Rutene med været underveis (stående telefon)"
            "ru" -> "Меньше гололёда|Меньше дождя|Меньше снега|Меньше ветра|Меньше гроз|Весь путь|Около {0}|Рядом: {0}, около {1}|Выбор маршрута|Маршруты с погодой в пути (телефон вертикально)"
            "uk" -> "Менше ожеледиці|Менше дощу|Менше снігу|Менше вітру|Менше гроз|Увесь шлях|Близько {0}|Поруч: {0}, близько {1}|Вибір маршруту|Маршрути з погодою в дорозі (телефон вертикально)"
            "vi" -> "Ít trơn hơn|Ít mưa hơn|Ít tuyết hơn|Ít gió hơn|Ít dông hơn|Cả tuyến đường|Khoảng {0}|Gần {0}, khoảng {1}|Chọn tuyến đường|Các tuyến kèm thời tiết trên đường (điện thoại dọc)"
            "ml" -> "വഴുക്കൽ കുറവ്|മഴ കുറവ്|മഞ്ഞ് കുറവ്|കാറ്റ് കുറവ്|ഇടിമിന്നൽ കുറവ്|മുഴുവൻ വഴി|ഏകദേശം {0}|{0} സമീപം, ഏകദേശം {1}|റൂട്ട് തിരഞ്ഞെടുക്കൽ|വഴിയിലെ കാലാവസ്ഥയോടെ റൂട്ടുകൾ (നിവർന്ന ഫോൺ)"
            "ta" -> "வழுக்கல் குறைவு|மழை குறைவு|பனி குறைவு|காற்று குறைவு|இடி குறைவு|முழு வழி|சுமார் {0}|{0} அருகில், சுமார் {1}|வழியைத் தேர்ந்தெடுத்தல்|வழியில் வானிலையுடன் வழிகள் (நிமிர்ந்த போன்)"
            "te" -> "తక్కువ జారుడు|తక్కువ వర్షం|తక్కువ మంచు|తక్కువ గాలి|తక్కువ ఉరుములు|దారంతా|సుమారు {0}|{0} దగ్గర, సుమారు {1}|మార్గం ఎంచుకోవడం|దారిలో వాతావరణంతో మార్గాలు (నిలువు ఫోన్)"
            "ko" -> "덜 미끄러움|비 적음|눈 적음|바람 적음|뇌우 적음|전체 구간|{0}경|{0} 부근, {1}경|경로 선택|가는 길 날씨가 있는 경로(세로 휴대전화)"
            "ca" -> "Menys gel|Menys pluja|Menys neu|Menys vent|Menys tempesta|Tot el camí|Cap a les {0}|Prop de {0}, cap a les {1}|Triar una ruta|Les rutes amb el temps del camí (telèfon vertical)"
            "sq" -> "Më pak akull|Më pak shi|Më pak borë|Më pak erë|Më pak stuhi|Gjithë rruga|Rreth {0}|Pranë {0}, rreth {1}|Zgjedhja e rrugës|Rrugët me motin gjatë udhëtimit (telefon vertikal)"
            "mk" -> "Помалку мраз|Помалку дожд|Помалку снег|Помалку ветер|Помалку грмежи|Целиот пат|Околу {0}|Близу {0}, околу {1}|Избор на рута|Рутите со времето по пат (исправен телефон)"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
