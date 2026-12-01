<div align="center">

<img src="assets/banner.svg" alt="My Train - قطاري" width="100%"/>

# قطاري · My Train

**دليل مواعيد قطارات خط 23 يوليو – شبين القناطر**
*A fast, offline-ready timetable guide for the 23 July ⇆ Shebin El-Qanater railway line (Qalyubia, Egypt).*

![Platform](https://img.shields.io/badge/platform-PWA%20%7C%20Android-1e3a8a?style=for-the-badge)
![Language](https://img.shields.io/badge/UI-Arabic%20(RTL)-2563eb?style=for-the-badge)
![Offline](https://img.shields.io/badge/offline-ready-16a34a?style=for-the-badge)
[![Release](https://img.shields.io/github/v/release/OWNER/REPO?style=for-the-badge&color=f59e0b)](https://github.com/OWNER/REPO/releases/latest)

</div>

---

## Screenshots

> The images below are **concept illustrations** of the app's design and planned features, not real device screenshots.

<div align="center">
<img src="assets/showcase.svg" alt="App screens: home, trip tracking, in-app update, dark mode" width="100%"/>
</div>

<table align="center">
  <tr>
    <td align="center"><img src="assets/screen-home.svg" width="200" alt="Home"/><br/><sub><b>Home</b><br/>Nearest station + next trains</sub></td>
    <td align="center"><img src="assets/screen-map.svg" width="200" alt="Trip tracking"/><br/><sub><b>Trip tracking</b><br/>Live position + arrival alert</sub></td>
    <td align="center"><img src="assets/screen-update.svg" width="200" alt="In-app update"/><br/><sub><b>In-app update</b><br/>Download &amp; install from Releases</sub></td>
    <td align="center"><img src="assets/screen-dark.svg" width="200" alt="Dark mode"/><br/><sub><b>Dark mode</b><br/>Search &amp; filter trips</sub></td>
  </tr>
</table>

---

## Features

**Available now (PWA)**
- 🚆 Station board with upcoming trains and live countdowns
- 🔎 Trip search between any two stations on the line
- ⭐ Favorites for quick access to frequent trips
- ⏰ Departure alarm with a configurable lead time
- 🌗 Light / dark theme
- 📴 Works offline (service worker) and can be installed to the home screen
- 🇪🇬 Arabic-first, full RTL interface

**Planned (Android app)**
- 📍 Nearest-station detection and one-tap "start from here"
- 🗺️ Line map with live position and the next train
- 🔔 Arrival alerts when you approach your destination station
- ⬇️ In-app updates straight from GitHub Releases
- 🧩 Home-screen widget, trip history, share trip

---

## Stations covered

23 يوليو · القلج البلد · القلج · منشية الجبل الأصفر · الجبل الأصفر · الخانكة · الطيران · أبو زعبل البلد · محاجر أبو زعبل · العليقات · الشوبك · منية شبين · شبين القناطر

---

## Project structure

```text
.
├── index.html      # App shell and UI markup
├── style.css       # Styles, themes, RTL layout
├── app.js          # App logic (search, favorites, alarms, theme, PWA install)
├── data.js         # Stations (with coordinates), trains and timetables
├── sw.js           # Service worker (offline cache + update flow)
├── manifest.json   # PWA manifest
└── icons/          # App icons
```

---

## Run locally

```bash
# any static server works, for example:
npx serve .
# or
python3 -m http.server 8080
```

Then open `http://localhost:8080` and use "Install app" / "Add to Home Screen" in your browser.

---

## Updates

Every push to `main` is published as a new version in
[**Releases**](https://github.com/OWNER/REPO/releases) (`v1`, `v1.1`, `v1.2`, …) with the Android APK attached.
The Android app checks for the latest release, notifies you when a newer version exists, downloads it inside the app, and opens the system install screen when the download finishes.

> To install an APK from outside the Play Store, Android asks you to allow "Install unknown apps" for the app once.

---

## Roadmap

- [x] Station board, trip search, favorites, alarms, dark mode, offline mode
- [ ] Android wrapper app
- [ ] Location: nearest station + arrival alerts
- [ ] Map view
- [ ] In-app updates from GitHub Releases
- [ ] Widget and trip history

---

## Contributing

Found a wrong timetable or a missing station? Open an [issue](https://github.com/OWNER/REPO/issues) or send a pull request.

## License

Add your license here (for example MIT).

<div align="center"><sub>Made with ❤️ for daily commuters of the Qalyubia line</sub></div>
