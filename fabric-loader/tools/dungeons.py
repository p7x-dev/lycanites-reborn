"""Generate encounter hooks for the Fabric data pack, independent of worldgen."""

UNDERWATER_DUNGEONS = {"observatory"}

# ID, soundtrack, dimension, icon, English and Russian display names.
ENCOUNTERS = [
    ("echo_vault", "sanity_distortion", "overworld", "echo_shard", "Echo Vault", "Свод эха"),
    ("observatory", "waterfall", "overworld", "heart_of_the_sea", "Drowned Observatory", "Затопленная обсерватория"),
    ("sanctuary", "the_witchery", "overworld", "lily_pad", "Marsh Sanctuary", "Болотное святилище"),
    ("foundry", "the_misery", "the_nether", "magma_cream", "Ash Foundry", "Пепельная кузница"),
    ("citadel", "nightfall", "the_end", "ender_eye", "Dusk Citadel", "Сумеречная цитадель"),
    ("ancient_city", "sanity_distortion", "overworld", "sculk_catalyst", "Sculk Below", "Скалк внизу"),
    ("kraken", "waterfall", "overworld", "heart_of_the_sea", "Kraken's Maw", "Пасть Кракена"),
]

# Number of combat floors in each encounter. Floor advancements chain in order
# so the tree records a complete run instead of a single boss kill.
FLOORS = {"echo_vault": 4, "observatory": 4, "sanctuary": 3, "foundry": 5,
          "citadel": 5, "ancient_city": 4, "kraken": 3}


def generate_dungeons(output, translations, write):
    data = output / "data/lycanitesmobs"
    functions = data / "function/dungeon"
    functions.mkdir(parents=True, exist_ok=True)
    sounds = {}

    def sound(event, path):
        sounds[event] = {"sounds": [{"name": "lycanitesmobs:music/" + path, "stream": True}]}

    def function(name, *commands):
        (functions / (name + ".mcfunction")).write_text("\n".join(commands) + "\n", encoding="utf8")

    def play(event):
        return f"execute at @s run playsound lycanitesmobs:{event} music @s ~ ~ ~ 0.75 1"

    def display(key, icon, en, ru, desc_en, desc_ru):
        prefix = "advancement.lycanitesmobs.dungeon." + key
        for lang, title, description in (("en_us", en, desc_en), ("ru_ru", ru, desc_ru)):
            translations[lang][prefix + ".title"] = title
            translations[lang][prefix + ".description"] = description
        return {"icon": {"id": "minecraft:" + icon}, "title": {"translate": prefix + ".title"},
                "description": {"translate": prefix + ".description"}}

    root = display("root", "chiseled_deepslate", "Into the Depths", "В глубины",
                   "Enter a Lycanite dungeon", "Войди в данж ликанитов")
    root.update(background="minecraft:textures/gui/advancements/backgrounds/stone.png",
                show_toast=False, announce_to_chat=False)
    manual = {"earned": {"trigger": "minecraft:impossible"}}
    write(data / "advancement/dungeon/root.json", {"display": root, "criteria": manual})
    diver = display("holy_diver", "nautilus_shell", "Holy Diver", "Holy Diver",
                    "Enter an underwater dungeon or the Kraken",
                    "Посети подводный данж или попади внутрь Кракена")
    write(data / "advancement/dungeon/holy_diver.json",
          {"parent": "lycanitesmobs:dungeon/root", "display": diver, "criteria": manual})
    enter = "advancement grant @s only lycanitesmobs:dungeon/root"
    dive = "advancement grant @s only lycanitesmobs:dungeon/holy_diver"
    function("enter_kraken", enter, dive)
    sound("dungeon.victory", "dungeon_victory")
    function("victory", "function lycanitesmobs:dungeon/stop", play("dungeon.victory"))
    for key, track, dimension, icon, en, ru in ENCOUNTERS:
        event = "dungeon." + key
        sound(event, "dungeon/" + track)
        function("enter_" + key, "function lycanitesmobs:dungeon/stop",
                 enter, *([dive] if key in UNDERWATER_DUNGEONS else []), play(event))
        panel = display(key, icon, en, ru, f"Defeat the boss of the {en}", f"Победи босса данжа «{ru}»")
        panel.update(frame="challenge", hidden=True)
        parent = "lycanitesmobs:dungeon/root"
        for floor in range(1, FLOORS[key] + 1):
            floor_key = f"{key}_floor_{floor}"
            floor_panel = display(floor_key, icon,
                                  f"{en}: Floor {floor}", f"{ru}: этаж {floor}",
                                  f"Clear floor {floor} and its mini-boss", f"Пройди этаж {floor} и победи мини-босса")
            floor_panel.update(frame="goal", hidden=True)
            write(data / f"advancement/dungeon/{floor_key}.json",
                  {"parent": parent, "display": floor_panel, "criteria": manual})
            parent = f"lycanitesmobs:dungeon/{floor_key}"
        write(data / f"advancement/dungeon/{key}.json",
              {"parent": parent, "display": panel, "criteria": manual})
        # A separate, immediately revoked trigger also plays the song on repeat victories.
        marker = "lycanitesmobs.boss." + key
        trigger = {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": {
            "nbt": '{Tags:["' + marker + '"]}', "location": {"dimension": "minecraft:" + dimension}}}}
        write(data / f"advancement/dungeon/kill_{key}.json",
              {"criteria": {"kill": trigger}, "rewards": {"function": "lycanitesmobs:dungeon/win_" + key}})
        function("win_" + key, f"advancement revoke @s only lycanitesmobs:dungeon/kill_{key}",
                 "advancement grant @s only lycanitesmobs:dungeon/root",
                 f"advancement grant @s only lycanitesmobs:dungeon/{key}", "function lycanitesmobs:dungeon/victory")
    function("stop", *(f"stopsound @s music lycanitesmobs:{event}" for event in sounds))
    write(output / "dungeon-sounds.json", sounds)
