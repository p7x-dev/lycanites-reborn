"""Run with python3 src/test/verify_wild.py after gradle build."""
from pathlib import Path
import json
from math import isclose
from io import BytesIO
from zipfile import ZipFile

root = Path(__file__).resolve().parents[2]
jars = [f for f in (root / "build/libs").glob("*.jar") if not f.name.endswith("-sources.jar")]
jar = max(jars, key=lambda f: f.stat().st_size)
assets = "assets/lycanitesreborn/"
data = "data/lycanitesreborn/"


def walk(group):
    yield group
    for child in group["children"]:
        if isinstance(child, dict):
            yield from walk(child)


with ZipFile(jar) as archive:
    def read(path):
        return json.loads(archive.read(path))

    with ZipFile(BytesIO(archive.read(assets + "shaders/lycanitary.zip"))) as shaderpack:
        shader_files = set(shaderpack.namelist())
        assert {"shaders/dimension.properties", "shaders/final.fsh", "shaders/end/final.fsh",
                "shaders/nether/final.fsh", "shaders/kraken/final.fsh"} <= shader_files

    items = {"summoning_staff", "elemental_staff", "soul_incubator", "acid", "ooze", "poison", "moglava"}
    for mob, motion in zip(("spriggan", "grue", "silex"), ("hover", "lurk", "swim")):
        items.add(mob + "_spawn_egg")
        model = read(assets + f"models/wild/{mob}_wild.bbmodel")
        assert archive.read(assets + f"textures/entity/{mob}_wild.png").startswith(b"\x89PNG")
        source = root.parent / "blockbench" / f"{mob}_wild.bbmodel"
        assert model == json.loads(source.read_text())
        groups = list(walk(model["outliner"][0]))
        ids = {g["uuid"] for g in groups}
        meshes = {c for g in groups for c in g["children"] if isinstance(c, str)}
        assert meshes == {m["uuid"] for m in model["elements"]}
        for mesh in model["elements"]:
            for face in mesh["faces"].values():
                assert len(face["vertices"]) in (3, 4)
                assert set(face["vertices"]) <= mesh["vertices"].keys() & face["uv"].keys()
        clips = {a["name"].split(".")[-1] for a in model["animations"]}
        assert {"idle", "attack", "emerge", "hurt", motion} <= clips
        prefixes = {"spriggan": ("Rootlet", "Claw", "Antler", "Twig", "Frond"),
                    "grue": ("Finger", "Horn"), "silex": ("Fin", "Tail")}[mob]
        for clip in model["animations"]:
            for prefix in prefixes:
                moving = [g for g in groups if g["name"].startswith(prefix)]
                assert moving, prefix
                for group in moving:
                    frames = clip["animators"][group["uuid"]]["keyframes"]
                    assert len({str(frame["data_points"]) for frame in frames}) > 1, group["name"]
            assert clip["animators"].keys() <= ids
        assert read(data + f"loot_table/entities/{mob}.json")["pools"]
    diver = read(data + "advancement/dungeon/holy_diver.json")
    assert diver["parent"] == "lycanitesreborn:dungeon/root"
    for entry in ("observatory", "kraken", "sanctuary", "echo_vault", "foundry", "citadel"):
        commands = archive.read(data + f"function/dungeon/enter_{entry}.mcfunction").decode().splitlines()
        assert ("advancement grant @s only lycanitesreborn:dungeon/holy_diver" in commands) == (
            entry in {"observatory", "kraken"}
        )
    for boss in ("kraken", "kraken_heart"):
        filename = f"{boss}_reborn.bbmodel"
        mesh = read(assets + "models/wild/" + filename)
        assert mesh == json.loads((root.parent / "blockbench" / filename).read_text())
        assert archive.read(assets + f"textures/entity/{boss}_reborn.png").startswith(b"\x89PNG")
        groups = list(walk(mesh["outliner"][0]))
        if boss == "kraken":
            assert sum(g["name"].startswith("Arm ") for g in groups) == 56
            assert any(g["name"] == "Vortex" for g in groups)
        assert {a["name"].split(".")[-1] for a in mesh["animations"]} >= {"idle","emerge","attack","hurt","swim"}
        for clip in mesh["animations"]:
            assert set(clip["animators"]) == {g["uuid"] for g in groups}
    assert read(data+"dimension/kraken_interior.json")["type"] == "lycanitesreborn:kraken_interior"
    assert read(data+"dimension_type/kraken_interior.json")["height"] >= 80
    for goal, parent in (("to_die_for","holy_diver"), ("one_step_closer","to_die_for"),
                         ("unholy_confessions","holy_diver")):
        advancement = read(data + f"advancement/dungeon/{goal}.json")
        assert advancement["parent"] == "lycanitesreborn:dungeon/" + parent
        assert "earned" in advancement["criteria"]
    catalog = read("lycanites-creatures.json")
    names = {row["name"] for row in catalog}
    bestiary = read(data + "bestiary/entries.json")["entries"]
    bestiary_by_id = {entry["id"]: entry for entry in bestiary}
    assert set(bestiary_by_id) == names | {"kraken", "kraken_heart"}
    assert all(entry["displayName"] and entry["displayNameRu"]
               and entry["description"] and entry["descriptionRu"] for entry in bestiary)
    variants = {"void_darkling", "void_aegis", "void_morock", "void_vapula",
                "lava_jengu", "nether_spriggan", "magma_silex"}
    assert variants <= names, variants - names
    assert len(names) == len(catalog) == 121 + len(variants)
    assert {name for name in names if name.endswith("_royal")} == {
        "apollyon_royal", "silex_royal", "grue_royal", "spriggan_royal"
    }
    for row in catalog:
        name, model = row["name"], row["model"]
        if name in {"amalgalich", "rahovart", "astaroth", "asmodeus", "apollyon", "apollyon_royal", "ostimien", "ignibus", "clink", "vorach", "umibas", "raidra", "concapede", "tpumpkyn", "behemophet", "belphegor", "ent", "treant", "bobeko", "brucha", "arix", "gnekk", "kobold", "conba", "troll", "ettin", "ghoul", "cryptkeeper", "wildkin", "shambler", "geken", "aglebemu", "herma", "khalk", "ningen", "stryder", "jabberwock", "kathoga", "cockatrice", "quetzodracl", "cherufe", "volcan"}:
            assert row["custom"] and model == name + "_reborn"
            project = read(assets + f"models/wild/{model}.bbmodel")
            clips = {a["name"]: a for a in project["animations"]}
            bones = {g["uuid"] for g in walk(project["outliner"][0])}
            if name in {"khalk", "cherufe", "volcan"}:
                flames = [g for g in walk(project["outliner"][0]) if g["name"].startswith("Flame")]
                assert len(flames) == (50 if name == "khalk" else 30)
                elements = {e["uuid"]: e for e in project["elements"]}
                groups = list(walk(project["outliner"][0]))
                wisps = [g for g in groups if g["name"].startswith("Wisp")]
                sparks = [g for g in groups if g["name"].startswith("Cinder fleck")]
                assert len(wisps) == len(flames) and len(sparks) == (len(flames) + 2) // 3
                for flame in flames + wisps + sparks:
                    assert flame["children"]
                    for child in flame["children"]:
                        faces = elements[child]["faces"]
                        assert faces and all(f["texture"] == 1 for f in faces.values())
                    for clip in clips.values():
                        frames = clip["animators"][flame["uuid"]]["keyframes"]
                        motion = ("position", "y") if flame in sparks else ("rotation", "z")
                        for channel, axis in (("scale", "y"), motion):
                            values = {f["data_points"][0][axis] for f in frames if f["channel"] == channel}
                            assert len(values) > 1, (clip["name"], flame["name"], channel)
            actions = ["idle", "walk", "attack", "hurt", "emerge"]
            if name in {"geken", "aglebemu"}:
                actions.append("jump")
            if name in {"ignibus", "raidra", "cockatrice", "quetzodracl"}:
                actions.append("fly")
            if name in {"ningen", "stryder"}:
                actions.extend(("swim", "drift"))
            for action in actions:
                clip = clips[f"{name}.{action}"]
                assert clip["length"] > 0 and clip["animators"].keys() == bones, clip["name"]
                if action in ("idle", "walk", "jump", "swim", "drift", "fly"):
                    assert clip["loop"] == "loop", clip["name"]
                    for track in clip["animators"].values():
                        frames = track["keyframes"]
                        assert frames, track["name"]
                        for channel in {f["channel"] for f in frames}:
                            keys = [f for f in frames if f["channel"] == channel]
                            context = (clip["name"], track["name"], channel)
                            assert keys[0]["time"] == 0 and isclose(keys[-1]["time"], clip["length"]), context
                            if channel == "rotation":
                                start, end = (keys[i]["data_points"][0] for i in (0, -1))
                                for axis in "xyz":
                                    assert (end[axis] - start[axis]) % 360 == 0, context
                            else:
                                assert keys[0]["data_points"] == keys[-1]["data_points"], context
        items.add(name + "_spawn_egg")
        if row["custom"]:
            mesh = read(assets + f"models/wild/{model}.bbmodel")
            assert mesh == json.loads((root.parent / "blockbench" / (model + ".bbmodel")).read_text())
        else:
            mesh = read(assets + f"creature_meshes/{model}.json")
        texture = model if row["custom"] else name
        assert archive.read(assets + f"textures/entity/{texture}.png").startswith(b"\x89PNG")
        attached = {c for g in walk(mesh["outliner"][0]) for c in g["children"] if isinstance(c, str)}
        assert attached and attached == {e["uuid"] for e in mesh["elements"]}, name
    items.update(d["name"] for d in read("lycanites-foods.json"))
    for item in items:
        item_model = read(assets + f"models/item/{item}.json")
        if item.endswith("_spawn_egg"):
            assert item_model["elements"]
            assert ("gold" in str(item_model["elements"])) == item.endswith("_royal_spawn_egg")
    for lang in ("en_us", "ru_ru"):
        texts = read(assets + f"lang/{lang}.json")
        for item in items:
            assert any(f"{kind}.lycanitesreborn.{item}" in texts for kind in ("item", "block")), item
    recipes = [p for p in archive.namelist() if p.startswith(data+"recipe/") and p.endswith(".json")]
    for path in recipes:
        recipe = read(path)
        namespace, result = recipe["result"]["id"].split(":", 1)
        assert namespace == "minecraft" or namespace == "lycanitesreborn" and result in items, path
        assert all(isinstance(v, (dict, list)) for v in recipe.get("key", {}).values()), path
    for fluid in ("acid", "moglava", "ooze", "poison"):
        values = read(data + f"tags/worldgen/placed_feature/{fluid}_pools.json")["values"]
        assert f"lycanitesreborn:{fluid}_lake" in values
        assert {"id": f"lycanitesreborn:{fluid}_spring", "required": False} in values
    print(f"Checked {len(catalog)+3} creatures, {len(items)} items and {len(recipes)} recipes in {jar.name}")
