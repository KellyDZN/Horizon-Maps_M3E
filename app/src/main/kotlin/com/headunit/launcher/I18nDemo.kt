package com.headunit.launcher

/** The texts of the demo drive's card. */
internal object I18nDemo {
    private val keys = listOf("Skip to", "Next turn", "Roundabout", "Try out weather", "Real one", "Forward", "Your own speed", "Keeps to the speed limit", "No more of these on this route")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Springen naar|Volgende afslag|Rotonde|Weer uitproberen|Echt|Vooruit|Eigen snelheid|Houdt zich aan de limiet|Geen meer op deze route"
            "de" -> "Springen bis|Nächste Abbiegung|Kreisverkehr|Wetter testen|Echt|Vor|Eigenes Tempo|Hält sich ans Tempolimit|Davon kommt auf dieser Route nichts mehr"
            "fr" -> "Aller à|Prochain virage|Rond-point|Essayer la météo|Réelle|Avancer|Votre propre vitesse|Respecte la limitation|Plus rien de tel sur cet itinéraire"
            "es", "esar", "esmx" -> "Saltar a|Próximo giro|Rotonda|Probar el tiempo|Real|Adelante|Tu propia velocidad|Respeta el límite|No quedan más en esta ruta"
            "it" -> "Vai a|Prossima svolta|Rotatoria|Prova il meteo|Reale|Avanti|Velocità propria|Rispetta il limite|Non ce ne sono altri su questo percorso"
            "pt", "ptbr" -> "Saltar para|Próxima curva|Rotunda|Testar o tempo|Real|Avançar|Velocidade própria|Respeita o limite|Não há mais nesta rota"
            "pl" -> "Przejdź do|Następny skręt|Rondo|Wypróbuj pogodę|Prawdziwa|Do przodu|Własna prędkość|Trzyma się limitu|Nie ma ich więcej na tej trasie"
            "th" -> "ข้ามไปที่|เลี้ยวถัดไป|วงเวียน|ลองสภาพอากาศ|ของจริง|ไปข้างหน้า|ความเร็วของคุณเอง|ขับตามความเร็วจำกัด|ไม่มีอีกแล้วในเส้นทางนี้"
            "ja" -> "移動先|次の曲がり角|ロータリー|天気を試す|実際|進む|自分の速度|制限速度を守ります|このルートにはもうありません"
            "id" -> "Lompat ke|Belokan berikutnya|Bundaran|Coba cuaca|Asli|Maju|Kecepatan sendiri|Mematuhi batas kecepatan|Tidak ada lagi di rute ini"
            "bg" -> "Прескочи до|Следващ завой|Кръгово|Пробвай времето|Истинско|Напред|Собствена скорост|Спазва ограничението|Няма повече по този маршрут"
            "sl" -> "Skoči do|Naslednji zavoj|Krožišče|Preizkusi vreme|Pravo|Naprej|Lastna hitrost|Drži se omejitve|Na tej poti jih ni več"
            "ro" -> "Sari la|Următorul viraj|Sens giratoriu|Încearcă vremea|Reală|Înainte|Viteza ta|Respectă limita|Nu mai sunt pe acest traseu"
            "eu" -> "Joan hona|Hurrengo bihurgunea|Biribilgunea|Probatu eguraldia|Benetakoa|Aurrera|Zure abiadura|Mugari eusten dio|Ez dago gehiagorik ibilbide honetan"
            "zh", "zhhk" -> "跳至|下一個轉彎|圓環|試用天氣|真實|前進|自訂速度|遵守速限|此路線上沒有更多了"
            "zhs" -> "跳至|下一个转弯|环岛|试用天气|真实|前进|自定速度|遵守限速|此路线上没有更多了"
            "el" -> "Μετάβαση σε|Επόμενη στροφή|Κυκλικός κόμβος|Δοκιμή καιρού|Πραγματικός|Μπροστά|Δική σας ταχύτητα|Τηρεί το όριο|Δεν υπάρχουν άλλα σε αυτή τη διαδρομή"
            "cs" -> "Přeskočit na|Další odbočka|Kruhový objezd|Vyzkoušet počasí|Skutečné|Vpřed|Vlastní rychlost|Dodržuje limit|Na této trase už žádné nejsou"
            "fi" -> "Siirry|Seuraava käännös|Liikenneympyrä|Kokeile säätä|Oikea|Eteenpäin|Oma nopeus|Noudattaa rajoitusta|Tällä reitillä ei ole enempää"
            "sk" -> "Preskočiť na|Ďalšia odbočka|Kruhový objazd|Vyskúšať počasie|Skutočné|Vpred|Vlastná rýchlosť|Dodržiava limit|Na tejto trase už žiadne nie sú"
            "da" -> "Spring til|Næste sving|Rundkørsel|Prøv vejret|Ægte|Frem|Din egen fart|Holder fartgrænsen|Ikke flere på denne rute"
            "hr", "bs" -> "Skoči do|Sljedeće skretanje|Kružni tok|Isprobaj vrijeme|Pravo|Naprijed|Vlastita brzina|Drži se ograničenja|Nema ih više na ovoj ruti"
            "sr" -> "Скочи до|Следеће скретање|Кружни ток|Испробај време|Право|Напред|Сопствена брзина|Држи се ограничења|Нема их више на овој рути"
            "ms" -> "Langkau ke|Selekoh seterusnya|Bulatan|Cuba cuaca|Sebenar|Maju|Kelajuan sendiri|Mematuhi had laju|Tiada lagi di laluan ini"
            "hu" -> "Ugrás ide|Következő kanyar|Körforgalom|Időjárás kipróbálása|Valódi|Előre|Saját sebesség|Tartja a korlátot|Nincs több ezen az útvonalon"
            "tr" -> "Şuna atla|Sonraki dönüş|Dönel kavşak|Hava durumunu dene|Gerçek|İleri|Kendi hızın|Hız sınırına uyar|Bu rotada başka yok"
            "ar" -> "الانتقال إلى|المنعطف التالي|دوّار|تجربة الطقس|الحقيقي|إلى الأمام|سرعتك الخاصة|يلتزم بحد السرعة|لا يوجد المزيد على هذا المسار"
            "he" -> "דילוג אל|הפנייה הבאה|כיכר|ניסוי מזג אוויר|אמיתי|קדימה|מהירות משלך|שומר על המגבלה|אין עוד במסלול הזה"
            "ur" -> "یہاں جائیں|اگلا موڑ|گول چکر|موسم آزمائیں|اصلی|آگے|اپنی رفتار|رفتار کی حد کی پابندی|اس راستے پر مزید نہیں"
            "sv" -> "Hoppa till|Nästa sväng|Rondell|Prova väder|Riktigt|Framåt|Egen hastighet|Håller hastighetsgränsen|Inga fler på den här rutten"
            "kn" -> "ಇಲ್ಲಿಗೆ ಹೋಗಿ|ಮುಂದಿನ ತಿರುವು|ವೃತ್ತ|ಹವಾಮಾನ ಪ್ರಯತ್ನಿಸಿ|ನಿಜವಾದದ್ದು|ಮುಂದೆ|ನಿಮ್ಮ ವೇಗ|ವೇಗ ಮಿತಿ ಪಾಲಿಸುತ್ತದೆ|ಈ ಮಾರ್ಗದಲ್ಲಿ ಇನ್ನಿಲ್ಲ"
            "mr" -> "येथे जा|पुढील वळण|वर्तुळाकार चौक|हवामान वापरून पहा|खरे|पुढे|तुमचा वेग|वेगमर्यादा पाळते|या मार्गावर आणखी नाहीत"
            "nb" -> "Hopp til|Neste sving|Rundkjøring|Prøv vær|Ekte|Fremover|Egen fart|Holder fartsgrensen|Ingen flere på denne ruten"
            "ru" -> "Перейти к|Следующий поворот|Круговое движение|Проверить погоду|Настоящая|Вперёд|Своя скорость|Соблюдает ограничение|Больше нет на этом маршруте"
            "uk" -> "Перейти до|Наступний поворот|Круговий рух|Спробувати погоду|Справжня|Уперед|Власна швидкість|Дотримується обмеження|Більше немає на цьому маршруті"
            "vi" -> "Nhảy tới|Chỗ rẽ tiếp theo|Vòng xuyến|Thử thời tiết|Thật|Tiến|Tốc độ của bạn|Giữ đúng giới hạn|Không còn trên tuyến này"
            "ml" -> "ഇവിടേക്ക് പോകുക|അടുത്ത തിരിവ്|റൗണ്ട്എബൗട്ട്|കാലാവസ്ഥ പരീക്ഷിക്കുക|യഥാർത്ഥം|മുന്നോട്ട്|സ്വന്തം വേഗത|വേഗപരിധി പാലിക്കുന്നു|ഈ വഴിയിൽ ഇനിയില്ല"
            "ta" -> "இதற்குத் தாவு|அடுத்த திருப்பம்|வட்டச் சந்தி|வானிலையை முயற்சிக்க|உண்மை|முன்னே|உங்கள் வேகம்|வேக வரம்பைப் பின்பற்றும்|இந்த வழியில் இனி இல்லை"
            "te" -> "ఇక్కడికి వెళ్లు|తదుపరి మలుపు|రౌండ్అబౌట్|వాతావరణం ప్రయత్నించండి|నిజమైనది|ముందుకు|మీ వేగం|వేగ పరిమితిని పాటిస్తుంది|ఈ మార్గంలో ఇంకా లేవు"
            "ko" -> "건너뛰기|다음 회전|회전교차로|날씨 시험|실제|앞으로|직접 정한 속도|제한 속도 준수|이 경로에 더 없습니다"
            "ca" -> "Salta a|Pròxim gir|Rotonda|Prova el temps|Real|Endavant|Velocitat pròpia|Respecta el límit|No n'hi ha més en aquesta ruta"
            "sq" -> "Kalo te|Kthesa tjetër|Rrethrrotullim|Provo motin|I vërtetë|Përpara|Shpejtësia jote|Respekton kufirin|Nuk ka më në këtë rrugë"
            "mk" -> "Скокни до|Следно свртување|Кружен тек|Пробај време|Вистинско|Напред|Сопствена брзина|Се држи до ограничувањето|Нема повеќе на оваа рута"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
