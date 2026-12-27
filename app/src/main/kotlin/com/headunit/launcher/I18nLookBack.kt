package com.headunit.launcher

/** The texts of a drive's speed and minutes pages. */
internal object I18nLookBack {
    private val keys = listOf("Your balance during the drive", "Balance", "Stretch", "{0} instead of {1}", "doesn't count", "Gained by yourself", "By traffic and route", "Shown while driving", "Town", "Country road", "Swift", "Fast", "Very fast")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Je stand tijdens de rit|Stand|Traject|{0} in plaats van {1}|telt niet|Zelf gewonnen|Door verkeer en route|Getoond tijdens het rijden|Bebouwde kom|Buitenweg|Vlot|Snel|Heel snel"
            "de" -> "Dein Stand während der Fahrt|Stand|Abschnitt|{0} statt {1}|zählt nicht|Selbst rausgefahren|Durch Verkehr und Route|Anzeige beim Fahren|Ort|Land|Zügig|Schnell|Top"
            "fr" -> "Votre avance pendant le trajet|Avance|Tronçon|{0} au lieu de {1}|ne compte pas|Gagné par vous-même|Grâce au trafic et à l'itinéraire|Affiché en conduisant|Ville|Campagne|Soutenu|Rapide|Très rapide"
            "es", "esar", "esmx" -> "Tu ventaja durante el viaje|Ventaja|Tramo|{0} en vez de {1}|no cuenta|Ganado por ti|Por el tráfico y la ruta|Mostrado al conducir|Ciudad|Carretera|Ágil|Rápido|Muy rápido"
            "it" -> "Il tuo vantaggio durante il viaggio|Vantaggio|Tratto|{0} invece di {1}|non conta|Guadagnato da te|Per traffico e percorso|Mostrato durante la guida|Città|Extraurbana|Spedito|Veloce|Molto veloce"
            "pt", "ptbr" -> "O seu saldo durante a viagem|Saldo|Troço|{0} em vez de {1}|não conta|Ganho por si|Pelo trânsito e pela rota|Mostrado ao conduzir|Cidade|Estrada|Ágil|Rápido|Muito rápido"
            "pl" -> "Twój bilans podczas jazdy|Bilans|Odcinek|{0} zamiast {1}|nie liczy się|Zyskane przez ciebie|Przez ruch i trasę|Pokazane podczas jazdy|Miasto|Poza miastem|Żwawo|Szybko|Bardzo szybko"
            "th" -> "ยอดเวลาระหว่างขับ|ยอดเวลา|ช่วง|{0} แทน {1}|ไม่นับ|ทำได้เอง|จากการจราจรและเส้นทาง|ที่แสดงขณะขับ|ในเมือง|นอกเมือง|คล่องตัว|เร็ว|เร็วมาก"
            "ja" -> "走行中の時間差の推移|時間差|区間|{1}のところ{0}|対象外|自分で稼いだ分|交通とルートによる分|走行中の表示|市街地|郊外の道|快調|速い|とても速い"
            "id" -> "Selisihmu selama perjalanan|Selisih|Ruas|{0}, bukan {1}|tidak dihitung|Hasil sendiri|Karena lalu lintas dan rute|Ditampilkan saat mengemudi|Kota|Luar kota|Lancar|Cepat|Sangat cepat"
            "bg" -> "Балансът ти по време на пътуването|Баланс|Отсечка|{0} вместо {1}|не се брои|Спечелено от теб|От трафика и маршрута|Показано при шофиране|Град|Извън града|Живо|Бързо|Много бързо"
            "sl" -> "Tvoje stanje med vožnjo|Stanje|Odsek|{0} namesto {1}|ne šteje|Pridobljeno z vožnjo|Zaradi prometa in poti|Prikazano med vožnjo|Naselje|Zunaj naselja|Živahno|Hitro|Zelo hitro"
            "ro" -> "Avansul tău în timpul drumului|Avans|Porțiune|{0} în loc de {1}|nu se numără|Câștigat de tine|Din trafic și traseu|Afișat în timpul condusului|Oraș|Drum de țară|Alert|Rapid|Foarte rapid"
            "eu" -> "Zure aldea bidaian|Aldea|Zatia|{0}, {1} beharrean|ez da zenbatzen|Zuk irabazia|Trafikoagatik eta ibilbideagatik|Gidatzean erakutsia|Hiria|Landa-errepidea|Arin|Azkar|Oso azkar"
            "zh", "zhhk" -> "行程中的時間差|時間差|路段|{0}，原計劃 {1}|不計算|自己省下的|因交通和路線|行駛時顯示|市區|郊外道路|輕快|快速|非常快"
            "zhs" -> "行程中的时间差|时间差|路段|{0}，原计划 {1}|不计算|自己省下的|因交通和路线|行驶时显示|市区|郊外道路|轻快|快速|非常快"
            "el" -> "Το ισοζύγιό σου στη διαδρομή|Ισοζύγιο|Τμήμα|{0} αντί για {1}|δεν μετράει|Κερδισμένα από σένα|Από κίνηση και διαδρομή|Εμφανίστηκε στην οδήγηση|Πόλη|Επαρχιακός|Σβέλτα|Γρήγορα|Πολύ γρήγορα"
            "cs" -> "Tvůj stav během jízdy|Stav|Úsek|{0} místo {1}|nepočítá se|Získáno jízdou|Díky provozu a trase|Zobrazeno při jízdě|Město|Mimo město|Svižně|Rychle|Velmi rychle"
            "fi" -> "Tilanteesi ajon aikana|Tilanne|Osuus|{0} eikä {1}|ei lasketa|Itse voitettu|Liikenteen ja reitin ansiosta|Näytetty ajaessa|Taajama|Maantie|Ripeä|Nopea|Hyvin nopea"
            "sk" -> "Tvoj stav počas jazdy|Stav|Úsek|{0} namiesto {1}|nepočíta sa|Získané jazdou|Vďaka premávke a trase|Zobrazené počas jazdy|Mesto|Mimo mesta|Svižne|Rýchlo|Veľmi rýchlo"
            "da" -> "Din stilling under turen|Stilling|Stykke|{0} i stedet for {1}|tæller ikke|Vundet af dig selv|Ved trafik og rute|Vist under kørslen|By|Landevej|Rask|Hurtig|Meget hurtig"
            "hr", "bs" -> "Tvoje stanje tijekom vožnje|Stanje|Dionica|{0} umjesto {1}|ne računa se|Dobiveno vožnjom|Zbog prometa i rute|Prikazano u vožnji|Grad|Izvan grada|Živahno|Brzo|Vrlo brzo"
            "sr" -> "Твоје стање током вожње|Стање|Деоница|{0} уместо {1}|не рачуна се|Добијено вожњом|Због саобраћаја и руте|Приказано у вожњи|Град|Ван града|Живахно|Брзо|Врло брзо"
            "ms" -> "Kedudukan anda semasa perjalanan|Kedudukan|Bahagian|{0}, bukan {1}|tidak dikira|Dijimat sendiri|Kerana trafik dan laluan|Dipaparkan semasa memandu|Bandar|Luar bandar|Lancar|Laju|Sangat laju"
            "hu" -> "Az egyenleged út közben|Egyenleg|Szakasz|{0} a tervezett {1} helyett|nem számít|Saját nyereség|A forgalom és az útvonal miatt|Vezetés közben kijelezve|Lakott terület|Országút|Lendületes|Gyors|Nagyon gyors"
            "tr" -> "Yolculuk boyunca durumun|Durum|Bölüm|{1} yerine {0}|sayılmaz|Kendi kazancın|Trafik ve rota sayesinde|Sürüşte gösterilen|Şehir içi|Şehir dışı|Akıcı|Hızlı|Çok hızlı"
            "ar" -> "رصيدك أثناء الرحلة|الرصيد|مقطع|{0} بدلًا من {1}|لا يُحسب|كسبته بنفسك|بسبب المرور والمسار|المعروض أثناء القيادة|مدينة|طريق ريفي|نشيط|سريع|سريع جدًا"
            "he" -> "המאזן שלך במהלך הנסיעה|מאזן|קטע|{0} במקום {1}|לא נספר|הרווחת בעצמך|בזכות התנועה והמסלול|הוצג בזמן הנהיגה|עיר|בין-עירוני|זריז|מהיר|מהיר מאוד"
            "ur" -> "سفر کے دوران آپ کا فرق|فرق|حصہ|{1} کے بجائے {0}|شمار نہیں|خود بچایا|ٹریفک اور راستے سے|ڈرائیونگ میں دکھایا گیا|شہر|دیہی سڑک|رواں|تیز|بہت تیز"
            "sv" -> "Ditt läge under resan|Läge|Sträcka|{0} i stället för {1}|räknas inte|Vunnet på egen hand|Genom trafik och rutt|Visat under körning|Tätort|Landsväg|Raskt|Snabbt|Mycket snabbt"
            "kn" -> "ಪ್ರಯಾಣದಲ್ಲಿ ನಿಮ್ಮ ವ್ಯತ್ಯಾಸ|ವ್ಯತ್ಯಾಸ|ಭಾಗ|{1} ಬದಲು {0}|ಲೆಕ್ಕಕ್ಕಿಲ್ಲ|ನೀವೇ ಗಳಿಸಿದ್ದು|ಸಂಚಾರ ಮತ್ತು ಮಾರ್ಗದಿಂದ|ಚಾಲನೆಯಲ್ಲಿ ತೋರಿಸಿದ್ದು|ಪಟ್ಟಣ|ಹಳ್ಳಿ ರಸ್ತೆ|ಚುರುಕು|ವೇಗ|ತುಂಬಾ ವೇಗ"
            "mr" -> "प्रवासातील तुमचा फरक|फरक|टप्पा|{1} ऐवजी {0}|मोजले जात नाही|स्वतः वाचवलेले|वाहतूक आणि मार्गामुळे|चालवताना दाखवलेले|शहर|ग्रामीण रस्ता|चपळ|वेगवान|खूप वेगवान"
            "nb" -> "Din stilling underveis|Stilling|Strekning|{0} i stedet for {1}|teller ikke|Vunnet selv|På grunn av trafikk og rute|Vist under kjøring|Tettsted|Landevei|Raskt|Fort|Veldig fort"
            "ru" -> "Ваш баланс в пути|Баланс|Участок|{0} вместо {1}|не считается|Выиграно вами|Из-за движения и маршрута|Показано в пути|Город|Загород|Бодро|Быстро|Очень быстро"
            "uk" -> "Ваш баланс у дорозі|Баланс|Ділянка|{0} замість {1}|не рахується|Виграно вами|Через рух і маршрут|Показано в дорозі|Місто|За містом|Жваво|Швидко|Дуже швидко"
            "vi" -> "Chênh lệch của bạn trong chuyến đi|Chênh lệch|Đoạn|{0} thay vì {1}|không tính|Tự tiết kiệm|Nhờ giao thông và lộ trình|Hiển thị khi lái|Nội thành|Ngoại ô|Nhanh nhẹn|Nhanh|Rất nhanh"
            "ml" -> "യാത്രയിലെ നിങ്ങളുടെ വ്യത്യാസം|വ്യത്യാസം|ഭാഗം|{1} എന്നതിന് പകരം {0}|കണക്കാക്കില്ല|സ്വയം നേടിയത്|ഗതാഗതവും റൂട്ടും കാരണം|ഓടിക്കുമ്പോൾ കാണിച്ചത്|പട്ടണം|നാട്ടുവഴി|ചടുലം|വേഗം|വളരെ വേഗം"
            "ta" -> "பயணத்தில் உங்கள் வித்தியாசம்|வித்தியாசம்|பகுதி|{1} க்குப் பதில் {0}|கணக்கில் இல்லை|நீங்களே மிச்சப்படுத்தியது|போக்குவரத்து மற்றும் வழியால்|ஓட்டும்போது காட்டியது|நகரம்|கிராமச் சாலை|சுறுசுறுப்பு|வேகம்|மிக வேகம்"
            "te" -> "ప్రయాణంలో మీ తేడా|తేడా|భాగం|{1} బదులు {0}|లెక్కించబడదు|మీరే ఆదా చేసినది|ట్రాఫిక్ మరియు మార్గం వల్ల|నడిపేటప్పుడు చూపినది|పట్టణం|గ్రామీణ రోడ్డు|చురుకు|వేగం|చాలా వేగం"
            "ko" -> "주행 중 시간 차이|차이|구간|{1} 대신 {0}|제외|직접 단축한 시간|교통과 경로 덕분|주행 중 표시|시내|국도|경쾌|빠름|매우 빠름"
            "ca" -> "El teu avantatge durant el viatge|Avantatge|Tram|{0} en lloc de {1}|no compta|Guanyat per tu|Pel trànsit i la ruta|Mostrat en conduir|Ciutat|Carretera|Àgil|Ràpid|Molt ràpid"
            "sq" -> "Gjendja jote gjatë udhëtimit|Gjendja|Pjesa|{0} në vend të {1}|nuk llogaritet|Fituar vetë|Nga trafiku dhe itinerari|Shfaqur gjatë ngasjes|Qytet|Rrugë fshati|I shkathët|I shpejtë|Shumë i shpejtë"
            "mk" -> "Твојата состојба во возењето|Состојба|Делница|{0} наместо {1}|не се брои|Добиено со возење|Поради сообраќај и рута|Прикажано при возење|Град|Вон град|Живо|Брзо|Многу брзо"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
