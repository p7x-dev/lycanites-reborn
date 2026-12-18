"""Generate only Fabric resources. Legacy assets stay untouched."""
import json
import sys
from shutil import copyfile
from pathlib import Path
from legacy_mesh import convert
from egg_model import egg
from legacy_details import decorate
from dungeons import generate_dungeons

src = Path('../src/main/resources')
assets = src/'assets/lycanitesreborn'
output = Path(sys.argv[1])
target = output/'assets/lycanitesreborn'
dedicated = {'spriggan','silex','grue'}
water = set('abaia abtu ioray roa silex skylus thresher ika'.split())
air = set('aegis naxiris argus banshee cinder eechetik jengu nymph raidra reiver spectre sylph tremor wisp wraith zephyr afrit pixen geist reaper balayang epion vespid vespidqueen morock ignibus quetzodracl remobra raiko roc grell grigori'.split())
languages = {lang:json.loads((assets/f'lang/{lang}.json').read_text()) for lang in ('en_us','ru_ru')}
translations = {lang:{} for lang in languages}
catalog = []


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, separators=(',',':')),encoding='utf8')


def add(d, royal=False):
    base = d['name']
    name = base + ('_royal' if royal else '')
    custom = base in dedicated
    family = d['creatureType']
    scale = 2 if name == 'apollyon_royal' else 1
    motion = 'swim' if base == 'cephignis' else 'water' if base in water else 'air' if base in air else 'land'
    passive = bool({'animal','critter','guardian'} & set(d['groups']))
    model = name if custom else base
    if custom and not royal:
        model += '_wild'
    if name == 'spriggan_royal':
        model += '_glow'
    spirit = base in {'amalgalich', 'rahovart', 'astaroth', 'asmodeus', 'apollyon', 'ostimien', 'ignibus', 'clink', 'vorach', 'umibas', 'raidra', 'concapede', 'tpumpkyn', 'behemophet', 'belphegor', 'cherufe', 'volcan', 'cockatrice', 'quetzodracl', 'jabberwock', 'kathoga', 'ningen', 'stryder', 'herma', 'khalk', 'geken', 'aglebemu', 'wildkin', 'shambler', 'ghoul', 'cryptkeeper', 'troll', 'ettin', 'kobold', 'conba', 'arix', 'gnekk', 'bobeko', 'brucha', 'ent', 'treant', 'cinder', 'wisp', 'aegis', 'morock', 'argus', 'vapula', 'geonach', 'jengu', 'zephyr', 'reiver', 'xaphan', 'darkling', 'trite', 'geist', 'necrovore', 'naxiris', 'remobra', 'raiko', 'sutiramu', 'erepede', 'calpod', 'gorgomite', 'eyewig', 'lacedon', 'krake', 'salamander', 'wendigo', 'maug', 'dawon', 'chupacabra', 'warg', 'feradon', 'barghest', 'shade', 'wraamon', 'frostweaver', 'lycosa', 'serpix', 'crusk', 'triffid', 'uvaraptor', 'ventoraptor', 'zoataur', 'jouste', 'joustealpha', 'yale', 'aspid', 'arisaur', 'cephignis', 'skylus', 'thresher', 'ioray', 'ika', 'abaia', 'abtu', 'roa', 'spectre', 'malwrath', 'wraith', 'tremor', 'eechetik', 'sylph', 'reaper', 'banshee', 'vespid', 'vespidqueen', 'grigori', 'grell', 'balayang', 'afrit', 'epion', 'pixen', 'nymph'}
    if spirit:
        model = name + '_reborn'
    if not custom and not royal and not spirit:
        obj = 'concapedehead' if base == 'concapede' else base
        if base in {'maka', 'makaalpha', 'roc'}:
            source = Path(__file__).resolve().parents[2] / f'blockbench/{base}_3d_reborn.bbmodel'
            project = json.loads(source.read_text(encoding='utf8'))
            mesh = {key: project[key] for key in ('resolution', 'elements', 'outliner', 'animations')}
            # Blockbench reverses X rotations relative to WildModel's matrices.
            for clip in mesh['animations']:
                for track in clip['animators'].values():
                    for frame in track['keyframes']:
                        if frame['channel'] == 'rotation':
                            point = frame['data_points'][0]
                            point['x'] = -float(point['x'])
        else:
            mesh = convert(assets/'modelparts/entity', obj)
        if base == 'morock':
            decorate(mesh, base)
            # WildMesh renders triangles and quads. Split the pentagonal caps.
            for element in mesh['elements']:
                faces = element['faces']
                for key, face in list(faces.items()):
                    ids = face['vertices']
                    if len(ids) <= 4:
                        continue
                    del faces[key]
                    for i in range(1, len(ids)-1):
                        tri = [ids[0], ids[i], ids[i+1]]
                        faces[f'{key}_tri{i}'] = dict(face, vertices=tri, uv={v:face['uv'][v] for v in tri})
        write(target/f'creature_meshes/{base}.json', mesh)
    if not custom and not spirit:
        assert (assets/f'textures/entity/{name}.png').is_file(), name
    if not custom or royal:
        catalog.append(dict(name=name, model=model, custom=custom or spirit, motion=motion, passive=passive,
                            width=d['width']*scale, height=d['height']*scale,
                            health=d['health'], armor=d['armor'], speed=d['speed']/100, damage=d['damage'],
                            shell=int(d['eggBackColor'][1:],16), spots=0xE9BA54 if royal else int(d['eggForeColor'][1:],16)))
    write(target/f'models/item/{name}_spawn_egg.json', egg(name, family, royal))
    for lang, texts in languages.items():
        key = 'entity.lycanitesreborn.'+base
        title = texts.get(key, {'tpumpkyn':'Тыквень','necrovore':'Некровор'}.get(base))
        assert title, base
        if royal:
            title = 'Royal '+title if lang=='en_us' else title+' (королевский)'
        translations[lang]['entity.lycanitesreborn.'+name] = title
        translations[lang]['item.lycanitesreborn.'+name+'_spawn_egg'] = (title+' Spawn Egg' if lang=='en_us' else 'Яйцо призыва — '+title)


