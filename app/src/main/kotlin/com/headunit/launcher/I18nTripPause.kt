package com.headunit.launcher

/** The texts of the trip display's pause and start, and of the Waze connection's state and test in the settings. */
internal object I18nTripPause {
    private val keys = listOf(
        "Continue",
        "from {0}",
        "Waze is connected",
        "Nothing from Waze yet",
        "Warnings nearby: {0}",
        "Show a test warning",
        "A camera 300 m ahead, for 20 seconds. Go back to the map to see it"
    )

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Doorgaan|vanaf {0}|Waze is verbonden|Nog niets van Waze|Meldingen in de buurt: {0}|Testmelding tonen|Een flitser over 300 m, 20 seconden lang. Ga terug naar de kaart om hem te zien"
            "de" -> "Weiter|ab {0}|Waze ist verbunden|Noch nichts von Waze|Meldungen in der Nähe: {0}|Testwarnung zeigen|Ein Blitzer in 300 m, für 20 Sekunden. Geh zurück zur Karte, um ihn zu sehen"
            "fr" -> "Reprendre|dès {0}|Waze est connecté|Rien reçu de Waze|Alertes à proximité : {0}|Afficher une alerte test|Un radar à 300 m, pendant 20 secondes. Revenez à la carte pour le voir"
            "es", "esar", "esmx" -> "Seguir|desde {0}|Waze está conectado|Aún nada de Waze|Avisos cercanos: {0}|Mostrar un aviso de prueba|Un radar a 300 m, durante 20 segundos. Vuelve al mapa para verlo"
            "it" -> "Riprendi|da {0}|Waze è connesso|Ancora nulla da Waze|Avvisi vicini: {0}|Mostra un avviso di prova|Un autovelox a 300 m, per 20 secondi. Torna alla mappa per vederlo"
            "pt", "ptbr" -> "Continuar|desde {0}|Waze está conectado|Nada do Waze ainda|Alertas próximos: {0}|Mostrar um alerta de teste|Um radar a 300 m, durante 20 segundos. Volte ao mapa para ver"
            "pl" -> "Dalej|od {0}|Waze jest połączony|Jeszcze nic z Waze|Ostrzeżenia w pobliżu: {0}|Pokaż ostrzeżenie testowe|Fotoradar za 300 m, przez 20 sekund. Wróć do mapy, aby go zobaczyć"
            "th" -> "ไปต่อ|ตั้งแต่ {0}|เชื่อมต่อ Waze แล้ว|ยังไม่มีข้อมูลจาก Waze|การเตือนใกล้เคียง: {0}|แสดงการเตือนทดสอบ|กล้องข้างหน้า 300 ม. นาน 20 วินาที กลับไปที่แผนที่เพื่อดู"
            "ja" -> "再開|{0}から|Wazeに接続済み|Wazeからまだ受信なし|周辺の警告: {0}|テスト警告を表示|300 m先のカメラを20秒間表示します。地図に戻って確認してください"
            "id" -> "Lanjut|mulai {0}|Waze terhubung|Belum ada dari Waze|Peringatan di sekitar: {0}|Tampilkan peringatan uji|Kamera 300 m di depan, selama 20 detik. Kembali ke peta untuk melihatnya"
            "bg" -> "Продължи|от {0}|Waze е свързан|Още нищо от Waze|Предупреждения наблизо: {0}|Покажи пробно предупреждение|Камера след 300 м, за 20 секунди. Върнете се към картата, за да я видите"
            "sl" -> "Nadaljuj|od {0}|Waze je povezan|Še nič iz Waza|Opozorila v bližini: {0}|Pokaži preizkusno opozorilo|Radar čez 300 m, za 20 sekund. Vrnite se na zemljevid"
            "ro" -> "Continuă|de la {0}|Waze este conectat|Încă nimic de la Waze|Avertismente în apropiere: {0}|Arată un avertisment de test|Un radar la 300 m, timp de 20 de secunde. Reveniți la hartă pentru a-l vedea"
            "eu" -> "Jarraitu|{0}-tik|Waze konektatuta dago|Oraindik ezer ez Wazetik|Inguruko abisuak: {0}|Erakutsi probako abisua|Radar bat 300 m-ra, 20 segundoz. Itzuli mapara ikusteko"
            "zh", "zhhk" -> "繼續|{0} 起|Waze 已連線|尚未收到 Waze 資料|附近警示：{0}|顯示測試警示|前方 300 公尺的測速相機，顯示 20 秒。返回地圖查看"
            "zhs" -> "继续|{0} 起|Waze 已连接|尚未收到 Waze 数据|附近警报：{0}|显示测试警报|前方 300 米的测速摄像头，显示 20 秒。返回地图查看"
            "el" -> "Συνέχεια|από {0}|Το Waze είναι συνδεδεμένο|Τίποτα ακόμα από το Waze|Προειδοποιήσεις κοντά: {0}|Δοκιμαστική προειδοποίηση|Κάμερα στα 300 μ., για 20 δευτερόλεπτα. Επιστρέψτε στον χάρτη για να τη δείτε"
            "cs" -> "Pokračovat|od {0}|Waze je připojen|Z Waze zatím nic|Varování poblízku: {0}|Zobrazit zkušební varování|Radar za 300 m, na 20 sekund. Vraťte se na mapu"
            "fi" -> "Jatka|alk. {0}|Waze on yhdistetty|Ei vielä mitään Wazesta|Varoituksia lähellä: {0}|Näytä testivaroitus|Kamera 300 m päässä, 20 sekunnin ajan. Palaa karttaan nähdäksesi sen"
            "sk" -> "Pokračovať|od {0}|Waze je pripojený|Z Waze zatiaľ nič|Varovania v blízkosti: {0}|Zobraziť skúšobné varovanie|Radar o 300 m, na 20 sekúnd. Vráťte sa na mapu"
            "da" -> "Fortsæt|fra {0}|Waze er forbundet|Intet fra Waze endnu|Advarsler i nærheden: {0}|Vis en testadvarsel|En fartkamera om 300 m i 20 sekunder. Gå tilbage til kortet for at se det"
            "hr", "bs" -> "Nastavi|od {0}|Waze je povezan|Još ništa iz Wazea|Upozorenja u blizini: {0}|Prikaži probno upozorenje|Kamera za 300 m, 20 sekundi. Vratite se na kartu"
            "sr" -> "Nastavi|od {0}|Waze je povezan|Još ništa iz Waze-a|Upozorenja u blizini: {0}|Prikaži probno upozorenje|Kamera za 300 m, 20 sekundi. Vratite se na mapu"
            "ms" -> "Sambung|dari {0}|Waze disambungkan|Belum ada apa-apa dari Waze|Amaran berdekatan: {0}|Tunjukkan amaran ujian|Kamera 300 m di hadapan, selama 20 saat. Kembali ke peta untuk melihatnya"
            "hu" -> "Tovább|{0} felett|A Waze csatlakozva|Még semmi a Waze-től|Közeli figyelmeztetések: {0}|Próbafigyelmeztetés|Traffipax 300 m múlva, 20 másodpercig. Lépj vissza a térképre"
            "tr" -> "Devam|{0} üstü|Waze bağlı|Waze'den henüz bir şey yok|Yakındaki uyarılar: {0}|Deneme uyarısı göster|300 m ileride kamera, 20 saniye boyunca. Görmek için haritaya dön"
            "ar" -> "متابعة|من {0}|تم الاتصال بـ Waze|لا شيء من Waze بعد|تحذيرات قريبة: {0}|عرض تحذير تجريبي|كاميرا على بعد 300 م لمدة 20 ثانية. ارجع إلى الخريطة لرؤيتها"
            "he" -> "המשך|מ-{0}|Waze מחובר|עדיין אין מידע מ-Waze|אזהרות בקרבת מקום: {0}|הצגת אזהרת בדיקה|מצלמה בעוד 300 מ׳, למשך 20 שניות. חזרו למפה כדי לראות"
            "ur" -> "جاری رکھیں|{0} سے|Waze منسلک ہے|Waze سے ابھی کچھ نہیں|قریبی انتباہات: {0}|آزمائشی انتباہ دکھائیں|300 میٹر آگے کیمرا، 20 سیکنڈ کے لیے۔ دیکھنے کے لیے نقشے پر واپس جائیں"
            "sv" -> "Fortsätt|från {0}|Waze är anslutet|Inget från Waze än|Varningar i närheten: {0}|Visa en testvarning|En kamera om 300 m i 20 sekunder. Gå tillbaka till kartan för att se den"
            "kn" -> "ಮುಂದುವರಿಸಿ|{0} ರಿಂದ|Waze ಸಂಪರ್ಕಗೊಂಡಿದೆ|Waze ನಿಂದ ಇನ್ನೂ ಏನೂ ಇಲ್ಲ|ಹತ್ತಿರದ ಎಚ್ಚರಿಕೆಗಳು: {0}|ಪರೀಕ್ಷಾ ಎಚ್ಚರಿಕೆ ತೋರಿಸಿ|300 ಮೀ ಮುಂದೆ ಕ್ಯಾಮೆರಾ, 20 ಸೆಕೆಂಡು. ನೋಡಲು ನಕ್ಷೆಗೆ ಹಿಂತಿರುಗಿ"
            "mr" -> "पुढे|{0} पासून|Waze जोडलेले आहे|Waze कडून अजून काही नाही|जवळच्या सूचना: {0}|चाचणी सूचना दाखवा|300 मी पुढे कॅमेरा, 20 सेकंद. पाहण्यासाठी नकाशावर परत जा"
            "nb" -> "Fortsett|fra {0}|Waze er tilkoblet|Ingenting fra Waze ennå|Varsler i nærheten: {0}|Vis et testvarsel|Et kamera om 300 m i 20 sekunder. Gå tilbake til kartet for å se det"
            "ru" -> "Дальше|от {0}|Waze подключён|От Waze пока ничего|Предупреждения рядом: {0}|Показать пробное предупреждение|Камера через 300 м, на 20 секунд. Вернитесь к карте, чтобы увидеть"
            "uk" -> "Далі|від {0}|Waze підключено|Від Waze ще нічого|Попередження поруч: {0}|Показати пробне попередження|Камера за 300 м, на 20 секунд. Поверніться до карти, щоб побачити"
            "vi" -> "Tiếp tục|từ {0}|Đã kết nối Waze|Chưa có gì từ Waze|Cảnh báo gần đây: {0}|Hiện cảnh báo thử|Camera cách 300 m, trong 20 giây. Quay lại bản đồ để xem"
            "ml" -> "തുടരുക|{0} മുതൽ|Waze ബന്ധിപ്പിച്ചു|Waze-ൽ നിന്ന് ഇതുവരെ ഒന്നുമില്ല|സമീപത്തെ മുന്നറിയിപ്പുകൾ: {0}|പരീക്ഷണ മുന്നറിയിപ്പ് കാണിക്കുക|300 മീ. മുന്നിൽ ക്യാമറ, 20 സെക്കൻഡ്. കാണാൻ മാപ്പിലേക്ക് മടങ്ങുക"
            "ta" -> "தொடர்|{0} முதல்|Waze இணைக்கப்பட்டது|Waze-இலிருந்து இன்னும் எதுவும் இல்லை|அருகிலுள்ள எச்சரிக்கைகள்: {0}|சோதனை எச்சரிக்கையைக் காட்டு|300 மீ முன்னால் கேமரா, 20 வினாடிகள். பார்க்க வரைபடத்திற்குத் திரும்பவும்"
            "te" -> "కొనసాగించు|{0} నుండి|Waze కనెక్ట్ అయింది|Waze నుండి ఇంకా ఏమీ లేదు|సమీప హెచ్చరికలు: {0}|పరీక్ష హెచ్చరిక చూపించు|300 మీ ముందు కెమెరా, 20 సెకన్లు. చూడటానికి మ్యాప్‌కు తిరిగి వెళ్లండి"
            "ko" -> "계속|{0}부터|Waze 연결됨|아직 Waze에서 받은 정보 없음|주변 경고: {0}|테스트 경고 표시|300m 앞 카메라를 20초간 표시합니다. 지도로 돌아가 확인하세요"
            "ca" -> "Continua|des de {0}|Waze està connectat|Encara res de Waze|Avisos propers: {0}|Mostra un avís de prova|Un radar a 300 m, durant 20 segons. Torna al mapa per veure'l"
            "sq" -> "Vazhdo|nga {0}|Waze është i lidhur|Ende asgjë nga Waze|Paralajmërime afër: {0}|Shfaq një paralajmërim prove|Një kamera në 300 m, për 20 sekonda. Kthehu te harta për ta parë"
            "mk" -> "Продолжи|од {0}|Waze е поврзан|Сè уште ништо од Waze|Предупредувања во близина: {0}|Прикажи пробно предупредување|Камера за 300 м, 20 секунди. Вратете се на картата"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
