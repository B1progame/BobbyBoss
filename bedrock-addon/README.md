# Bedrock add-on for BobbyBoss (AGPL-3.0)

Separate from the BobbyBoss plugin; see LICENSE.

* `extension/` - unmodified source of zestian56/GeyserDisplayEntity, commit c092986
  (https://github.com/zestian56/GeyserDisplayEntity), a fork of GeyserExtensionists/GeyserDisplayEntity.
  Built here against Geyser 2.12.2. No source changes, so there is no diff.
* `tools/make_pack.py` - generates `displays.mcpack` and `block_meshes.json` for the 36 block materials
  BobbyBoss uses. They were missing from the extension's repository.

Build: `gradle -p extension build -x test` (Java 21+), then `python3 tools/make_pack.py out`.

**Not verified on a Bedrock client.** The extension loads and reads the meshes; whether the model is drawn
the right way round is unknown (see SIGNS in the generator).
