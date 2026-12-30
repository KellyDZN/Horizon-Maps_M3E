<p align="center">
  <img src="docs/readme/en/banner.webp" alt="M3E Maps: navigation in Material 3 Expressive" width="100%">
</p>

<p align="center">
  <a href="README.md"><img src="docs/readme/pills/lang-en.webp" alt="Language: English, switch to German" height="40"></a>
</p>

<p align="center">
  <a href="https://github.com/KellyDZN/Horizon-Maps_M3E/actions/workflows/build-fork.yml"><img src="docs/readme/pills/build.webp" alt="Build" height="30"></a>
  <a href="#-install"><img src="docs/readme/pills/en-android.webp" alt="Android 8 or newer" height="30"></a>
  <a href="#-for-developers"><img src="docs/readme/pills/kotlin.webp" alt="Kotlin + Compose" height="30"></a>
  <a href="LICENSE"><img src="docs/readme/pills/en-gpl.webp" alt="GPL-3.0 licence" height="30"></a>
</p>

<p align="center">
  <b>A navigation app for the phone in its holder.</b><br>
  A calm dark map, large round displays and a route in your colour.<br>
  No ads, no account, no tracking.
</p>

<p align="center">
  <a href="#-install"><img src="docs/readme/pills/en-down.webp" alt="Install" height="42"></a>
  <a href="#-on-the-road"><img src="docs/readme/pills/en-nav.webp" alt="On the road" height="42"></a>
  <a href="#-displays"><img src="docs/readme/pills/en-dial.webp" alt="Displays" height="42"></a>
  <a href="#-themes-and-icons"><img src="docs/readme/pills/en-pal.webp" alt="Themes" height="42"></a><br>
  <a href="#-share-live"><img src="docs/readme/pills/en-live.webp" alt="Share live" height="42"></a>
  <a href="#-all-features"><img src="docs/readme/pills/en-list.webp" alt="Features" height="42"></a>
  <a href="#-privacy"><img src="docs/readme/pills/en-lock.webp" alt="Privacy" height="42"></a>
</p>

