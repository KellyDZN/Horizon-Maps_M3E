package com.headunit.launcher

/** The texts of the list of places found by Fuel, Parking and Toilets, and of its setting. */
internal object I18nFind {
    private val keys = listOf("Detour", "Price", "{0} nearby", "Fuel, parking and toilets", "How the places found look, in the list and as pins on the map")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Omweg|Prijs|{0} in de buurt|Tanken, parkeren en wc|Hoe gevonden plekken eruitzien, in de lijst en als pins op de kaart"
            "de" -> "Umweg|Preis|{0} in der Nähe|Tanken, Parken und WC|Wie gefundene Orte aussehen, in der Liste und als Pins auf der Karte"
            "fr" -> "Détour|Prix|{0} à proximité|Carburant, parking et toilettes|L'apparence des lieux trouvés, dans la liste et sur la carte"
            "es", "esar", "esmx" -> "Desvío|Precio|{0} cerca|Combustible, aparcamiento y aseos|Cómo se ven los lugares encontrados, en la lista y en el mapa"
            "it" -> "Deviazione|Prezzo|{0} nelle vicinanze|Carburante, parcheggi e bagni|Come appaiono i luoghi trovati, nell'elenco e sulla mappa"
            "pt", "ptbr" -> "Desvio|Preço|{0} por perto|Combustível, estacionamento e WC|Como aparecem os locais encontrados, na lista e no mapa"
            "pl" -> "Objazd|Cena|W pobliżu: {0}|Paliwo, parking i toalety|Wygląd znalezionych miejsc na liście i na mapie"
            "th" -> "ทางอ้อม|ราคา|ใกล้เคียง {0} แห่ง|น้ำมัน ที่จอดรถ และห้องน้ำ|รูปแบบของสถานที่ที่พบ ในรายการและบนแผนที่"
            "ja" -> "寄り道|価格|周辺に{0}件|給油・駐車場・トイレ|見つかった場所のリストと地図ピンの表示"
            "id" -> "Memutar|Harga|{0} di sekitar|BBM, parkir, dan toilet|Tampilan tempat yang ditemukan, di daftar dan di peta"
            "bg" -> "Отклонение|Цена|Наблизо: {0}|Гориво, паркинг и тоалетни|Как изглеждат намерените места в списъка и на картата"
            "sl" -> "Ovinek|Cena|V bližini: {0}|Gorivo, parkiranje in WC|Videz najdenih krajev na seznamu in zemljevidu"
            "ro" -> "Ocol|Preț|{0} în apropiere|Carburant, parcare și toalete|Cum arată locurile găsite, în listă și pe hartă"
            "eu" -> "Desbideratzea|Prezioa|{0} inguruan|Erregaia, aparkalekua eta komunak|Aurkitutako lekuen itxura, zerrendan eta mapan"
            "zh", "zhhk" -> "繞路|價格|附近 {0} 個|加油、停車與洗手間|搜尋到的地點在清單與地圖上的樣式"
            "zhs" -> "绕路|价格|附近 {0} 个|加油、停车和卫生间|找到的地点在列表和地图上的样式"
            "el" -> "Παράκαμψη|Τιμή|Κοντά: {0}|Καύσιμα, στάθμευση και WC|Η εμφάνιση των μερών που βρέθηκαν, στη λίστα και στον χάρτη"
            "cs" -> "Zajížďka|Cena|Poblízku: {0}|Palivo, parkování a WC|Vzhled nalezených míst v seznamu a na mapě"
            "fi" -> "Kiertotie|Hinta|{0} lähellä|Polttoaine, pysäköinti ja WC|Löydettyjen paikkojen ulkoasu luettelossa ja kartalla"
            "sk" -> "Obchádzka|Cena|V blízkosti: {0}|Palivo, parkovanie a WC|Vzhľad nájdených miest v zozname a na mape"
            "da" -> "Omvej|Pris|{0} i nærheden|Brændstof, parkering og toiletter|Hvordan fundne steder ser ud på listen og på kortet"
            "hr", "bs" -> "Zaobilazak|Cijena|U blizini: {0}|Gorivo, parking i WC|Izgled pronađenih mjesta na popisu i na karti"
            "sr" -> "Zaobilazak|Cena|U blizini: {0}|Gorivo, parking i WC|Izgled pronađenih mesta na spisku i na mapi"
            "ms" -> "Lencongan|Harga|{0} berdekatan|Minyak, parkir dan tandas|Rupa tempat yang ditemui, dalam senarai dan pada peta"
            "hu" -> "Kitérő|Ár|{0} a közelben|Üzemanyag, parkoló és WC|A talált helyek megjelenése a listában és a térképen"
            "tr" -> "Sapma|Fiyat|Yakında {0}|Yakıt, otopark ve tuvalet|Bulunan yerlerin listede ve haritada görünümü"
            "ar" -> "انعطاف|السعر|{0} بالقرب|الوقود والمواقف ودورات المياه|شكل الأماكن التي عُثر عليها في القائمة وعلى الخريطة"
            "he" -> "עיקוף|מחיר|{0} בסביבה|דלק, חניה ושירותים|מראה המקומות שנמצאו ברשימה ועל המפה"
            "ur" -> "چکر|قیمت|قریب {0}|ایندھن، پارکنگ اور بیت الخلا|ملنے والی جگہیں فہرست اور نقشے پر کیسی نظر آئیں"
            "sv" -> "Omväg|Pris|{0} i närheten|Bränsle, parkering och toaletter|Hur hittade platser ser ut i listan och på kartan"
            "kn" -> "ಬಳಸುದಾರಿ|ಬೆಲೆ|ಹತ್ತಿರ {0}|ಇಂಧನ, ಪಾರ್ಕಿಂಗ್ ಮತ್ತು ಶೌಚಾಲಯ|ಸಿಕ್ಕ ಸ್ಥಳಗಳು ಪಟ್ಟಿಯಲ್ಲಿ ಮತ್ತು ನಕ್ಷೆಯಲ್ಲಿ ಕಾಣುವ ರೀತಿ"
            "mr" -> "वळसा|किंमत|जवळपास {0}|इंधन, पार्किंग आणि स्वच्छतागृह|सापडलेली ठिकाणे यादीत आणि नकाशावर कशी दिसतात"
            "nb" -> "Omvei|Pris|{0} i nærheten|Drivstoff, parkering og toaletter|Hvordan steder som blir funnet ser ut i listen og på kartet"
            "ru" -> "Крюк|Цена|Рядом: {0}|Топливо, парковка и туалеты|Как выглядят найденные места в списке и на карте"
            "uk" -> "Об'їзд|Ціна|Поруч: {0}|Пальне, паркування й туалети|Вигляд знайдених місць у списку та на карті"
            "vi" -> "Đường vòng|Giá|{0} gần đây|Xăng, đỗ xe và vệ sinh|Cách hiển thị địa điểm tìm được trong danh sách và trên bản đồ"
            "ml" -> "ചുറ്റിവളവ്|വില|സമീപത്ത് {0}|ഇന്ധനം, പാർക്കിംഗ്, ശൗചാലയം|കണ്ടെത്തിയ സ്ഥലങ്ങൾ പട്ടികയിലും മാപ്പിലും കാണുന്ന രീതി"
            "ta" -> "சுற்றுவழி|விலை|அருகில் {0}|எரிபொருள், நிறுத்தம், கழிப்பறை|கண்டறிந்த இடங்கள் பட்டியலிலும் வரைபடத்திலும் தோன்றும் விதம்"
            "te" -> "చుట్టుదారి|ధర|సమీపంలో {0}|ఇంధనం, పార్కింగ్, టాయిలెట్లు|కనుగొన్న స్థలాలు జాబితాలో, మ్యాప్‌లో కనిపించే తీరు"
            "ko" -> "우회|가격|주변 {0}곳|주유, 주차, 화장실|찾은 장소가 목록과 지도에 표시되는 모양"
            "ca" -> "Desviament|Preu|{0} a prop|Combustible, aparcament i lavabos|Com es veuen els llocs trobats, a la llista i al mapa"
            "sq" -> "Devijim|Çmimi|{0} afër|Karburant, parkim dhe tualete|Si duken vendet e gjetura, në listë dhe në hartë"
            "mk" -> "Заобиколка|Цена|Во близина: {0}|Гориво, паркинг и тоалети|Изгледот на најдените места во списокот и на картата"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
