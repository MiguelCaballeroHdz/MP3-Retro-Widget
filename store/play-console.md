# Play Console, field by field

Copy-paste answers for the first release. Anything in `code` blocks is meant to
be pasted verbatim.

Build to upload: `app/build/outputs/bundle/release/app-release.aab`
(`versionCode 9`, `versionName 1.0.8`, `targetSdk 36`, `minSdk 21`).

## 1. Create app

| Field | Value |
|---|---|
| App name | `MP3 Retro Widget` |
| Default language | `English (United States)` |
| App or game | `App` |
| Free or paid | `Free` |

Accept the developer program declarations.

## 2. Store listing · English (en-US)

| Field | Value |
|---|---|
| Short description | `Six retro MP3 skins for your home screen. Real buttons, always-on LCD.` (70 chars) |
| Full description | the English block in `store/README.md` |
| App icon | `store/icon-512.png` |
| Feature graphic | `store/feature-graphic-1024x500.png` |
| Phone screenshots | `store/screenshots/01-six-skins.png` … `06-permissions.png`, in order |

Screenshots are shared across languages; only the text is translated.

## 3. Store listing · Spanish (es-ES)

| Field | Value |
|---|---|
| Short description | `Seis skins MP3 retro para tu inicio. Botones reales y LCD siempre encendido.` (76 chars) |
| Full description | the Spanish block in `store/README.md` |

## 4. Store settings

| Field | Value |
|---|---|
| App category | `Personalization` |
| Tags | pick up to five from Play's list, e.g. `Widgets`, `Music`, `Retro`, `Customization` |
| Contact email | `miki.de.oz.55@gmail.com` |
| Website | `https://github.com/MiguelCaballeroHdz/MP3-Retro-Widget` |
| Privacy policy | `https://miguelcaballerohdz.github.io/MP3-Retro-Widget/privacy-policy.html` |

## 5. App content

| Section | Answer |
|---|---|
| Privacy policy | the Pages URL above |
| Ads | `No ads` |
| App access | `All functionality is available without special access` (no login) |
| Content rating | questionnaire category **Utility, Productivity, Communication or Other**; answer **No** to violence, sexuality, language, controlled substances, gambling, user-generated content and content sharing |
| Target audience | `13+` (do **not** include under-13, that pulls in the Families policy) |
| News app | `No` |
| COVID-19 apps | `No` |
| Data safety | see below |
| Government apps | `No` |
| Financial features | `No` |
| Health | `No` |

### Data safety answers

The app has no `INTERNET` permission, no SDKs, no analytics. Photos stay in
private app storage. Nothing is transmitted, so nothing is collected or shared.

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | `No` |
| Is all of the user data encrypted in transit? | not asked once the answer above is No |
| Do you provide a way for users to request that their data be deleted? | not asked; uninstalling removes everything |

When Play asks about **Photos and videos**: the app uses the Android system
photo picker and never receives a media permission, so no data type is
collected. Keep the answer `No` and use the full description to explain the
notification access, which is not a data type Play tracks.

## 6. Release

1. **Testing → Internal testing → Create new release**, upload the `.aab`.
2. Accept **Play App Signing** (the upload key in `mp3retro-upload.jks` stays
   yours; Google holds the app signing key).
3. Release notes, English:

```
First release. Six hand-drawn MP3 skins with a real, always-on LCD: ORANGE,
SILVER OVAL, BRICK, SWIVEL, BLACK 2008 and DIGITAL. Resize them to any home
screen grid, put your own photo on the body, and control the music that is
already playing. No account, no ads, no network permission.
```

4. Release notes, Spanish:

```
Primera versión. Seis skins de MP3 dibujadas a mano con una pantalla LCD real y
siempre encendida: ORANGE, SILVER OVAL, BRICK, SWIVEL, BLACK 2008 y DIGITAL.
Redimensiónalas en cualquier cuadrícula, pon tu foto en el cuerpo y controla la
música que ya está sonando. Sin cuenta, sin anuncios y sin permiso de red.
```

5. Roll out to internal testing, install from the Play link on the POCO to
   confirm the store build behaves like the sideloaded one, then promote to
   production.

## 7. Before you press publish

- [x] `docs/privacy-policy.html` served by GitHub Pages and returning 200
      (`https://miguelcaballerohdz.github.io/MP3-Retro-Widget/privacy-policy.html`)
- [ ] Privacy policy URL pasted in the listing
- [ ] Data safety answered `No` for collection and sharing
- [ ] Content rating questionnaire completed
- [ ] `mp3retro-upload.jks` and `keystore.properties` backed up somewhere safe
- [ ] Screenshot 02 still shows a live LCD (not a black pause screen)
