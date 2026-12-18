# Live Feed — Android Home Screen Widget (Samsung Galaxy S25 Ultra)

Live-updating, resizable Android home screen widget showing **Sensex**, **Nifty 50**, **Gold (INR/10g)**, **Silver (INR/1kg)**, and **USD/INR** with automatic **Dark & Light** theme support.

## Features
- **5 Live Market Feeds**: Sensex (`^BSESN`), Nifty 50 (`^NSEI`), Gold 24K per 10g (converted from `GC=F` + live `INR=X`), Silver per 1kg (converted from `SI=F` + live `INR=X`), and USD/INR (`INR=X`).
- **Live Updates**: Auto-refreshes every 15 minutes via WorkManager + instant tap-to-refresh (`↻`) directly on the widget.
- **Adjustable Size**: Freely resizable horizontally and vertically on One UI (compact widths automatically hide the `%` column to stay readable).
- **Dark & Light Themes**: Follows your S25 Ultra's system theme automatically, or force Light/Dark inside the Live Feed app.

## Build the Installable `.apk` Without a PC (GitHub Actions)
1. Create a new GitHub repository and upload the extracted files from this ZIP.
2. Open the **Actions** tab → **Build Live Feed APK** → **Run workflow**.
3. Wait ~2 minutes, then download **LiveFeed-APK** (`app-debug.apk`) directly on your S25 Ultra and tap to install.
4. Open **Live Feed** and tap **Add Widget to Home Screen** (or long-press your home screen → **Widgets** → **Live Feed**).

## Build Locally (Android Studio)
Open the extracted folder in Android Studio and run **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
