#!/usr/bin/env python3
# Generates displays.mcpack and block_meshes.json for the block materials BobbyBoss uses.
# AGPL-3.0, like the GeyserDisplayEntity extension it feeds. No Mojang textures are copied: the pack
# points at textures every Bedrock client already has.
# Positions, scale and textures were seen working on a real Bedrock client with 1.0.0; its rotations were
# mirrored on two axes. The signs below reproduce that defect in simulation with the old values and match
# Java with these (BobbyBoss, BedrockMathTest). Gliding, lighting and glass are not verified on a client.
import json, sys, uuid, zipfile, pathlib

# rotation and position signs from Java space to Bedrock model space
# A Bedrock model file is mirrored in z against the world, and animation rotations [a, b, c] turn the
# world by Rx(a), Ry(-b), Rz(-c).
SIGNS = {"rx": 1, "ry": -1, "rz": -1, "px": 1, "py": 1, "pz": -1, "yaw": 1, "pitch": 1}

VERSION = [1, 2, 0]
# glide from the shown transform to each new one over the time Java gives its own interpolation (geyser:bd),
# at constant speed; False snaps
SMOOTH = True
# the client's own lighting is taken from the block the entity is in and turned the model black there;
# Java draws these parts fully bright, so Bedrock must not light them either
UNLIT = True
BLOCKS = {
    "gold_block": "gold_block", "raw_gold_block": "raw_gold_block", "black_concrete": "concrete_black",
    "purple_concrete": "concrete_purple", "white_concrete": "concrete_white", "brown_concrete": "concrete_brown",
    "light_gray_concrete": "concrete_silver", "black_terracotta": "hardened_clay_stained_black",
    "black_wool": "wool_colored_black", "brown_wool": "wool_colored_brown", "yellow_wool": "wool_colored_yellow",
    "dark_oak_planks": "planks_big_oak", "netherite_block": "netherite_block", "sea_lantern": "sea_lantern",
    "amethyst_block": "amethyst_block", "anvil": "anvil_base", "basalt": "basalt_side", "blackstone": "blackstone",
    "cobbled_deepslate": "deepslate/cobbled_deepslate", "cobblestone": "cobblestone",
    "crying_obsidian": "crying_obsidian", "deepslate": "deepslate/deepslate", "dirt": "dirt",
    "dripstone_block": "dripstone_block", "gilded_blackstone": "gilded_blackstone", "hay_block": "hay_block_side",
    "honeycomb_block": "honeycomb", "light_blue_stained_glass": "glass_light_blue", "magma_block": "magma",
    "purple_stained_glass": "glass_purple", "purpur_block": "purpur_block", "redstone_block": "redstone_block",
    "shroomlight": "shroomlight", "waxed_copper_block": "copper_block", "white_stained_glass": "glass_white",
    "yellow_stained_glass": "glass_yellow",
    # the ground his shock waves lift: without a mesh each of these arrives as a falling block
    "grass_block": "grass_carried", "stone": "stone", "sand": "sand", "red_sand": "red_sand", "gravel": "gravel",
    "andesite": "stone_andesite", "diorite": "stone_diorite", "granite": "stone_granite", "tuff": "tuff",
    "netherrack": "netherrack", "end_stone": "end_stone", "snow_block": "snow", "moss_block": "moss_block",
    "podzol": "dirt_podzol_side", "coarse_dirt": "coarse_dirt", "rooted_dirt": "dirt_with_roots", "mud": "mud",
    "clay": "clay", "sandstone": "sandstone_normal", "red_sandstone": "red_sandstone_normal",
    "terracotta": "hardened_clay", "oak_planks": "planks_oak", "spruce_planks": "planks_spruce",
    "stone_bricks": "stonebrick", "bricks": "brick", "obsidian": "obsidian", "bedrock": "bedrock",
    "mycelium": "mycelium_side", "soul_sand": "soul_sand", "soul_soil": "soul_soil", "ice": "ice",
    "packed_ice": "ice_packed", "calcite": "calcite", "smooth_stone": "stone_slab_top",
}

def prop(name):
    return f"q.property('geyser:{name}')"

def smooth(name, angle=False):
    return f"v.{name}" if SMOOTH else prop(name)

def follow(name, kind):
    q, x, start = prop(name), f"v.{name}", f"v.{name}_from"
    lines = [f"{start} = v.fresh ? {x} : {start};"]
    if kind == "angle":
        lines.append(f"{x} = {start} + math.min_angle({q} - {start}) * v.a;")
    elif kind == "position":  # a large step is a re-anchored model, not a movement
        lines.append(f"{x} = math.abs({q} - {start}) > 1.5 ? {q} : math.lerp({start}, {q}, v.a);")
    else:
        lines.append(f"{x} = math.lerp({start}, {q}, v.a);")
    return lines

CHANNELS = ([("bt_" + a, "position") for a in "xyz"] + [("bs_" + a, "scale") for a in "xyz"]
            + [(n + a, "angle") for n in ("bl_", "br_") for a in "xyz"] + [("byaw", "angle"), ("bpitch", "angle")])

def signed(key, expr):
    return expr if SIGNS[key] > 0 else f"-{expr}"

