<p align="center">
  <img src="docs/readme/banner.webp" alt="M3E Maps: Navigation in Material 3 Expressive" width="100%">
</p>

<p align="center">
  <a href="README.en.md"><img src="docs/readme/pills/lang-de.webp" alt="Sprache: Deutsch, zu Englisch wechseln" height="40"></a>
</p>

<p align="center">
  <a href="https://github.com/KellyDZN/Horizon-Maps_M3E/actions/workflows/build-fork.yml"><img src="docs/readme/pills/build.webp" alt="Build" height="30"></a>
  <a href="#-installieren"><img src="docs/readme/pills/de-android.webp" alt="Android 8 oder neuer" height="30"></a>
  <a href="#-für-entwickler"><img src="docs/readme/pills/kotlin.webp" alt="Kotlin + Compose" height="30"></a>
  <a href="LICENSE"><img src="docs/readme/pills/de-gpl.webp" alt="Lizenz GPL-3.0" height="30"></a>
</p>

<p align="center">
  <b>Eine Navi-App fürs Handy in der Halterung.</b><br>
  Ruhige dunkle Karte, große runde Anzeigen und eine Route in deiner Farbe.<br>
  Keine Werbung, kein Konto, kein Tracking.
</p>

<p align="center">
  <a href="#-installieren"><img src="docs/readme/pills/de-down.webp" alt="Installieren" height="42"></a>
  <a href="#-unterwegs"><img src="docs/readme/pills/de-nav.webp" alt="Unterwegs" height="42"></a>
  <a href="#-anzeigen"><img src="docs/readme/pills/de-dial.webp" alt="Anzeigen" height="42"></a>
  <a href="#-themes-und-icons"><img src="docs/readme/pills/de-pal.webp" alt="Themes" height="42"></a><br>
  <a href="#-live-teilen"><img src="docs/readme/pills/de-live.webp" alt="Live teilen" height="42"></a>
  <a href="#-alle-funktionen"><img src="docs/readme/pills/de-list.webp" alt="Funktionen" height="42"></a>
  <a href="#-datenschutz"><img src="docs/readme/pills/de-lock.webp" alt="Datenschutz" height="42"></a>
</p>

