package com.headunit.launcher

/** The texts of the weather bar on the upright home screen. */
internal object I18nWeatherBar {
    private val keys = listOf("Thunderstorm", "Slippery roads possible", "Snow", "Strong wind", "Rain", "Stays dry", "The next {0} hours", "Now until {0}", "From {0}", "{0} to {1}", "Feels like {0}", "Wind {0}")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Onweer|Kans op gladheid|Sneeuw|Harde wind|Regen|Blijft droog|De komende {0} uur|Nu tot {0}|Vanaf {0}|{0} tot {1}|Voelt als {0}|Wind {0}"
            "de" -> "Gewitter|Glätte möglich|Schnee|Starker Wind|Regen|Bleibt trocken|Die nächsten {0} Stunden|Jetzt bis {0}|Ab {0}|{0} bis {1}|Gefühlt {0}|Wind {0}"
            "fr" -> "Orage|Routes glissantes possibles|Neige|Vent fort|Pluie|Temps sec|Les {0} prochaines heures|Jusqu'à {0}|Dès {0}|{0} à {1}|Ressenti {0}|Vent {0}"
            "es", "esar", "esmx" -> "Tormenta|Posible hielo en la vía|Nieve|Viento fuerte|Lluvia|Sin lluvia|Las próximas {0} horas|Ahora hasta {0}|Desde {0}|{0} a {1}|Sensación {0}|Viento {0}"
            "it" -> "Temporale|Possibile ghiaccio|Neve|Vento forte|Pioggia|Resta asciutto|Le prossime {0} ore|Ora fino alle {0}|Dalle {0}|{0} – {1}|Percepiti {0}|Vento {0}"
            "pt", "ptbr" -> "Trovoada|Piso escorregadio possível|Neve|Vento forte|Chuva|Sem chuva|Próximas {0} horas|Agora até {0}|A partir de {0}|{0} a {1}|Sensação {0}|Vento {0}"
            "pl" -> "Burza|Możliwa śliska droga|Śnieg|Silny wiatr|Deszcz|Bez opadów|Najbliższe {0} godz.|Teraz do {0}|Od {0}|{0} do {1}|Odczuwalna {0}|Wiatr {0}"
            "th" -> "พายุฝนฟ้าคะนอง|ถนนอาจลื่น|หิมะ|ลมแรง|ฝน|ไม่มีฝน|{0} ชั่วโมงข้างหน้า|ตอนนี้ถึง {0}|ตั้งแต่ {0}|{0} ถึง {1}|รู้สึกเหมือน {0}|ลม {0}"
            "ja" -> "雷雨|路面凍結の恐れ|雪|強風|雨|雨の心配なし|今後{0}時間|現在～{0}|{0}から|{0}～{1}|体感 {0}|風 {0}"
            "id" -> "Badai petir|Jalan mungkin licin|Salju|Angin kencang|Hujan|Tetap kering|{0} jam ke depan|Sekarang sampai {0}|Mulai {0}|{0} sampai {1}|Terasa {0}|Angin {0}"
            "bg" -> "Гръмотевична буря|Възможно заледяване|Сняг|Силен вятър|Дъжд|Без валежи|Следващите {0} часа|Сега до {0}|От {0}|{0} до {1}|Усеща се {0}|Вятър {0}"
            "sl" -> "Nevihta|Možna poledica|Sneg|Močan veter|Dež|Ostane suho|Naslednjih {0} ur|Zdaj do {0}|Od {0}|{0} do {1}|Občutek {0}|Veter {0}"
            "ro" -> "Furtună|Posibil polei|Ninsoare|Vânt puternic|Ploaie|Rămâne uscat|Următoarele {0} ore|Acum până la {0}|De la {0}|{0} – {1}|Se simt {0}|Vânt {0}"
            "eu" -> "Ekaitza|Izotza egon daiteke|Elurra|Haize bortitza|Euria|Lehor jarraituko du|Hurrengo {0} orduak|Orain {0} arte|{0}-tik aurrera|{0} – {1}|Sentsazioa {0}|Haizea {0}"
            "zh", "zhhk" -> "雷暴|路面可能濕滑結冰|下雪|強風|下雨|保持乾燥|未來 {0} 小時|現在至 {0}|{0} 起|{0} 至 {1}|體感 {0}|風速 {0}"
            "zhs" -> "雷暴|路面可能结冰湿滑|下雪|大风|下雨|保持干燥|未来 {0} 小时|现在至 {0}|{0} 起|{0} 至 {1}|体感 {0}|风速 {0}"
            "el" -> "Καταιγίδα|Πιθανός παγετός στον δρόμο|Χιόνι|Ισχυρός άνεμος|Βροχή|Χωρίς βροχή|Οι επόμενες {0} ώρες|Τώρα έως {0}|Από {0}|{0} έως {1}|Αίσθηση {0}|Άνεμος {0}"
            "cs" -> "Bouřka|Možné náledí|Sníh|Silný vítr|Déšť|Zůstane sucho|Příštích {0} hodin|Nyní do {0}|Od {0}|{0} až {1}|Pocitově {0}|Vítr {0}"
            "fi" -> "Ukkonen|Liukkaus mahdollista|Lumi|Kova tuuli|Sade|Pysyy kuivana|Seuraavat {0} tuntia|Nyt – {0}|Alkaen {0}|{0} – {1}|Tuntuu kuin {0}|Tuuli {0}"
            "sk" -> "Búrka|Možná poľadovica|Sneh|Silný vietor|Dážď|Zostane sucho|Najbližších {0} hodín|Teraz do {0}|Od {0}|{0} až {1}|Pocitovo {0}|Vietor {0}"
            "da" -> "Torden|Mulighed for glat vej|Sne|Kraftig vind|Regn|Forbliver tørt|De næste {0} timer|Nu til {0}|Fra {0}|{0} til {1}|Føles som {0}|Vind {0}"
            "hr", "bs" -> "Grmljavina|Moguća poledica|Snijeg|Jak vjetar|Kiša|Ostaje suho|Sljedećih {0} sati|Sada do {0}|Od {0}|{0} do {1}|Osjećaj {0}|Vjetar {0}"
            "sr" -> "Grmljavina|Moguća poledica|Sneg|Jak vetar|Kiša|Ostaje suvo|Narednih {0} sati|Sada do {0}|Od {0}|{0} do {1}|Osećaj {0}|Vetar {0}"
            "ms" -> "Ribut petir|Jalan mungkin licin|Salji|Angin kencang|Hujan|Kekal kering|{0} jam akan datang|Sekarang hingga {0}|Dari {0}|{0} hingga {1}|Terasa {0}|Angin {0}"
            "hu" -> "Zivatar|Csúszós utak lehetnek|Hó|Erős szél|Eső|Száraz marad|A következő {0} óra|Most – {0}|{0}-tól|{0} – {1}|Hőérzet {0}|Szél {0}"
            "tr" -> "Gök gürültülü fırtına|Buzlanma olabilir|Kar|Kuvvetli rüzgâr|Yağmur|Yağış yok|Önümüzdeki {0} saat|Şimdi – {0}|{0} itibarıyla|{0} – {1}|Hissedilen {0}|Rüzgâr {0}"
            "ar" -> "عاصفة رعدية|احتمال انزلاق الطرق|ثلج|رياح قوية|مطر|يبقى جافاً|الساعات الـ{0} القادمة|الآن حتى {0}|من {0}|{0} إلى {1}|المحسوسة {0}|الرياح {0}"
            "he" -> "סופת רעמים|ייתכנו כבישים חלקים|שלג|רוח חזקה|גשם|נשאר יבש|{0} השעות הבאות|עכשיו עד {0}|החל מ-{0}|{0} עד {1}|מרגיש כמו {0}|רוח {0}"
            "ur" -> "گرج چمک|سڑک پھسلن والی ہو سکتی ہے|برف|تیز ہوا|بارش|خشک رہے گا|اگلے {0} گھنٹے|ابھی سے {0} تک|{0} سے|{0} تا {1}|محسوس {0}|ہوا {0}"
            "sv" -> "Åska|Risk för halka|Snö|Hård vind|Regn|Håller sig torrt|Närmaste {0} timmarna|Nu till {0}|Från {0}|{0} till {1}|Känns som {0}|Vind {0}"
            "kn" -> "ಗುಡುಗು ಮಳೆ|ರಸ್ತೆ ಜಾರಬಹುದು|ಹಿಮ|ಬಲವಾದ ಗಾಳಿ|ಮಳೆ|ಒಣ ಹವೆ|ಮುಂದಿನ {0} ಗಂಟೆಗಳು|ಈಗಿನಿಂದ {0} ವರೆಗೆ|{0} ರಿಂದ|{0} ರಿಂದ {1}|ಅನುಭವ {0}|ಗಾಳಿ {0}"
            "mr" -> "वादळी पाऊस|रस्ता निसरडा असू शकतो|बर्फ|जोरदार वारा|पाऊस|कोरडे राहील|पुढील {0} तास|आता ते {0}|{0} पासून|{0} ते {1}|जाणवते {0}|वारा {0}"
            "nb" -> "Torden|Mulig glatt vei|Snø|Sterk vind|Regn|Holder seg tørt|De neste {0} timene|Nå til {0}|Fra {0}|{0} til {1}|Føles som {0}|Vind {0}"
            "ru" -> "Гроза|Возможна гололедица|Снег|Сильный ветер|Дождь|Без осадков|Ближайшие {0} ч|Сейчас до {0}|С {0}|{0} – {1}|Ощущается как {0}|Ветер {0}"
            "uk" -> "Гроза|Можлива ожеледиця|Сніг|Сильний вітер|Дощ|Без опадів|Найближчі {0} год|Зараз до {0}|З {0}|{0} – {1}|Відчувається як {0}|Вітер {0}"
            "vi" -> "Dông|Đường có thể trơn|Tuyết|Gió mạnh|Mưa|Trời khô ráo|{0} giờ tới|Bây giờ đến {0}|Từ {0}|{0} đến {1}|Cảm giác {0}|Gió {0}"
            "ml" -> "ഇടിമിന്നൽ|റോഡ് വഴുക്കലുള്ളതാകാം|മഞ്ഞ്|ശക്തമായ കാറ്റ്|മഴ|വരണ്ട കാലാവസ്ഥ|അടുത്ത {0} മണിക്കൂർ|ഇപ്പോൾ മുതൽ {0} വരെ|{0} മുതൽ|{0} – {1}|അനുഭവം {0}|കാറ്റ് {0}"
            "ta" -> "இடியுடன் மழை|சாலை வழுக்கலாம்|பனி|பலத்த காற்று|மழை|வறண்டிருக்கும்|அடுத்த {0} மணிநேரம்|இப்போது முதல் {0} வரை|{0} முதல்|{0} – {1}|உணர்வு {0}|காற்று {0}"
            "te" -> "ఉరుములతో వాన|రోడ్డు జారవచ్చు|మంచు|బలమైన గాలి|వర్షం|పొడిగా ఉంటుంది|తదుపరి {0} గంటలు|ఇప్పటి నుండి {0} వరకు|{0} నుండి|{0} – {1}|అనిపించేది {0}|గాలి {0}"
            "ko" -> "뇌우|빙판길 주의|눈|강풍|비|비 소식 없음|앞으로 {0}시간|지금부터 {0}까지|{0}부터|{0}~{1}|체감 {0}|바람 {0}"
            "ca" -> "Tempesta|Possible gel a la via|Neu|Vent fort|Pluja|Sense pluja|Les properes {0} hores|Ara fins a {0}|Des de {0}|{0} a {1}|Sensació {0}|Vent {0}"
            "sq" -> "Stuhi me bubullima|Rrugë e rrëshqitshme e mundshme|Borë|Erë e fortë|Shi|Mbetet thatë|{0} orët e ardhshme|Tani deri në {0}|Nga {0}|{0} deri {1}|Ndihet si {0}|Era {0}"
            "mk" -> "Грмежи|Можна голомразица|Снег|Силен ветер|Дожд|Останува суво|Следните {0} часа|Сега до {0}|Од {0}|{0} до {1}|Чувство {0}|Ветер {0}"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
