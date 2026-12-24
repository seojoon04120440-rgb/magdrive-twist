"""버려진 카지노 건물(.nbt)과 월드젠 JSON. 37 x 18 x 62. 앞(z=0)이 정문, 가운데가 게임장, 뒤가 룰렛 바닥의 보스 방."""
import gzip, io, json, pathlib, random, struct
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources/data/trick_casino'
W, H, D = 37, 18, 62
# ---- NBT 쓰기 -----------------------------------------------------------------
class I(int): pass
class L(list):
    def __init__(s, t, v): super().__init__(v); s.t = t
def tag(v):
    if isinstance(v, bool): return 1
    if isinstance(v, int): return 3
    if isinstance(v, float): return 6
    if isinstance(v, str): return 8
    if isinstance(v, L): return 9
    if isinstance(v, dict): return 10
    raise TypeError(v)
def body(o, v):
    t = tag(v)
    if t == 1: o.write(struct.pack('>b', v))
    elif t == 3: o.write(struct.pack('>i', v))
    elif t == 6: o.write(struct.pack('>d', v))
    elif t == 8: b = v.encode(); o.write(struct.pack('>H', len(b)) + b)
    elif t == 9:
        o.write(struct.pack('>bi', v.t if v else 0, len(v))); [body(o, x) for x in v]
    else:
        for k, x in v.items(): b = k.encode(); o.write(struct.pack('>bH', tag(x), len(b)) + b); body(o, x)
        o.write(b'\0')
def save(path, root):
    o = io.BytesIO(); o.write(b'\x0a\0\0'); body(o, root); path.parent.mkdir(parents=True, exist_ok=True); path.write_bytes(gzip.compress(o.getvalue(), mtime=0))