M3E Maps ist ein Fork von **[Horizon Nav](https://github.com/benbishop028-arch/Horizon-Maps)**.

<img src="docs/readme/start.webp" alt="Startseite, Navigation und Routenauswahl im Lava-Theme" width="100%">

## 🧭 Unterwegs

<img src="docs/readme/unterwegs.webp" alt="Andere Wege auf der Karte, Karte für eine schnellere Route und Abfahrtszeit mit Verkehr" width="100%">

- **Abbiegepfeil aus einem Guss:** Die Route wird vor dem Abbiegen heller und läuft in eine Spitze aus, auch durch Kreisel und Ausfahrten.
- **Andere Wege:** kleine Kapseln mit Straßenschild und Minuten. Wege, die über 15 Minuten länger dauern, bleiben weg.
- **Schnellere Route:** Eine Karte fragt, ob du wechseln willst. Ein Tipp genügt.
- **Wann los?** Abfahrt oder Ankunft an zwei Rädern drehen, dazu der Verkehr des ganzen Tages in Balken.
- **Anders gefahren?** Die App plant von dort neu, wo du gerade bist. Zwischenstopps bleiben erhalten.

<img src="docs/readme/karte.webp" alt="Stau-Kapseln mit Minuten und Ampeln auf der Route" width="100%">

## ⏱ Anzeigen

<img src="docs/readme/hud.webp" alt="Tacho, Schnitt, Musik und Wetter als runde Anzeigen" width="100%">

| Anzeige | Was sie zeigt |
|---|---|
| **Tacho** | Dein Tempo mit dem Limit als Schild. Theme-Farbe bis zum Limit, darüber gelb-orange, ab 21 km/h darüber rot |
| **Schnitt** | Durchschnitt der Fahrt und wie viele Minuten du gegenüber dem Plan gewonnen oder verloren hast |
| **Wetter** | Regenmenge, Glätte und Schnee, dazu eine Warnung, wenn etwas auf deiner Strecke liegt |
| **Musik** | Cover mit Lautstärke-Ring: tippen für Pause, wischen für den nächsten Titel, drehen für die Lautstärke |
| **Kurven** | Die nächste Kurve in ihrer echten Form, mit Entfernung und passendem Tempo |

Gedrückt halten und ziehen, und eine Anzeige wechselt die Seite oder tauscht mit einer anderen.

## 🎨 Themes und Icons

<img src="docs/readme/themes.webp" alt="Navigation in Blau, Violett, Türkis, Grün und Orange" width="100%">

Jede Farbe gilt für App, Karte und Route zusammen. Eigene Farben baust du dir im Creator. **Lava** ist das einzige Theme mit Farbverlauf: von Violett über Pink und Orange bis Gelb.

<img src="docs/readme/icons.webp" alt="Drei App-Icons: Landstraße, Start und Ziel, Kartenblick" width="100%">

Drei App-Icons stehen zur Wahl, immer im Verlauf deines Themes.

## 📡 Live teilen

<img src="docs/readme/live.webp" alt="Die geteilte Seite im Browser: Karte, alle Werte und Tempo" width="100%">

Schick einen Link, und wer ihn öffnet, fährt im Browser mit. Eine App braucht es dafür nicht.

- Position, Route, Ankunft und Werte, in den Farben deines Themes
- Alle 2, 5 oder 10 Minuten eine neue Meldung, dazwischen fährt der Pfeil geschätzt weiter
- Route und Tempo lassen sich einzeln ausblenden
- **Verschlüsselt:** Der Schlüssel steht nur im Link. Endet das Teilen, werden die Daten gelöscht, nach der Ankunft spätestens beim nächsten Start der App ab zwei Stunden danach.

Einmalig brauchst du einen GitHub-Schlüssel, der nur Gists schreiben darf. Die App führt dich hin.

## 📋 Alle Funktionen

<details open>
<summary><b>Navigation</b></summary>

- Routen mit Live-Verkehr von Mapbox, TomTom oder beiden
- Dauer je Anbieter anpassbar, von −20 % bis +30 %, getrennt für kurze und lange Strecken
- Fahrspuren je Straßenart: Autobahn, Bundesstraße, Landstraße und Stadt einzeln einstellbar
- Schöne Landstraßen mit Fahrspaß-Punkten und Teilstücke zum Tauschen (experimentell)
- Zwischenstopps mit Suche: Tanken, Café, Essen, Laden, Parken, WC
- Maut, Autobahnen und Fähren vermeiden
- Offline-Karten und Offline-Routen
- Zielkarte mit Straßenseite, Parkplätzen in der Nähe und Fußweg zurück zum Auto
- Fahrt fortsetzen, auch nach versehentlichem Beenden oder einem Absturz

</details>

<details>
<summary><b>Warnungen</b></summary>

- Blitzer und Abschnittskontrollen mit Entfernung, Limit und Quelle
- Baustellen, Staus und Gefahren als Karte unter der Navikarte
- Meldungen von DeWaze, einem angepassten Waze, wenn es auf demselben Handy läuft
- Regen, Glätte, Schnee und Gewitter auf der Strecke
- Jede Art einzeln: nur Bildschirm, nur Ton oder mit Stimme
- Schulen, Bremsschwellen und Bahnübergänge als stille Icons

In manchen Ländern sind Blitzerwarnungen während der Fahrt verboten, auch in Deutschland. Du kannst sie abschalten.

</details>

<details>
<summary><b>Fahrten und Rückblick</b></summary>

- Jede Fahrt wird auf dem Handy aufgezeichnet, mit der Strecke, die du wirklich gefahren bist
- Tempo auf der Karte im Farbverlauf, mit Griffen und Bereichen zum Filtern
- Minuten gegen den Plan als Kurve, mit Pausen und Halten
- Verlauf mit Kilometern, Zeit und Schnitt für Woche, Monat oder alles

</details>

<details>
<summary><b>Bedienung und Design</b></summary>

- Startseite mit Karte, Wetter, Orten, Kontakten, letzten Zielen und Routen
- Tempo der Animationen: Ruhig, Normal, Flott oder Sofort
- Schrift Google Sans Flex Rounded, auch auf der Karte
- Live-Benachrichtigung mit Pfeil, Ankunft und Fortschritt
- Demofahrt zum Ausprobieren, mit Vorspulen und Wetter
- Backup in eine Datei, mit Einstellungen und Fahrten
- 44 Sprachen

</details>

Was in welcher Version kam, steht in der App unter **Einstellungen → System → Version** und im [CHANGELOG](CHANGELOG.md).

## 📲 Installieren

1. Bei GitHub anmelden. Ohne Anmeldung gibt GitHub den Download nicht frei.
2. Den neuesten grünen Lauf unter **[Actions → Build fork APK](https://github.com/KellyDZN/Horizon-Maps_M3E/actions/workflows/build-fork.yml)** öffnen.
3. Unten bei **Artifacts** die Datei **HorizonM3E-apk** laden und entpacken.
4. Die APK öffnen und Installieren aus unbekannten Quellen erlauben.

Eine neue Version installierst du einfach darüber. Deine Einstellungen bleiben erhalten.

### 🔑 Schlüssel eintragen

In der App stecken keine Schlüssel. Du trägst deine eigenen einmal unter **Einstellungen → System → Schlüssel** ein.

| Dienst | Wofür | Woher |
|---|---|---|
| **Mapbox** (nötig) | Karte, Routen, Verkehr, Suche | [account.mapbox.com](https://account.mapbox.com), Default public token |
| **TomTom** (empfohlen) | Adresssuche, Verkehr, zweite Meinung zur Route | [developer.tomtom.com](https://developer.tomtom.com), API-Schlüssel |
| **GitHub** (optional) | Nur für Live teilen | Die App öffnet die passende Seite |

Mapbox und TomTom haben ein kostenloses Kontingent. Mapbox fragt bei der Anmeldung unter Umständen nach einer Karte.

## 🔒 Datenschutz

Kein Konto, keine Werbung, kein Tracking. Fahrten, Orte und Einstellungen bleiben auf dem Handy. Die App spricht direkt mit diesen Diensten, je nachdem, was du benutzt:

| Dienst | Bekommt | Wofür |
|---|---|---|
| Mapbox | Position und Ziel | Karte, Routen, Verkehr, Suche |
| TomTom | Position und Ziel | Routen, Verkehr, Suche |
| OpenStreetMap-Dienste | Die Gegend um dich, zu Fuß und per Rad auch Start und Ziel | Blitzer, Tempolimits, Ampeln, Suche, Fuß- und Radwege |
| Open-Meteo, RainViewer | Ungefähre Position | Wetter und Regenradar |
| Spritpreis-Dienste | Die gesuchte Gegend | Tankpreise |
| Horizon-Meldeserver | Den Kartenausschnitt, und deine Meldungen, wenn du sie teilst | Meldungen anderer Fahrer, abschaltbar |
| GitHub | Deine verschlüsselte Fahrt | Nur bei Live teilen |

Mehr dazu steht in [PRIVACY.md](PRIVACY.md).

## 🛠 Für Entwickler

| Ort | Inhalt |
|---|---|
| `app/src/main/kotlin/…/NavEngine.kt` | Routen, Zielführung, Ansagen, Suche |
| `app/src/main/kotlin/…/MapBinding.kt` | Karte und ihre Ebenen |
| `app/src/main/kotlin/…/ui/` | Oberfläche in Jetpack Compose |
| `docs/live/` | Die Webseite für Live teilen |
| `.github/workflows/build-fork.yml` | Baut die APK und startet sie auf einem Emulator |

Jeder Push auf `main` baut eine neue APK. Den Aufbau beschreibt [ARCHITECTURE.md](ARCHITECTURE.md), die Einstellungen der Original-App [SETTINGS.md](SETTINGS.md).

## 🙌 Danke

- **[Horizon Nav](https://github.com/benbishop028-arch/Horizon-Maps)** von benbishop028-arch und allen, die dort mitgeholfen haben. Die Original-Beschreibung liegt in [HORIZON.md](HORIZON.md).
- Karten und Daten: Mapbox, TomTom, © OpenStreetMap-Mitwirkende, OpenFreeMap, MapLibre
- Schrift: Google Sans Flex

## 📄 Lizenz

[GNU General Public License v3.0](LICENSE), wie Horizon Nav. Du darfst die App nutzen, ändern und weitergeben. Gibst du eine eigene Version weiter, muss sie unter derselben Lizenz stehen und ihr Quelltext verfügbar sein.

<sub>Die Bilder zeigen das Design der App mit Beispieldaten.</sub>
