package com.headunit.launcher

/** The texts of the trip display's designs and its two opened views. */
internal object I18nTripHud {
    private val keys = listOf(
        "Minutes", "Your time today", "earlier than planned", "later than planned", "right on plan", "Rolling", "Standing", "Caught up", "Lost", "driven", "counting", "waiting", "Trip values reset"
    )

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Minuten|Je tijd vandaag|eerder dan gepland|later dan gepland|precies op schema|Gereden|Stilgestaan|Ingehaald|Verloren|gereden|telt|wacht|Ritwaarden gewist"
            "de" -> "Minuten|Deine Zeit heute|früher als geplant|später als geplant|genau im Plan|Gerollt|Gestanden|Aufgeholt|Verloren|gefahren|läuft|wartet|Fahrtwerte zurückgesetzt"
            "fr" -> "Minutes|Votre temps|plus tôt que prévu|plus tard que prévu|à l’heure prévue|En route|À l’arrêt|Rattrapé|Perdu|parcourus|en cours|en attente|Données remises à zéro"
            "es", "esar", "esmx" -> "Minutos|Tu tiempo hoy|antes de lo previsto|después de lo previsto|según lo previsto|En marcha|Parado|Recuperado|Perdido|recorridos|contando|en espera|Datos del viaje reiniciados"
            "it" -> "Minuti|Il tuo tempo|prima del previsto|dopo il previsto|in perfetto orario|In marcia|Fermo|Recuperato|Perso|percorsi|in corso|in attesa|Dati di viaggio azzerati"
            "pt", "ptbr" -> "Minutos|Seu tempo hoje|antes do previsto|depois do previsto|dentro do previsto|Em movimento|Parado|Recuperado|Perdido|rodados|contando|aguardando|Dados da viagem zerados"
            "pl" -> "Minuty|Twój czas dziś|wcześniej niż w planie|później niż w planie|zgodnie z planem|W ruchu|Postój|Nadrobione|Stracone|przejechane|liczy|czeka|Wyzerowano dane przejazdu"
            "th" -> "นาที|เวลาของคุณ|เร็วกว่าแผน|ช้ากว่าแผน|ตรงตามแผน|ขับอยู่|หยุดนิ่ง|ทำเวลาได้|เสียเวลา|ขับแล้ว|กำลังนับ|รออยู่|รีเซ็ตค่าการเดินทางแล้ว"
            "ja" -> "分|今回の時間|予定より早い|予定より遅い|予定どおり|走行|停車|短縮|ロス|走行距離|計測中|待機中|行程データをリセットしました"
            "id" -> "Menit|Waktu Anda|lebih cepat dari rencana|lebih lambat dari rencana|sesuai rencana|Melaju|Berhenti|Terkejar|Terbuang|ditempuh|menghitung|menunggu|Data perjalanan direset"
            "bg" -> "Минути|Вашето време|по-рано от плана|по-късно от плана|точно по план|В движение|В покой|Наваксано|Загубено|изминати|отчита|изчаква|Данните за пътуването са нулирани"
            "sl" -> "Minute|Vaš čas danes|prej od načrta|pozneje od načrta|po načrtu|Vožnja|Stanje|Nadoknadeno|Izgubljeno|prevoženo|šteje|čaka|Podatki o vožnji so ponastavljeni"
            "ro" -> "Minute|Timpul tău|mai devreme decât planul|mai târziu decât planul|conform planului|În mers|Oprit|Recuperat|Pierdut|parcurși|numără|așteaptă|Valorile au fost resetate"
            "eu" -> "Minutuak|Zure denbora|aurreikusia baino lehen|aurreikusia baino geroago|aurreikusitakoaren arabera|Martxan|Geldirik|Berreskuratua|Galdua|egindakoa|zenbatzen|zain|Bidaiaren datuak berrezarrita"
            "zh", "zhhk" -> "分鐘|本次時間|比預計早|比預計晚|按預計時間|行駛|停留|追回|損失|已行駛|計時中|等待中|行程數據已重設"
            "zhs" -> "分钟|本次时间|比预计早|比预计晚|按预计时间|行驶|停留|追回|损失|已行驶|计时中|等待中|行程数据已重置"
            "el" -> "Λεπτά|Ο χρόνος σας|νωρίτερα από το πλάνο|αργότερα από το πλάνο|ακριβώς στο πλάνο|Σε κίνηση|Σε στάση|Κερδήθηκαν|Χάθηκαν|διανύθηκαν|μετρά|αναμένει|Έγινε μηδενισμός στοιχείων"
            "cs" -> "Minuty|Váš čas|dříve než v plánu|později než v plánu|přesně podle plánu|Jízda|Stání|Dohnáno|Ztraceno|ujeto|počítá|čeká|Údaje o jízdě vynulovány"
            "fi" -> "Minuuttia|Aikasi|suunniteltua aiemmin|suunniteltua myöhemmin|aikataulussa|Liikkeessä|Paikallaan|Kurottu|Menetetty|ajettu|laskee|odottaa|Matkan arvot nollattu"
            "sk" -> "Minúty|Váš čas|skôr než v pláne|neskôr než v pláne|presne podľa plánu|Jazda|Státie|Dobehnuté|Stratené|prejdené|počíta|čaká|Údaje o jazde vynulované"
            "da" -> "Minutter|Din tid|tidligere end planlagt|senere end planlagt|helt efter planen|Kørt|Holdt stille|Indhentet|Tabt|kørt|tæller|venter|Turværdier nulstillet"
            "hr", "bs" -> "Minute|Vaše vrijeme|ranije od plana|kasnije od plana|točno po planu|Vožnja|Stajanje|Nadoknađeno|Izgubljeno|prijeđeno|broji|čeka|Vrijednosti vožnje poništene"
            "sr" -> "Minuti|Vaše vreme|ranije od plana|kasnije od plana|tačno po planu|Vožnja|Stajanje|Nadoknađeno|Izgubljeno|pređeno|broji|čeka|Vrednosti vožnje poništene"
            "ms" -> "Minit|Masa anda|lebih awal daripada rancangan|lebih lewat daripada rancangan|mengikut rancangan|Bergerak|Berhenti|Dikejar|Hilang|dipandu|mengira|menunggu|Nilai perjalanan ditetapkan semula"
            "hu" -> "Perc|Az időd|a tervezettnél korábban|a tervezettnél később|pontosan a terv szerint|Haladás|Állás|Behozva|Elveszett|megtéve|mér|vár|Útadatok nullázva"
            "tr" -> "Dakika|Bugünkü süren|plandan erken|plandan geç|tam planda|Hareket|Bekleme|Kazanılan|Kaybedilen|gidilen|sayıyor|bekliyor|Yolculuk değerleri sıfırlandı"
            "ar" -> "دقائق|وقتك اليوم|أبكر من المخطط|أبطأ من المخطط|حسب المخطط|سير|توقف|مستدرك|ضائع|المقطوعة|يحسب|ينتظر|تمت إعادة ضبط قيم الرحلة"
            "he" -> "דקות|הזמן שלך|מוקדם מהמתוכנן|מאוחר מהמתוכנן|בדיוק לפי התכנון|בנסיעה|בעמידה|הושלם|אבד|נסעת|סופר|ממתין|נתוני הנסיעה אופסו"
            "ur" -> "منٹ|آپ کا وقت|منصوبے سے پہلے|منصوبے سے بعد|منصوبے کے مطابق|چلتے ہوئے|رکے ہوئے|پورا کیا|ضائع|طے شدہ|گنتی جاری|انتظار|سفر کی معلومات صاف ہو گئیں"
            "sv" -> "Minuter|Din tid|tidigare än planerat|senare än planerat|helt enligt plan|Rullat|Stått still|Inhämtat|Förlorat|kört|räknar|väntar|Resevärden nollställda"
            "kn" -> "ನಿಮಿಷಗಳು|ನಿಮ್ಮ ಸಮಯ|ಯೋಜನೆಗಿಂತ ಬೇಗ|ಯೋಜನೆಗಿಂತ ತಡ|ಯೋಜನೆಯಂತೆ|ಚಲನೆ|ನಿಲುಗಡೆ|ಸರಿದೂಗಿಸಿದ್ದು|ಕಳೆದದ್ದು|ಚಲಿಸಿದ್ದು|ಎಣಿಸುತ್ತಿದೆ|ಕಾಯುತ್ತಿದೆ|ಪ್ರಯಾಣದ ಮೌಲ್ಯಗಳನ್ನು ಮರುಹೊಂದಿಸಲಾಗಿದೆ"
            "mr" -> "मिनिटे|तुमचा वेळ|नियोजनापेक्षा लवकर|नियोजनापेक्षा उशिरा|नियोजनानुसार|चालू|थांबलेले|भरून काढले|गमावले|पार केलेले|मोजत आहे|थांबले आहे|प्रवासाची माहिती रीसेट केली"
            "nb" -> "Minutter|Din tid|tidligere enn planlagt|senere enn planlagt|helt etter planen|Kjørt|Stått stille|Tatt igjen|Tapt|kjørt|teller|venter|Turverdier nullstilt"
            "ru" -> "Минуты|Ваше время|раньше плана|позже плана|точно по плану|В движении|Стоянка|Наверстано|Потеряно|пройдено|идёт|ждёт|Данные поездки сброшены"
            "uk" -> "Хвилини|Ваш час|раніше плану|пізніше плану|точно за планом|У русі|Стоянка|Надолужено|Втрачено|пройдено|триває|чекає|Дані поїздки скинуто"
            "vi" -> "Phút|Thời gian của bạn|sớm hơn dự kiến|muộn hơn dự kiến|đúng dự kiến|Đang chạy|Đứng yên|Bù được|Mất|đã đi|đang đếm|đang chờ|Đã đặt lại thông số chuyến đi"
            "ml" -> "മിനിറ്റ്|നിങ്ങളുടെ സമയം|പ്ലാനിനേക്കാൾ നേരത്തെ|പ്ലാനിനേക്കാൾ വൈകി|പ്ലാൻ പ്രകാരം|ഓടിയത്|നിന്നത്|തിരിച്ചുപിടിച്ചത്|നഷ്ടം|ഓടിയ ദൂരം|എണ്ണുന്നു|കാത്തിരിക്കുന്നു|യാത്രാ വിവരങ്ങൾ പുനഃസജ്ജമാക്കി"
            "ta" -> "நிமிடங்கள்|உங்கள் நேரம்|திட்டத்தை விட முன்னதாக|திட்டத்தை விட தாமதமாக|திட்டப்படி|ஓட்டம்|நிறுத்தம்|ஈடுசெய்தது|இழந்தது|ஓட்டியது|எண்ணுகிறது|காத்திருக்கிறது|பயண மதிப்புகள் மீட்டமைக்கப்பட்டன"
            "te" -> "నిమిషాలు|మీ సమయం|అనుకున్న దానికంటే ముందే|అనుకున్న దానికంటే ఆలస్యం|అనుకున్నట్లే|ప్రయాణం|నిలుపుదల|తిరిగి పొందినది|కోల్పోయినది|నడిపినది|లెక్కిస్తోంది|వేచి ఉంది|ప్రయాణ విలువలు రీసెట్ అయ్యాయి"
            "ko" -> "분|이번 주행 시간|예정보다 빠름|예정보다 늦음|예정대로|주행|정차|만회|손실|주행 거리|측정 중|대기 중|주행 정보를 초기화했습니다"
            "ca" -> "Minuts|El teu temps|abans del previst|després del previst|segons el previst|En marxa|Aturat|Recuperat|Perdut|recorreguts|comptant|en espera|Dades del viatge reiniciades"
            "mk" -> "Минути|Вашето време|порано од планот|подоцна од планот|точно според планот|Во движење|Во мирување|Надоместено|Изгубено|изминато|брои|чека|Податоците се ресетирани"
            "sq" -> "Minuta|Koha juaj sot|më herët se plani|më vonë se plani|sipas planit|Në lëvizje|Në vend|Fituar|Humbur|përshkuar|duke numëruar|në pritje|Vlerat e udhëtimit u rivendosën"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