M3E Maps is a fork of **[Horizon Nav](https://github.com/benbishop028-arch/Horizon-Maps)**.

<img src="docs/readme/en/start.webp" alt="Start page, navigation and route choice in the Lava theme" width="100%">

## 🧭 On the road

<img src="docs/readme/en/unterwegs.webp" alt="Other ways on the map, the card for a faster route, and the departure time with traffic" width="100%">

- **Turn arrow in one piece:** Before a turn the route gets lighter and runs out into a point, through roundabouts and exits too.
- **Other ways:** small pills with the road sign and the minutes. Ways that take over 15 minutes longer are left out.
- **Faster route:** A card asks whether you want to switch. One tap is enough.
- **When to leave?** Spin departure or arrival on two wheels, with the traffic of the whole day in bars.
- **Took another road?** The app plans again from where you are. Your stops are kept.

<img src="docs/readme/en/karte.webp" alt="Jam pills with minutes, and traffic lights on the route" width="100%">

## ⏱ Displays

<img src="docs/readme/en/hud.webp" alt="Speedometer, average, music and weather as round displays" width="100%">

| Display | What it shows |
|---|---|
| **Speedometer** | Your speed with the limit as a sign. Theme colour up to the limit, yellow-orange above it, red from 21 km/h over |
| **Average** | The average of the drive, and how many minutes you have gained or lost against the plan |
| **Weather** | Rain, ice and snow, with a warning when something lies on your way |
| **Music** | Cover with a volume ring: tap to pause, swipe for the next track, turn for the volume |
| **Curves** | The next curve in its real shape, with the distance and a fitting speed |

Hold and drag a display to move it to the other side or swap it with another.

## 🎨 Themes and icons

<img src="docs/readme/en/themes.webp" alt="Navigation in blue, violet, turquoise, green and orange" width="100%">

Each colour covers the app, the map and the route together. Build your own colours in the creator. **Lava** is the only theme with a gradient: from violet through pink and orange to yellow.

<img src="docs/readme/en/icons.webp" alt="Three app icons: country road, start and finish, map view" width="100%">

There are three app icons to pick from, always in the gradient of your theme.

## 📡 Share live

<img src="docs/readme/en/live.webp" alt="The shared page in a browser: map, all figures and speed" width="100%">

Send a link, and whoever opens it rides along in their browser. They don't need an app.

- Position, route, arrival and figures, in the colours of your theme
- A new report every 2, 5 or 10 minutes; in between, the arrow moves on by estimate
- Route and speed can each be hidden
- **Encrypted:** The key is only in the link. When you stop sharing, the data is deleted; after you arrive, that happens at the latest the next time the app starts two hours or more later.

You need a GitHub key once, one that may only write gists. The app takes you there.

## 📋 All features

<details open>
<summary><b>Navigation</b></summary>

- Routes with live traffic from Mapbox, TomTom or both
- Travel times adjustable per service, from −20 % to +30 %, separately for short and long trips
- Lanes per kind of road: motorway, main road, country road and city each have their own setting
- Scenic country roads with fun points, and sections to swap (experimental)
- Stops with search: fuel, café, food, shop, parking, toilets
- Avoid tolls, motorways and ferries
- Offline maps and offline routes
- Arrival card with the side of the road, parking nearby and the walk back to the car
- Resume a drive, even after closing the app by accident or a crash

</details>

<details>
<summary><b>Warnings</b></summary>

- Speed cameras and average speed checks with distance, limit and source
- Roadworks, jams and hazards as a card below the turn card
- Reports from DeWaze, a modified Waze, when it runs on the same phone
- Rain, ice, snow and thunderstorms on the way
- Each kind on its own: screen only, with a tone, or spoken
- Schools, speed bumps and level crossings as silent icons

In some countries, speed camera warnings are not allowed while driving, Germany included. You can switch them off.

</details>

<details>
<summary><b>Drives and history</b></summary>

- Every drive is recorded on the phone, with the way you really took
- Speed on the map as a run of colours, with handles and ranges to filter
- Minutes against the plan as a curve, with breaks and stops
- History with distance, time and average for the week, the month or everything

</details>

<details>
<summary><b>Controls and design</b></summary>

- Start page with map, weather, places, contacts, recent destinations and routes
- Animation speed: calm, normal, quick or instant
- Google Sans Flex Rounded as the font, on the map too
- Live notification with arrow, arrival and progress
- Demo drive to try things out, with fast forward and weather
- Backup to one file, with settings and drives
- 44 languages

</details>

What came in which version is listed in the app under **Settings → System → Version** and in the [CHANGELOG](CHANGELOG.md).

## 📲 Install

1. Sign in to GitHub. Without signing in, GitHub does not allow the download.
2. Open the latest green run under **[Actions → Build fork APK](https://github.com/KellyDZN/Horizon-Maps_M3E/actions/workflows/build-fork.yml)**.
3. At the bottom, under **Artifacts**, download **HorizonM3E-apk** and unzip it.
4. Open the APK and allow installs from unknown sources.

Install a new version right over the old one. Your settings are kept.

### 🔑 Enter your keys

The app contains no keys. You enter your own once under **Settings → System → Keys**.

| Service | What for | Where from |
|---|---|---|
| **Mapbox** (required) | Map, routes, traffic, search | [account.mapbox.com](https://account.mapbox.com), default public token |
| **TomTom** (recommended) | Address search, traffic, a second opinion on the route | [developer.tomtom.com](https://developer.tomtom.com), API key |
| **GitHub** (optional) | Only for sharing live | The app opens the right page |

Mapbox and TomTom have a free allowance. Mapbox may ask for a payment card when you sign up.

## 🔒 Privacy

No account, no ads, no tracking. Drives, places and settings stay on the phone. The app talks directly to these services, depending on what you use:

| Service | Gets | What for |
|---|---|---|
| Mapbox | Position and destination | Map, routes, traffic, search |
| TomTom | Position and destination | Routes, traffic, search |
| OpenStreetMap services | The area around you; on foot or by bike also start and destination | Cameras, speed limits, traffic lights, search, walking and cycling routes |
| Open-Meteo, RainViewer | Approximate position | Weather and rain radar |
| Fuel price services | The area you search | Fuel prices |
| Horizon report server | The part of the map you see, and your reports if you share them | Other drivers' reports, can be switched off |
| GitHub | Your encrypted drive | Only when sharing live |

There is more in [PRIVACY.md](PRIVACY.md).

## 🛠 For developers

| Place | What is in it |
|---|---|
| `app/src/main/kotlin/…/NavEngine.kt` | Routes, guidance, voice, search |
| `app/src/main/kotlin/…/MapBinding.kt` | The map and its layers |
| `app/src/main/kotlin/…/ui/` | The interface in Jetpack Compose |
| `docs/live/` | The web page for sharing live |
| `.github/workflows/build-fork.yml` | Builds the APK and starts it on an emulator |

Every push to `main` builds a new APK. The structure is described in [ARCHITECTURE.md](ARCHITECTURE.md), the settings of the original app in [SETTINGS.md](SETTINGS.md).

## 🙌 Thanks

- **[Horizon Nav](https://github.com/benbishop028-arch/Horizon-Maps)** by benbishop028-arch and everyone who helped there. The original description is in [HORIZON.md](HORIZON.md).
- Maps and data: Mapbox, TomTom, © OpenStreetMap contributors, OpenFreeMap, MapLibre
- Font: Google Sans Flex

## 📄 Licence

[GNU General Public License v3.0](LICENSE), like Horizon Nav. You may use, change and share the app. If you pass on your own version, it has to be under the same licence with its source code available.

<sub>The pictures show the app's design with sample data.</sub>