for source in sorted((src/'common/lycanitesreborn/creatures').glob('*.json')):
    definition = json.loads(source.read_text())
    if definition.get('dummy') or definition['name']=='concapedesegment' or not definition['enabled']:
        continue
    add(definition)
    if definition['name'] == 'darkling':
        catalog.append(dict(catalog[-1], name='void_darkling', model='void_darkling',
                            custom=True, shell=0x19142B, spots=0xDC82FF))
        write(target/'models/item/void_darkling_spawn_egg.json', egg('void_darkling', definition['creatureType']))
        for lang, title in [('en_us', 'Void Darkling'), ('ru_ru', 'Дарклинг Пустоты')]:
            translations[lang]['entity.lycanitesreborn.void_darkling'] = title
            translations[lang]['item.lycanitesreborn.void_darkling_spawn_egg'] = (
                title + ' Spawn Egg' if lang == 'en_us' else 'Яйцо призыва — ' + title)
    if definition['name'] in dedicated | {'apollyon'}:
        add(definition, True)
catalog.append(dict(name='void_aegis', model='void_aegis', custom=True, motion='air', passive=False,
                    width=1.35, height=1.9, health=40, armor=8, speed=.32, damage=6,
                    shell=0x29184c, spots=0xca78ff))
write(target/'models/item/void_aegis_spawn_egg.json', egg('void_aegis', 'elemental'))
for lang,title in [('en_us','Void Aegis'), ('ru_ru','Эгида Пустоты')]:
    translations[lang]['entity.lycanitesreborn.void_aegis'] = title
    translations[lang]['item.lycanitesreborn.void_aegis_spawn_egg'] = title+' Spawn Egg' if lang=='en_us' else 'Яйцо призыва — '+title
catalog.append(dict(name='void_morock', model='void_morock', custom=True, motion='air', passive=False,
                    width=2.8, height=1.8, health=40, armor=10, speed=.32, damage=8,
                    shell=0x171128, spots=0xb44aff))
write(target/'models/item/void_morock_spawn_egg.json', egg('void_morock', 'dragon'))
for lang,title in [('en_us','Void Morock'), ('ru_ru','Морок Пустоты')]:
    translations[lang]['entity.lycanitesreborn.void_morock'] = title
    translations[lang]['item.lycanitesreborn.void_morock_spawn_egg'] = title+' Spawn Egg' if lang=='en_us' else 'Яйцо призыва — '+title
