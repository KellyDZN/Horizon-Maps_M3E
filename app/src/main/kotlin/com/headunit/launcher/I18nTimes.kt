package com.headunit.launcher

/** The texts of realistic arrival times. */
internal object I18nTimes {
    private val keys = listOf("Realistic arrival times", "Adds time for roadworks and busy stretches, most on long motorway trips. Off shows the map service's own times", "Correction for short trips", "Correction for long trips", "Up to about {0}", "From about {0}")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Realistische aankomsttijden|Telt tijd bij voor wegwerkzaamheden en drukte, het meest op lange snelwegritten. Uit toont de tijden van de kaartdienst|Correctie voor korte ritten|Correctie voor lange ritten|Tot ongeveer {0}|Vanaf ongeveer {0}"
            "de" -> "Realistische Ankunftszeiten|Rechnet Zeit für Baustellen und dichten Verkehr dazu, am meisten auf langen Autobahnfahrten. Aus zeigt die Zeiten des Kartendienstes|Korrektur für kurze Strecken|Korrektur für lange Strecken|Bis etwa {0}|Ab etwa {0}"
            "fr" -> "Heures d'arrivée réalistes|Ajoute du temps pour les travaux et le trafic dense, surtout sur les longs trajets d'autoroute. Désactivé : temps du service de cartes|Correction pour les trajets courts|Correction pour les longs trajets|Jusqu'à environ {0}|À partir d'environ {0}"
            "es", "esar", "esmx" -> "Horas de llegada realistas|Añade tiempo por obras y tráfico denso, sobre todo en viajes largos por autopista. Desactivado: tiempos del servicio de mapas|Corrección para viajes cortos|Corrección para viajes largos|Hasta unos {0}|Desde unos {0}"
            "it" -> "Orari di arrivo realistici|Aggiunge tempo per cantieri e traffico intenso, soprattutto nei lunghi viaggi in autostrada. Disattivato: tempi del servizio mappe|Correzione per viaggi brevi|Correzione per viaggi lunghi|Fino a circa {0}|Da circa {0}"
            "pt", "ptbr" -> "Horas de chegada realistas|Acrescenta tempo para obras e trânsito intenso, sobretudo em viagens longas de autoestrada. Desligado: tempos do serviço de mapas|Correção para viagens curtas|Correção para viagens longas|Até cerca de {0}|A partir de cerca de {0}"
            "pl" -> "Realistyczne godziny przyjazdu|Dolicza czas na roboty drogowe i duży ruch, najwięcej na długich trasach autostradą. Wyłączone: czasy serwisu map|Korekta dla krótkich tras|Korekta dla długich tras|Do około {0}|Od około {0}"
            "th" -> "เวลาถึงที่สมจริง|เพิ่มเวลาสำหรับงานก่อสร้างและช่วงรถหนาแน่น มากที่สุดในทางด่วนระยะไกล ปิดจะแสดงเวลาของบริการแผนที่|ปรับแก้ระยะสั้น|ปรับแก้ระยะไกล|ไม่เกินประมาณ {0}|ตั้งแต่ประมาณ {0}"
            "ja" -> "現実的な到着時刻|工事や混雑の分の時間を加えます。長い高速道路で最も多くなります。オフでは地図サービスの時間を表示|短距離の補正|長距離の補正|約 {0} まで|約 {0} から"
            "id" -> "Waktu tiba realistis|Menambah waktu untuk perbaikan jalan dan ruas padat, terbanyak di perjalanan tol jauh. Mati: waktu dari layanan peta|Koreksi perjalanan pendek|Koreksi perjalanan jauh|Hingga sekitar {0}|Mulai sekitar {0}"
            "bg" -> "Реалистично време на пристигане|Добавя време за ремонти и натоварени участъци, най-много при дълги пътувания по магистрала. Изключено: времената на картографската услуга|Корекция за кратки пътувания|Корекция за дълги пътувания|До около {0}|От около {0}"
            "sl" -> "Realni časi prihoda|Doda čas za dela na cesti in gost promet, največ na dolgih avtocestnih vožnjah. Izklopljeno: časi storitve zemljevidov|Popravek za kratke poti|Popravek za dolge poti|Do približno {0}|Od približno {0}"
            "ro" -> "Ore de sosire realiste|Adaugă timp pentru lucrări și trafic aglomerat, mai ales pe drumuri lungi de autostradă. Oprit: timpii serviciului de hărți|Corecție pentru drumuri scurte|Corecție pentru drumuri lungi|Până la circa {0}|De la circa {0}"
            "eu" -> "Iriste-ordu errealistak|Denbora gehitzen du obretarako eta trafiko handirako, batez ere autobideko bidaia luzeetan. Itzalita: mapa-zerbitzuaren denborak|Bidaia laburren zuzenketa|Bidaia luzeen zuzenketa|{0} arte gutxi gorabehera|{0} ingurutik aurrera"
            "zh", "zhhk" -> "實際抵達時間|為施工與繁忙路段加上時間，長途高速公路加最多。關閉則顯示地圖服務的時間|短途修正|長途修正|約 {0} 以內|約 {0} 以上"
            "zhs" -> "实际到达时间|为施工和繁忙路段加上时间，长途高速公路加得最多。关闭则显示地图服务的时间|短途修正|长途修正|约 {0} 以内|约 {0} 以上"
            "el" -> "Ρεαλιστικές ώρες άφιξης|Προσθέτει χρόνο για έργα και πυκνή κίνηση, περισσότερο σε μεγάλα ταξίδια σε αυτοκινητόδρομο. Ανενεργό: χρόνοι της υπηρεσίας χαρτών|Διόρθωση για μικρές διαδρομές|Διόρθωση για μεγάλες διαδρομές|Έως περίπου {0}|Από περίπου {0}"
            "cs" -> "Realistické časy příjezdu|Přidá čas na práce na silnici a hustý provoz, nejvíce na dlouhých cestách po dálnici. Vypnuto: časy mapové služby|Korekce pro krátké cesty|Korekce pro dlouhé cesty|Asi do {0}|Asi od {0}"
            "fi" -> "Todenmukaiset saapumisajat|Lisää aikaa tietöille ja ruuhkaisille osuuksille, eniten pitkillä moottoritiematkoilla. Pois: karttapalvelun omat ajat|Korjaus lyhyille matkoille|Korjaus pitkille matkoille|Noin {0} asti|Noin {0} alkaen"
            "sk" -> "Realistické časy príchodu|Pridá čas na práce na ceste a hustú premávku, najviac na dlhých cestách po diaľnici. Vypnuté: časy mapovej služby|Korekcia pre krátke cesty|Korekcia pre dlhé cesty|Asi do {0}|Asi od {0}"
            "da" -> "Realistiske ankomsttider|Lægger tid til for vejarbejde og tæt trafik, mest på lange motorvejsture. Fra viser korttjenestens egne tider|Korrektion for korte ture|Korrektion for lange ture|Op til ca. {0}|Fra ca. {0}"
            "hr", "bs" -> "Realna vremena dolaska|Dodaje vrijeme za radove i gust promet, najviše na dugim putovanjima autocestom. Isključeno: vremena kartografske usluge|Korekcija za kratka putovanja|Korekcija za duga putovanja|Do oko {0}|Od oko {0}"
            "sr" -> "Реална времена доласка|Додаје време за радове и густ саобраћај, највише на дугим путовањима аутопутем. Искључено: времена услуге мапа|Корекција за кратка путовања|Корекција за дуга путовања|До око {0}|Од око {0}"
            "ms" -> "Waktu tiba realistik|Menambah masa untuk kerja jalan dan trafik sesak, terbanyak pada perjalanan lebuh raya jauh. Mati: masa perkhidmatan peta|Pembetulan perjalanan pendek|Pembetulan perjalanan jauh|Hingga kira-kira {0}|Dari kira-kira {0}"
            "hu" -> "Reális érkezési idők|Időt ad hozzá útépítésre és sűrű forgalomra, legtöbbet hosszú autópályás utakon. Kikapcsolva a térképszolgáltatás idői|Korrekció rövid utakra|Korrekció hosszú utakra|Kb. {0} távolságig|Kb. {0} távolságtól"
            "tr" -> "Gerçekçi varış saatleri|Yol çalışması ve yoğun kesimler için süre ekler, en çok uzun otoyol yolculuklarında. Kapalı: harita hizmetinin süreleri|Kısa yolculuk düzeltmesi|Uzun yolculuk düzeltmesi|Yaklaşık {0} altı|Yaklaşık {0} üstü"
            "ar" -> "أوقات وصول واقعية|يضيف وقتًا لأعمال الطرق والازدحام، والأكثر في رحلات الطرق السريعة الطويلة. الإيقاف يعرض أوقات خدمة الخرائط|تصحيح الرحلات القصيرة|تصحيح الرحلات الطويلة|حتى حوالي {0}|من حوالي {0}"
            "he" -> "זמני הגעה מציאותיים|מוסיף זמן לעבודות בכביש ולעומס, בעיקר בנסיעות ארוכות בכביש מהיר. כבוי: הזמנים של שירות המפות|תיקון לנסיעות קצרות|תיקון לנסיעות ארוכות|עד כ-{0}|מכ-{0}"
            "ur" -> "حقیقت پسند آمد کے اوقات|سڑک کے کام اور رش کے لیے وقت شامل کرتا ہے، زیادہ تر لمبے موٹروے سفر پر۔ بند ہو تو نقشہ سروس کے اوقات|مختصر سفر کی درستی|لمبے سفر کی درستی|تقریباً {0} تک|تقریباً {0} سے"
            "sv" -> "Realistiska ankomsttider|Lägger till tid för vägarbeten och tät trafik, mest på långa motorvägsresor. Av visar karttjänstens egna tider|Korrigering för korta resor|Korrigering för långa resor|Upp till ca {0}|Från ca {0}"
            "kn" -> "ವಾಸ್ತವಿಕ ಆಗಮನ ಸಮಯ|ರಸ್ತೆ ಕಾಮಗಾರಿ ಮತ್ತು ದಟ್ಟಣೆಗೆ ಸಮಯ ಸೇರಿಸುತ್ತದೆ, ದೀರ್ಘ ಹೆದ್ದಾರಿ ಪ್ರಯಾಣಗಳಲ್ಲಿ ಹೆಚ್ಚು. ಆಫ್ ಆದರೆ ನಕ್ಷೆ ಸೇವೆಯ ಸಮಯ|ಚಿಕ್ಕ ಪ್ರಯಾಣ ತಿದ್ದುಪಡಿ|ದೀರ್ಘ ಪ್ರಯಾಣ ತಿದ್ದುಪಡಿ|ಸುಮಾರು {0} ವರೆಗೆ|ಸುಮಾರು {0} ಇಂದ"
            "mr" -> "वास्तववादी पोहोचण्याची वेळ|रस्त्याची कामे आणि गर्दीसाठी वेळ जोडते, लांब महामार्ग प्रवासात सर्वाधिक. बंद असल्यास नकाशा सेवेच्या वेळा|छोट्या प्रवासाची दुरुस्ती|लांब प्रवासाची दुरुस्ती|सुमारे {0} पर्यंत|सुमारे {0} पासून"
            "nb" -> "Realistiske ankomsttider|Legger til tid for veiarbeid og tett trafikk, mest på lange motorveiturer. Av viser karttjenestens egne tider|Korreksjon for korte turer|Korreksjon for lange turer|Opptil ca. {0}|Fra ca. {0}"
            "ru" -> "Реалистичное время прибытия|Добавляет время на ремонт дорог и плотное движение, больше всего в дальних поездках по автомагистрали. Выкл.: время картографического сервиса|Поправка для коротких поездок|Поправка для дальних поездок|Примерно до {0}|Примерно от {0}"
            "uk" -> "Реалістичний час прибуття|Додає час на ремонт доріг і щільний рух, найбільше в далеких поїздках автомагістраллю. Вимк.: час картографічного сервісу|Поправка для коротких поїздок|Поправка для далеких поїздок|Приблизно до {0}|Приблизно від {0}"
            "vi" -> "Giờ đến thực tế|Cộng thêm thời gian cho công trường và đoạn đông xe, nhiều nhất ở chuyến cao tốc dài. Tắt: thời gian của dịch vụ bản đồ|Hiệu chỉnh chuyến ngắn|Hiệu chỉnh chuyến dài|Đến khoảng {0}|Từ khoảng {0}"
            "ml" -> "യാഥാർത്ഥ്യമായ എത്തിച്ചേരൽ സമയം|റോഡ് പണിക്കും തിരക്കിനും സമയം ചേർക്കുന്നു, ദീർഘ ഹൈവേ യാത്രകളിൽ കൂടുതൽ. ഓഫ് ആണെങ്കിൽ മാപ്പ് സേവനത്തിന്റെ സമയം|ചെറിയ യാത്രകളുടെ തിരുത്തൽ|ദീർഘ യാത്രകളുടെ തിരുത്തൽ|ഏകദേശം {0} വരെ|ഏകദേശം {0} മുതൽ"
            "ta" -> "நடைமுறை வருகை நேரம்|சாலைப் பணிகள் மற்றும் நெரிசலுக்கு நேரம் சேர்க்கிறது, நீண்ட நெடுஞ்சாலைப் பயணங்களில் அதிகம். அணைத்தால் வரைபட சேவையின் நேரம்|குறுகிய பயணத் திருத்தம்|நீண்ட பயணத் திருத்தம்|சுமார் {0} வரை|சுமார் {0} முதல்"
            "te" -> "వాస్తవిక చేరే సమయం|రోడ్డు పనులు, రద్దీ కోసం సమయం జోడిస్తుంది, దూర హైవే ప్రయాణాల్లో ఎక్కువ. ఆఫ్ అయితే మ్యాప్ సేవ సమయాలు|చిన్న ప్రయాణాల సవరణ|దూర ప్రయాణాల సవరణ|సుమారు {0} వరకు|సుమారు {0} నుండి"
            "ko" -> "현실적인 도착 시간|공사와 혼잡 구간의 시간을 더합니다. 긴 고속도로 주행에서 가장 많습니다. 끄면 지도 서비스의 시간을 표시|짧은 주행 보정|긴 주행 보정|약 {0}까지|약 {0}부터"
            "ca" -> "Hores d'arribada realistes|Afegeix temps per obres i trànsit dens, sobretot en viatges llargs per autopista. Desactivat: temps del servei de mapes|Correcció per a viatges curts|Correcció per a viatges llargs|Fins a uns {0}|Des d'uns {0}"
            "sq" -> "Orë mbërritjeje realiste|Shton kohë për punime dhe trafik të dendur, më shumë në udhëtime të gjata në autostradë. Fikur: kohët e shërbimit të hartave|Korrigjim për udhëtime të shkurtra|Korrigjim për udhëtime të gjata|Deri rreth {0}|Nga rreth {0}"
            "mk" -> "Реално време на пристигнување|Додава време за работи на пат и густ сообраќај, најмногу на долги патувања по автопат. Исклучено: времињата на картографската услуга|Корекција за кратки патувања|Корекција за долги патувања|До околу {0}|Од околу {0}"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
