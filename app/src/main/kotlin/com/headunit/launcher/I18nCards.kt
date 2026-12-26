package com.headunit.launcher

/** The texts of the settings for the cards' outlines and corners. */
internal object I18nCards {
    private val keys = listOf("Card outlines", "The fine light line round the cards with the dark app colours", "Bottom card", "Rounded", "Square", "No line", "Rounded: its lower corners like its upper ones. No line: only this card goes without its outline")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Randen van kaarten|De fijne lichte lijn rond de kaarten bij de donkere app-kleuren|Onderste kaart|Rond|Hoekig|Geen lijn|Rond: onderaan dezelfde hoeken als bovenaan. Geen lijn: alleen deze kaart heeft geen rand"
            "de" -> "Ränder der Karten|Die feine helle Linie um die Karten bei den Dark-Farben|Untere Karte|Rund|Eckig|Ohne Linie|Rund: unten die gleichen Ecken wie oben. Ohne Linie: nur bei dieser Karte fällt der Rand weg"
            "fr" -> "Contours des cartes|La fine ligne claire autour des cartes avec les couleurs sombres|Carte du bas|Arrondie|Droite|Sans ligne|Arrondie : mêmes coins en bas qu'en haut. Sans ligne : seule cette carte perd son contour"
            "es", "esar", "esmx" -> "Contornos de las tarjetas|La fina línea clara alrededor de las tarjetas con los colores oscuros|Tarjeta inferior|Redonda|Recta|Sin línea|Redonda: abajo las mismas esquinas que arriba. Sin línea: solo esta tarjeta queda sin contorno"
            "it" -> "Contorni delle schede|La sottile linea chiara intorno alle schede con i colori scuri|Scheda in basso|Arrotondata|Squadrata|Senza linea|Arrotondata: in basso gli stessi angoli che in alto. Senza linea: solo questa scheda perde il contorno"
            "pt", "ptbr" -> "Contornos dos cartões|A linha clara e fina à volta dos cartões com as cores escuras|Cartão inferior|Redondo|Reto|Sem linha|Redondo: em baixo os mesmos cantos que em cima. Sem linha: só este cartão fica sem contorno"
            "pl" -> "Obramowanie kart|Cienka jasna linia wokół kart przy ciemnych kolorach|Dolna karta|Zaokrąglona|Prosta|Bez linii|Zaokrąglona: na dole takie same rogi jak na górze. Bez linii: tylko ta karta traci obramowanie"
            "th" -> "เส้นขอบการ์ด|เส้นสีอ่อนบาง ๆ รอบการ์ดเมื่อใช้สีเข้ม|การ์ดด้านล่าง|มน|เหลี่ยม|ไม่มีเส้น|มน: มุมล่างเหมือนมุมบน ไม่มีเส้น: เฉพาะการ์ดนี้ที่ไม่มีเส้นขอบ"
            "ja" -> "カードの縁|ダークカラーでカードを囲む細い明るい線|下のカード|丸い|角ばった|線なし|丸い：下の角も上と同じ丸さに。線なし：このカードだけ縁を消します"
            "id" -> "Garis tepi kartu|Garis terang tipis di sekeliling kartu pada warna gelap|Kartu bawah|Membulat|Siku|Tanpa garis|Membulat: sudut bawah sama seperti sudut atas. Tanpa garis: hanya kartu ini yang tanpa garis tepi"
            "bg" -> "Контури на картите|Фината светла линия около картите при тъмните цветове|Долна карта|Заоблена|Права|Без линия|Заоблена: долу същите ъгли като горе. Без линия: само тази карта остава без контур"
            "sl" -> "Obrobe kartic|Tanka svetla črta okoli kartic pri temnih barvah|Spodnja kartica|Zaobljena|Ravna|Brez črte|Zaobljena: spodaj enaki vogali kot zgoraj. Brez črte: samo ta kartica je brez obrobe"
            "ro" -> "Contururile cardurilor|Linia fină deschisă din jurul cardurilor la culorile întunecate|Cardul de jos|Rotunjit|Drept|Fără linie|Rotunjit: jos aceleași colțuri ca sus. Fără linie: doar acest card rămâne fără contur"
            "eu" -> "Txartelen ertzak|Txartelen inguruko lerro argi mehea kolore ilunekin|Beheko txartela|Biribildua|Zuzena|Lerrorik gabe|Biribildua: behean goiko ertz berberak. Lerrorik gabe: txartel honek bakarrik galtzen du ertza"
            "zh", "zhhk" -> "卡片外框|深色主題下卡片周圍的淺色細線|底部卡片|圓角|直角|無外框|圓角：下方與上方相同的圓角。無外框：只有這張卡片沒有外框"
            "zhs" -> "卡片边框|深色主题下卡片周围的浅色细线|底部卡片|圆角|直角|无边框|圆角：下方与上方相同的圆角。无边框：只有这张卡片没有边框"
            "el" -> "Περιγράμματα καρτών|Η λεπτή ανοιχτή γραμμή γύρω από τις κάρτες στα σκούρα χρώματα|Κάτω κάρτα|Στρογγυλή|Ίσια|Χωρίς γραμμή|Στρογγυλή: κάτω ίδιες γωνίες με πάνω. Χωρίς γραμμή: μόνο αυτή η κάρτα μένει χωρίς περίγραμμα"
            "cs" -> "Obrysy karet|Tenká světlá linka kolem karet u tmavých barev|Spodní karta|Zaoblená|Hranatá|Bez linky|Zaoblená: dole stejné rohy jako nahoře. Bez linky: jen tato karta je bez obrysu"
            "fi" -> "Korttien reunaviivat|Ohut vaalea viiva korttien ympärillä tummissa väreissä|Alakortti|Pyöristetty|Suora|Ei viivaa|Pyöristetty: alhaalla samat kulmat kuin ylhäällä. Ei viivaa: vain tämä kortti jää ilman reunaa"
            "sk" -> "Obrysy kariet|Tenká svetlá linka okolo kariet pri tmavých farbách|Spodná karta|Zaoblená|Hranatá|Bez linky|Zaoblená: dole rovnaké rohy ako hore. Bez linky: iba táto karta je bez obrysu"
            "da" -> "Kortenes kanter|Den fine lyse linje om kortene med de mørke farver|Nederste kort|Rundt|Kantet|Ingen linje|Rundt: samme hjørner forneden som foroven. Ingen linje: kun dette kort er uden kant"
            "hr", "bs" -> "Obrubi kartica|Tanka svijetla crta oko kartica kod tamnih boja|Donja kartica|Zaobljena|Ravna|Bez crte|Zaobljena: dolje isti kutovi kao gore. Bez crte: samo ova kartica je bez obruba"
            "sr" -> "Ивице картица|Танка светла линија око картица код тамних боја|Доња картица|Заобљена|Равна|Без линије|Заобљена: доле исти углови као горе. Без линије: само ова картица је без ивице"
            "ms" -> "Garis tepi kad|Garis cerah halus di sekeliling kad dengan warna gelap|Kad bawah|Bulat|Bersegi|Tanpa garis|Bulat: sudut bawah sama seperti sudut atas. Tanpa garis: hanya kad ini tanpa garis tepi"
            "hu" -> "Kártyák szegélye|A finom világos vonal a kártyák körül a sötét színeknél|Alsó kártya|Lekerekített|Szögletes|Vonal nélkül|Lekerekített: alul ugyanolyan sarkok, mint felül. Vonal nélkül: csak ez a kártya marad szegély nélkül"
            "tr" -> "Kart kenarlıkları|Koyu renklerde kartların çevresindeki ince açık çizgi|Alt kart|Yuvarlak|Köşeli|Çizgisiz|Yuvarlak: alt köşeler üsttekilerle aynı. Çizgisiz: yalnızca bu kart kenarlıksız olur"
            "ar" -> "حدود البطاقات|الخط الفاتح الرفيع حول البطاقات مع الألوان الداكنة|البطاقة السفلية|مستديرة|مستقيمة|بلا خط|مستديرة: زوايا سفلية مثل العلوية. بلا خط: هذه البطاقة فقط بلا حدود"
            "he" -> "מסגרות הכרטיסים|הקו הבהיר הדק סביב הכרטיסים בצבעים הכהים|הכרטיס התחתון|מעוגל|ישר|ללא קו|מעוגל: פינות תחתונות כמו העליונות. ללא קו: רק הכרטיס הזה ללא מסגרת"
            "ur" -> "کارڈز کے کنارے|گہرے رنگوں میں کارڈز کے گرد باریک ہلکی لکیر|نیچے والا کارڈ|گول|سیدھا|بغیر لکیر|گول: نیچے کے کونے اوپر جیسے۔ بغیر لکیر: صرف یہ کارڈ کنارے کے بغیر"
            "sv" -> "Kortens kanter|Den fina ljusa linjen runt korten med de mörka färgerna|Nedre kortet|Rundat|Rakt|Ingen linje|Rundat: samma hörn nertill som upptill. Ingen linje: bara detta kort saknar kant"
            "kn" -> "ಕಾರ್ಡ್ ಅಂಚುಗಳು|ಗಾಢ ಬಣ್ಣಗಳಲ್ಲಿ ಕಾರ್ಡ್‌ಗಳ ಸುತ್ತಲಿನ ತೆಳುವಾದ ತಿಳಿ ಗೆರೆ|ಕೆಳಗಿನ ಕಾರ್ಡ್|ದುಂಡು|ಚೌಕ|ಗೆರೆ ಇಲ್ಲ|ದುಂಡು: ಕೆಳಗಿನ ಮೂಲೆಗಳು ಮೇಲಿನಂತೆಯೇ. ಗೆರೆ ಇಲ್ಲ: ಈ ಕಾರ್ಡ್‌ಗೆ ಮಾತ್ರ ಅಂಚು ಇಲ್ಲ"
            "mr" -> "कार्डांच्या कडा|गडद रंगांमध्ये कार्डांभोवतीची बारीक फिकी रेषा|खालचे कार्ड|गोल|सरळ|रेषा नाही|गोल: खालचे कोपरे वरच्यासारखेच. रेषा नाही: फक्त या कार्डाला कडा नाही"
            "nb" -> "Kortenes kanter|Den fine lyse linjen rundt kortene med de mørke fargene|Nederste kort|Avrundet|Rett|Ingen linje|Avrundet: samme hjørner nede som oppe. Ingen linje: bare dette kortet er uten kant"
            "ru" -> "Контуры карточек|Тонкая светлая линия вокруг карточек в тёмных цветах|Нижняя карточка|Скруглённая|Прямая|Без линии|Скруглённая: снизу такие же углы, как сверху. Без линии: только эта карточка без контура"
            "uk" -> "Контури карток|Тонка світла лінія навколо карток у темних кольорах|Нижня картка|Заокруглена|Пряма|Без лінії|Заокруглена: знизу такі самі кути, як зверху. Без лінії: лише ця картка без контуру"
            "vi" -> "Viền thẻ|Đường viền sáng mảnh quanh thẻ khi dùng màu tối|Thẻ dưới cùng|Bo tròn|Vuông|Không viền|Bo tròn: góc dưới giống góc trên. Không viền: chỉ thẻ này không có viền"
            "ml" -> "കാർഡുകളുടെ അരികുകൾ|ഇരുണ്ട നിറങ്ങളിൽ കാർഡുകൾക്ക് ചുറ്റുമുള്ള നേർത്ത ഇളം വര|താഴത്തെ കാർഡ്|ഉരുണ്ടത്|ചതുരം|വരയില്ല|ഉരുണ്ടത്: താഴത്തെ കോണുകൾ മുകളിലേതുപോലെ. വരയില്ല: ഈ കാർഡിന് മാത്രം അരികില്ല"
            "ta" -> "கார்டு விளிம்புகள்|அடர் நிறங்களில் கார்டுகளைச் சுற்றியுள்ள மெல்லிய வெளிர் கோடு|கீழ் கார்டு|வட்டமான|சதுரம்|கோடு இல்லை|வட்டமான: கீழ் மூலைகள் மேல் மூலைகளைப் போலவே. கோடு இல்லை: இந்த கார்டுக்கு மட்டும் விளிம்பு இல்லை"
            "te" -> "కార్డుల అంచులు|ముదురు రంగులతో కార్డుల చుట్టూ ఉండే సన్నని లేత గీత|దిగువ కార్డు|గుండ్రం|చతురస్రం|గీత లేదు|గుండ్రం: కింది మూలలు పైవాటిలాగే. గీత లేదు: ఈ కార్డుకు మాత్రమే అంచు ఉండదు"
            "ko" -> "카드 테두리|다크 색상에서 카드 둘레의 가는 밝은 선|아래 카드|둥글게|각지게|선 없음|둥글게: 아래 모서리도 위와 같게. 선 없음: 이 카드만 테두리를 없앱니다"
            "ca" -> "Contorns de les targetes|La fina línia clara al voltant de les targetes amb els colors foscos|Targeta inferior|Arrodonida|Recta|Sense línia|Arrodonida: a baix les mateixes cantonades que a dalt. Sense línia: només aquesta targeta queda sense contorn"
            "sq" -> "Kufijtë e kartave|Vija e hollë e çelët rreth kartave me ngjyrat e errëta|Karta e poshtme|E rrumbullakosur|E drejtë|Pa vijë|E rrumbullakosur: poshtë të njëjtat kënde si lart. Pa vijë: vetëm kjo kartë mbetet pa kufi"
            "mk" -> "Рабови на картичките|Тенката светла линија околу картичките кај темните бои|Долна картичка|Заоблена|Права|Без линија|Заоблена: долу исти агли како горе. Без линија: само оваа картичка е без раб"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