# ---- 짓기 ----------------------------------------------------------------------
FONT = {'C': ['####', '#...', '#...', '#...', '####'], 'A': ['####', '#..#', '####', '#..#', '#..#'], 'S': ['####', '#...', '####', '...#', '####'], 'I': ['###', '.#.', '.#.', '.#.', '###'], 'N': ['#..#', '##.#', '#.##', '#..#', '#..#'], 'O': ['####', '#..#', '#..#', '#..#', '####']}
def build(seed):
    R = random.Random(seed); g = {}; nbt = {}; ents = []
    def put(x, y, z, b, n=None, **p):
        if 0 <= x < W and 0 <= y < H and 0 <= z < D:
            g[x, y, z] = (b if ':' in b else 'minecraft:' + b, tuple(sorted((k, str(v)) for k, v in p.items())))
            nbt.pop((x, y, z), None)
            if n: nbt[x, y, z] = n
    def box(x0, y0, z0, x1, y1, z1, b, **p): [put(x, y, z, b(x, y, z) if callable(b) else b, **p) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1) for z in range(z0, z1 + 1)]
    def pick(*w): return lambda *_: R.choices([a for a, _ in w], [b for _, b in w])[0]
    def chest(x, y, z, table, facing): put(x, y, z, 'chest', {'id': 'minecraft:chest', 'LootTable': 'trick_casino:chests/' + table}, facing=facing, type='single', waterlogged='false')
    def mob(x, y, z, kind): ents.append((x + .5, float(y), z + .5, kind))
    wall = pick(('deepslate_tiles', 12), ('cracked_deepslate_tiles', 4), ('polished_blackstone_bricks', 5), ('cracked_polished_blackstone_bricks', 2))
    trim = pick(('waxed_cut_copper', 5), ('waxed_exposed_cut_copper', 3), ('waxed_weathered_cut_copper', 2))
    HALL, TOP = 38, 9            # 게임장과 보스 방 사이 벽의 z, 1층 천장의 y
    # 바닥, 벽, 지붕
    box(0, 0, 2, W - 1, 0, D - 1, wall)
    box(1, 1, 3, W - 2, TOP + 3, D - 2, 'air')
    for z in range(2, D):
        for x in range(W):
            edge = x in (0, W - 1) or z in (2, D - 1)
            if edge:
                for y in range(1, TOP + 1): put(x, y, z, wall())
                put(x, TOP + 1, z, trim())
            roof = TOP + 1 + min(3, x, W - 1 - x, z - 2, D - 1 - z)
            put(x, roof, z, R.choice(['dark_prismarine', 'dark_prismarine', 'prismarine_bricks']) if not edge else trim())
            for y in range(roof + 1, TOP + 4): g.pop((x, y, z), None)
    # 벽 기둥
    for z in range(2, D, 6):
        for x in (0, W - 1): box(x, 1, z, x, TOP, z, 'polished_basalt', axis='y')
    # ---- 정면: 기둥, 붉은 융단, 간판
    box(4, 0, 0, W - 5, 0, 1, 'polished_blackstone_bricks')
    for x in (5, 11, 25, 31):
        box(x, 1, 0, x, 7, 0, 'quartz_pillar', axis='y'); put(x, 8, 0, 'chiseled_quartz_block')
    box(4, 8, 0, W - 5, 8, 1, 'smooth_quartz'); [put(x, 8, 0, 'chiseled_quartz_block') for x in (5, 11, 25, 31)]
    box(4, 9, 1, W - 5, 15, 1, 'black_concrete'); box(3, 9, 1, 3, 15, 1, trim); box(W - 4, 9, 1, W - 4, 15, 1, trim); box(3, 16, 1, W - 4, 16, 1, trim)
    cx = (W - sum(len(FONT[c][0]) + 1 for c in 'CASINO') + 1) // 2; right = W - 1 - cx
    for c in 'CASINO':
        for r, row in enumerate(FONT[c]):
            for k, ch in enumerate(row):
                if ch == '#':
                    # 몇 글자는 불이 나갔다. 앞(z-)에서 보면 x+ 가 왼쪽이므로 뒤집어 놓는다
                    put(right - k, 14 - r, 0, 'ochre_froglight' if not (c == 'S' and r > 1) and R.random() > .10 else 'red_stained_glass', **({'axis': 'z'} if False else {}))
        right -= len(FONT[c][0]) + 1
    box(15, 1, 2, 21, 5, 2, 'air'); box(14, 1, 2, 14, 6, 2, trim); box(22, 1, 2, 22, 6, 2, trim); box(14, 6, 2, 22, 6, 2, trim)
    box(16, 1, 0, 20, 1, 2, 'red_carpet')
    for x in (8, 28): box(x - 1, 3, 2, x + 1, 6, 2, 'red_stained_glass')
    # ---- 바닥 무늬
    for z in range(3, HALL):
        for x in range(1, W - 1):
            put(x, 0, z, 'red_nether_bricks' if (x + z) % 6 == 0 or (x - z) % 6 == 0 else R.choice(['polished_blackstone', 'polished_blackstone', 'polished_deepslate']))
            if 16 <= x <= 20 and R.random() > .12: put(x, 1, z, 'red_carpet')
            elif x in (15, 21) and R.random() > .3: put(x, 1, z, 'yellow_carpet')
    # ---- 로비: 접수대와 화분, 쓰러진 기둥
    for x in list(range(4, 12)) + list(range(25, 33)):
        put(x, 1, 8, 'dark_oak_planks'); put(x, 2, 8, 'dark_oak_slab', type='bottom', waterlogged='false')
    chest(6, 1, 9, 'casino_common', 'south'); chest(30, 1, 9, 'casino_common', 'south')
    for x in (2, 34):
        for z in (4, 12): put(x, 1, z, 'terracotta'); put(x, 2, z, 'dead_bush') if False else put(x, 2, z, 'flowering_azalea_leaves', persistent='true', distance='7', waterlogged='false')
    # ---- 게임장: 카드 테이블 여섯
    def table(x, z, kind):
        for a in range(-2, 3):
            for b in range(-1, 2):
                if abs(a) == 2 and abs(b) == 1: continue
                put(x + a, 1, z + b, 'dark_oak_fence' if (a, b) in ((-1, 0), (1, 0)) else 'air')
                put(x + a, 2, z + b, 'green_wool' if False else 'dark_oak_slab', type='bottom', waterlogged='false'); put(x + a, 2, z + b, 'moss_carpet') if False else None
        for a in range(-2, 3):
            for b in range(-1, 2):
                if abs(a) == 2 and abs(b) == 1: continue
                put(x + a, 1, z + b, 'stripped_dark_oak_wood', axis='y') if abs(a) <= 1 and b == 0 else put(x + a, 1, z + b, 'dark_oak_trapdoor', half='top', facing='north', open='false', powered='false', waterlogged='false')
                put(x + a, 2, z + b, 'green_carpet')
        put(x + R.choice((-1, 1)), 2, z, 'candle' if kind else 'lantern', **({'candles': '3', 'lit': 'true', 'waterlogged': 'false'} if kind else {'hanging': 'false', 'waterlogged': 'false'}))
        for a, b, f in ((-1, -3, 'north'), (1, -3, 'north'), (0, 3, 'south'), (-3, 1, 'west'), (3, -1, 'east')):
            if R.random() > .3: put(x + a, 1, z + b, 'crimson_stairs', facing=f, half='bottom', shape='straight', waterlogged='false')
    for x in (8, 28):
        for z in (15, 23, 31): table(x, z, (x + z) % 2)
    # 슬롯머신 줄: 벽을 따라
    for z in range(14, 36, 2):
        for x, f in ((1, 'east'), (W - 2, 'west')):
            if R.random() < .16: continue
            put(x, 1, z, 'red_concrete' if z % 4 else 'purple_concrete'); put(x, 2, z, 'observer', facing=f, powered='false'); put(x, 3, z, R.choice(['pearlescent_froglight', 'redstone_lamp', 'redstone_lamp']), **{})
            if g[x, 3, z][0].endswith('lamp'): put(x, 3, z, 'redstone_lamp', lit='false')
            else: put(x, 3, z, 'pearlescent_froglight', axis='y')
    # 샹들리에
    for x in (12, 24):
        for z in (15, 23, 31):
            box(x, 8, z, x, TOP + 2, z, 'chain', axis='y', waterlogged='false')
            for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): put(x + a, 8, z + b, 'dark_oak_fence', **{'north': str(b == 1).lower(), 'south': str(b == -1).lower(), 'east': str(a == -1).lower(), 'west': str(a == 1).lower(), 'waterlogged': 'false'}); put(x + a, 7, z + b, 'lantern', hanging='true', waterlogged='false')
            put(x, 8, z, 'waxed_cut_copper')
    # 바: 왼쪽 앞, 술통과 병
    # ---- 금고실: 게임장 오른쪽 뒤
    for z in range(33, HALL):
        for y in range(1, 6): put(29, y, z, 'iron_bars', north='true', south='true', east='false', west='false', waterlogged='false')
    for x in range(29, W - 1):
        for y in range(1, 6): put(x, y, 33, 'iron_bars', north='false', south='false', east='true', west='true', waterlogged='false')
        for z in range(33, HALL): put(x, 6, z, 'polished_blackstone_slab', type='bottom', waterlogged='false')
    box(29, 1, 35, 29, 2, 35, 'air')
    for x, z in ((34, 34), (34, 36), (31, 37)): chest(x, 1, z, 'casino_vault', 'west' if x == 34 else 'north')
    for x, y, z in ((35, 1, 37), (35, 2, 37), (34, 1, 37), (35, 1, 35), (33, 1, 37)): put(x, y, z, 'gold_block' if (x, y) == (35, 1) else 'raw_gold_block')
    put(32, 1, 35, 'lantern', hanging='false', waterlogged='false')
    # 왼쪽 뒤: 창고
    for z in range(33, HALL): box(7, 1, z, 7, 5, z, 'dark_oak_planks')
    box(1, 1, 33, 7, 5, 33, 'dark_oak_planks'); box(4, 1, 33, 5, 3, 33, 'air')
    for x, y, z in ((1, 1, 37), (2, 1, 37), (1, 2, 37), (1, 1, 36), (6, 1, 37), (6, 2, 37)): put(x, y, z, 'barrel', {'id': 'minecraft:barrel', 'LootTable': 'trick_casino:chests/casino_common'} if (x, y, z) in ((1, 2, 37), (6, 2, 37)) else None, facing='up', open='false')
    put(3, 1, 36, 'crafting_table')
    # ---- 보스 방: 룰렛 바닥, 둥근 계단 두 단 아래가 아니라 평평하게 (도망칠 자리가 곧 싸움터다)
    for y in range(1, TOP + 1):
        for x in range(1, W - 1): put(x, y, HALL, wall())
    box(15, 1, HALL, 21, 6, HALL, 'air'); box(14, 1, HALL, 14, 7, HALL, trim); box(22, 1, HALL, 22, 7, HALL, trim); box(14, 7, HALL, 22, 7, HALL, trim)
    import math
    mx, mz = 18, 50
    for z in range(HALL, D - 1):
        for x in range(1, W - 1):
            d = math.hypot(x - mx, z - mz); a = (math.degrees(math.atan2(z - mz, x - mx)) + 360) % 360
            b = 'polished_blackstone' if d > 11.4 else 'waxed_cut_copper' if d > 10.4 else ('red_concrete' if int(a / 15) % 2 else 'black_concrete') if d > 5.6 else 'waxed_exposed_cut_copper' if d > 4.6 else 'dark_oak_planks' if d > 1.5 else 'chiseled_polished_blackstone'
            if 5.6 < d <= 10.4 and a < 15: b = 'green_concrete'
            put(x, 0, z, b)
    for k in range(12):   # 원판 둘레의 전구
        a = math.radians(k * 30 + 15); put(round(mx + 12.3 * math.cos(a)), 0, round(mz + 11.0 * math.sin(a)) if abs(11.0 * math.sin(a)) < 10.6 else mz + int(math.copysign(10, math.sin(a))), 'ochre_froglight', axis='y')
    put(mx, 1, mz, 'trick_casino:dealer_table', {'id': 'trick_casino:dealer_table'})
    for x, z in ((3, 41), (33, 41), (3, 58), (33, 58)):
        box(x, 1, z, x, 6, z, 'quartz_pillar', axis='y'); put(x, 7, z, 'pearlescent_froglight', axis='y')
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): put(x + a, 1, z + b, 'polished_blackstone_brick_slab', type='bottom', waterlogged='false')
    # 뒤쪽 붉은 휘장과 무대
    for x in range(8, 29):
        if x % 3: box(x, 2, D - 2, x, 8, D - 2, 'red_wool')
        put(x, 9, D - 2, trim())
    for x in range(9, 28): put(x, 1, D - 3, 'dark_oak_slab', type='bottom', waterlogged='false')
    chest(10, 1, D - 4, 'casino_vault', 'north'); chest(26, 1, D - 4, 'casino_vault', 'north')
    for x, z in ((8, 45), (28, 45), (8, 55), (28, 55), (18, 42), (18, 58), (13, 50), (23, 50), (13, 43), (23, 43), (13, 57), (23, 57)):
        box(x, 9, z, x, TOP + 2, z, 'chain', axis='y', waterlogged='false'); put(x, 8, z, 'lantern', hanging='true', waterlogged='false')
    # ---- 세월: 무너진 지붕, 거미줄, 덩굴, 이끼
    for _ in range(4):
        hx, hz, r = R.randrange(6, W - 6), R.randrange(12, 34), R.uniform(1.6, 3.0)
        for x in range(int(hx - r - 1), int(hx + r + 2)):
            for z in range(int(hz - r - 1), int(hz + r + 2)):
                if math.hypot(x - hx, z - hz) < r + R.uniform(-.6, .3):
                    for y in range(TOP + 1, TOP + 5): put(x, y, z, 'air')
                    if (x, 1, z) in g and g[x, 1, z][0] == 'minecraft:air' and R.random() < .38: put(x, 1, z, R.choice(['prismarine_bricks', 'mossy_cobblestone', 'cobbled_deepslate_slab']), **({}))
    for (x, y, z), (b, p) in list(g.items()):
        if b != 'minecraft:air' or z < 3 or z > D - 3: continue
        solid = lambda a: g.get(a, ('minecraft:air',))[0] not in ('minecraft:air', 'minecraft:cobweb', 'minecraft:iron_bars', 'minecraft:lantern', 'minecraft:chain')
        near = sum(solid(a) for a in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y, z + 1), (x, y, z - 1)))
        if y >= 6 and near >= 2 and R.random() < .13: put(x, y, z, 'cobweb')
        elif y == 1 and near >= 1 and z < HALL and R.random() < .05: put(x, y, z, R.choice(['moss_carpet', 'cobweb']))
    # ---- 처음부터 살고 있는 것들
    for x, z in ((12, 12), (24, 13), (18, 18), (13, 27), (23, 27), (18, 33), (5, 19), (31, 19)): mob(x, 1, z, 'card_soldier')
    for x, z in ((12, 20), (24, 24), (18, 26)): mob(x, 1, z, 'dice_bomb')
    mob(18, 1, 30, 'chip_golem'); mob(32, 1, 35, 'chip_golem')
    for x, y, z, _ in ents:
        for h in range(3):
            q = (int(x), int(y) + h, int(z))
            if g.get(q, ('minecraft:air',))[0] == 'minecraft:cobweb': put(*q, 'air')
    # 저장
    palette, index, blocks = [], {}, []
    for (x, y, z), s in sorted(g.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
        if s not in index:
            index[s] = len(palette); d = {'Name': s[0]}
            if s[1]: d['Properties'] = dict(s[1])
            palette.append(d)
        e = {'pos': L(3, [x, y, z]), 'state': index[s]}
        if (x, y, z) in nbt: e['nbt'] = nbt[x, y, z]
        blocks.append(e)
    entities = L(10, [{'pos': L(6, [x, y, z]), 'blockPos': L(3, [int(x), int(y), int(z)]), 'nbt': {'id': 'trick_casino:' + k, 'PersistenceRequired': True}} for x, y, z, k in ents])
    return {'DataVersion': 3465, 'size': L(3, [W, H, D]), 'palette': L(10, palette), 'blocks': L(10, blocks), 'entities': entities}, g
def js(path, d): p = ROOT / path; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(d, indent=2, ensure_ascii=False) + '\n')
if __name__ == '__main__':
    for i, seed in enumerate((7, 21)): root, _ = build(seed); save(ROOT / f'structures/casino_{i + 1}.nbt', root)
    js('worldgen/template_pool/casino.json', {'name': 'trick_casino:casino', 'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {'element_type': 'minecraft:single_pool_element', 'location': f'trick_casino:casino_{i}', 'processors': 'minecraft:empty', 'projection': 'rigid'}} for i in (1, 2)]})
    js('worldgen/structure/casino.json', {'type': 'minecraft:jigsaw', 'biomes': '#trick_casino:has_casino', 'step': 'surface_structures', 'terrain_adaptation': 'beard_thin', 'spawn_overrides': {'monster': {'bounding_box': 'full', 'spawns': [{'type': 'trick_casino:card_soldier', 'weight': 12, 'minCount': 2, 'maxCount': 3}, {'type': 'trick_casino:dice_bomb', 'weight': 6, 'minCount': 1, 'maxCount': 2}, {'type': 'trick_casino:chip_golem', 'weight': 3, 'minCount': 1, 'maxCount': 1}]}}, 'start_pool': 'trick_casino:casino', 'size': 1, 'start_height': {'absolute': 0}, 'project_start_to_heightmap': 'WORLD_SURFACE_WG', 'max_distance_from_center': 80, 'use_expansion_hack': False})
    js('worldgen/structure_set/casino.json', {'structures': [{'structure': 'trick_casino:casino', 'weight': 1}], 'placement': {'type': 'minecraft:random_spread', 'spacing': 32, 'separation': 12, 'salt': 52415253}})
    js('tags/worldgen/structure/casinos.json', {'values': ['trick_casino:casino']})
    js('tags/worldgen/biome/has_casino.json', {'values': ['minecraft:' + b for b in ('plains', 'sunflower_plains', 'forest', 'flower_forest', 'birch_forest', 'dark_forest', 'taiga', 'snowy_plains', 'savanna', 'desert', 'meadow', 'badlands', 'cherry_grove')]})
