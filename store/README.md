# Play Store assets

Everything here is ready to upload to Google Play Console. All images are
generated from the app's own artwork and real widget renders.

| File | Size | Format | Used for |
|---|---|---|---|
| `icon-512.png` | 512×512 | PNG, opaque | App icon (Play Console → Store listing) |
| `feature-graphic-1024x500.png` | 1024×500 | PNG, opaque | Feature graphic |
| `screenshots/01-six-skins.png` | 1080×1920 | PNG | Phone screenshot 1 |
| `screenshots/02-always-on.png` | 1080×1920 | PNG | Phone screenshot 2 |
| `screenshots/03-real-buttons.png` | 1080×1920 | PNG | Phone screenshot 3 |
| `screenshots/04-customize.png` | 1080×1920 | PNG | Phone screenshot 4 |
| `screenshots/05-settings.png` | 1080×1920 | PNG | Phone screenshot 5 |
| `screenshots/06-permissions.png` | 1080×1920 | PNG | Phone screenshot 6 |
| `icon-master-1024.png` | 1024×1024 | PNG | Source master, not uploaded |

Screenshots use the English UI (default locale) and the real widget renders.
Upload 2–8 phone screenshots; the order above works well.

## Play Console checklist

1. Create the app and enable **Play App Signing**.
2. Upload `app/build/outputs/bundle/release/app-release.aab`.
3. Store listing:
   - App name: `MP3 Retro Widget`
   - Short description: `Six retro MP3 skins for your home screen. Real buttons, always-on LCD.`
   - Full description: see draft below.
   - App icon: `icon-512.png`
   - Feature graphic: `feature-graphic-1024x500.png`
   - Phone screenshots: the six files in `screenshots/`.
4. Data safety: the app has no INTERNET permission, no analytics and no ads.
   It reads the active media session locally through notification access.
5. Privacy policy URL: `docs/privacy-policy.html` (English + Spanish) is ready to
   publish with GitHub Pages from the `main` branch, folder `/docs`. Once Pages is
   enabled the URL is:
   `https://miguelcaballerohdz.github.io/MP3-Retro-Widget/privacy-policy.html`
   **Before publishing**, replace the `CONTACT_EMAIL` placeholder in that file with
   a real support address (Play also requires that address in the store listing).
6. Ads declaration: no ads. Content rating: everyone. Target audience: 13+.
7. Keep `keystore.properties` and the upload `.jks` backed up.

## Listing copy (draft, English)

**Short description (≤80 chars)**

Six retro MP3 skins for your home screen. Real buttons, always-on LCD.

**Full description**

Bring back the click of a 2005 MP3 player — without leaving your home screen.

MP3 Retro Widget gives you six hand-drawn players, each with a real, always-on
LCD. Tap the buttons to play, pause, skip and shuffle; the screen shows the song,
the artist and the elapsed time from your music app.

• Six original skins: ORANGE, SILVER OVAL, BRICK, SWIVEL, BLACK 2008 and DIGITAL.
• Resizable: scale it to fit any home-screen grid; the artwork stays sharp.
• The LCD never goes dark. When nothing is playing it shows INSERT MUSIC.
• Works with the media session already on your phone (Spotify, Amazon Music,
  YouTube Music and other players with media controls).
• Customize: switch skin, add your own photo to the body, adjust brightness and
  darkening.
• No account, no ads, no tracking and no network permission.

Notification access: Android only exposes the active media session through
notification access. The app uses it to show the current song and to keep the
buttons in sync. It does not read chats, emails or other notification text, and
nothing leaves your phone.

## Listing copy (draft, Spanish)

**Descripción corta (≤80 caracteres)**

Seis skins de MP3 retro para tu escritorio. Botones reales y LCD siempre encendido.

**Descripción completa**

Vuelve al clic de un reproductor MP3 de 2005, sin salir de tu pantalla de inicio.

MP3 Retro Widget incluye seis reproductores dibujados a mano, cada uno con una
pantalla LCD real y siempre encendida. Toca los botones para reproducir, pausar,
cambiar de canción y activar el aleatorio; la pantalla muestra la canción, el
artista y el tiempo de tu app de música.

• Seis skins originales: ORANGE, SILVER OVAL, BRICK, SWIVEL, BLACK 2008 y DIGITAL.
• Redimensionable: se adapta a cualquier cuadrícula del escritorio sin perder nitidez.
• La pantalla nunca se apaga. Sin música muestra INSERT MUSIC.
• Funciona con la sesión de medios de tu teléfono (Spotify, Amazon Music,
  YouTube Music y otros reproductores con controles).
• Personaliza: cambia de skin, pon una foto en el cuerpo y ajusta brillo y oscurecido.
• Sin cuenta, sin anuncios, sin rastreo y sin permiso de red.

Acceso a notificaciones: Android solo permite leer la sesión de medios activa con
este acceso. La app lo usa para mostrar la canción y sincronizar los botones. No
lee chats, correos ni el texto de otras notificaciones, y nada sale de tu teléfono.
