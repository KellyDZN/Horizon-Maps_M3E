package com.headunit.launcher

/** The texts of the stops page's places and contacts. */
internal object I18nStopPlaces {
    private val keys = listOf("Contacts", "{0} saved", "New contact", "New place", "Here", "Hold the spot on the map", "{0} removed", "Contact", "Place", "New place for {0}", "Name")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Contacten|{0} opgeslagen|Nieuw contact|Nieuwe plek|Hier|Houd de plek op de kaart ingedrukt|{0} verwijderd|Contact|Plek|Nieuwe plek voor {0}|Naam"
            "de" -> "Kontakte|{0} gespeichert|Neuer Kontakt|Neuer Ort|Hier|Halte die Stelle auf der Karte gedrückt|{0} entfernt|Kontakt|Ort|Neuer Ort für {0}|Name"
            "fr" -> "Contacts|{0} enregistrés|Nouveau contact|Nouveau lieu|Ici|Appuyez longuement sur la carte|{0} supprimé|Contact|Lieu|Nouveau lieu pour {0}|Nom"
            "es", "esar", "esmx" -> "Contactos|{0} guardados|Nuevo contacto|Nuevo lugar|Aquí|Mantén pulsado el punto en el mapa|{0} eliminado|Contacto|Lugar|Nuevo lugar para {0}|Nombre"
            "it" -> "Contatti|{0} salvati|Nuovo contatto|Nuovo luogo|Qui|Tieni premuto il punto sulla mappa|{0} rimosso|Contatto|Luogo|Nuovo luogo per {0}|Nome"
            "pt" -> "Contactos|{0} guardados|Novo contacto|Novo local|Aqui|Mantenha premido o ponto no mapa|{0} removido|Contacto|Local|Novo local para {0}|Nome"
            "ptbr" -> "Contatos|{0} salvos|Novo contato|Novo lugar|Aqui|Segure o ponto no mapa|{0} removido|Contato|Lugar|Novo lugar para {0}|Nome"
            "pl" -> "Kontakty|Zapisane: {0}|Nowy kontakt|Nowe miejsce|Tutaj|Przytrzymaj miejsce na mapie|Usunięto: {0}|Kontakt|Miejsce|Nowe miejsce zamiast {0}|Nazwa"
            "th" -> "ผู้ติดต่อ|บันทึกแล้ว {0}|ผู้ติดต่อใหม่|สถานที่ใหม่|ที่นี่|กดค้างที่จุดบนแผนที่|ลบ {0} แล้ว|ผู้ติดต่อ|สถานที่|สถานที่ใหม่แทน {0}|ชื่อ"
            "ja" -> "連絡先|{0}件保存済み|新しい連絡先|新しい場所|ここ|地図上の場所を長押し|{0}を削除しました|連絡先|場所|{0}の新しい場所|名前"
            "id" -> "Kontak|{0} tersimpan|Kontak baru|Tempat baru|Di sini|Tahan titik di peta|{0} dihapus|Kontak|Tempat|Tempat baru untuk {0}|Nama"
            "bg" -> "Контакти|Запазени: {0}|Нов контакт|Ново място|Тук|Задръжте мястото на картата|{0} е премахнато|Контакт|Място|Ново място за {0}|Име"
            "sl" -> "Stiki|Shranjeno: {0}|Nov stik|Nov kraj|Tukaj|Pridržite mesto na zemljevidu|Odstranjeno: {0}|Stik|Kraj|Nov kraj za {0}|Ime"
            "ro" -> "Contacte|{0} salvate|Contact nou|Loc nou|Aici|Țineți apăsat locul pe hartă|{0} eliminat|Contact|Loc|Loc nou pentru {0}|Nume"
            "eu" -> "Kontaktuak|{0} gordeta|Kontaktu berria|Leku berria|Hemen|Eduki sakatuta lekua mapan|{0} kendu da|Kontaktua|Lekua|Leku berria: {0}|Izena"
            "zh", "zhhk" -> "聯絡人|已儲存 {0} 個|新增聯絡人|新增地點|這裡|在地圖上長按該位置|已移除 {0}|聯絡人|地點|{0} 的新地點|名稱"
            "zhs" -> "联系人|已保存 {0} 个|新建联系人|新建地点|这里|在地图上长按该位置|已移除 {0}|联系人|地点|{0} 的新地点|名称"
            "el" -> "Επαφές|Αποθηκευμένα: {0}|Νέα επαφή|Νέο μέρος|Εδώ|Πατήστε παρατεταμένα το σημείο στον χάρτη|Αφαιρέθηκε: {0}|Επαφή|Μέρος|Νέο μέρος για {0}|Όνομα"
            "cs" -> "Kontakty|Uloženo: {0}|Nový kontakt|Nové místo|Zde|Podržte místo na mapě|Odebráno: {0}|Kontakt|Místo|Nové místo za {0}|Název"
            "fi" -> "Yhteystiedot|{0} tallennettu|Uusi yhteystieto|Uusi paikka|Tässä|Paina paikkaa kartalla pitkään|{0} poistettu|Yhteystieto|Paikka|Uusi paikka: {0}|Nimi"
            "sk" -> "Kontakty|Uložené: {0}|Nový kontakt|Nové miesto|Tu|Podržte miesto na mape|Odstránené: {0}|Kontakt|Miesto|Nové miesto za {0}|Názov"
            "da" -> "Kontakter|{0} gemt|Ny kontakt|Nyt sted|Her|Hold på stedet på kortet|{0} fjernet|Kontakt|Sted|Nyt sted for {0}|Navn"
            "hr" -> "Kontakti|Spremljeno: {0}|Novi kontakt|Novo mjesto|Ovdje|Držite mjesto na karti|Uklonjeno: {0}|Kontakt|Mjesto|Novo mjesto za {0}|Naziv"
            "bs" -> "Kontakti|Sačuvano: {0}|Novi kontakt|Novo mjesto|Ovdje|Držite mjesto na karti|Uklonjeno: {0}|Kontakt|Mjesto|Novo mjesto za {0}|Naziv"
            "sr" -> "Kontakti|Sačuvano: {0}|Novi kontakt|Novo mesto|Ovde|Držite mesto na mapi|Uklonjeno: {0}|Kontakt|Mesto|Novo mesto za {0}|Naziv"
            "ms" -> "Kenalan|{0} disimpan|Kenalan baharu|Tempat baharu|Di sini|Tahan titik pada peta|{0} dibuang|Kenalan|Tempat|Tempat baharu untuk {0}|Nama"
            "hu" -> "Névjegyek|{0} mentve|Új névjegy|Új hely|Itt|Tartsd nyomva a helyet a térképen|{0} eltávolítva|Névjegy|Hely|Új hely ehhez: {0}|Név"
            "tr" -> "Kişiler|{0} kayıtlı|Yeni kişi|Yeni yer|Burası|Haritada noktaya basılı tutun|{0} kaldırıldı|Kişi|Yer|{0} için yeni yer|Ad"
            "ar" -> "جهات الاتصال|المحفوظ: {0}|جهة اتصال جديدة|مكان جديد|هنا|اضغط مطولاً على الموضع في الخريطة|تمت إزالة {0}|جهة اتصال|مكان|مكان جديد بدل {0}|الاسم"
            "he" -> "אנשי קשר|{0} שמורים|איש קשר חדש|מקום חדש|כאן|לחצו לחיצה ארוכה על המקום במפה|{0} הוסר|איש קשר|מקום|מקום חדש עבור {0}|שם"
            "ur" -> "رابطے|{0} محفوظ|نیا رابطہ|نئی جگہ|یہاں|نقشے پر جگہ کو دبا کر رکھیں|{0} ہٹا دیا گیا|رابطہ|جگہ|{0} کے لیے نئی جگہ|نام"
            "sv" -> "Kontakter|{0} sparade|Ny kontakt|Ny plats|Här|Håll på platsen på kartan|{0} borttagen|Kontakt|Plats|Ny plats för {0}|Namn"
            "kn" -> "ಸಂಪರ್ಕಗಳು|{0} ಉಳಿಸಲಾಗಿದೆ|ಹೊಸ ಸಂಪರ್ಕ|ಹೊಸ ಸ್ಥಳ|ಇಲ್ಲಿ|ನಕ್ಷೆಯಲ್ಲಿ ಸ್ಥಳವನ್ನು ಒತ್ತಿ ಹಿಡಿಯಿರಿ|{0} ತೆಗೆದುಹಾಕಲಾಗಿದೆ|ಸಂಪರ್ಕ|ಸ್ಥಳ|{0} ಗೆ ಹೊಸ ಸ್ಥಳ|ಹೆಸರು"
            "mr" -> "संपर्क|{0} जतन केले|नवीन संपर्क|नवीन ठिकाण|येथे|नकाशावर ठिकाण दाबून ठेवा|{0} काढले|संपर्क|ठिकाण|{0} साठी नवीन ठिकाण|नाव"
            "nb" -> "Kontakter|{0} lagret|Ny kontakt|Nytt sted|Her|Hold på stedet på kartet|{0} fjernet|Kontakt|Sted|Nytt sted for {0}|Navn"
            "ru" -> "Контакты|Сохранено: {0}|Новый контакт|Новое место|Здесь|Удерживайте точку на карте|Удалено: {0}|Контакт|Место|Новое место для {0}|Название"
            "uk" -> "Контакти|Збережено: {0}|Новий контакт|Нове місце|Тут|Утримуйте точку на карті|Вилучено: {0}|Контакт|Місце|Нове місце для {0}|Назва"
            "vi" -> "Liên hệ|Đã lưu {0}|Liên hệ mới|Địa điểm mới|Tại đây|Nhấn giữ vị trí trên bản đồ|Đã xóa {0}|Liên hệ|Địa điểm|Địa điểm mới cho {0}|Tên"
            "ml" -> "കോൺടാക്റ്റുകൾ|{0} സംരക്ഷിച്ചു|പുതിയ കോൺടാക്റ്റ്|പുതിയ സ്ഥലം|ഇവിടെ|മാപ്പിൽ സ്ഥലം അമർത്തിപ്പിടിക്കുക|{0} നീക്കി|കോൺടാക്റ്റ്|സ്ഥലം|{0}-ന് പുതിയ സ്ഥലം|പേര്"
            "ta" -> "தொடர்புகள்|{0} சேமிக்கப்பட்டது|புதிய தொடர்பு|புதிய இடம்|இங்கே|வரைபடத்தில் இடத்தை அழுத்திப் பிடிக்கவும்|{0} நீக்கப்பட்டது|தொடர்பு|இடம்|{0}-க்கு புதிய இடம்|பெயர்"
            "te" -> "పరిచయాలు|{0} సేవ్ అయ్యాయి|కొత్త పరిచయం|కొత్త స్థలం|ఇక్కడ|మ్యాప్‌లో స్థలాన్ని నొక్కి పట్టుకోండి|{0} తొలగించబడింది|పరిచయం|స్థలం|{0} కోసం కొత్త స్థలం|పేరు"
            "ko" -> "연락처|{0}개 저장됨|새 연락처|새 장소|여기|지도에서 위치를 길게 누르세요|{0} 삭제됨|연락처|장소|{0}의 새 장소|이름"
            "ca" -> "Contactes|{0} desats|Contacte nou|Lloc nou|Aquí|Mantén premut el punt al mapa|{0} eliminat|Contacte|Lloc|Lloc nou per a {0}|Nom"
            "sq" -> "Kontaktet|{0} të ruajtura|Kontakt i ri|Vend i ri|Këtu|Mbaj shtypur vendin në hartë|{0} u hoq|Kontakt|Vend|Vend i ri për {0}|Emri"
            "mk" -> "Контакти|Зачувани: {0}|Нов контакт|Ново место|Тука|Задржете го местото на картата|{0} е отстрането|Контакт|Место|Ново место за {0}|Име"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
