# Gr8Do – Android-app

Ett WebView-skal runt https://gr8eam.com/gr8do/ (Dicks val 2026-12-03: "webbsidan i ett app-skal", med gr8eams
gemensamma inloggning). Webbtjänsten ligger i `P:\_proj\gr8eam.com\gr8do\` (`index.html` + `api.php`, tabeller
`gr8do_kategori` och `gr8do_sak` i `gr8eam_db`); den här mappen innehåller bara appen. Skalet är kopierat från
Pyzzla-appen (`P:\_proj\pyzzla.com\_annat\app`). Svara Dick på svenska. Kommentarer i koden på svenska.

- Paketnamn `com.gr8eam.gr8do` (valt av Claude; går att ändra fram till första uppladdningen till Google Play, sedan
  aldrig). Testbyggen har `.debug`.
- Byggs av GitHub Actions (samma uppsättning som Vaktpost/SpringTrain/Kalejdo/Pyzzla): test-APK vid varje push, rullande
  release `0.1.0-test.<n>`, Play-AAB via `workflow_dispatch` eller `v*`-tagg med secrets `RELEASE_KEYSTORE_*`.
  Ingen SDK lokalt på laptopen (kontrollerat 2026-12-03).
- Repo: `skitknas-ctrl/gr8do` (publikt sedan 2026-12-03, som Dicks övriga appar). Senaste testbygge utan inloggning:
  `https://github.com/skitknas-ctrl/gr8do/releases/latest/download/gr8do-debug.apk`. En kopia läggs för hand på
  `gr8eam.com/apk/gr8do.apk`.

## Så hänger det ihop

- `MainActivity.kt`: WebView som laddar `https://gr8eam.com/gr8do/`. Kakor sparas (CookieManager), så gr8eam-sessionen
  (`gr8eam_sess`, 30 dagar glidande) ligger kvar mellan starterna. Tillbaka-knappen backar i historiken, en tunn
  förloppsrad visas vid laddning, och en egen ruta ("Ingen anslutning" / Försök igen) visas när sidan inte går att nå.
- `Sidor.kt`: i appen visas bara `gr8eam.com/gr8do/…` och `gr8eam.com/auth/…` (utom `/auth/admin/`). Allt annat öppnas
  i telefonens webbläsare. Kontrollen görs både i `shouldOverrideUrlLoading` och i `onPageStarted`.
- Webbläsarsträngen får tillägget `Gr8DoApp/<version>`.
- Temat är DayNight: appen och sidans `prefers-color-scheme` följer telefonens ljusa/mörka läge. Färgerna i
  `res/values/colors.xml` och `values-night/colors.xml` ska stämma med CSS-variablerna i `gr8do/index.html`.
- Webbsidan använder inte `alert`/`confirm` (WebView visar dem bara med extra kod); borttagning bekräftas med ett
  andra tryck på samma knapp.
- Ikonen: vit bock med underlista på blå botten (`ic_launcher_foreground.png`, ritad med System.Drawing; webbens
  `ikon.svg` är förlagan).

## Ej gjort

- Fungerar inte utan nät (Dick valde bort det i första versionen).
- Aviseringar/påminnelser, delade listor, Google Play-publicering.
