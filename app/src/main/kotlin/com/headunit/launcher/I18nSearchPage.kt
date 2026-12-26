package com.headunit.launcher

/** The texts of the search page on an upright screen, and of its setting. */
internal object I18nSearchPage {
    private val keys = listOf("Shops", "Addresses", "Towns", "Best match", "Nothing found", "Try other words, or add the town", "Details", "Search page", "Opens over the whole screen when you tap the search bar (upright screen)")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Winkels|Adressen|Plaatsen|Beste resultaat|Niets gevonden|Probeer andere woorden of voeg de plaats toe|Details|Zoekpagina|Opent over het hele scherm als je op de zoekbalk tikt (scherm rechtop)"
            "de" -> "Läden|Adressen|Orte|Bester Treffer|Nichts gefunden|Schreib es anders oder ergänze den Ort|Details|Suchseite|Öffnet sich über den ganzen Bildschirm, wenn du auf die Suchleiste tippst (hochkant)"
            "fr" -> "Commerces|Adresses|Villes|Meilleur résultat|Aucun résultat|Essayez d'autres mots ou ajoutez la ville|Détails|Page de recherche|S'ouvre en plein écran quand vous touchez la barre de recherche (écran vertical)"
            "es", "esar", "esmx" -> "Comercios|Direcciones|Localidades|Mejor resultado|No se encontró nada|Prueba con otras palabras o añade la ciudad|Detalles|Página de búsqueda|Se abre a pantalla completa al tocar la barra de búsqueda (pantalla vertical)"
            "it" -> "Negozi|Indirizzi|Località|Miglior risultato|Nessun risultato|Prova con altre parole o aggiungi la città|Dettagli|Pagina di ricerca|Si apre a tutto schermo quando tocchi la barra di ricerca (schermo verticale)"
            "pt", "ptbr" -> "Lojas|Endereços|Localidades|Melhor resultado|Nada encontrado|Tente outras palavras ou acrescente a cidade|Detalhes|Página de pesquisa|Abre em tela cheia ao tocar na barra de pesquisa (tela vertical)"
            "pl" -> "Sklepy|Adresy|Miejscowości|Najlepszy wynik|Nic nie znaleziono|Użyj innych słów lub dodaj miejscowość|Szczegóły|Strona wyszukiwania|Otwiera się na cały ekran po dotknięciu paska wyszukiwania (ekran pionowy)"
            "th" -> "ร้านค้า|ที่อยู่|เมือง|ตรงที่สุด|ไม่พบอะไรเลย|ลองใช้คำอื่นหรือเพิ่มชื่อเมือง|รายละเอียด|หน้าค้นหา|เปิดเต็มหน้าจอเมื่อแตะแถบค้นหา (จอแนวตั้ง)"
            "ja" -> "お店|住所|市町村|最有力候補|見つかりません|別の言葉にするか、市町村名を加えてください|詳細|検索ページ|検索バーをタップすると全画面で開きます(縦画面)"
            "id" -> "Toko|Alamat|Kota|Paling cocok|Tidak ditemukan|Coba kata lain atau tambahkan nama kota|Detail|Halaman pencarian|Terbuka layar penuh saat Anda mengetuk bilah pencarian (layar tegak)"
            "bg" -> "Магазини|Адреси|Населени места|Най-добър резултат|Нищо не е намерено|Опитайте с други думи или добавете града|Подробности|Страница за търсене|Отваря се на цял екран при докосване на лентата за търсене (вертикален екран)"
            "sl" -> "Trgovine|Naslovi|Kraji|Najboljši zadetek|Nič ni najdeno|Poskusite z drugimi besedami ali dodajte kraj|Podrobnosti|Stran za iskanje|Odpre se čez cel zaslon, ko se dotaknete iskalne vrstice (pokončni zaslon)"
            "ro" -> "Magazine|Adrese|Localități|Cel mai bun rezultat|Nu s-a găsit nimic|Încercați alte cuvinte sau adăugați orașul|Detalii|Pagina de căutare|Se deschide pe tot ecranul când atingeți bara de căutare (ecran vertical)"
            "eu" -> "Dendak|Helbideak|Herriak|Emaitzarik onena|Ez da ezer aurkitu|Saiatu beste hitz batzuekin edo gehitu herria|Xehetasunak|Bilaketa-orria|Pantaila osoan irekitzen da bilaketa-barra ukitzean (pantaila bertikala)"
            "zh", "zhhk" -> "商店|地址|城鎮|最佳結果|找不到任何結果|換個說法,或加上城鎮名稱|詳細資料|搜尋頁面|點一下搜尋列即以全螢幕開啟(直向螢幕)"
            "zhs" -> "商店|地址|城镇|最佳结果|未找到任何结果|换个说法,或加上城镇名称|详情|搜索页面|点按搜索栏即可全屏打开(竖屏)"
            "el" -> "Καταστήματα|Διευθύνσεις|Πόλεις|Καλύτερο αποτέλεσμα|Δεν βρέθηκε τίποτα|Δοκιμάστε άλλες λέξεις ή προσθέστε την πόλη|Λεπτομέρειες|Σελίδα αναζήτησης|Ανοίγει σε όλη την οθόνη όταν πατάτε τη γραμμή αναζήτησης (κάθετη οθόνη)"
            "cs" -> "Obchody|Adresy|Obce|Nejlepší výsledek|Nic nenalezeno|Zkuste jiná slova nebo přidejte obec|Podrobnosti|Stránka hledání|Otevře se přes celou obrazovku po klepnutí na vyhledávací lištu (obrazovka na výšku)"
            "fi" -> "Kaupat|Osoitteet|Paikkakunnat|Paras osuma|Mitään ei löytynyt|Kokeile muita sanoja tai lisää paikkakunta|Tiedot|Hakusivu|Avautuu koko näytölle, kun napautat hakupalkkia (pystynäyttö)"
            "sk" -> "Obchody|Adresy|Obce|Najlepší výsledok|Nič sa nenašlo|Skúste iné slová alebo pridajte obec|Podrobnosti|Stránka vyhľadávania|Otvorí sa na celú obrazovku po ťuknutí na vyhľadávací panel (obrazovka na výšku)"
            "da" -> "Butikker|Adresser|Byer|Bedste resultat|Intet fundet|Prøv andre ord, eller tilføj byen|Detaljer|Søgeside|Åbner over hele skærmen, når du trykker på søgelinjen (lodret skærm)"
            "hr", "bs" -> "Trgovine|Adrese|Mjesta|Najbolji rezultat|Ništa nije pronađeno|Pokušajte drugim riječima ili dodajte mjesto|Detalji|Stranica za pretraživanje|Otvara se preko cijelog zaslona kad dodirnete traku za pretraživanje (uspravni zaslon)"
            "sr" -> "Продавнице|Адресе|Места|Најбољи резултат|Ништа није пронађено|Покушајте другим речима или додајте место|Детаљи|Страница за претрагу|Отвара се преко целог екрана кад додирнете траку за претрагу (усправан екран)"
            "ms" -> "Kedai|Alamat|Bandar|Padanan terbaik|Tiada apa ditemui|Cuba perkataan lain atau tambah nama bandar|Butiran|Halaman carian|Dibuka skrin penuh apabila anda mengetik bar carian (skrin menegak)"
            "hu" -> "Üzletek|Címek|Települések|Legjobb találat|Nincs találat|Próbálja más szavakkal, vagy adja meg a települést|Részletek|Keresőoldal|Teljes képernyőn nyílik meg, ha a keresősávra koppint (álló képernyő)"
            "tr" -> "Mağazalar|Adresler|Yerleşimler|En iyi sonuç|Hiçbir şey bulunamadı|Başka sözcükler deneyin veya şehri ekleyin|Ayrıntılar|Arama sayfası|Arama çubuğuna dokunduğunuzda tam ekran açılır (dikey ekran)"
            "ar" -> "متاجر|عناوين|مدن|أفضل نتيجة|لم يُعثر على شيء|جرّب كلمات أخرى أو أضف اسم المدينة|التفاصيل|صفحة البحث|تُفتح بملء الشاشة عند النقر على شريط البحث (الشاشة العمودية)"
            "he" -> "חנויות|כתובות|יישובים|התוצאה הטובה ביותר|לא נמצא דבר|נסו מילים אחרות או הוסיפו את שם היישוב|פרטים|דף חיפוש|נפתח על כל המסך כשמקישים על שורת החיפוש (מסך לאורך)"
            "ur" -> "دکانیں|پتے|شہر|بہترین نتیجہ|کچھ نہیں ملا|دوسرے الفاظ آزمائیں یا شہر کا نام شامل کریں|تفصیلات|تلاش کا صفحہ|تلاش کی پٹی پر ٹیپ کرنے سے پوری اسکرین پر کھلتا ہے (عمودی اسکرین)"
            "sv" -> "Butiker|Adresser|Orter|Bästa träff|Inget hittades|Prova andra ord eller lägg till orten|Detaljer|Söksida|Öppnas över hela skärmen när du trycker på sökfältet (stående skärm)"
            "kn" -> "ಅಂಗಡಿಗಳು|ವಿಳಾಸಗಳು|ಊರುಗಳು|ಅತ್ಯುತ್ತಮ ಫಲಿತಾಂಶ|ಏನೂ ಸಿಗಲಿಲ್ಲ|ಬೇರೆ ಪದಗಳನ್ನು ಪ್ರಯತ್ನಿಸಿ ಅಥವಾ ಊರಿನ ಹೆಸರು ಸೇರಿಸಿ|ವಿವರಗಳು|ಹುಡುಕಾಟ ಪುಟ|ಹುಡುಕಾಟ ಪಟ್ಟಿಯನ್ನು ಒತ್ತಿದಾಗ ಪೂರ್ಣ ಪರದೆಯಲ್ಲಿ ತೆರೆಯುತ್ತದೆ (ಲಂಬ ಪರದೆ)"
            "mr" -> "दुकाने|पत्ते|शहरे|सर्वोत्तम निकाल|काहीही सापडले नाही|वेगळे शब्द वापरा किंवा शहराचे नाव जोडा|तपशील|शोध पृष्ठ|शोध पट्टीवर टॅप केल्यावर पूर्ण स्क्रीनवर उघडते (उभी स्क्रीन)"
            "nb" -> "Butikker|Adresser|Steder|Beste treff|Ingenting funnet|Prøv andre ord, eller legg til stedet|Detaljer|Søkeside|Åpnes over hele skjermen når du trykker på søkefeltet (stående skjerm)"
            "ru" -> "Магазины|Адреса|Города|Лучший результат|Ничего не найдено|Попробуйте другие слова или добавьте город|Подробности|Страница поиска|Открывается на весь экран при нажатии на строку поиска (вертикальный экран)"
            "uk" -> "Магазини|Адреси|Міста|Найкращий результат|Нічого не знайдено|Спробуйте інші слова або додайте місто|Подробиці|Сторінка пошуку|Відкривається на весь екран після дотику до рядка пошуку (вертикальний екран)"
            "vi" -> "Cửa hàng|Địa chỉ|Thành phố|Kết quả phù hợp nhất|Không tìm thấy gì|Thử từ khác hoặc thêm tên thành phố|Chi tiết|Trang tìm kiếm|Mở toàn màn hình khi bạn chạm vào thanh tìm kiếm (màn hình dọc)"
            "ml" -> "കടകൾ|വിലാസങ്ങൾ|പട്ടണങ്ങൾ|മികച്ച ഫലം|ഒന്നും കണ്ടെത്തിയില്ല|മറ്റു വാക്കുകൾ ശ്രമിക്കുക അല്ലെങ്കിൽ പട്ടണം ചേർക്കുക|വിശദാംശങ്ങൾ|തിരയൽ പേജ്|തിരയൽ ബാറിൽ തൊടുമ്പോൾ മുഴുവൻ സ്ക്രീനിലും തുറക്കും (ലംബ സ്ക്രീൻ)"
            "ta" -> "கடைகள்|முகவரிகள்|ஊர்கள்|சிறந்த முடிவு|எதுவும் கிடைக்கவில்லை|வேறு சொற்களை முயலவும் அல்லது ஊரைச் சேர்க்கவும்|விவரங்கள்|தேடல் பக்கம்|தேடல் பட்டியைத் தட்டும்போது முழுத்திரையில் திறக்கும் (செங்குத்துத் திரை)"
            "te" -> "దుకాణాలు|చిరునామాలు|పట్టణాలు|ఉత్తమ ఫలితం|ఏమీ దొరకలేదు|వేరే పదాలు ప్రయత్నించండి లేదా పట్టణం పేరు చేర్చండి|వివరాలు|శోధన పేజీ|శోధన పట్టీని తాకినప్పుడు పూర్తి స్క్రీన్‌లో తెరుచుకుంటుంది (నిలువు స్క్రీన్)"
            "ko" -> "상점|주소|도시|가장 알맞은 결과|찾은 결과 없음|다른 말로 검색하거나 도시 이름을 더해 보세요|자세히|검색 페이지|검색창을 누르면 전체 화면으로 열립니다(세로 화면)"
            "ca" -> "Botigues|Adreces|Poblacions|Millor resultat|No s'ha trobat res|Prova amb altres paraules o afegeix-hi la població|Detalls|Pàgina de cerca|S'obre a pantalla completa en tocar la barra de cerca (pantalla vertical)"
            "sq" -> "Dyqane|Adresa|Qytete|Rezultati më i mirë|Nuk u gjet asgjë|Provo fjalë të tjera ose shto qytetin|Hollësi|Faqja e kërkimit|Hapet në gjithë ekranin kur prek shiritin e kërkimit (ekran vertikal)"
            "mk" -> "Продавници|Адреси|Места|Најдобар резултат|Ништо не е најдено|Обидете се со други зборови или додајте го местото|Детали|Страница за пребарување|Се отвора преку цел екран кога ќе ја допрете лентата за пребарување (исправен екран)"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
