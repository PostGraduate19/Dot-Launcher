# Dot-Launcher

A minimal, retro-LCD Android home launcher built for intentional phone use—zero clutter, tactile pixel iconography, built-in offline tools, and conscious friction before opening distracting apps.

---

## Current Features

* **Retro LCD Display & Micro-Grid Header:** Dot-matrix micro-grid clock panel with live weather (zero-GPS manual city search), world time zones, and a boxless pixel battery gauge.
* **3-Section Unified Telemetry Box:** Swipeable sections separated by dotted rules with square pagination dots for **Local / World Time**, **Steps / Calories**, and **Longest Break / Screen Time**.
* **Switch-Tab Widget Deck:** Compact single-card deck with tabs for **Events**, **Habits** (inline editable), **To-Do** checklist, and **Notes** scratchpad—or turn it off to expand Essentials from 20 to 32 apps.
* **Conscious Math Launch Gate:** Replaces mindless muscle-memory opens with an upper-middle app summary (`Xm` used today) and a randomized **2-digit math challenge** on a tactile keypad.
* **DND & Notification Gatekeeper:** Built-in `NotificationListenerService` supporting **Mute** (silent 90s or 15/30/45/60m delayed digest), **Priority** (whitelisted contacts only), **None** (total shutoff), and **3× Urgent Repeat Breakthrough**.
* **Built-In Offline Tools & Retro Games:**
  * **Tools:** Unit Converter, 160+ Currency Converter (daily offline cache), Calculator, and combined Countdown Timer & Stopwatch.
  * **Games:** Keypad **Snakes**, **Bricks** (10 walls), **Pairs** (20 cards / 10 pairs), and **Mines**.
* **Custom Typography & LCD Palettes:** Bundled support for **Ndot 57**, **Ndot 55**, **LCD Solid 1.12**, **LCD Classic**, **Google Sans**, and **SF Display**, plus `LIGHT / AUTO / DARK` modes, pea-green LCD tint, contrast sliders, and status bar toggle.

---

## Roadmap (Upcoming UI & Feature Drops)

* **Insights & Screen-Time Analytics:** Clean Day / Week / Month / Year bar charts comparing daily usage against your personal baseline without guilt or streaks.
* **UI & Tactile Polish:** Custom `.ttf` font asset bundling refinements, modern `-` / `+` LCD stepper controls, smoother gesture transitions, and deeper theme customization.
* **Quick-Launch & DND Enhancements:** Expanded priority contact picker from device contacts, scheduled DND profiles, and refined bottom-bar quick actions.

---

## Build & Install (Local)

```powershell
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```