# BobbyBoss - Installation guide / Installationsanleitung

[English](#english) - [Deutsch](#deutsch)

## English

### What you need
- A **Paper 26.3** server (tested with build 278). Other versions and Spigot are not supported.
- **Java 25**. Hosting panels have a "Java version" setting.
- For Bedrock players only: Geyser, Floodgate and the files in the zip (part B). Java players need nothing.

### A. Java players only
1. Stop the server and **make a backup**.
2. Upload `plugins/BobbyBoss-0.1.0-alpha.jar` from the zip into the server's `plugins/` folder.
3. Start the server. `plugins/BobbyBoss/` appears with `config.yml` and `lang/`.
4. Join, make yourself operator (`op YourName` in the console).
5. Stand in an open, flat, outdoor area and type `/bobby admin`. Click **Set arena here**, then
   **Test fight**. Killing the test Bobby drops a real armour, but gives no progress or advancements.

### B. Adding Bedrock players
Do part A first.

1. Download these two files yourself (they are not in the zip) into `plugins/`:

| File | Version | Download | SHA-256 |
|---|---|---|---|
| `Geyser-Spigot.jar` | 2.12.2 build 1352 | <https://download.geysermc.org/v2/projects/geyser/versions/2.12.2/builds/1352/downloads/spigot> | `8f680aa87cd4fb4e8f8369584e32709610b0351cda5d094d71ec9f05a0c77829` |
| `floodgate-spigot.jar` | 2.2.5 build 143 | <https://download.geysermc.org/v2/projects/floodgate/versions/2.2.5/builds/143/downloads/spigot> | `139e2cf7fbe5cc58f2533c1fc560395cbf1b7cd304667c6b19537e1486c628f1` |

   Do **not** take a newer Geyser without checking: 2.13.0 build 1360 refuses a 26.3 server without
   ViaVersion.
2. Start the server once, stop it.
3. In `plugins/Geyser-Spigot/config.yml`: under `java:` set `auth-type: floodgate`; leave
   `bedrock: port: 19132` and `transport: nethernet`.
4. **Remove every older display file first**, so only one matched set is left: in
   `plugins/Geyser-Spigot/packs/` any `displays.mcpack` and `GeyserDisplayEntityPack.mcpack`; in
   `extensions/` any other `GeyserDisplayEntity*.jar`; and the old `geyserdisplayentity/block_meshes.json`.
   Two packs defining the same entity, or a pack that does not match the meshes, give wrong looks.
   The set that belongs together: **pack 1.2.0, block_meshes.json 1.2.0, extension 1.0.16-zestian.3**.
   Then copy from the zip, keeping the folders:
```
plugins/Geyser-Spigot/packs/displays.mcpack
plugins/Geyser-Spigot/extensions/GeyserDisplayEntity-1.0.16-zestian.3.jar
plugins/Geyser-Spigot/extensions/geyserdisplayentity/block_meshes.json
```
5. Open the Bedrock port for **TCP and UDP**, then start the server.
6. The console should show `Enabled extension GeyserDisplayEntity`, `block_meshes.json: pack 1.2.0, 70 meshes` and
   `Registered 2 custom entities`.
7. Join from Bedrock, **accept the resource pack**, and run a test fight from `/bobby admin`.

#### Falix (and similar panels)
The panel's menu names may differ from these; this was not tried on a real panel.
- **Files:** File Manager → `plugins` → Upload. Create missing folders with "New folder". Large zips can
  be uploaded and unpacked in the panel.
- **Java:** Startup / Settings → Java 25. Server software: Paper 26.3.
- **Port:** Network → add a second port ("allocation") with TCP and UDP and write its number into
  `bedrock: port` in Geyser's config. Bedrock players use that port.
- Restart from the panel's console page. `op YourName` is typed there.

If the Bedrock model looks broken: open `/bobby admin`, click **Bedrock test shapes** and compare on a
Java and a Bedrock screen: the three bars must look the same. As a fallback set `bedrock.mode: stand-in`
in `plugins/BobbyBoss/config.yml` and click **Reload config** (Bedrock players then see a plain horse).

### Updating / replacing an older version
1. Stop the server, back up `plugins/BobbyBoss/`.
2. Delete the old `BobbyBoss-*.jar`, upload the new one.
3. **Bedrock:** also replace `displays.mcpack`, `block_meshes.json` and the extension jar, all from the
   same zip. Bedrock clients may need to restart to drop the old pack.
4. Start. An old `config.yml` and language files are renamed to `*.v<old>.bak` and replaced; kills,
   arena and visual settings are kept. Do not delete `state.yml`, it is the counter.

### Commands and the admin menu
- `/bobby` - everyone: progress, your statistics, leaderboard, language, progress bar.
- `/bobby admin` - operators: a chest menu with test fight, real boss, despawn, counter, reset (asks
  first), arena, phases 1-8, attack picker, previews, armour, horse check, Bedrock test shapes, reload,
  clean-up and debug info.
- Console only (no menu): `bobby admin reload | setkills <n> | reset confirm | despawn |
  givearmor <player> | debug`.
- Non-operators are refused. If a permission plugin explicitly grants `bobby.admin`, that player can use
  it too. Command blocks are always refused.

### Troubleshooting
| Problem | Solution |
|---|---|
| Plugin does not load | Paper 26.3 and Java 25? Read the first error in the console |
| No armour after a kill | It floats where he fell, 8 s after death; only the winner can take it (`reward.test-drops` must be true for test fights) |
| `/bobby admin` says no permission | `op` yourself in the console |
| Killing a horse does not count | It must be untamed; `/bobby admin` → Check horse says why |
| "Spawn the real boss" refuses | A Bobby exists or is coming; use Despawn, or reset |
| No fight starts | The world must not be on Peaceful; use a flat open area |
| You take or deal no damage | Creative, god mode, Resistance V or a protection plugin |
| Lag | `visuals.quality: MEDIUM` or `LOW`, then Reload config |
| Bedrock: horse black, old colours or wrong shapes | Delete old packs (step 4), restart server; on the device clear the cached pack (Settings → Storage → Resource Packs) |
| Bedrock: server not found | TCP **and** UDP open, port different from the Java port |
| Bedrock: "requires 26.4.1" | Use Geyser 2.12.2 build 1352 |
| Bedrock: cubes instead of blocks / falling blocks | `block_meshes.json` missing or in the wrong folder |

## Deutsch

### Voraussetzungen
- Ein **Paper-26.3**-Server (getestet mit Build 278). Andere Versionen und Spigot werden nicht unterstützt.
- **Java 25** (bei Hostern meist als Einstellung "Java-Version").
- Nur für Bedrock-Spieler: Geyser, Floodgate und die Dateien aus der ZIP (Teil B).

### A. Nur Java-Spieler
1. Server stoppen und **Backup machen**.
2. `plugins/BobbyBoss-0.1.0-alpha.jar` aus der ZIP in den Ordner `plugins/` hochladen.
3. Server starten. `plugins/BobbyBoss/` mit `config.yml` und `lang/` wird angelegt.
4. Beitreten und dich zum Operator machen (`op DeinName` in der Konsole).
5. Auf einer offenen, flachen Fläche im Freien `/bobby admin` eingeben, **Arena hier setzen**, dann
   **Testkampf**. Stirbt der Test-Bobby, fällt echte Rüstung; Zähler und Erfolge ändern sich nicht.

### B. Bedrock-Spieler hinzufügen
Zuerst Teil A.

1. `Geyser-Spigot.jar` (2.12.2 Build 1352) und `floodgate-spigot.jar` (2.2.5 Build 143) selbst nach
   `plugins/` laden - Links und SHA-256 stehen in der Tabelle oben. Keine neuere Geyser-Version nehmen:
   2.13.0 Build 1360 verweigert einen 26.3-Server ohne ViaVersion.
2. Server einmal starten und wieder stoppen.
3. In `plugins/Geyser-Spigot/config.yml` unter `java:` `auth-type: floodgate` setzen;
   `bedrock: port: 19132` und `transport: nethernet` so lassen.
4. **Zuerst alle alten Display-Dateien löschen**: in `packs/` jede `displays.mcpack` und
   `GeyserDisplayEntityPack.mcpack`, in `extensions/` jede andere `GeyserDisplayEntity*.jar` und die alte
   `block_meshes.json`. Zusammen gehören **Pack 1.2.0, block_meshes.json 1.2.0, Erweiterung
   1.0.16-zestian.3**. Dann aus der ZIP kopieren (Ordner beibehalten): `packs/displays.mcpack`,
   `extensions/GeyserDisplayEntity-1.0.16-zestian.3.jar`,
   `extensions/geyserdisplayentity/block_meshes.json`.
5. Den Bedrock-Port für **TCP und UDP** öffnen und den Server starten.
6. In der Konsole stehen `Enabled extension GeyserDisplayEntity`, `block_meshes.json: pack 1.2.0, 70 meshes` und
   `Registered 2 custom entities`.
7. Mit Bedrock beitreten, **Ressourcenpaket annehmen**, Testkampf über `/bobby admin`.

#### Falix (und ähnliche Panels)
Die Menünamen können abweichen; auf einem echten Panel nicht ausprobiert.
- **Dateien:** File Manager → `plugins` → Upload; fehlende Ordner anlegen.
- **Java:** Startup/Settings → Java 25, Software Paper 26.3.
- **Port:** Network → zweiten Port (Allocation) mit TCP und UDP anlegen und in Geysers `bedrock: port`
  eintragen. Bedrock-Spieler verbinden sich mit diesem Port.
- Neustart und `op DeinName` über die Konsolenseite.

Sieht das Bedrock-Modell kaputt aus: in `/bobby admin` **Bedrock-Testformen** anklicken und auf Java und
Bedrock vergleichen (die drei Balken müssen gleich aussehen). Notlösung: `bedrock.mode: stand-in` in
`config.yml`, dann **Konfiguration neu laden** (Bedrock sieht dann ein normales Pferd).

### Update / alte Version ersetzen
1. Server stoppen, `plugins/BobbyBoss/` sichern.
2. Alte `BobbyBoss-*.jar` löschen, neue hochladen.
3. **Bedrock:** auch `displays.mcpack`, `block_meshes.json` und die Erweiterungs-JAR aus derselben ZIP
   ersetzen.
4. Starten. Alte `config.yml` und Sprachdateien werden als `*.v<alt>.bak` aufgehoben; Kills, Arena und
   Grafikeinstellungen bleiben. `state.yml` (der Zähler) nicht löschen.

### Befehle und Admin-Menü
- `/bobby` - alle: Fortschritt, Statistik, Bestenliste, Sprache, Fortschrittsleiste.
- `/bobby admin` - Operatoren: Truhenmenü mit Testkampf, echtem Boss, Despawn, Zähler, Zurücksetzen
  (mit Nachfrage), Arena, Phasen 1-8, Angriffsauswahl, Vorschauen, Rüstung, Pferdecheck,
  Bedrock-Testformen, Neu laden, Aufräumen und Debug-Infos.
- Nur Konsole: `bobby admin reload | setkills <n> | reset confirm | despawn | givearmor <spieler> | debug`.
- Nicht-Operatoren werden abgewiesen; nur ein ausdrücklich vergebenes `bobby.admin` eines
  Rechte-Plugins erlaubt es zusätzlich. Befehlsblöcke sind immer gesperrt.

### Fehlersuche
| Problem | Lösung |
|---|---|
| Plugin lädt nicht | Paper 26.3 und Java 25? Ersten Fehler in der Konsole lesen |
| Keine Rüstung nach dem Sieg | Sie schwebt ca. 8 s nach dem Tod an der Todesstelle; nur der Gewinner kann sie nehmen (`reward.test-drops` für Testkämpfe) |
| Keine Berechtigung bei `/bobby admin` | In der Konsole `op` geben |
| Pferd zählt nicht | Es darf nicht gezähmt sein; `/bobby admin` → Pferd prüfen |
| Echter Boss wird abgelehnt | Es gibt schon einen oder er kommt gerade |
| Kein Kampf startet | Welt nicht auf Friedlich; flache offene Fläche |
| Kein Schaden | Kreativ, God-Mode, Resistenz V oder ein Schutz-Plugin |
| Lags | `visuals.quality: MEDIUM` oder `LOW`, dann neu laden |
| Bedrock: Pferd schwarz oder falsch | Alte Packs löschen (Schritt 4), neu starten; am Gerät unter Einstellungen → Speicher das alte Pack löschen |
| Bedrock findet den Server nicht | TCP **und** UDP öffnen, anderer Port als Java |
| Bedrock: "requires 26.4.1" | Geyser 2.12.2 Build 1352 verwenden |
| Bedrock: falsche oder fallende Blöcke | `block_meshes.json` fehlt oder liegt falsch |
