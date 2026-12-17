# TinyWins – Anleitung für Claude Code

Gewohnheits-Tracker nach der 1%-Methode (James Clear), Eigengebrauch Kevin. Android, Kotlin, Jetpack Compose, eine Activity.

## Regeln
- Oberfläche Deutsch, Schweizer Schreibweise (kein ß, «Anführungszeichen»). Code/Commits Englisch.
- Aufbauen = Blau, Vermeiden = Orange; Grün/Gelb/Rot nur für die Ampel (≥80 % / 50–79 % / <50 %).
- Vermeiden-Gewohnheiten sind «offen», bis der Tag abgeschlossen wird; Rückfall = sofort melden.
  Nicht abgeschlossene vergangene Tage = «nicht erfasst», zählen weder als Erfolg noch als Rückfall, nie perfekt.
- Daten: `filesDir/tinywins.json` (JsonCodec, Feld `format`). Formatänderungen abwärtskompatibel lesen.
- Reine Logik in `data/Logic.kt`, mit Unit-Tests. `SmokeTest` (Robolectric) klickt durch alle Bildschirme.

## Build, Signatur, Versionen
- `versionCode` = `GITHUB_RUN_NUMBER` (lokal `version.properties`). `versionName` bei jeder Version erhöhen.
- APK-Name (Wunsch Kevin): `TinyWins-<versionName>-build<Nr>.apk`, Actions-Artefakt ohne ZIP.
- `signing/tinywins-release.p12` liegt im Repo; Passwort nur im GitHub-Secret `SIGNING_STORE_PASSWORD`
  (lokal `signing/keystore.properties`, nicht im Repo). Ohne denselben Schlüssel keine Updates über die installierte App.
