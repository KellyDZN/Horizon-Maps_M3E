package com.headunit.launcher

/** The texts of the page that picks the buttons of the compass menu. */
internal object I18nKeysEdit {
    private val keys = listOf("Compass menu", "Tap a button to show or hide it")

    fun rows(code: String): List<Pair<String, String>> {
        val texts = when (code) {
            "nl" -> "Kompasmenu|Tik op een knop om die te tonen of te verbergen"
            "de" -> "Kompass-Menü|Tippe eine Taste an, um sie ein- oder auszublenden"
            "fr" -> "Menu de la boussole|Touchez un bouton pour l'afficher ou le masquer"
            "es", "esar", "esmx" -> "Menú de la brújula|Toca un botón para mostrarlo u ocultarlo"
            "it" -> "Menu della bussola|Tocca un pulsante per mostrarlo o nasconderlo"
            "pt", "ptbr" -> "Menu da bússola|Toque num botão para o mostrar ou ocultar"
            "pl" -> "Menu kompasu|Dotknij przycisku, aby go pokazać lub ukryć"
            "th" -> "เมนูเข็มทิศ|แตะปุ่มเพื่อแสดงหรือซ่อน"
            "ja" -> "コンパスメニュー|ボタンをタップして表示または非表示にします"
            "id" -> "Menu kompas|Ketuk tombol untuk menampilkan atau menyembunyikannya"
            "bg" -> "Меню на компаса|Докоснете бутон, за да го покажете или скриете"
            "sl" -> "Meni kompasa|Tapnite gumb, da ga prikažete ali skrijete"
            "ro" -> "Meniul busolei|Atinge un buton pentru a-l afișa sau ascunde"
            "eu" -> "Iparrorratzaren menua|Sakatu botoi bat erakusteko edo ezkutatzeko"
            "zh", "zhhk" -> "指南針選單|點按按鈕即可顯示或隱藏"
            "zhs" -> "指南针菜单|点按按钮即可显示或隐藏"
            "el" -> "Μενού πυξίδας|Πατήστε ένα κουμπί για εμφάνιση ή απόκρυψη"
            "cs" -> "Nabídka kompasu|Klepnutím na tlačítko ho zobrazíte nebo skryjete"
            "fi" -> "Kompassivalikko|Näytä tai piilota painike napauttamalla sitä"
            "sk" -> "Ponuka kompasu|Ťuknutím na tlačidlo ho zobrazíte alebo skryjete"
            "da" -> "Kompasmenu|Tryk på en knap for at vise eller skjule den"
            "hr", "bs" -> "Izbornik kompasa|Dodirnite gumb da ga prikažete ili sakrijete"
            "sr" -> "Meni kompasa|Dodirnite dugme da ga prikažete ili sakrijete"
            "ms" -> "Menu kompas|Ketik butang untuk menunjukkan atau menyembunyikannya"
            "hu" -> "Iránytű menü|Koppints egy gombra a megjelenítéshez vagy elrejtéshez"
            "tr" -> "Pusula menüsü|Göstermek veya gizlemek için bir düğmeye dokunun"
            "ar" -> "قائمة البوصلة|اضغط على زر لإظهاره أو إخفائه"
            "he" -> "תפריט המצפן|הקישו על כפתור כדי להציג או להסתיר אותו"
            "ur" -> "قطب نما مینو|دکھانے یا چھپانے کے لیے بٹن پر ٹیپ کریں"
            "sv" -> "Kompassmeny|Tryck på en knapp för att visa eller dölja den"
            "kn" -> "ದಿಕ್ಸೂಚಿ ಮೆನು|ತೋರಿಸಲು ಅಥವಾ ಮರೆಮಾಡಲು ಬಟನ್ ಒತ್ತಿ"
            "mr" -> "होकायंत्र मेनू|दाखवण्यासाठी किंवा लपवण्यासाठी बटणावर टॅप करा"
            "nb" -> "Kompassmeny|Trykk på en knapp for å vise eller skjule den"
            "ru" -> "Меню компаса|Нажмите кнопку, чтобы показать или скрыть её"
            "uk" -> "Меню компаса|Торкніться кнопки, щоб показати або сховати її"
            "vi" -> "Menu la bàn|Chạm vào một nút để hiện hoặc ẩn nút đó"
            "ml" -> "കോമ്പസ് മെനു|കാണിക്കാനോ മറയ്ക്കാനോ ഒരു ബട്ടണിൽ ടാപ്പ് ചെയ്യുക"
            "ta" -> "திசைகாட்டி மெனு|காட்ட அல்லது மறைக்க ஒரு பொத்தானைத் தட்டவும்"
            "te" -> "దిక్సూచి మెనూ|చూపడానికి లేదా దాచడానికి బటన్‌ను నొక్కండి"
            "ko" -> "나침반 메뉴|버튼을 탭하여 표시하거나 숨기세요"
            "ca" -> "Menú de la brúixola|Toca un botó per mostrar-lo o amagar-lo"
            "sq" -> "Menyja e busullës|Prek një buton për ta shfaqur ose fshehur"
            "mk" -> "Мени на компасот|Допрете копче за да го прикажете или скриете"
            else -> return emptyList()
        }
        return keys.zip(texts.split('|'))
    }
}