for name, title, ru, family, motion, w, h, hp, shell, spots in [
    ('lava_jengu','Lava Jengu','Лавовый дженгу','elemental','air',.8,1.6,30,0x352e37,0xff861a),
    ('void_vapula','Void Vapula','Вапула Пустоты','elemental','air',.8,1.6,36,0x31234a,0xc666ff),
    ('nether_spriggan','Nether Spriggan','Адский спригган','elemental','hover',1,2.4,32,0x561529,0xff9632),
    ('magma_silex','Magma Silex','Магмовый сайлекс','aquatic','swim',.85,.65,14,0x25212b,0xff6812)]:
    catalog.append(dict(name=name, model=name, custom=True, motion=motion, passive=name in {"nether_spriggan", "magma_silex"}, width=w, height=h,
                        health=hp, armor=4, speed=.26, damage=5, shell=shell, spots=spots))
    write(target/f'models/item/{name}_spawn_egg.json', egg(name, family))
    for lang,label in [('en_us',title),('ru_ru',ru)]:
        translations[lang]['entity.lycanitesreborn.'+name] = label
        translations[lang]['item.lycanitesreborn.'+name+'_spawn_egg'] = label+' Spawn Egg' if lang=='en_us' else 'Яйцо призыва — '+label
# Derive default hostility from the original definitions. Packs can override this tag.
hostile = set()
for source in (src/'common/lycanitesreborn/creatures').glob('*.json'):
    original = json.loads(source.read_text())
    if original.get('peaceful') is False:
        hostile.add(original['name'])
hunters = [c['name'] for c in catalog if not c['passive'] and
           (c['name'].removesuffix('_royal') in hostile or c['name'] in
            {'void_darkling', 'void_morock', 'void_vapula', 'lava_jengu'})]
write(output/'data/lycanitesreborn/tags/entity_type/hunts_players.json',
      dict(replace=False, values=['lycanitesreborn:'+n for n in sorted(set(hunters) | {'grue', 'chupacabra'})]))
write(output/'lycanites-creatures.json',catalog)
# Keep the Fabric bestiary index generated from the same authoritative catalog.
# New creatures and regional variants therefore cannot be registered without
# also receiving a bestiary entry.
original_by_name = {}
for source in (src/'common/lycanitesreborn/creatures').glob('*.json'):
    original_by_name[json.loads(source.read_text())['name']] = json.loads(source.read_text())
