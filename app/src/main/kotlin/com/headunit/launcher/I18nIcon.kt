package com.headunit.launcher

/** The texts of the icon, the footpaths and the traffic of a day. */
internal object I18nIcon {
    private val keys = listOf("clear from {0}", "Footpaths and tracks", "App icon", "Always in the colours of your theme. It changes when you leave the app", "Country road", "Start and finish", "Map view")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "vrij vanaf {0}|Voet- en veldpaden|App-pictogram|Altijd in de kleuren van je thema. Het verandert zodra je de app verlaat|Landweg|Start en finish|Kaartbeeld"
            "de" -> "frei ab {0}|Fuß- und Feldwege|App-Icon|Immer in den Farben deines Themes. Es wechselt, sobald du die App verlässt|Landstraße|Start und Ziel|Kartenblick"
            "fr" -> "dégagé dès {0}|Sentiers et chemins|Icône de l'app|Toujours aux couleurs de votre thème. Elle change quand vous quittez l'app|Route de campagne|Départ et arrivée|Vue carte"
            "es", "esar", "esmx" -> "libre desde las {0}|Sendas y caminos|Icono de la app|Siempre con los colores de tu tema. Cambia al salir de la app|Carretera|Salida y meta|Vista de mapa"
            "it" -> "libero dalle {0}|Sentieri e strade sterrate|Icona dell'app|Sempre nei colori del tuo tema. Cambia quando esci dall'app|Strada di campagna|Partenza e arrivo|Vista mappa"
            "pt", "ptbr" -> "livre a partir das {0}|Caminhos e trilhos|Ícone da app|Sempre nas cores do seu tema. Muda quando sai da app|Estrada rural|Partida e chegada|Vista do mapa"
            "pl" -> "luźno od {0}|Ścieżki i drogi polne|Ikona aplikacji|Zawsze w kolorach motywu. Zmienia się po wyjściu z aplikacji|Wiejska droga|Start i cel|Widok mapy"
            "th" -> "โล่งตั้งแต่ {0}|ทางเดินและทางลูกรัง|ไอคอนแอป|ใช้สีตามธีมเสมอ เปลี่ยนเมื่อออกจากแอป|ถนนชนบท|จุดเริ่มและจุดหมาย|มุมมองแผนที่"
            "ja" -> "{0}から順調|歩道と農道|アプリアイコン|常にテーマの色になります。アプリを離れると変わります|田舎道|出発と到着|マップビュー"
            "id" -> "lancar mulai {0}|Jalan setapak dan jalan tanah|Ikon aplikasi|Selalu dalam warna tema Anda. Berubah saat Anda meninggalkan aplikasi|Jalan desa|Awal dan tujuan|Tampilan peta"
            "bg" -> "свободно от {0}|Пешеходни и полски пътища|Икона на приложението|Винаги в цветовете на темата. Сменя се, когато излезете|Селски път|Старт и цел|Изглед карта"
            "sl" -> "prosto od {0}|Pešpoti in kolovozi|Ikona aplikacije|Vedno v barvah vaše teme. Spremeni se, ko zapustite aplikacijo|Podeželska cesta|Začetek in cilj|Pogled zemljevida"
            "ro" -> "liber de la {0}|Poteci și drumuri de câmp|Pictograma aplicației|Mereu în culorile temei. Se schimbă când ieși din aplicație|Drum de țară|Start și sosire|Vedere hartă"
            "eu" -> "libre {0}tik aurrera|Oinezko eta landa bideak|Aplikazioaren ikonoa|Beti zure gaiaren koloreetan. Aplikaziotik irtetean aldatzen da|Landa errepidea|Hasiera eta helmuga|Mapa ikuspegia"
            "zh", "zhhk" -> "{0} 起暢通|步道與田間小路|應用程式圖示|永遠使用主題的顏色。離開應用程式時更換|鄉間道路|起點與終點|地圖視角"
            "el" -> "ελεύθερα από {0}|Μονοπάτια και χωματόδρομοι|Εικονίδιο εφαρμογής|Πάντα στα χρώματα του θέματος. Αλλάζει όταν φεύγετε από την εφαρμογή|Επαρχιακός δρόμος|Αρχή και τέλος|Προβολή χάρτη"
            "cs" -> "volno od {0}|Pěšiny a polní cesty|Ikona aplikace|Vždy v barvách motivu. Změní se po opuštění aplikace|Venkovská silnice|Start a cíl|Pohled na mapu"
            "fi" -> "vapaata {0} alkaen|Polut ja peltotiet|Sovelluksen kuvake|Aina teemasi väreissä. Vaihtuu, kun poistut sovelluksesta|Maantie|Lähtö ja maali|Karttanäkymä"
            "zhs" -> "{0} 起畅通|步道和田间小路|应用图标|始终使用主题颜色。离开应用时更换|乡间公路|起点与终点|地图视角"
            "sk" -> "voľno od {0}|Chodníky a poľné cesty|Ikona aplikácie|Vždy vo farbách motívu. Zmení sa po opustení aplikácie|Vidiecka cesta|Štart a cieľ|Pohľad na mapu"
            "da" -> "frit fra {0}|Stier og markveje|App-ikon|Altid i dit temas farver. Det skifter, når du forlader appen|Landevej|Start og mål|Kortvisning"
            "hr", "bs" -> "slobodno od {0}|Staze i poljski putovi|Ikona aplikacije|Uvijek u bojama vaše teme. Mijenja se kad napustite aplikaciju|Seoska cesta|Start i cilj|Pogled karte"
            "ms" -> "lancar dari {0}|Laluan kaki dan denai|Ikon apl|Sentiasa dalam warna tema anda. Ia bertukar apabila anda keluar dari apl|Jalan desa|Mula dan tamat|Paparan peta"
            "hu" -> "szabad ettől: {0}|Gyalog- és földutak|Alkalmazásikon|Mindig a téma színeiben. Az alkalmazás elhagyásakor vált|Országút|Rajt és cél|Térképnézet"
            "tr" -> "{0} sonrası açık|Yaya ve tarla yolları|Uygulama simgesi|Her zaman temanızın renklerinde. Uygulamadan çıkınca değişir|Köy yolu|Başlangıç ve bitiş|Harita görünümü"
            "sr" -> "slobodno od {0}|Staze i poljski putevi|Ikona aplikacije|Uvek u bojama vaše teme. Menja se kad napustite aplikaciju|Seoski put|Start i cilj|Pogled mape"
            "ar" -> "سالك من {0}|ممرات المشاة والطرق الترابية|أيقونة التطبيق|دائمًا بألوان السمة. تتغير عند مغادرة التطبيق|طريق ريفي|البداية والنهاية|عرض الخريطة"
            "he" -> "פנוי מ-{0}|שבילים ודרכי עפר|סמל האפליקציה|תמיד בצבעי ערכת הנושא. משתנה כשיוצאים מהאפליקציה|כביש כפרי|התחלה וסיום|תצוגת מפה"
            "ur" -> "{0} سے صاف|پیدل اور کچے راستے|ایپ آئیکن|ہمیشہ آپ کی تھیم کے رنگوں میں۔ ایپ چھوڑنے پر بدلتا ہے|دیہی سڑک|آغاز اور منزل|نقشہ منظر"
            "sv" -> "fritt från {0}|Gång- och åkervägar|Appikon|Alltid i temats färger. Den byts när du lämnar appen|Landsväg|Start och mål|Kartvy"
            "kn" -> "{0} ರಿಂದ ಮುಕ್ತ|ಕಾಲುದಾರಿ ಮತ್ತು ಹೊಲದ ದಾರಿ|ಆ್ಯಪ್ ಐಕಾನ್|ಯಾವಾಗಲೂ ನಿಮ್ಮ ಥೀಮ್ ಬಣ್ಣಗಳಲ್ಲಿ. ಆ್ಯಪ್ ಬಿಟ್ಟಾಗ ಬದಲಾಗುತ್ತದೆ|ಹಳ್ಳಿ ರಸ್ತೆ|ಆರಂಭ ಮತ್ತು ಗುರಿ|ನಕ್ಷೆ ನೋಟ"
            "mr" -> "{0} पासून मोकळा|पायवाटा आणि शेतरस्ते|अॅप आयकॉन|नेहमी तुमच्या थीमच्या रंगात. अॅप सोडल्यावर बदलतो|ग्रामीण रस्ता|सुरुवात आणि शेवट|नकाशा दृश्य"
            "nb" -> "fritt fra {0}|Stier og markveier|App-ikon|Alltid i temaets farger. Det byttes når du forlater appen|Landevei|Start og mål|Kartvisning"
            "ru" -> "свободно с {0}|Тропы и полевые дороги|Значок приложения|Всегда в цветах темы. Меняется, когда вы выходите из приложения|Сельская дорога|Старт и финиш|Вид карты"
            "uk" -> "вільно з {0}|Стежки та польові дороги|Значок застосунку|Завжди в кольорах теми. Змінюється, коли ви виходите із застосунку|Сільська дорога|Старт і фініш|Вигляд карти"
            "vi" -> "thoáng từ {0}|Đường mòn và đường đất|Biểu tượng ứng dụng|Luôn theo màu chủ đề. Thay đổi khi bạn rời ứng dụng|Đường quê|Đi và đến|Góc nhìn bản đồ"
            "ml" -> "{0} മുതൽ സുഗമം|നടപ്പാതകളും വയൽവഴികളും|ആപ്പ് ഐക്കൺ|എപ്പോഴും തീമിന്റെ നിറങ്ങളിൽ. ആപ്പ് വിടുമ്പോൾ മാറും|നാട്ടുവഴി|തുടക്കവും ലക്ഷ്യവും|മാപ്പ് കാഴ്ച"
            "ta" -> "{0} முதல் தெளிவு|நடைபாதைகள் மற்றும் வயல்வழிகள்|ஆப் ஐகான்|எப்போதும் உங்கள் தீம் நிறங்களில். ஆப்பை விட்டு வெளியேறும்போது மாறும்|கிராமச் சாலை|தொடக்கம் மற்றும் முடிவு|வரைபடக் காட்சி"
            "te" -> "{0} నుండి ఖాళీ|కాలిబాటలు మరియు పొలం దారులు|యాప్ ఐకాన్|ఎల్లప్పుడూ మీ థీమ్ రంగుల్లో. యాప్ వదిలినప్పుడు మారుతుంది|పల్లె రోడ్డు|ప్రారంభం మరియు గమ్యం|మ్యాప్ వీక్షణ"
            "ko" -> "{0}부터 원활|보행로와 농로|앱 아이콘|항상 테마 색상으로 표시됩니다. 앱을 나가면 바뀝니다|시골길|출발과 도착|지도 보기"
            "ca" -> "lliure des de les {0}|Senders i camins|Icona de l'app|Sempre amb els colors del tema. Canvia quan surts de l'app|Carretera rural|Sortida i arribada|Vista de mapa"
            "sq" -> "e lirë nga {0}|Shtigje dhe rrugë fushe|Ikona e aplikacionit|Gjithmonë në ngjyrat e temës. Ndryshon kur del nga aplikacioni|Rrugë fshati|Nisja dhe mbërritja|Pamja e hartës"
            "mk" -> "слободно од {0}|Патеки и полски патишта|Икона на апликацијата|Секогаш во боите на темата. Се менува кога ќе ја напуштите апликацијата|Селски пат|Почеток и цел|Поглед на картата"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
