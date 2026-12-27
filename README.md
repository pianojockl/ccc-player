# CCC Player

Android-App (Kotlin, Jetpack Compose) für **media.ccc.de**: Aufzeichnungen nach
Konferenz durchsuchen, Live-Streams schauen, Verlauf und Weiterschauen an der
zuletzt gesehenen Stelle.

**Status:** v0.1.1 – erste Testversion. Die Wiedergabe (MP4, HLS und
Lautstärkeverstärkung) muss noch auf einem echten Android-Gerät geprüft werden;
GitHub Actions baut, testet und lintet nur.

**Inoffizielles Projekt**, nicht vom Chaos Computer Club oder von c3voc. Die
App verlinkt nur die öffentlichen Streams und Aufzeichnungen; sie hostet selbst
keine Inhalte.

## APK herunterladen

Nach jedem grünen Build auf `main` wird das Rolling Release `latest`
aktualisiert:

**[ccc-player.apk herunterladen](https://github.com/pianojockl/ccc-player/releases/download/latest/ccc-player.apk)**

- Minifizierter Release-Build (R8 + Resource-Shrinking), signiert mit dem
  geteilten Test-Keystore, damit neue Test-APKs über die vorherige Installation
  aktualisieren.
- Versionierte APK (`ccc-player-0.1.1.apk`) und `mapping.txt.gz` liegen jeweils
  als Release-Asset bei.
- Installation: Datei aufs Gerät kopieren und öffnen, oder
  `adb install -r ccc-player.apk`.

## Funktionen

- **Aufzeichnungen nach Konferenz:** Beim ersten Start wird automatisch die
  gerade laufende Konferenz gewählt (derzeit **40C3: Model Citizens**), sonst
  die zuletzt veröffentlichte. Über die Konferenzauswahl mit Suche lässt sich
  jede andere Veranstaltung wählen; die Auswahl bleibt gespeichert.
- **Vortragsliste:** Alle veröffentlichten Aufzeichnungen der Konferenz mit
  Thumbnail, Datum, Personen, Dauer und Fortschritt. Lokaler Filter für Titel,
  Personen, Tags und Beschreibung; Aktualisieren während des Congress, weil
  laufend neue Aufzeichnungen erscheinen.
- **Vortragsdetail:** Beschreibung, Personen, Tags, Dauer und Auswahl von
  Sprache und Qualität (MP4, bis 1080p). Standard: Deutsch und höchste
  Auflösung. Primärbutton zeigt „Abspielen“, „Weiterschauen ab …“ oder
  „Erneut ansehen“.
- **Live:** Alle aktuell streamenden Konferenzen mit Rooms und laufendem
  Vortrag, automatisch alle 60 Sekunden aktualisiert. Wiedergabe über HLS
  (`cdn.c3voc.de/hls/<stream>/native_hd.m3u8`). Live-Streams werden nicht im
  Verlauf gespeichert.
- **Suche und Neueste:** Globale Volltextsuche über media.ccc.de; ohne Suche
  erscheinen die zuletzt veröffentlichten Aufzeichnungen.
- **Verlauf und Weiterschauen:** Lokaler Verlauf in Room mit Fortschrittsbalken,
  „Weiterschauen ab …“ und „Gesehen“. Einzelne Einträge löschen oder den
  gesamten Verlauf leeren.
- **Deutsch:** Oberfläche und Fehlermeldungen sind deutsch. Helles und dunkles
  Farbschema folgen dem System.

## Player-Gesten

| Geste | Funktion |
|---|---|
| Doppeltipp links / rechts | 10 Sekunden zurück / vor |
| Horizontal wischen | Spulen (volle Bildschirmbreite entspricht 2 Minuten), Sprung beim Loslassen |
| Rechts vertikal wischen | Lautstärke 0–200 % (nach oben lauter) |
| Links vertikal wischen | Bildschirmhelligkeit (nach oben heller) |

Die Helligkeit wird nur für die Player-Ansicht gesetzt und beim Verlassen
wieder auf den vorherigen Wert zurückgesetzt. Die Lautstärke ist eine
App-Lautstärke und bleibt über Wiedergaben hinweg gespeichert.

### Lautstärke über 100 %

Media3/ExoPlayer begrenzt die Player-Lautstärke auf 0–100 %. Für die
Verstärkung bis 200 % (maximal +6 dB) hängt die App deshalb einen eigenen
PCM-Audioprozessor in die Audio-Pipeline:

- 0–100 %: normale Player-Lautstärke, Audio bleibt unverändert.
- 100–200 %: zusätzlicher Gain bis Faktor 2.
- Ab 100 % greift ein **Soft-Limiter** mit Knie bei 90 % Aussteuerung, der
  Spitzen per `tanh`-Kennlinie in den gültigen Bereich [-1, 1] drückt. Ohne
  Begrenzung würden verzerrte Spitzen bei 16-Bit-PCM überlaufen (Wrap-around)
  und als lautes Knistern hörbar sein. Der Limiter verhindert Überlauf und
  schützt die Wiedergabekette, macht stark übersteuerte Signale aber weicher
  bzw. komprimierter – er stellt die Dynamik nicht wieder her. Deshalb ist bei
  200 % Schluss.

## Technik

- Kotlin, Jetpack Compose, Material 3, Navigation Compose.
- Toolchain: AGP 9.5.3, Kotlin 2.5.0 (eingebautes Kotlin), KSP 2.3.16,
  Compose BOM 2026.12.00, `compileSdk` 37.2, `targetSdk` 37, `minSdk` 26,
  JVM 17, JDK 21 in CI.
- **Media3 ExoPlayer 1.11.2** für MP4 und HLS; `PlayerView` dient nur als
  Videofläche, Steuerung und Gesten sind Compose.
- **Room 2.8.5** für den Verlauf (maximal 300 Einträge), **DataStore** für die
  zuletzt gewählte Konferenz und die App-Lautstärke.
- **OkHttp** + **kotlinx.serialization** für die APIs, **Coil 3** für
  Thumbnails, manuelles Dependency-Injection über `AppContainer`.
- Player ist eine eigene `PlayerActivity`; der `PlayerViewModel` hält ExoPlayer
  über Konfigurationswechsel hinweg und speichert den Fortschritt alle 3
  Sekunden während der Wiedergabe, bei Pause, beim Wechsel in den Hintergrund
  und beim Verlassen.

### Verlauf und Resume

- Schlüssel: `eventSlug::language`. Die Qualität (z. B. 1080p oder 576p) ist
  kein Teil des Schlüssels; ein Qualitätswechsel setzt an derselben Stelle fort.
- Ab 95 % Dauer oder bei `STATE_ENDED` gilt ein Vortrag als gesehen und die
  gespeicherte Position wird auf 0 gesetzt. Ein erneuter Start beginnt von vorn
  und markiert den Vortrag erst nach dem tatsächlichen Weiterlaufen wieder als
  angefangen.
- Die ersten Sekunden einer Wiedergabe und ein noch nicht angewendeter
  Resume-Sprung überschreiben keinen gespeicherten Fortschritt.
- Positionen unter 1 Sekunde werden nicht als Resume-Ziel verwendet; nahe dem
  Ende wird auf maximal 500 ms vor Schluss geklemmt.
- Live-Wiedergaben werden nicht gespeichert.

### Datenquellen

| Zweck | Endpunkt |
|---|---|
| Konferenzliste | `https://media.ccc.de/public/conferences` |
| Konferenz mit Aufzeichnungen | `https://media.ccc.de/public/conferences/{acronym}` |
| Vortrag mit Aufzeichnungen | `https://media.ccc.de/public/events/{slug}` |
| Suche | `https://media.ccc.de/public/events/search?q=…` |
| Neueste | `https://media.ccc.de/public/events/recent` |
| Live-Rooms und laufende Vorträge | `https://streaming.media.ccc.de/streams/v2.json` |

Die TizenBrew-App im Repo [`pianojockl/ccc-tv`](https://github.com/pianojockl/ccc-tv)
bleibt unabhängig davon bestehen; `ccc-player` ist die native Android-App.

## Entwicklung

Es ist kein Android-SDK auf dem Entwicklungsrechner installiert. Builds, Tests
und Lint laufen ausschließlich über GitHub Actions
(`.github/workflows/android.yml`):

```sh
./gradlew assembleRelease testDebugUnitTest lintDebug
```

Der Workflow installiert Android SDK 37.2, JDK 21 und den geteilten
Test-Keystore aus den GitHub-Actions-Secrets, veröffentlicht die Release-APK
als Rolling Release `latest` und für `v*`-Tags als versioniertes Release.

Lokale Unit-Tests decken Fortschritts-/Resume-Regeln, Aufzeichnungsauswahl,
den Soft-Limiter und das Parsen der Live-/Konferenz-JSONs ab. Die eigentliche
Wiedergabe (MediaCodec, HLS, Lautstärkeverstärkung, Gesten) muss auf einem
Gerät getestet werden.

### Projektstruktur

- `data/api` – DTOs, Mapper, OkHttp-Client
- `data/history` – Room-Entitäten, DAO, Datenbank
- `data/settings` – DataStore-Einstellungen
- `data/CccRepository.kt` – Cache, Fortschrittsschreiben, Verlauf
- `domain` – Modelle, Aufzeichnungsauswahl, Fortschrittsregeln
- `player` – `PlayerActivity`, `PlayerViewModel`, Gestenerkennung,
  Audio-Verstärkung und Soft-Limiter
- `ui` – Compose-Screens (Aufzeichnungen, Konferenzen, Vortrag, Live, Suche,
  Verlauf) und Theme

## Bekannte Grenzen / geplante Erweiterungen

- Kein Offline-Download, kein Hintergrund-Audio-Service, kein Casting.
- Reine Audio-Aufzeichnungen (MP3/Opus) werden noch nicht angeboten.
- Untertitel/Transkripte und Favoriten fehlen noch.
- Live-Wiedergabe pausiert beim Wechsel in den Hintergrund und wird nicht
  fortgesetzt.
- Die Fernbedienungs-/D-Pad-Bedienung für Android TV ist nicht gesondert
  eingerichtet.

## Lizenz

Apache License 2.0 – siehe [`LICENSE`](LICENSE).
