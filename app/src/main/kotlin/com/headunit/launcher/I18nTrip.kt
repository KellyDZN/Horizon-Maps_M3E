package com.headunit.launcher

/** The texts of the card that carries on with a trip closed on the way. */
internal object I18nTrip {
    private val keys = listOf("Trip interrupted", "Carry on with the trip", "on the road", "gained", "lost", "still to drive")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Rit onderbroken|Rit voortzetten|onderweg|gewonnen|verloren|nog te gaan"
            "de" -> "Fahrt unterbrochen|Fahrt fortsetzen|unterwegs|gewonnen|verloren|übrig"
            "fr" -> "Trajet interrompu|Reprendre le trajet|en route|gagné|perdu|restants"
            "es", "esar", "esmx" -> "Viaje interrumpido|Continuar el viaje|en camino|ganado|perdido|restantes"
            "it" -> "Viaggio interrotto|Riprendi il viaggio|in viaggio|guadagnati|persi|rimanenti"
            "pt", "ptbr" -> "Viagem interrompida|Continuar a viagem|em viagem|ganho|perdido|restantes"
            "pl" -> "Przejazd przerwany|Kontynuuj przejazd|w drodze|zyskane|stracone|pozostało"
            "th" -> "การเดินทางหยุดกลางคัน|เดินทางต่อ|เวลาเดินทาง|เร็วขึ้น|ช้าลง|เหลืออีก"
            "ja" -> "走行が中断されました|走行を再開|走行時間|短縮|遅れ|残り"
            "id" -> "Perjalanan terputus|Lanjutkan perjalanan|di jalan|lebih cepat|terlambat|tersisa"
            "bg" -> "Пътуването е прекъснато|Продължи пътуването|на път|спечелено|загубено|остават"
            "sl" -> "Vožnja prekinjena|Nadaljuj vožnjo|na poti|pridobljeno|izgubljeno|preostalo"
            "ro" -> "Călătorie întreruptă|Continuă călătoria|pe drum|câștigat|pierdut|rămași"
            "eu" -> "Bidaia eten da|Jarraitu bidaiarekin|bidean|irabazita|galduta|falta dira"
            "zh", "zhhk" -> "行程已中斷|繼續行程|行駛時間|節省|延誤|剩餘"
            "zhs" -> "行程已中断|继续行程|行驶时间|节省|延误|剩余"
            "el" -> "Η διαδρομή διακόπηκε|Συνέχεια διαδρομής|στον δρόμο|κερδήθηκαν|χάθηκαν|απομένουν"
            "cs" -> "Jízda přerušena|Pokračovat v jízdě|na cestě|získáno|ztraceno|zbývá"
            "fi" -> "Matka keskeytyi|Jatka matkaa|matkalla|voitettu|menetetty|jäljellä"
            "sk" -> "Jazda prerušená|Pokračovať v jazde|na ceste|získané|stratené|zostáva"
            "da" -> "Turen blev afbrudt|Fortsæt turen|undervejs|vundet|tabt|tilbage"
            "hr", "bs" -> "Vožnja prekinuta|Nastavi vožnju|na putu|dobiveno|izgubljeno|preostalo"
            "sr" -> "Вожња прекинута|Настави вожњу|на путу|добијено|изгубљено|преостало"
            "ms" -> "Perjalanan terganggu|Teruskan perjalanan|di jalan|lebih awal|terlewat|berbaki"
            "hu" -> "Az út megszakadt|Út folytatása|úton|nyereség|veszteség|van hátra"
            "tr" -> "Yolculuk yarıda kaldı|Yolculuğa devam et|yolda|kazanıldı|kaybedildi|kaldı"
            "ar" -> "توقفت الرحلة|متابعة الرحلة|على الطريق|مكتسب|ضائع|متبقية"
            "he" -> "הנסיעה הופסקה|המשך נסיעה|בדרך|נחסך|אבד|נותרו"
            "ur" -> "سفر رک گیا|سفر جاری رکھیں|سفر میں|بچت|تاخیر|باقی"
            "sv" -> "Resan avbröts|Fortsätt resan|på väg|vunnet|förlorat|kvar"
            "kn" -> "ಪ್ರಯಾಣ ನಿಂತಿದೆ|ಪ್ರಯಾಣ ಮುಂದುವರಿಸಿ|ದಾರಿಯಲ್ಲಿ|ಉಳಿತಾಯ|ವಿಳಂಬ|ಬಾಕಿ"
            "mr" -> "प्रवास थांबला|प्रवास सुरू ठेवा|प्रवासात|वाचला|उशीर|बाकी"
            "nb" -> "Turen ble avbrutt|Fortsett turen|underveis|vunnet|tapt|igjen"
            "ru" -> "Поездка прервана|Продолжить поездку|в пути|выиграно|потеряно|осталось"
            "uk" -> "Поїздку перервано|Продовжити поїздку|у дорозі|виграно|втрачено|залишилося"
            "vi" -> "Chuyến đi bị gián đoạn|Tiếp tục chuyến đi|trên đường|sớm hơn|trễ hơn|còn lại"
            "ml" -> "യാത്ര മുടങ്ങി|യാത്ര തുടരുക|യാത്രയിൽ|ലാഭം|നഷ്ടം|ബാക്കി"
            "ta" -> "பயணம் தடைபட்டது|பயணத்தைத் தொடரவும்|பயணத்தில்|மிச்சம்|தாமதம்|மீதம்"
            "te" -> "ప్రయాణం ఆగిపోయింది|ప్రయాణం కొనసాగించండి|ప్రయాణంలో|ఆదా|ఆలస్యం|మిగిలింది"
            "ko" -> "주행이 중단됨|주행 계속하기|주행 시간|단축|지연|남음"
            "ca" -> "Viatge interromput|Continua el viatge|en ruta|guanyat|perdut|restants"
            "sq" -> "Udhëtimi u ndërpre|Vazhdo udhëtimin|në rrugë|fituar|humbur|të mbetura"
            "mk" -> "Возењето е прекинато|Продолжи со возењето|на пат|добиено|изгубено|преостанато"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
