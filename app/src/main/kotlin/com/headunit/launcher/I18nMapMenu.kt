package com.headunit.launcher

/** The map menu while navigating: saving the zoom, and its setting. */
internal object I18nMapMenu {
    private val en: List<String> = listOf("Save zoom", "Reset zoom", "Use + or − first", "Saved zoom", "How the map menu opens, at the middle of the right side")

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("Zoom opslaan", "Zoom herstellen", "Gebruik eerst + of −", "Opgeslagen zoom", "Hoe het kaartmenu opent, rechts in het midden"),
        "de" to listOf("Zoom merken", "Zoom zurücksetzen", "Erst + oder − nutzen", "Gemerkter Zoom", "Wie sich das Kartenmenü öffnet, rechts in der Mitte"),
        "fr" to listOf("Garder le zoom", "Zoom par défaut", "Utilisez d'abord + ou −", "Zoom enregistré", "Ouverture du menu carte, au milieu à droite"),
        "es" to listOf("Guardar zoom", "Restablecer zoom", "Usa primero + o −", "Zoom guardado", "Cómo se abre el menú del mapa, en el centro derecho"),
        "it" to listOf("Salva zoom", "Reimposta zoom", "Usa prima + o −", "Zoom salvato", "Come si apre il menu mappa, al centro a destra"),
        "pt" to listOf("Guardar zoom", "Repor zoom", "Use primeiro + ou −", "Zoom guardado", "Como abre o menu do mapa, ao centro à direita"),
        "ptbr" to listOf("Salvar zoom", "Redefinir zoom", "Use + ou − primeiro", "Zoom salvo", "Como o menu do mapa abre, no meio à direita"),
        "pl" to listOf("Zapisz zoom", "Resetuj zoom", "Najpierw użyj + lub −", "Zapisany zoom", "Jak otwiera się menu mapy, po prawej na środku"),
        "th" to listOf("บันทึกการซูม", "รีเซ็ตการซูม", "ใช้ + หรือ − ก่อน", "การซูมที่บันทึก", "วิธีเปิดเมนูแผนที่ ตรงกลางด้านขวา"),
        "ja" to listOf("ズームを保存", "ズームをリセット", "先に + か − を使ってください", "保存したズーム", "地図メニューの開き方（右中央）"),
        "id" to listOf("Simpan zoom", "Atur ulang zoom", "Gunakan + atau − dulu", "Zoom tersimpan", "Cara menu peta terbuka, di tengah kanan"),
        "bg" to listOf("Запази мащаба", "Нулирай мащаба", "Първо ползвайте + или −", "Запазен мащаб", "Как се отваря менюто на картата, вдясно в средата"),
        "sl" to listOf("Shrani povečavo", "Ponastavi povečavo", "Najprej uporabite + ali −", "Shranjena povečava", "Kako se odpre meni zemljevida, desno na sredini"),
        "ro" to listOf("Salvează zoomul", "Resetează zoomul", "Folosiți întâi + sau −", "Zoom salvat", "Cum se deschide meniul hărții, la mijloc în dreapta"),
        "eu" to listOf("Gorde zooma", "Berrezarri zooma", "Erabili lehenik + edo −", "Gordetako zooma", "Maparen menua nola irekitzen den, eskuinean erdian"),
        "zh" to listOf("儲存縮放", "重設縮放", "請先使用 + 或 −", "已儲存的縮放", "地圖選單的開啟方式（右側中間）"),
        "zhhk" to listOf("儲存縮放", "重設縮放", "請先使用 + 或 −", "已儲存的縮放", "地圖選單的開啟方式（右側中間）"),
        "zhs" to listOf("保存缩放", "重置缩放", "请先使用 + 或 −", "已保存的缩放", "地图菜单的打开方式（右侧中间）"),
        "el" to listOf("Αποθήκευση ζουμ", "Επαναφορά ζουμ", "Πρώτα πατήστε + ή −", "Αποθηκευμένο ζουμ", "Πώς ανοίγει το μενού χάρτη, δεξιά στη μέση"),
        "cs" to listOf("Uložit přiblížení", "Obnovit přiblížení", "Nejdřív použijte + nebo −", "Uložené přiblížení", "Jak se otevírá nabídka mapy, vpravo uprostřed"),
        "sk" to listOf("Uložiť priblíženie", "Obnoviť priblíženie", "Najprv použite + alebo −", "Uložené priblíženie", "Ako sa otvára ponuka mapy, vpravo v strede"),
        "fi" to listOf("Tallenna zoomaus", "Nollaa zoomaus", "Käytä ensin + tai −", "Tallennettu zoomaus", "Miten karttavalikko avautuu, oikealla keskellä"),
        "da" to listOf("Gem zoom", "Nulstil zoom", "Brug først + eller −", "Gemt zoom", "Hvordan kortmenuen åbnes, midt til højre"),
        "nb" to listOf("Lagre zoom", "Tilbakestill zoom", "Bruk + eller − først", "Lagret zoom", "Hvordan kartmenyen åpnes, midt på høyre side"),
        "sv" to listOf("Spara zoom", "Återställ zoom", "Använd + eller − först", "Sparad zoom", "Hur kartmenyn öppnas, mitt på höger sida"),
        "hr" to listOf("Spremi zum", "Vrati zum", "Prvo upotrijebite + ili −", "Spremljeni zum", "Kako se otvara izbornik karte, desno u sredini"),
        "bs" to listOf("Sačuvaj zum", "Vrati zum", "Prvo koristite + ili −", "Sačuvani zum", "Kako se otvara meni karte, desno u sredini"),
        "sr" to listOf("Сачувај зум", "Врати зум", "Прво користите + или −", "Сачувани зум", "Како се отвара мени мапе, десно у средини"),
        "mk" to listOf("Зачувај зум", "Врати зум", "Прво користете + или −", "Зачуван зум", "Како се отвора менито на мапата, десно во средина"),
        "ms" to listOf("Simpan zum", "Tetapkan semula zum", "Guna + atau − dahulu", "Zum disimpan", "Cara menu peta dibuka, di tengah kanan"),
        "hu" to listOf("Nagyítás mentése", "Nagyítás visszaállítása", "Előbb használja a + vagy − gombot", "Mentett nagyítás", "Hogyan nyílik a térképmenü, jobb oldalt középen"),
        "tr" to listOf("Yakınlığı kaydet", "Yakınlığı sıfırla", "Önce + veya − kullanın", "Kayıtlı yakınlık", "Harita menüsü nasıl açılır, sağ ortada"),
        "ar" to listOf("حفظ التكبير", "إعادة ضبط التكبير", "استخدم + أو − أولاً", "التكبير المحفوظ", "طريقة فتح قائمة الخريطة، في وسط اليمين"),
        "he" to listOf("שמירת זום", "איפוס זום", "קודם השתמשו ב-+ או −", "זום שמור", "איך נפתח תפריט המפה, באמצע מימין"),
        "ur" to listOf("زوم محفوظ کریں", "زوم ری سیٹ کریں", "پہلے + یا − استعمال کریں", "محفوظ زوم", "نقشہ مینو کیسے کھلتا ہے، دائیں درمیان میں"),
        "ru" to listOf("Сохранить масштаб", "Сбросить масштаб", "Сначала нажмите + или −", "Сохранённый масштаб", "Как открывается меню карты, справа посередине"),
        "uk" to listOf("Зберегти масштаб", "Скинути масштаб", "Спершу натисніть + або −", "Збережений масштаб", "Як відкривається меню карти, праворуч посередині"),
        "vi" to listOf("Lưu mức thu phóng", "Đặt lại thu phóng", "Hãy dùng + hoặc − trước", "Thu phóng đã lưu", "Cách mở menu bản đồ, giữa bên phải"),
        "kn" to listOf("ಜೂಮ್ ಉಳಿಸಿ", "ಜೂಮ್ ಮರುಹೊಂದಿಸಿ", "ಮೊದಲು + ಅಥವಾ − ಬಳಸಿ", "ಉಳಿಸಿದ ಜೂಮ್", "ನಕ್ಷೆ ಮೆನು ಹೇಗೆ ತೆರೆಯುತ್ತದೆ, ಬಲಭಾಗದ ಮಧ್ಯೆ"),
        "mr" to listOf("झूम जतन करा", "झूम रीसेट करा", "आधी + किंवा − वापरा", "जतन केलेला झूम", "नकाशा मेनू कसा उघडतो, उजवीकडे मध्यभागी"),
        "ml" to listOf("സൂം സേവ് ചെയ്യുക", "സൂം റീസെറ്റ് ചെയ്യുക", "ആദ്യം + അല്ലെങ്കിൽ − ഉപയോഗിക്കുക", "സേവ് ചെയ്ത സൂം", "മാപ്പ് മെനു എങ്ങനെ തുറക്കുന്നു, വലതുവശത്ത് നടുവിൽ"),
        "ta" to listOf("பெரிதாக்கத்தைச் சேமி", "பெரிதாக்கத்தை மீட்டமை", "முதலில் + அல்லது − பயன்படுத்தவும்", "சேமித்த பெரிதாக்கம்", "வரைபட மெனு எப்படித் திறக்கும், வலது நடுவில்"),
        "te" to listOf("జూమ్ సేవ్ చేయి", "జూమ్ రీసెట్ చేయి", "ముందు + లేదా − వాడండి", "సేవ్ చేసిన జూమ్", "మ్యాప్ మెనూ ఎలా తెరుచుకుంటుంది, కుడివైపు మధ్యలో"),
        "ko" to listOf("확대 저장", "확대 초기화", "먼저 + 또는 −를 누르세요", "저장한 확대", "지도 메뉴가 열리는 방식(오른쪽 가운데)"),
        "ca" to listOf("Desa el zoom", "Restableix el zoom", "Feu servir primer + o −", "Zoom desat", "Com s'obre el menú del mapa, al mig a la dreta"),
        "sq" to listOf("Ruaj zmadhimin", "Rikthe zmadhimin", "Përdor fillimisht + ose −", "Zmadhimi i ruajtur", "Si hapet menyja e hartës, djathtas në mes"),
        "esar" to listOf("Guardar zoom", "Restablecer zoom", "Usá primero + o −", "Zoom guardado", "Cómo se abre el menú del mapa, al medio a la derecha"),
        "esmx" to listOf("Guardar zoom", "Restablecer zoom", "Usa primero + o −", "Zoom guardado", "Cómo se abre el menú del mapa, en medio a la derecha"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