def main(out):
    out = pathlib.Path(out)
    out.mkdir(parents=True, exist_ok=True)
    names = list(BLOCKS)
    meshes = {"format_version": 1, "minecraft_version": "26.3", "pack_version": VERSION, "mesh_count": len(names),
              "blocks": {f"minecraft:{n}": {"variants": {"": {"mesh": i + 1}}} for i, n in enumerate(names)}}
    (out / "block_meshes.json").write_text(json.dumps(meshes, indent=1))

    chain = ["yaw", "pitch", "move", "lx", "ly", "lz", "size", "rx", "ry", "rz"]
    bones = [{"name": b, "pivot": [0, 0, 0], **({"parent": chain[i - 1]} if i else {})} for i, b in enumerate(chain)]
    face = {"uv": [0, 0], "uv_size": [16, 16]}
    bones.append({"name": "cube", "parent": "rz", "pivot": [0, 0, 0], "cubes": [{
        # one block: Java x 0..1, y 0..1, z 0..1 from the entity position
        "origin": [0, 0, -16], "size": [16, 16, 16],
        "uv": {f: face for f in ("north", "south", "east", "west", "up", "down")}}]})
    geometry = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {
        "identifier": "geometry.bobby.cube", "texture_width": 16, "texture_height": 16,
        "visible_bounds_width": 16, "visible_bounds_height": 16, "visible_bounds_offset": [0, 2, 0]},
        "bones": bones}]}

    anim = {
        "yaw": {"rotation": [0, signed("yaw", smooth("byaw")), 0]},
        "pitch": {"rotation": [signed("pitch", smooth("bpitch")), 0, 0]},
        "move": {"position": [f"{signed(k, smooth(p))} * 16" for k, p in (("px", "bt_x"), ("py", "bt_y"), ("pz", "bt_z"))]},
        "lx": {"rotation": [signed("rx", smooth("bl_x")), 0, 0]},
        "ly": {"rotation": [0, signed("ry", smooth("bl_y")), 0]},
        "lz": {"rotation": [0, 0, signed("rz", smooth("bl_z"))]},
        "size": {"scale": [smooth("bs_x"), smooth("bs_y"), smooth("bs_z")]},
        "rx": {"rotation": [signed("rx", smooth("br_x")), 0, 0]},
        "ry": {"rotation": [0, signed("ry", smooth("br_y")), 0]},
        "rz": {"rotation": [0, 0, signed("rz", smooth("br_z"))]},
    }
    animation = {"format_version": "1.8.0", "animations": {"animation.bobby.display": {"loop": True, "bones": anim}}}

    textures = {"default": f"textures/blocks/{BLOCKS[names[0]]}"}
    for i, n in enumerate(names):
        textures[f"m{i + 1}"] = f"textures/blocks/{BLOCKS[n]}"
    entity = {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": "geyser:block_display", "materials": {"default": "entity_alphatest", "glass": "entity_alphablend"},
        "textures": textures, "geometry": {"default": "geometry.bobby.cube"},
        "animations": {"display": "animation.bobby.display"}, "scripts": {"animate": ["display"], **({
            "initialize": [f"v.{n}{end} = 0;" for n, _ in CHANNELS for end in ("", "_from")]
                          + ["v.ready = 0;", "v.seen = -1;", "v.t = 0;"],
            "pre_animation": [
                f"v.fresh = v.seen == {prop('bn')} ? 0 : 1;",
                f"v.seen = {prop('bn')};",
                "v.t = v.fresh ? q.delta_time : v.t + q.delta_time;",
                # the first picture snaps; 1.15 covers the jitter between updates so it never stops and goes
                f"v.a = v.ready && {prop('bd')} > 0 ? math.min(1, v.t / ({prop('bd')} * 1.15)) : 1;"]
                + [line for n, kind in CHANNELS for line in follow(n, kind)] + ["v.ready = 1;"]} if SMOOTH else {})},
        "render_controllers": ["controller.render.bobby_display"]}}}
    glass = [n for n in names if "glass" in n]
    controller = {"format_version": "1.8.0", "render_controllers": {"controller.render.bobby_display": {
        **({"ignore_lighting": True} if UNLIT else {}),
        "arrays": {"materials": {"Array.look": ["Material.default"]
                                 + ["Material.glass" if n in glass else "Material.default" for n in names]}, "textures": {"Array.mesh": ["Texture.default"] + [f"Texture.m{i + 1}" for i in range(len(names))]}},
        "geometry": "Geometry.default", "materials": [{"*": f"Array.look[{prop('bm')}]"}],
        "textures": [f"Array.mesh[{prop('bm')}]"],
        "part_visibility": [{"cube": f"{prop('bm')} > 0"}]}}}
    ns = uuid.UUID("6b1c3a52-9a0e-4d5f-8c0a-7b0b9d1b5e10")
    manifest = {"format_version": 2, "header": {"name": "BobbyBoss displays", "description": "Block displays for BobbyBoss",
        "uuid": str(uuid.uuid5(ns, "header")), "version": VERSION, "min_engine_version": [1, 21, 0]},
        "modules": [{"type": "resources", "uuid": str(uuid.uuid5(ns, "module")), "version": VERSION}]}

    with zipfile.ZipFile(out / "displays.mcpack", "w", zipfile.ZIP_DEFLATED) as z:
        for path, data in (("manifest.json", manifest), ("entity/block_display.entity.json", entity),
                           ("models/entity/block_display.geo.json", geometry),
                           ("animations/block_display.animation.json", animation),
                           ("render_controllers/block_display.render_controllers.json", controller)):
            z.writestr(path, json.dumps(data, indent=1))
    print(f"{len(names)} block materials -> {out}")

if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "out")
