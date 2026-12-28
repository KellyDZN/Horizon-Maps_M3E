package com.headunit.launcher

/**
 * What's new in this version of the app, newest first, for the page that opens once after an update and from Settings. It is this
 * version's own list, in German and English; the original app's changes are in CHANGELOG.md. Raise [NUMBER] with every new entry on top.
 */
object ForkNews {
    const val NUMBER = 14

    /** [sign]: which drawing goes with it, see ui/WhatsNew.kt. */
    class Item(val sign: String, val de: Pair<String, String>, val en: Pair<String, String>) {
        val title: String get() = if (german) de.first else en.first
        val text: String get() = if (german) de.second else en.second
    }
    class Release(val day: String, private val de: String, private val en: String, val items: List<Item>) { val title: String get() = if (german) de else en }
    private val german: Boolean get() = L.lang == "de"

    val all: List<Release> by lazy { listOf(
        Release("28.12.2026", "Realistische Ankunftszeiten", "Realistic arrival times", listOf(
            Item("clock", "Ankunftszeiten" to "Lange Autobahnfahrten waren viel zu kurz gerechnet. Jetzt kommt ein Anteil dazu, der mit Tempo und Strecke wächst. Kurze Landstraßenfahrten ändern sich kaum. Unter Einstellungen, Routen, Fahrzeug lassen sich kurze und lange Strecken getrennt nachstellen.", "Arrival times" to "Long motorway drives were timed far too short. Now a share is added that grows with speed and distance. Short country drives hardly change. Under Settings, Routes, Vehicle you can fine-tune short and long trips separately."),
        )),
        Release("27.12.2026", "Kurven, Parkplätze, Tempolimits", "Curves, car parks, speed limits", listOf(
            Item("speed", "Quelle der Tempolimits" to "Unter Einstellungen, HUD: Auto, Mapbox, TomTom oder OpenStreetMap. Hier vergleichen zeigt, was jede Quelle für die Straße sagt, auf der du gerade bist.", "Speed limit source" to "Under Settings, HUD: Auto, Mapbox, TomTom or OpenStreetMap. Compare here shows what each source says about the road you're on."),
            Item("turn", "Kurvenanzeige" to "Auf Landstraßen sitzt über der Average HUD die nächste Kurve in ihrer genauen Form, mit Entfernung und angenehmem Tempo. Wischen wechselt zum Straßenverlauf der nächsten 500 m. Gedrückt halten verschiebt sie.", "Curve display" to "On country roads the next curve sits over the average display in its exact shape, with its distance and a comfortable speed. Swipe for the next 500 m of road. Hold to move it."),
            Item("arrow", "Zielkarte" to "Auf den letzten 500 m zeigt die Navikarte dein Ziel und auf welcher Straßenseite es liegt.", "Destination card" to "For the last 500 m the turn card shows your destination and which side of the road it's on."),
            Item("place", "Parkplätze" to "Kurz vor dem Ziel klappen die nächsten drei auf. Ein Tipp öffnet die Übersicht mit allen Fußwegen auf der Karte. Nach dem Parken ist das Auto gemerkt und der Fußweg liegt bereit. Nach oben wischen blendet die Liste aus.", "Car parks" to "The nearest three unfold shortly before you arrive. A tap opens the overview with every walk on the map. Once parked, the car is remembered and the walk is ready. Swipe the list up to put it away."),
            Item("star", "Angekommen" to "Neue Karte mit Fahrzeit, Schnitt und Zeit zum Plan. Auto merken und Fahrt sichern mit einem Tipp.", "Arrived" to "A new card with the driving time, average and time to plan. Remember the car and save the drive with one tap."),
        )),
        Release("27.12.2026", "Neue Demofahrt, ruhige Spuren", "New demo drive, steady lanes", listOf(
            Item("star", "Demofahrt" to "Ein Knopf im Menü beim Kompass. Tempo selbst regeln oder ans Limit halten, vor und zurück spulen, Pause, und bis zur nächsten Abbiegung, zum Kreisverkehr, Blitzer oder Wetter springen. Average HUD und Wetter laufen mit, Regen, Glätte, Schnee und Gewitter lassen sich testen.", "Demo drive" to "One button in the menu by the compass. Set the speed yourself or keep to the limit, wind on and back, pause, and skip to the next turn, roundabout, camera or weather. The average and the weather run along, and rain, ice, snow and thunderstorms can be tried out."),
            Item("fix", "Spuranzeige flackerte" to "An Kreuzungen, die du geradeaus überquerst, ging die Spuranzeige ständig an und aus. Sie bleibt jetzt ruhig stehen.", "Lanes flickered" to "At junctions you cross straight on, the lanes kept coming and going. They stay put now."),
            Item("turn", "Mehr Spuren" to "Auch Spuren an Ausfahrten und Kreuzen unterwegs und an Autobahnteilungen, an denen sie schon vor dem Abzweig enden. Auf Autobahnen erscheinen sie früher. Fehlen sie beim Routendienst, kommen sie aus OpenStreetMap.", "More lanes" to "Also the lanes at exits and junctions along the way and where a motorway splits, when they end before the turn itself. On motorways they show earlier. Where the route service has none, they come from OpenStreetMap."),
            Item("speed", "Tempolimit bleibt stehen" to "Bei kurzen Lücken in den Kartendaten verschwindet das Limit nicht mehr.", "The limit stays" to "Short gaps in the map data no longer make the limit disappear."),
        )),
        Release("27.12.2026", "Neue HUDs zum Verschieben", "New displays you can move", listOf(
            Item("speed", "Neuer Tacho" to "Zwei Designs mit kräftigem Bogen: schlicht oder mit deinem Schnitt innen. Das Limit steht als Schild unten im Tacho, das nächste Limit klein oben in der Ecke.", "New speedometer" to "Two designs with a bold arc: plain, or with your average inside it. The limit is a plate at the bottom of the dial, the next one small in its top corner."),
            Item("clock", "Neue Average HUD" to "Bogen, Segmente oder Zeit groß, mit großer Zeit-Pille. Aufgeklappt mit Verlauf, Rausgefahren, Verloren, Stau und Pause. Zum Zurücksetzen den kleinen Knopf eine Sekunde halten.", "New average display" to "Arc, segments or the time large, with a big pill for the time. Opened it shows how the balance went, time made up, lost, in traffic and on breaks. Hold the small button for a second to reset."),
            Item("arrow", "HUDs verschieben" to "Tacho, Average HUD, Wetter oder Musik gedrückt halten und auf die andere Seite ziehen. Auf ein anderes HUD gezogen tauschen die beiden.", "Move the displays" to "Hold the speedometer, average, weather or music and drag it to the other side. Dropped on another display, the two swap."),
            Item("palette", "Farben für Gewinn und Verlust" to "Acht Farbpaare mit Vorschau oder eigene Farben. Gilt in der ganzen App.", "Colours for time gained and lost" to "Eight pairs with a preview, or colours of your own. Used throughout the app."),
            Item("star", "Wetterkarte" to "Regen, Glätte, Schnee und Gewitter kommen jetzt als Karte unter die Navikarte. Der Wetterkreis bleibt klein. Form und Rand gelten für Blitzer und Wetter, auch rund und leuchtend.", "Weather card" to "Rain, ice, snow and thunderstorms now come as a card under the turn card. The circle stays small. Form and line apply to cameras and weather, also round and glowing."),
            Item("turn", "Wischen einstellen" to "Für jedes HUD einzeln: hoch und runter oder links und rechts.", "Choose the swipe" to "For each display: up and down, or left and right."),
            Item("fix", "Behoben" to "Der Musik-Knopf lässt sich wieder bis zum Tacho herunterziehen.", "Fixed" to "The music button can be dragged all the way down to the speedometer again."),
        )),
        Release("27.12.2026", "Warnkarte und Wetter am Tacho", "Warning card and weather by the speedometer", listOf(
            Item("camera", "Warnkarte" to "Blitzer, Baustellen, Gefahren und Staus klappen jetzt direkt unter der Navikarte auf, mit Entfernung, Limit und Quelle. Angedockt mit leuchtendem oder feinem Rand, oder frei darunter. Umschalten unter Einstellungen, HUD.", "Warning card" to "Cameras, roadworks, hazards and jams now unfold right under the turn card, with the distance, the limit and who they come from. Docked with a glowing or a thin line, or apart from it. Choose under Settings, HUD."),
            Item("star", "Alles an einer Stelle" to "Auch die Hinweise der App erscheinen beim Navigieren in dieser Karte statt unten.", "All in one place" to "The app's own notices also show in this card while navigating, instead of at the bottom."),
            Item("speed", "Wetter über dem Tacho" to "So groß wie der Tacho und direkt darüber. Hoch oder runter wischen wechselt die Anzeige. Größe und Position haben eigene Regler.", "Weather over the speedometer" to "As large as the speedometer and right over it. Swipe up or down to change it. Its size and position have sliders of their own."),
            Item("fix", "Behoben" to "Zeichen und Einheit bei Glätte, Regen und Schnee kleben nicht mehr am Ring.", "Fixed" to "The sign and the unit for ice, rain and snow no longer touch the ring."),
        )),
        Release("27.12.2026", "Wetter unterwegs, neue Pins", "Weather on the way, new pins", listOf(
            Item("star", "Wetter beim Navigieren" to "Ein Kreis am Kartenrand: zur Seite wischen für Wetter, Regenmenge und Glätte. Kommt etwas auf dich zu, sagt er wo und wie stark. Antippen öffnet das Wetter entlang der Strecke, halten verschiebt ihn.", "Weather while navigating" to "A circle at the side of the map: swipe it for the weather, how much rain and how icy. When something comes up it says where and how much. Tap it for the weather along the way, hold it to move it."),
            Item("star", "Regenmenge überall" to "Alle Wetteranzeigen zeigen jetzt auch Millimeter, bei Schnee Zentimeter.", "Amounts of rain everywhere" to "All weather displays now also show millimetres, and centimetres for snow."),
            Item("turn", "Spuren nur in der Karte oben" to "Die Spuren auf der Straße und das Nahbild sind weg. Neu: Hinweis auch dort, wo du geradeaus fährst und andere Spuren abbiegen. Eigenes Menü in den Einstellungen.", "Lanes on the turn card only" to "The lanes on the road and the close-up picture are gone. New: they also show where you go straight on and other lanes turn off. With settings of their own."),
            Item("place", "Neue Pins" to "Zuhause, Arbeit, Favoriten, Stopps, Auto und Ziel in zwei neuen Designs. Umschalten unter Einstellungen, Karte.", "New pins" to "Home, work, saved places, stops, car and destination in two new designs, to choose under Settings, Map."),
            Item("clock", "Startseite" to "Deine letzte Fahrt groß mit Los-Knopf, die anderen als schlanke Liste.", "Home screen" to "Your last trip large with a Go button, the others as a slim list."),
            Item("arrow", "Live-Benachrichtigung" to "Pfeil im Fortschrittsring, dazu Ankunft, Restzeit und ein Balken mit Stau und Stopps.", "Live notification" to "The arrow in a ring that fills, the arrival, the time left and a bar with traffic and stops."),
            Item("route", "Straßen neutral" to "Autobahnen und Hauptstraßen sind grau. Nur deine Route hat Farbe.", "Neutral roads" to "Motorways and main roads are grey. Only your route has colour."),
            Item("fix", "Behoben" to "Diese Seite nutzt jetzt überall die Schrift der App.", "Fixed" to "This page now uses the app's own lettering throughout."),
        )),
        Release("27.12.2026", "Karte verfeinert, Rückblick neu", "Refined turn card, new look back", listOf(
            Item("turn", "Navigationskarte verfeinert" to "Eine Karte mit runden Ecken, unsere Schrift in kräftig, größere Pfeile und ein größerer Ring. Lange Straßennamen bekommen eine zweite Zeile.", "Turn card refined" to "A card with round corners, our own bold lettering, larger arrows and a larger ring. Long road names get a second line."),
            Item("turn", "Klare Spuren" to "Deine Spur ist farbig ausgefüllt, alle anderen sind grau.", "Clear lanes" to "Your lane is filled in colour, all the others are grey."),
            Item("route", "Ausgeklappt" to "Die Karte bleibt oben stehen und wächst nach unten: Schritte oder Überblick.", "Opened" to "The card stays on top and grows downwards: steps or overview."),
            Item("palette", "Neutrale Farben" to "Karten, Kacheln und Ränder sind in allen App-Farben fast schwarzgrau. Farbe haben Route, Pfeile und Knöpfe.", "Neutral colours" to "Cards, tiles and edges are nearly grey in every app colour. The route, the arrows and the buttons keep theirs."),
            Item("speed", "Tempo im Rückblick" to "Zwei Griffe oder fünf Bereiche, um Teile der Fahrt zu zeigen. Neuer Farbverlauf bis 250 km/h.", "Speed in the look back" to "Two handles or five ranges to show parts of the drive. New colours up to 250 km/h."),
            Item("clock", "Minuten im Rückblick" to "Dein Stand als Kurve und jeder Abschnitt mit Standzeiten. Tippe einen an, und die Karte zeigt nur ihn. Neue Fahrten zeigen auch, was durch Verkehr und Route kam.", "Minutes in the look back" to "Your balance as a line, and every stretch with its stands. Tap one and the map shows just that. New drives also show what came from traffic and route."),
            Item("fix", "Behoben" to "Die Pause-Taste und Zwischenstopps zählen im Rückblick richtig. Autobahnen und Bundesstraßen haben auf der Karte wieder A und B.", "Fixed" to "The pause button and stops count correctly in the look back. Motorways and main roads have their A and B on the map again."),
        )),
        Release("27.12.2026", "Neue Navigationskarte und Kartennamen", "New turn card and names on the map", listOf(
            Item("turn", "Vier neue Navigationskarten" to "Flacher und mit weniger Text. Pfeile mit Tiefe, ein Ring für den Fortschritt und die Spuren unten in der Karte. Umschalten unter Einstellungen, HUD.", "Four new turn cards" to "Lower and with less text. Arrows with depth, a ring that fills as you get closer, and the lanes at the bottom of the card. Change them in Settings, HUD."),
            Item("turn", "Kreisverkehr" to "Das Icon zeigt den Kreisverkehr, wie er wirklich ist, mit der Nummer deiner Ausfahrt.", "Roundabouts" to "The picture shows the roundabout as it really is, with your exit's number."),
            Item("route", "Schritte und Überblick" to "Tippe die Karte an: die nächsten Schritte ohne lange Sätze, oder die ganze Strecke nach Straßen.", "Steps and overview" to "Tap the card: the next steps without long sentences, or the whole route by its roads."),
            Item("place", "Aktuelle Straße" to "Die Pille unter dem Pfeil passt zum Pfeil und zeigt Straßennummern als Schild.", "Road you're on" to "The pill under your arrow matches it and shows road numbers as signs."),
            Item("palette", "Eigene Schrift auf der Karte" to "Google Sans Flex Rounded ist dabei, eigene Schriften kannst du hochladen.", "Your own font on the map" to "Google Sans Flex Rounded comes with the app, and you can add your own fonts."),
            Item("star", "Namen auf der Karte" to "Straßen nicht mehr in Großbuchstaben, Orte als Pille, Straßen auf dunklen Karten heller. Alles in den Einstellungen umschaltbar.", "Names on the map" to "Streets no longer in capitals, towns in pills, and lighter roads on dark maps. All of it can be changed in the settings."),
        )),
        Release("27.12.2026", "Fahrten, Pfeil und Blitzer", "Drives, arrow and cameras", listOf(
            Item("route", "Fahrten" to "Jede Fahrt wird aufgezeichnet. Die letzten 5 kannst du nachträglich speichern, die laufende schon unterwegs in der ausgeklappten unteren Karte. Zu finden auf der Startseite.", "Drives" to "Every drive is recorded. The last 5 can be saved afterwards, the current one already on the way from the opened bottom card. Find them on the home screen."),
            Item("speed", "Tempo auf der Karte" to "Die Strecke in den Farben deines Tempos, mit Verlauf in 10er-Schritten. Tippe einen Balken an, um nur diese Stücke zu sehen, oder alles, was schneller oder langsamer war.", "Speed on the map" to "The road in the colours of your speed, with a chart in steps of 10. Tap a bar to see only those stretches, or everything faster or slower."),
            Item("clock", "Minuten, Verlauf und Stats" to "Wo du Zeit rausgeholt oder verloren hast, wo du in welcher Minute warst, Pausen, Halte und alle Werte.", "Minutes, timeline and stats" to "Where you gained or lost time, where you were at which minute, breaks, stops and all figures."),
            Item("arrow", "Neuer Pfeil" to "Der blaue Kreis ist weg. Drei Formen und drei Randstärken in der Farbe der Karte, mit Vorschau in den Einstellungen.", "New arrow" to "The blue circle is gone. Three shapes and three widths of its line in the map's colour, with a preview in the settings."),
            Item("camera", "Blitzer mit Quelle" to "Neue Icons ohne Weiß. Die kleine Index-Pille zeigt, woher die Meldung kommt. Kennen mehrere Dienste denselben Blitzer, stehen sie nebeneinander.", "Cameras say who knows them" to "New signs without white. The small index shows who a warning comes from; several services that know the same camera stand side by side."),
            Item("waze", "DeWaze" to "Die App hört jetzt auf beide Wege, über die DeWaze Meldungen teilt, und zeigt eigene Blitzer in derselben Pille über dem Tacho.", "DeWaze" to "The app now listens to both ways a patched Waze shares its warnings, and shows its own cameras in the same pill over the speedometer."),
            Item("fix", "Teilstücke und Fahrspaß" to "Beides wurde auf Strecken ohne Autobahn nie angezeigt. Das ist behoben.", "Stretches and driving fun" to "Neither ever showed on routes without a motorway. That is fixed."),
            Item("place", "Standort-Karte" to "Statt des alten Systemfensters eine Karte im Design der App. Sie verschwindet, sobald der Standort an ist.", "Location card" to "A card in the app's own design instead of the old system window. It goes as soon as location is on."),
            Item("backup", "Backup" to "Deine Fahrten samt Strecken und alle neuen Einstellungen sind dabei.", "Backup" to "Takes your drives with their roads and all new settings along."),
        )),
        Release("26.12.2026", "M3E Maps", "M3E Maps", listOf(
            Item("star", "Neuer Name und neues Icon" to "Aus dem Fork wurde M3E Maps, mit dem Horizont im Ring.", "New name and icon" to "The fork became M3E Maps, with the horizon in a ring."),
            Item("route", "Teilstücke tauschen" to "Andere Wege nur für den Anfang, die Mitte oder das Ende der Route. Experimentell.", "Swap stretches" to "Other ways for just the start, the middle or the end of a route. Experimental."),
            Item("hills", "Schöne Landstraßen" to "Fahrspaß-Punkte für jede Route und auf Wunsch die schönste zuerst. Experimentell.", "Scenic country roads" to "Driving-fun points for every route and, if you like, the nicest one first. Experimental."),
            Item("palette", "App- und Kartenfarben" to "Vierzehn Farben für App und Karte und ein Creator für eigene. Die Route hat die Farbe der App.", "App and map colours" to "Fourteen colours for the app and the map, and a creator for your own. The route has the app's colour."),
            Item("backup", "Backup-Seite" to "Alles in eine Datei und zurück, dazu das Standard-Design auf Knopfdruck.", "Backup page" to "Everything into one file and back, and the standard design at the tap of a button."),
            Item("search", "Suchseite, Routenauswahl und Einstellungen" to "Neu gestaltet, mit Designs zum Durchwischen.", "Search page, route choice and settings" to "Redesigned, with designs to swipe through."),
        )),
        Release("25.12.2026", "Navigation im neuen Kleid", "Navigation, dressed anew", listOf(
            Item("turn", "Abbiegekarten, Tacho und untere Karte" to "Mehrere Designs, per Wischen oder in den Einstellungen gewechselt.", "Turn cards, speedometer and bottom card" to "Several designs, changed with a swipe or in the settings."),
            Item("music", "Musik-Player" to "Cover-Knopf unter der Abbiegekarte und eine ganze Seite in der unteren Karte.", "Music player" to "A cover button under the turn card and a page of its own in the bottom card."),
            Item("waze", "Waze-Meldungen" to "Blitzer, Baustellen und Gefahren von einem gepatchten Waze auf demselben Handy.", "Waze warnings" to "Cameras, roadworks and hazards from a patched Waze on the same phone."),
            Item("place", "Startseite und Zwischenstopps" to "Orte, Kontakte, Wetter und Tanken, Parken und WC in einer Karte.", "Home screen and stops" to "Places, contacts, weather and fuel, parking and toilets in one sheet."),
        )),
        Release("24.12.2026", "Fahrtwerte", "Trip values", listOf(
            Item("speed", "Average HUD" to "Schnitt, Höchsttempo und gewonnene Minuten pro Route.", "Trip values" to "Average, top speed and minutes gained on each route."),
            Item("palette", "AMOLED und Material You" to "Schwarzes Theme und die Farben deines Handys.", "AMOLED and Material You" to "A black theme and your phone's own colours."),
        )),
        Release("23.12.2026", "Der Anfang", "The beginning", listOf(
            Item("star", "M3 Expressive" to "Runde Schrift Google Sans Flex, neues Design und Icon.", "M3 Expressive" to "The rounded Google Sans Flex font, a new design and icon."),
        )),
    ) }
}
