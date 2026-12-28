package com.headunit.launcher

/** The texts of the start page. */
internal object I18nStart {
    private val keys = listOf("Month", "Week", "Recent routes", "Shop", "Shops nearby", "Start page", "Sunset", "Tomorrow", "at the wheel", "average", "The map in a window, with your places and contacts under it (upright screen)")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Maand|Week|Recente routes|Winkel|Winkels in de buurt|Startpagina|Zonsondergang|Morgen|achter het stuur|gemiddeld|De kaart in een venster, met je plaatsen en contacten eronder (staand scherm)"
            "de" -> "Monat|Woche|Letzte Routen|Laden|Läden in der Nähe|Startseite|Untergang|Morgen|am Steuer|Schnitt|Die Karte in einem Fenster, darunter deine Orte und Kontakte (Hochformat)"
            "fr" -> "Mois|Semaine|Itinéraires récents|Magasin|Magasins à proximité|Page d’accueil|Coucher|Demain|au volant|moyenne|La carte dans une fenêtre, vos lieux et contacts en dessous (écran vertical)"
            "es", "esar", "esmx" -> "Mes|Semana|Rutas recientes|Tienda|Tiendas cercanas|Página de inicio|Puesta de sol|Mañana|al volante|media|El mapa en una ventana, con tus lugares y contactos debajo (pantalla vertical)"
            "it" -> "Mese|Settimana|Percorsi recenti|Negozio|Negozi vicini|Pagina iniziale|Tramonto|Domani|al volante|media|La mappa in una finestra, sotto i tuoi luoghi e contatti (schermo verticale)"
            "pt", "ptbr" -> "Mês|Semana|Rotas recentes|Loja|Lojas próximas|Página inicial|Pôr do sol|Amanhã|ao volante|média|O mapa numa janela, com os seus locais e contactos por baixo (ecrã vertical)"
            "pl" -> "Miesiąc|Tydzień|Ostatnie trasy|Sklep|Sklepy w pobliżu|Strona startowa|Zachód słońca|Jutro|za kierownicą|średnia|Mapa w oknie, pod nią twoje miejsca i kontakty (ekran pionowy)"
            "th" -> "เดือน|สัปดาห์|เส้นทางล่าสุด|ร้านค้า|ร้านค้าใกล้เคียง|หน้าเริ่มต้น|พระอาทิตย์ตก|พรุ่งนี้|หลังพวงมาลัย|เฉลี่ย|แผนที่ในกรอบ พร้อมสถานที่และผู้ติดต่อด้านล่าง (หน้าจอแนวตั้ง)"
            "ja" -> "月|週|最近のルート|店舗|近くの店舗|スタートページ|日の入り|明日|運転時間|平均|地図を枠内に表示し、下に場所と連絡先を並べます(縦画面)"
            "id" -> "Bulan|Minggu|Rute terbaru|Toko|Toko terdekat|Halaman awal|Matahari terbenam|Besok|di belakang kemudi|rata-rata|Peta dalam jendela, dengan tempat dan kontak di bawahnya (layar tegak)"
            "bg" -> "Месец|Седмица|Последни маршрути|Магазин|Магазини наблизо|Начална страница|Залез|Утре|зад волана|средно|Картата в прозорец, а под нея местата и контактите ти (вертикален екран)"
            "sl" -> "Mesec|Teden|Nedavne poti|Trgovina|Trgovine v bližini|Začetna stran|Sončni zahod|Jutri|za volanom|povprečje|Zemljevid v oknu, pod njim tvoji kraji in stiki (pokončni zaslon)"
            "ro" -> "Lună|Săptămână|Rute recente|Magazin|Magazine în apropiere|Pagina de start|Apus|Mâine|la volan|medie|Harta într-o fereastră, cu locurile și contactele tale dedesubt (ecran vertical)"
            "eu" -> "Hilabetea|Astea|Azken ibilbideak|Denda|Inguruko dendak|Hasierako orria|Ilunabarra|Bihar|bolantean|batez bestekoa|Mapa leiho batean, zure lekuak eta kontaktuak azpian (pantaila bertikala)"
            "zh", "zhhk" -> "月|週|最近路線|商店|附近商店|起始頁|日落|明天|駕駛時間|平均|地圖顯示在視窗中,下方是你的地點和聯絡人(直式螢幕)"
            "zhs" -> "月|周|最近路线|商店|附近商店|起始页|日落|明天|驾驶时间|平均|地图显示在窗口中,下方是你的地点和联系人(竖屏)"
            "el" -> "Μήνας|Εβδομάδα|Πρόσφατες διαδρομές|Κατάστημα|Κοντινά καταστήματα|Αρχική σελίδα|Δύση ηλίου|Αύριο|στο τιμόνι|μέσος όρος|Ο χάρτης σε παράθυρο, με τα μέρη και τις επαφές σου από κάτω (κάθετη οθόνη)"
            "cs" -> "Měsíc|Týden|Poslední trasy|Obchod|Obchody v okolí|Úvodní stránka|Západ slunce|Zítra|za volantem|průměr|Mapa v okně, pod ní tvá místa a kontakty (displej na výšku)"
            "fi" -> "Kuukausi|Viikko|Viimeisimmät reitit|Kauppa|Kaupat lähellä|Aloitussivu|Auringonlasku|Huomenna|ratin takana|keskiarvo|Kartta ikkunassa, paikkasi ja yhteystietosi sen alla (pystynäyttö)"
            "sk" -> "Mesiac|Týždeň|Posledné trasy|Obchod|Obchody v okolí|Úvodná stránka|Západ slnka|Zajtra|za volantom|priemer|Mapa v okne, pod ňou tvoje miesta a kontakty (displej na výšku)"
            "da" -> "Måned|Uge|Seneste ruter|Butik|Butikker i nærheden|Startside|Solnedgang|I morgen|bag rattet|gennemsnit|Kortet i et vindue med dine steder og kontakter under (lodret skærm)"
            "hr", "bs" -> "Mjesec|Tjedan|Nedavne rute|Trgovina|Trgovine u blizini|Početna stranica|Zalazak sunca|Sutra|za volanom|prosjek|Karta u prozoru, ispod nje tvoja mjesta i kontakti (uspravni zaslon)"
            "sr" -> "Месец|Недеља|Недавне руте|Продавница|Продавнице у близини|Почетна страница|Залазак сунца|Сутра|за воланом|просек|Мапа у прозору, испод ње твоја места и контакти (усправан екран)"
            "ms" -> "Bulan|Minggu|Laluan terkini|Kedai|Kedai berdekatan|Halaman mula|Matahari terbenam|Esok|di belakang stereng|purata|Peta dalam tetingkap, dengan tempat dan kenalan di bawahnya (skrin tegak)"
            "hu" -> "Hónap|Hét|Legutóbbi útvonalak|Bolt|Boltok a közelben|Kezdőlap|Naplemente|Holnap|volánnál|átlag|A térkép egy ablakban, alatta a helyeid és névjegyeid (álló képernyő)"
            "tr" -> "Ay|Hafta|Son rotalar|Mağaza|Yakındaki mağazalar|Başlangıç sayfası|Gün batımı|Yarın|direksiyonda|ortalama|Harita bir pencerede, altında yerlerin ve kişilerin (dikey ekran)"
            "ar" -> "شهر|أسبوع|المسارات الأخيرة|متجر|متاجر قريبة|صفحة البداية|الغروب|غدًا|خلف المقود|المتوسط|الخريطة في نافذة وتحتها أماكنك وجهات اتصالك (شاشة عمودية)"
            "he" -> "חודש|שבוע|מסלולים אחרונים|חנות|חנויות בקרבת מקום|דף הפתיחה|שקיעה|מחר|מאחורי ההגה|ממוצע|המפה בחלון, ומתחתיה המקומות ואנשי הקשר שלך (מסך לאורך)"
            "ur" -> "مہینہ|ہفتہ|حالیہ راستے|دکان|قریبی دکانیں|آغاز کا صفحہ|غروب آفتاب|کل|اسٹیئرنگ پر|اوسط|نقشہ ایک کھڑکی میں، نیچے آپ کے مقامات اور رابطے (عمودی اسکرین)"
            "sv" -> "Månad|Vecka|Senaste rutter|Butik|Butiker i närheten|Startsida|Solnedgång|I morgon|bakom ratten|snitt|Kartan i ett fönster med dina platser och kontakter under (stående skärm)"
            "kn" -> "ತಿಂಗಳು|ವಾರ|ಇತ್ತೀಚಿನ ಮಾರ್ಗಗಳು|ಅಂಗಡಿ|ಹತ್ತಿರದ ಅಂಗಡಿಗಳು|ಆರಂಭ ಪುಟ|ಸೂರ್ಯಾಸ್ತ|ನಾಳೆ|ಚಾಲನೆಯಲ್ಲಿ|ಸರಾಸರಿ|ಕಿಟಕಿಯಲ್ಲಿ ನಕ್ಷೆ, ಕೆಳಗೆ ನಿಮ್ಮ ಸ್ಥಳಗಳು ಮತ್ತು ಸಂಪರ್ಕಗಳು (ಲಂಬ ಪರದೆ)"
            "mr" -> "महिना|आठवडा|अलीकडील मार्ग|दुकान|जवळची दुकाने|सुरुवातीचे पान|सूर्यास्त|उद्या|गाडी चालवताना|सरासरी|नकाशा एका चौकटीत, खाली तुमची ठिकाणे आणि संपर्क (उभी स्क्रीन)"
            "nb" -> "Måned|Uke|Siste ruter|Butikk|Butikker i nærheten|Startside|Solnedgang|I morgen|bak rattet|snitt|Kartet i et vindu med stedene og kontaktene dine under (stående skjerm)"
            "ru" -> "Месяц|Неделя|Последние маршруты|Магазин|Магазины рядом|Стартовая страница|Закат|Завтра|за рулём|средняя|Карта в окне, под ней ваши места и контакты (вертикальный экран)"
            "uk" -> "Місяць|Тиждень|Останні маршрути|Магазин|Магазини поруч|Початкова сторінка|Захід сонця|Завтра|за кермом|середня|Карта у вікні, під нею ваші місця й контакти (вертикальний екран)"
            "vi" -> "Tháng|Tuần|Tuyến đường gần đây|Cửa hàng|Cửa hàng gần đây|Trang bắt đầu|Hoàng hôn|Ngày mai|sau tay lái|trung bình|Bản đồ trong khung, bên dưới là địa điểm và liên hệ của bạn (màn hình dọc)"
            "ml" -> "മാസം|ആഴ്ച|സമീപകാല റൂട്ടുകൾ|കട|അടുത്തുള്ള കടകൾ|ആരംഭ പേജ്|സൂര്യാസ്തമയം|നാളെ|ഡ്രൈവിംഗിൽ|ശരാശരി|മാപ്പ് ഒരു ജാലകത്തിൽ, താഴെ നിങ്ങളുടെ സ്ഥലങ്ങളും കോൺടാക്റ്റുകളും (ലംബ സ്ക്രീൻ)"
            "ta" -> "மாதம்|வாரம்|சமீபத்திய வழிகள்|கடை|அருகிலுள்ள கடைகள்|தொடக்கப் பக்கம்|சூரிய மறைவு|நாளை|ஓட்டிய நேரம்|சராசரி|வரைபடம் ஒரு சட்டத்தில், கீழே உங்கள் இடங்களும் தொடர்புகளும் (செங்குத்துத் திரை)"
            "te" -> "నెల|వారం|ఇటీవలి మార్గాలు|దుకాణం|సమీప దుకాణాలు|ప్రారంభ పేజీ|సూర్యాస్తమయం|రేపు|డ్రైవింగ్‌లో|సగటు|మ్యాప్ ఒక విండోలో, కింద మీ స్థలాలు మరియు పరిచయాలు (నిలువు తెర)"
            "ko" -> "월|주|최근 경로|상점|주변 상점|시작 페이지|일몰|내일|운전 시간|평균|지도를 창 안에 표시하고 아래에 장소와 연락처를 둡니다(세로 화면)"
            "ca" -> "Mes|Setmana|Rutes recents|Botiga|Botigues properes|Pàgina d’inici|Posta de sol|Demà|al volant|mitjana|El mapa en una finestra, amb els teus llocs i contactes a sota (pantalla vertical)"
            "sq" -> "Muaj|Javë|Rrugët e fundit|Dyqan|Dyqane afër|Faqja e nisjes|Perëndimi|Nesër|në timon|mesatarja|Harta në një dritare, me vendet dhe kontaktet e tua poshtë (ekran vertikal)"
            "mk" -> "Месец|Недела|Неодамнешни рути|Продавница|Продавници во близина|Почетна страница|Зајдисонце|Утре|зад волан|просек|Картата во прозорец, под неа твоите места и контакти (вертикален екран)"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
