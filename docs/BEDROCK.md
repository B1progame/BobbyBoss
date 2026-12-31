# Bedrock players (Geyser) / Bedrock-Spieler (Geyser)

## Status

| | |
|---|---|
| Stand-in horse for Bedrock players | checked on Paper 26.3 with a Java test client listed as "Bedrock": entities, visibility and damage only |
| Geyser + GeyserDisplayEntity on Paper 26.3 | **not run**: the download hosts were blocked where this was built |
| Anything seen on a real Bedrock client | **not verified** |

## What a Bedrock player sees

Bedrock has no display entities, and Bobby is built from them.

* **Stand-in (default without the extension):** a large brown horse with golden armour follows Bobby
  and each elite, and gold particles mark flying objects. Attacks, damage and warnings are the same.
  The block animations are missing.
* **Displays (with the extension):** the animated block model, as far as the extension draws it.

`bedrock.mode` in `config.yml`: `auto`, `stand-in` or `displays`. `auto` picks `displays` only if
`plugins/Geyser-Spigot/extensions/geyserdisplayentity/block_meshes.json` exists. If Geyser runs on a
proxy or standalone, the plugin cannot see it: set `displays` yourself.

Bedrock players are found through Floodgate. Without Floodgate, list their names under
`bedrock.players`.

## The extension

[zestian56/GeyserDisplayEntity](https://github.com/zestian56/GeyserDisplayEntity) (branch `zestian`,
version 1.0.16-zestian.3, commit c092986), a fork of
[GeyserExtensionists/GeyserDisplayEntity](https://github.com/GeyserExtensionists/GeyserDisplayEntity).
It is **AGPL-3.0** and is not part of this plugin; you install it yourself. If you run a modified
copy on a public server, the licence requires you to offer your players its source.

What reading the source showed (it was not built or run):

* The fork draws `block_display` with block shape, textures, translation, scale, both rotations and
  interpolation, which is what Bobby's animation uses.
* It is compiled against Geyser 2.12.2 and needs Java 21 or newer.
* No network access or process execution was found in its code.
* **Missing from the repository:** `displays.mcpack` and `block_meshes.json`, which the README tells
  you to install, and the `bedrock-sync` tools that generate them. The releases page could not be
  opened here. Without these two files every block display appears as an unscaled, unrotated falling
  block and Bobby looks broken. If you cannot get both files, use `stand-in`.

## Geyser and Paper 26.3

Geyser's README (30 December 2026) lists **Java 26.4.1** for its current builds. For a Paper 26.3
server, install ViaVersion next to Geyser, or use a Geyser build made for 26.3; see
<https://geysermc.org/wiki/geyser/supported-versions/>. The fork may not load on a newer Geyser than
it was built for.

## Installation (English)

1. Back up the server.
2. Download Geyser-Spigot and Floodgate-Spigot from <https://geysermc.org/download>, and ViaVersion
   from its official page. Put them in `plugins/`.
3. Start the server once, then stop it. Open UDP port 19132 in your firewall or host panel.
4. Start and join with Bedrock. Bobby now works with the stand-in horse; nothing else is needed.
5. Optional, real animations: get the fork's jar, `displays.mcpack` and `block_meshes.json` from the
   fork's releases.
6. Put the jar in `plugins/Geyser-Spigot/extensions/`.
7. Put `displays.mcpack` in `plugins/Geyser-Spigot/packs/` (remove `GeyserDisplayEntityPack.mcpack`).
8. Put `block_meshes.json` in `plugins/Geyser-Spigot/extensions/geyserdisplayentity/`.
9. Restart. The log must show `block_meshes.json: pack <version>, <n> meshes`.
10. Bedrock players must accept the resource pack. Run a test fight with `/bobby admin test` and
    check the model. If it looks wrong, set `bedrock.mode: stand-in` and `/bobby admin reload`.

## Installation (Deutsch)

1. Server sichern.
2. Geyser-Spigot und Floodgate-Spigot von <https://geysermc.org/download> laden, ViaVersion von der
   offiziellen Seite. Alles nach `plugins/`.
3. Server einmal starten und stoppen. UDP-Port 19132 in Firewall bzw. Hoster-Panel öffnen.
4. Starten und mit Bedrock beitreten. Bobby funktioniert jetzt mit dem Ersatzpferd; mehr ist nicht
   nötig.
5. Optional, echte Animationen: die JAR des Forks, `displays.mcpack` und `block_meshes.json` aus den
   Releases des Forks laden.
6. Die JAR nach `plugins/Geyser-Spigot/extensions/`.
7. `displays.mcpack` nach `plugins/Geyser-Spigot/packs/` (`GeyserDisplayEntityPack.mcpack`
   entfernen).
8. `block_meshes.json` nach `plugins/Geyser-Spigot/extensions/geyserdisplayentity/`.
9. Neu starten. Im Log muss `block_meshes.json: pack <Version>, <Anzahl> meshes` stehen.
10. Bedrock-Spieler müssen das Ressourcenpaket annehmen. Mit `/bobby admin test` prüfen. Sieht es
    falsch aus: `bedrock.mode: stand-in` setzen und `/bobby admin reload`.

Ungetestet: Mit einem echten Bedrock-Client wurde nichts geprüft, und Geyser samt Erweiterung liefen
hier nicht.
