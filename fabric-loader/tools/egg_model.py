"""Species emblems and silhouettes for the two SpawnEggItem tint layers."""

# Each row is a five-bit relief, read from top to bottom.
MARKS = {
    'eye': (0, 14, 21, 14, 0),
    'fang': (31, 17, 17, 10, 0),
    'gem': (4, 10, 17, 10, 4),
    'flame': (4, 6, 21, 17, 14),
    'cross': (4, 4, 31, 4, 4),
    'wing': (17, 27, 14, 4, 0),
    'claw': (21, 21, 21, 10, 0),
    'skull': (14, 31, 21, 14, 10),
    'wave': (0, 9, 21, 18, 0),
    'bolt': (6, 12, 31, 6, 12),
    'leaf': (1, 15, 19, 14, 16),
    'ring': (14, 17, 17, 17, 14),
    'star': (21, 14, 31, 14, 21),
    'peak': (4, 10, 17, 4, 10),
    'mask': (17, 14, 21, 10, 4),
    'spiral': (31, 17, 23, 16, 15),
    'horn': (17, 17, 27, 14, 4),
    'tear': (4, 4, 10, 17, 14),
    'split': (4, 21, 21, 21, 4),
    'root': (4, 14, 4, 14, 21),
    'moon': (14, 24, 16, 24, 14),
}
SPECIES = {
    'eye': 'argus abaia pixen geist malwrath grell eyewig remobra lycosa',
    'fang': 'grue abtu gnekk ghoul vorach thresher chupacabra darkling morock trite',
    'gem': 'vapula silex clink asmodeus calpod zoataur',
    'flame': 'cinder cephignis afrit salamander rahovart cherufe ignibus',
    'cross': 'aegis cryptkeeper grigori jouste',
    'wing': 'sylph ioray balayang vespid quetzodracl roc',
    'claw': 'tremor lacedon arix geken barghest erepede sutiramu ventoraptor',
    'skull': 'wraith amalgalich apollyon astaroth',
    'wave': 'jengu roa ningen naxiris ika',
    'bolt': 'zephyr feradon raiko',
    'leaf': 'nymph arisaur ent bobeko',
    'ring': 'wisp skylus aglebemu krake conba gorgomite crusk',
    'star': 'reiver frostweaver serpix',
    'peak': 'geonach stryder khalk maug troll',
    'mask': 'banshee reaper belphegor shade kobold ostimien tpumpkyn',
    'spiral': 'raidra herma necrovore jabberwock concapede umibas',
    'horn': 'volcan wendigo behemophet yale maka joustealpha cockatrice treant ettin',
    'tear': 'xaphan aspid wraamon triffid',
    'split': 'eechetik kathoga dawon vespidqueen uvaraptor',
    'root': 'spriggan brucha shambler wildkin',
    'moon': 'spectre epion',
}
EMBLEM = {name: key for key, names in SPECIES.items() for name in names.split()}
EMBLEM.update(makaalpha='horn', warg='mask')


def egg(name, family, royal=False):
    elements = []
    void = name.startswith('void_')
    nether = name in {'lava_jengu', 'nether_spriggan', 'magma_silex'}
    base = name.removesuffix('_royal')
    if void or nether:
        base = base.split('_', 1)[1]

    def box(x, y, z, w, h, depth, tint=0):
        face = dict(texture='#shell', uv=[0,0,16,16], tintindex=tint) if tint >= 0 else dict(texture='#gold')
        elements.append({'from':[x-w/2,y,z-depth/2], 'to':[x+w/2,y+h,z+depth/2],
                         'faces':{side:face for side in ('up','down','east','west','south','north')}})

    for y, h, width in [(1,1,6),(2,2,9),(4,5,11),(9,2,9),(11,2,7),(13,1,4)]:
        box(8,y,8,width,h,width-3)
        box(8,y+.01,8,width-3,h-.02,width)

    # Merge adjacent pixels to keep broad strokes a single cuboid.
    for row, bits in enumerate(MARKS[EMBLEM[base]]):
        column = 0
        while column < 5:
            start = column
            while column < 5 and bits & (16 >> column):
                column += 1
            if column > start:
                for z in (2.43, 13.57):
                    box(5.5+(start+column)/2, 8-row, z, column-start, 1, .42, 1)
            column += 1

    for side in (-1, 1):
        def flank(offset, y, z, width, height, depth, tint=1):
            box(8+side*offset, y, z, width, height, depth, tint)

        flank(4.5, 5, 4, 1.5, 2, 1.5)
        if family in ('insect','arachnid','worm','aberration'):
            count = {'insect':3, 'arachnid':4, 'worm':2, 'aberration':1}[family]
            for j in range(count):
                flank(5.65, 4+1.6*j, 8, 1.5, .85, 6)
        elif family in ('avian','aquatic','amphibian','plant','reptile'):
            rise = {'avian':1.6, 'aquatic':-.8, 'amphibian':0, 'plant':1, 'reptile':.5}[family]
            for j in range(3):
                flank(5.1+j*.68, 6+j*rise, 8, 1.25, 3, 2)
        elif family in ('dragon','demon','imp','beast','undead'):
            length = {'dragon':4, 'demon':3, 'imp':1, 'beast':2, 'undead':2}[family]
            flank(4, 9, 8, 2, 2, 2)
            flank(5, 10.5, 8, 1.15, length, 1.15)
            if family == 'undead':
                flank(3, 3, 3.8, 1, 2, 1)
        elif family == 'anthronian':
            flank(5.6, 6, 8, 2, 4, 5)
        elif family == 'golem':
            flank(5.5, 5, 8, 2, 5, 4)
            flank(4, 10, 8, 2, 2, 3)
        else:
            flank(4, 7, 8, 1.6, 4, 8)
        if base == 'makaalpha':
            flank(6, 12, 8, 1.5, 2.5, 1.5)
        elif base == 'warg':
            flank(2.6, 2.5, 3.6, 1, 2, 1)
        if void:
            flank(5, 12, 8, 1.25, 2, 1.25)
            flank(3, 14.5, 8, 1, 1, 1)
        elif nether:
            flank(2.6, 9, 3.45, 1, 2, .55)
            flank(1.7, 11, 4.45, 1, 2, .55)
            flank(2.6, 12, 7, 1.35, 3, 1.35)
        elif royal:
            flank(3.7, 12, 4.6, 1.2, 2.4, 1.2, -1)
    if royal:
        box(8,11.5,8,9,.9,8,-1)
        box(8,12,4.5,2,3.4,1.3,-1)
        box(8,12.3,3.8,1,1.5,.4,1)
    return dict(parent='minecraft:block/block', textures=dict(shell='minecraft:block/white_concrete',
                particle='#shell', gold='minecraft:block/gold_block'), elements=elements,
                display=dict(gui=dict(rotation=[18,205,0],scale=[.94,.94,.94])))