entries = []
added_lore = {
    'void_darkling': ('aberration', 'A shadow-born hunter drawn to the End cities.', 'Охотник из тени, которого притягивают города Края.', 'It stalks isolated targets and retreats into darkness.', 'Выслеживает отставших и скрывается во тьме.'),
    'void_aegis': ('golem', 'A living shield sworn to guard End city ruins.', 'Живой щит, поклявшийся охранять руины городов Края.', 'It blocks direct approaches and punishes careless attackers.', 'Преграждает путь и наказывает за беспечную атаку.'),
    'void_morock': ('dragon', 'A void-touched dragon that circles the outer islands.', 'Дракон, отмеченный Пустотой и кружащий над дальними островами.', 'It dives from above and controls open ground.', 'Налетает сверху и держит под контролем открытое пространство.'),
    'void_vapula': ('elemental', 'An unstable elemental echo that haunts End gateways.', 'Неустойчивое стихийное эхо, обитающее у врат Края.', 'It attacks from a distance before vanishing from sight.', 'Атакует издалека и внезапно исчезает.'),
    'lava_jengu': ('elemental', 'A molten spirit that rises from Nether lava.', 'Расплавленный дух, поднимающийся из лавы Незера.', 'Its heat makes the lava shore dangerous.', 'Его жар делает берег лавового озера опасным.'),
    'nether_spriggan': ('plant', 'A root-bound guardian grown in crimson and warped forests.', 'Корневой страж, выросший в багровых и искажённых лесах.', 'It traps intruders and draws strength from Nether heat.', 'Опутывает чужаков корнями и крепнет от жара Незера.'),
    'magma_silex': ('aquatic', 'A mineral-backed swimmer adapted to Nether lava.', 'Покрытый минералами пловец, приспособившийся к лаве Незера.', 'It darts through lava channels and guards their edges.', 'Скользит по лавовым каналам и охраняет их берега.')
}
for creature in catalog:
    name = creature['name']
    base = name.removesuffix('_royal')
    original = original_by_name.get(name, original_by_name.get(base, {}))
    prefix = 'entity.lycanitesreborn.' + name
    fallback = 'entity.lycanitesreborn.' + base
    extra=added_lore.get(name, added_lore.get(base))
    entries.append({
        'id': name,
        'displayName': translations['en_us'].get(prefix, languages['en_us'].get(prefix, languages['en_us'].get(fallback, name))),
        'displayNameRu': translations['ru_ru'].get(prefix, languages['ru_ru'].get(prefix, languages['ru_ru'].get(fallback, name))),
        'family': original.get('creatureType', extra[0] if extra else 'unknown'),
        'groups': original.get('groups', []),
        'description': languages['en_us'].get(prefix + '.description', languages['en_us'].get(fallback + '.description', extra[1] if extra else '')),
        'descriptionRu': languages['ru_ru'].get(prefix + '.description', languages['ru_ru'].get(fallback + '.description', extra[2] if extra else '')),
        'habitat': languages['en_us'].get(prefix + '.habitat', languages['en_us'].get(fallback + '.habitat', '')),
        'habitatRu': languages['ru_ru'].get(prefix + '.habitat', languages['ru_ru'].get(fallback + '.habitat', '')),
        'combat': languages['en_us'].get(prefix + '.combat', languages['en_us'].get(fallback + '.combat', extra[3] if extra else '')),
        'combatRu': languages['ru_ru'].get(prefix + '.combat', languages['ru_ru'].get(fallback + '.combat', extra[4] if extra else '')),
        'model': creature['model'],
        'motion': creature['motion'],
        'health': creature['health'],
        'damage': creature['damage'],
        'spawnEgg': 'lycanitesreborn:' + name + '_spawn_egg'
    })
entries.extend([
    {'id':'kraken','displayName':'The Kraken','displayNameRu':'Кракен','family':'aquatic','groups':['boss'],
     'description':'A colossal sea creature whose maw opens into a hostile inner world.',
     'descriptionRu':'Колоссальное морское существо, пасть которого ведёт во враждебный внутренний мир.',
     'habitat':'Appears over open water during a storm.','habitatRu':'Появляется на открытой воде во время грозы.',
     'combat':'Enter through the swirling maw and find the Heart inside.','combatRu':'Войди через водоворот в пасти и найди Сердце внутри.',
     'model':'kraken_reborn','motion':'water','health':0,'damage':0,'spawnEgg':None},
    {'id':'kraken_heart','displayName':'Kraken Heart','displayNameRu':'Сердце Кракена','family':'boss','groups':['boss'],
     'description':'The living heart at the end of the Kraken dungeon. Its defeat ends the encounter.',
     'descriptionRu':'Живое Сердце в конце данжа Кракена. Его гибель завершает встречу.',
     'habitat':'Inside the Kraken, disguised as a chest in the final chamber.',
     'habitatRu':'Внутри Кракена, замаскировано под сундук в финальном зале.',
     'combat':'The Kraken itself can be struck, but only destroying the Heart wins the fight.',
     'combatRu':'По самому Кракену можно наносить удары, но победу приносит только уничтожение Сердца.',
     'model':'kraken_heart_reborn','motion':'stationary','health':320,'damage':9,'spawnEgg':None}
])
write(output/'data/lycanitesreborn/bestiary/entries.json', {'entries': entries})
generate_dungeons(output, translations, write)
write(output/'lycanites-translations.json',translations)

# Package the exact same projects selected by the renderer, including standalone mobs.
projects = Path(__file__).resolve().parents[2] / 'blockbench'
wild = target / 'models/wild'
wild.mkdir(parents=True, exist_ok=True)
models = {row['model'] for row in catalog if row['custom']}
models.update(name + '_wild' for name in dedicated)
models.update({"kraken_reborn", "kraken_heart_reborn"})
for model in sorted(models):
    filename = model + '.bbmodel'
    copyfile(projects / filename, wild / filename)
