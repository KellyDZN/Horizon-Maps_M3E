package com.headunit.launcher

/** The texts of who plans the routes. */
internal object I18nRouteBy {
    private val keys = listOf("Route service", "Auto asks both and gives every route Mapbox's time")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Routedienst|Auto vraagt beide en geeft elke route de tijd van Mapbox"
            "de" -> "Routenanbieter|Auto fragt beide und gibt jeder Route die Zeit von Mapbox"
            "fr" -> "Service d'itinéraires|Auto interroge les deux et donne à chaque trajet le temps de Mapbox"
            "es", "esar", "esmx" -> "Servicio de rutas|Auto consulta ambos y da a cada ruta el tiempo de Mapbox"
            "it" -> "Servizio percorsi|Auto chiede a entrambi e dà a ogni percorso il tempo di Mapbox"
            "pt", "ptbr" -> "Serviço de rotas|Auto consulta ambos e dá a cada rota o tempo do Mapbox"
            "pl" -> "Usługa tras|Auto pyta obie i podaje dla każdej trasy czas z Mapbox"
            "th" -> "บริการเส้นทาง|อัตโนมัติจะถามทั้งสอง และใช้เวลาของ Mapbox กับทุกเส้นทาง"
            "ja" -> "ルートサービス|自動は両方に問い合わせ、すべてのルートにMapboxの時間を使います"
            "id" -> "Layanan rute|Otomatis menanyakan keduanya dan memakai waktu Mapbox untuk setiap rute"
            "bg" -> "Услуга за маршрути|Авто пита и двете и дава на всеки маршрут времето на Mapbox"
            "sl" -> "Storitev poti|Samodejno vpraša obe in vsaki poti da čas Mapboxa"
            "ro" -> "Serviciu de rute|Auto le întreabă pe ambele și dă fiecărei rute timpul Mapbox"
            "eu" -> "Ibilbide zerbitzua|Autok biei galdetzen die eta ibilbide bakoitzari Mapboxen denbora ematen dio"
            "zh", "zhhk" -> "路線服務|自動會詢問兩者，並以 Mapbox 的時間顯示每條路線"
            "el" -> "Υπηρεσία διαδρομών|Το Αυτόματο ρωτά και τις δύο και δίνει σε κάθε διαδρομή τον χρόνο του Mapbox"
            "cs" -> "Služba tras|Auto se ptá obou a každé trase dá čas od Mapboxu"
            "fi" -> "Reittipalvelu|Auto kysyy molemmilta ja antaa jokaiselle reitille Mapboxin ajan"
            "zhs" -> "路线服务|自动会询问两者，并以 Mapbox 的时间显示每条路线"
            "sk" -> "Služba trás|Auto sa pýta oboch a každej trase dá čas od Mapboxu"
            "da" -> "Rutetjeneste|Auto spørger begge og giver hver rute Mapbox' tid"
            "hr", "bs" -> "Usluga ruta|Auto pita obje i svakoj ruti daje vrijeme Mapboxa"
            "ms" -> "Perkhidmatan laluan|Auto bertanya kedua-duanya dan memberi setiap laluan masa Mapbox"
            "hu" -> "Útvonalszolgáltató|Az Auto mindkettőt kérdezi, és minden útvonal a Mapbox idejét kapja"
            "tr" -> "Rota hizmeti|Otomatik ikisine de sorar ve her rotaya Mapbox'ın süresini verir"
            "sr" -> "Usluga ruta|Auto pita obe i svakoj ruti daje vreme Mapboxa"
            "ar" -> "خدمة المسارات|الوضع التلقائي يسأل الاثنين ويعطي كل مسار وقت Mapbox"
            "he" -> "שירות מסלולים|אוטומטי שואל את שניהם ונותן לכל מסלול את הזמן של Mapbox"
            "ur" -> "روٹ سروس|آٹو دونوں سے پوچھتا ہے اور ہر روٹ کو Mapbox کا وقت دیتا ہے"
            "sv" -> "Ruttjänst|Auto frågar båda och ger varje rutt Mapbox tid"
            "kn" -> "ಮಾರ್ಗ ಸೇವೆ|ಸ್ವಯಂ ಎರಡನ್ನೂ ಕೇಳಿ ಪ್ರತಿ ಮಾರ್ಗಕ್ಕೂ Mapbox ಸಮಯ ನೀಡುತ್ತದೆ"
            "mr" -> "मार्ग सेवा|ऑटो दोघांना विचारते आणि प्रत्येक मार्गाला Mapbox ची वेळ देते"
            "nb" -> "Rutetjeneste|Auto spør begge og gir hver rute tiden fra Mapbox"
            "ru" -> "Сервис маршрутов|Авто спрашивает оба и показывает для каждого маршрута время Mapbox"
            "uk" -> "Сервіс маршрутів|Авто запитує обидва й показує для кожного маршруту час Mapbox"
            "vi" -> "Dịch vụ tuyến đường|Tự động hỏi cả hai và dùng thời gian của Mapbox cho mọi tuyến"
            "ml" -> "റൂട്ട് സേവനം|ഓട്ടോ രണ്ടിനോടും ചോദിച്ച് ഓരോ റൂട്ടിനും Mapbox സമയം നൽകുന്നു"
            "ta" -> "வழி சேவை|தானியங்கி இரண்டையும் கேட்டு ஒவ்வொரு வழிக்கும் Mapbox நேரத்தைத் தரும்"
            "te" -> "మార్గ సేవ|ఆటో రెండింటినీ అడిగి ప్రతి మార్గానికి Mapbox సమయం ఇస్తుంది"
            "ko" -> "경로 서비스|자동은 둘 다에 묻고 모든 경로에 Mapbox 시간을 사용합니다"
            "ca" -> "Servei de rutes|Auto pregunta a tots dos i dona a cada ruta el temps de Mapbox"
            "sq" -> "Shërbimi i rrugëve|Auto pyet të dy dhe i jep çdo rruge kohën e Mapbox"
            "mk" -> "Услуга за рути|Авто ги прашува двете и на секоја рута ѝ го дава времето на Mapbox"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
