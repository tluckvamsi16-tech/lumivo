# Lumivo: themes for your whole phone

An Android theme app (Android 8+). Pick a theme, customize it and tap **Apply**. Lumivo then:

- sets the **wallpaper** on the home and/or lock screen
- recolors the **system UI** to match (Android 12+ Material You, driven by the wallpaper)
- styles the **home screen** (icons, clock widget, app drawer, fonts) once Lumivo is set as the home app

## What's inside

- **9 built-in themes**: Sea Voyager, Shinobi Night, Dark Minimal, Pure Minimal, Ocean Breeze, Sakura, Forest Calm, AMOLED Gold and Cosmic Space. The wallpapers are original art drawn in code, so they're sharp on every screen.
- **Customization**: accent color, icon shape (circle, squircle, square, teardrop), icon style (original, themed, outline), font, clock style, 4 or 5 columns, app names on/off, and your own photo as the wallpaper.
- **Online themes**: downloaded from `catalog/` in this repo (2 bonus themes included).
- **Launcher**: home screen with clock, pinned apps and dock; swipe up for the app drawer with search; long-press an app to pin it, see app info or uninstall.

## Build the APK with GitHub (no Android Studio needed)

1. Create a new **public** repository on GitHub, for example `lumivo`. It needs to be public so online themes can be downloaded.
2. Upload **everything** in this folder, including the `.github` folder.
3. Open the **Actions** tab. The "Build APK" workflow runs automatically (it takes about 5 to 10 minutes).
4. Open the finished run and download **Lumivo-debug-apk** under *Artifacts*. Unzip it to get `Lumivo-debug.apk`.
5. Copy it to your phone and install it. You'll need to allow "Install unknown apps" for your file manager or browser.

Each new build installs over the previous one, so you keep your settings.

**If the Actions tab shows nothing:** the `.github` folder probably didn't upload, because some computers hide folders that start with a dot. In GitHub, choose **Add file → Create new file**, name it `.github/workflows/build.yml`, paste in the contents of that file from this folder, and commit.

## Try it on your phone

1. Open **Lumivo**, pick a theme, customize it and tap **Apply theme**.
2. Tap **Set as home app** and choose *Lumivo Home*. Samsung phones may ask in **Settings → Apps → Choose default apps → Home app**.
3. Press Home to see your themed home screen. Tap the gear icon at the top right to go back to the theme store.
4. To switch back to Samsung's home screen at any time, go to **Settings → Apps → Choose default apps → Home app → One UI Home**.

## Add a new online theme (no app update needed)

1. Put a wallpaper (around 1080×2400 JPG) and a small preview (360×800) in `catalog/wallpapers/`.
2. Add an entry to `catalog/catalog.json` (copy an existing one and change the values).
3. Commit. The theme appears in the app's **Online** tab.

## Renaming the app later

- **Name on the phone:** edit `app_name` in `app/src/main/res/values/strings.xml`.
- **Play Store ID:** edit `applicationId` in `app/build.gradle.kts`. Do this **before** your first Play Store upload, because it can't change after that.
- **Icon:** `app/src/main/res/drawable/ic_launcher_*.xml`. A 512px Play Store icon is in `store-assets/`.

## Notes

- `app/debug.keystore` is a test-only signing key. Before publishing on the Play Store, create a private release key and keep it out of the repo.
- Android doesn't let normal apps restyle the Settings app or notification panel directly. Lumivo gets close by combining the wallpaper, Material You colors and its own launcher.
