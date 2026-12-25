"""버려진 카지노 건물(.nbt)과 월드젠 JSON. 전용 블록과 가구로 지은 아르데코 카지노.

정문(z=0) → 로비 → 돔 아래 게임장과 2층 회랑 → 둥근 보스 방. Create 가 있으면 톱니벽과 황동이 들어간 판(resourcepacks/create_casino)이 대신 쓰인다.
    python3 tools/gen_casino_world.py [미리보기.txt]
"""
import gzip, io, json, math, pathlib, random, struct, sys
RES = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'; ROOT = RES / 'data/trick_casino'
W, H, D = 45, 34, 80
class L(list):
    def __init__(s, t, v): super().__init__(v); s.t = t
def tag(v): return 1 if isinstance(v, bool) else 3 if isinstance(v, int) else 6 if isinstance(v, float) else 8 if isinstance(v, str) else 9 if isinstance(v, L) else 10
def body(o, v):
    t = tag(v)
    if t == 1: o.write(struct.pack('>b', v))
    elif t == 3: o.write(struct.pack('>i', v))
    elif t == 6: o.write(struct.pack('>d', v))
    elif t == 8: b = v.encode(); o.write(struct.pack('>H', len(b)) + b)
    elif t == 9: o.write(struct.pack('>bi', v.t if v else 0, len(v))); [body(o, x) for x in v]
    else:
        for k, x in v.items(): b = k.encode(); o.write(struct.pack('>bH', tag(x), len(b)) + b); body(o, x)
        o.write(b'\0')
def save(path, root): o = io.BytesIO(); o.write(b'\x0a\0\0'); body(o, root); path.parent.mkdir(parents=True, exist_ok=True); path.write_bytes(gzip.compress(o.getvalue(), mtime=0))
OWN = {'dark_marble', 'light_marble', 'facade_stone', 'facade_flute', 'damask', 'copper_scale', 'gold_frieze', 'walnut_panel', 'walnut', 'coffer', 'deco_floor', 'casino_carpet', 'stained_window', 'marble_stairs', 'marble_slab', 'landmark', 'dealer_table', 'slot_machine',
       'column_base', 'column', 'column_top', 'pilaster', 'wainscot', 'cornice', 'sconce', 'chandelier', 'ceiling_lamp', 'marquee', 'poker_table', 'stool', 'armchair', 'sofa', 'bar', 'bottle_shelf', 'rope_post', 'planter', 'cashier', 'vault_door', 'chip_pile', 'gold_pile', 'curtain', 'spade_statue', 'sunburst', 'grand_door', 'fallen_chandelier', 'rubble', 'piano', 'railing', 'gears'}
FULL = {'dark_marble', 'light_marble', 'facade_stone', 'facade_flute', 'damask', 'copper_scale', 'gold_frieze', 'walnut_panel', 'walnut', 'coffer', 'deco_floor'}
WHEEL, NEON, DOME, FLOOR, SPADE, HEART, CROWN = range(7)
def build(seed, create=False):
    R = random.Random(seed); g = {}; nbt = {}; ents = []; cx = W // 2
    def put(x, y, z, b, n=None, **p):
        x, y, z = int(x), int(y), int(z)
        if 0 <= x < W and 0 <= y < H and 0 <= z < D:
            name = b if ':' in b else ('trick_casino:' if b in OWN else 'minecraft:') + b
            if b == 'deco_floor': p['part'] = (z % 2) * 2 + x % 2
            if b == 'casino_carpet': p['part'] = (z % 4) * 4 + x % 4
            g[x, y, z] = (name, tuple(sorted((k, str(v)) for k, v in p.items()))); nbt.pop((x, y, z), None)
            if n: nbt[x, y, z] = n
    def box(x0, y0, z0, x1, y1, z1, b, **p): [put(x, y, z, b, **p) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1) for z in range(z0, z1 + 1)]
    def d(x, y, z, name, f='north'): put(x, y, z, name, facing=f)
    def mark(x, y, z, kind, f='north'): put(x, y, z, 'landmark', {'id': 'trick_casino:landmark'}, facing=f, kind=kind)
    slots = []
    def slot(x, y, z, f): slots.append((x, y, z)); put(x, y, z, 'slot_machine', {'id': 'trick_casino:slot_machine'}, facing=f)
    def chest(x, y, z, table, f): put(x, y, z, 'chest', {'id': 'minecraft:chest', 'LootTable': 'trick_casino:chests/' + table}, facing=f, type='single', waterlogged='false')
    def col(x, z, y0, y1): d(x, y0, z, 'column_base'); [d(x, y, z, 'column') for y in range(y0 + 1, y1)]; d(x, y1, z, 'column_top')
    def stool(x, y, z):
        if create and (x + z) % 2: put(x, y, z, 'create:red_seat', waterlogged='false')
        else: d(x, y, z, 'stool')
    mob = lambda x, y, z, kind: ents.append((x + .5, float(y), z + .5, kind))
    solid = lambda x, y, z: g.get((x, y, z), ('minecraft:air',))[0] != 'minecraft:air'
    TOP, HALL0, HALL1 = 12, 17, 49; rx, rz = 22, 64
    # ======== 둥근 보스 방 (먼저 짓고 게임장이 이어 붙는다) ========
    for x in range(W):
        for z in range(47, D):
            q = math.hypot(x - rx, z - rz)
            if q > 15.4 or z < 50: continue
            for y in range(0, 14):
                edge = q > 13.3
                if y == 0: b = 'dark_marble'
                elif edge: b = ('gold_frieze' if y in (13,) else 'facade_flute' if q > 14.4 else 'dark_marble' if y <= 2 else 'gold_frieze' if y in (3, 10) else 'damask') if y < 14 else 'facade_stone'
                elif y == 13: b = 'coffer' if q > 8.3 else 'air'
                else: b = 'air'
                put(x, y, z, b)
            if q > 8.3: put(x, 14, z, 'copper_scale' if q < 14.4 else 'gold_frieze')
            elif q <= 8.3:
                for y in range(14, 20): put(x, y, z, 'air')
    mark(rx, 14, rz, DOME)
    for k in range(12):
        a = math.radians(k * 30 + 15); x, z = round(rx + 12.3 * math.cos(a)), round(rz + 12.3 * math.sin(a)); col(x, z, 1, 12)
        a = math.radians(k * 30); x, z = round(rx + 10.6 * math.cos(a)), round(rz + 10.6 * math.sin(a)); d(x, 12, z, 'ceiling_lamp')
    for k in range(12):   # 기둥 안쪽의 벽등
        a = math.radians(k * 30 + 15); x, z = round(rx + 12.3 * math.cos(a)), round(rz + 12.3 * math.sin(a)); ix, iz = (x - (1 if x > rx else -1), z) if abs(x - rx) > abs(z - rz) else (x, z - (1 if z > rz else -1)); d(ix, 4, iz, 'sconce', ('west' if x > rx else 'east') if ix != x else ('north' if z > rz else 'south'))
    mark(rx + 1, 1, rz + 1, FLOOR); put(rx, 1, rz, 'dealer_table', {'id': 'trick_casino:dealer_table'})
    for x in range(16, 29):   # 뒤쪽 무대 휘장
        for y in range(1, 11):
            z = next((q for q in range(D - 1, 60, -1) if math.hypot(x - rx, q - rz) <= 13.3), None)
            if z and not solid(x, y, z): d(x, y, z, 'curtain')
    for x, f in ((13, 'east'), (31, 'west')): chest(x, 1, 71, 'casino_vault', f)
    # ======== 게임장과 앞 건물의 몸통 ========
    for z in range(5, HALL1 + 2):
        for x in range(2, W - 2):
            side = x in (2, W - 3) or z in (5, HALL1 + 1)
            put(x, 0, z, 'dark_marble')
            for y in range(1, TOP + 2):
                if side: put(x, y, z, 'gold_frieze' if y == TOP + 1 else 'facade_flute' if (z - 5) % 5 == 0 or (z == 5 and x % 4 == 2) else 'dark_marble' if y <= 2 else 'facade_stone')
                elif y == TOP and z < HALL1 + 1: put(x, y, z, 'coffer')
                elif y == TOP + 1: put(x, y, z, 'copper_scale')
                else: put(x, y, z, 'air')
            in_ = min(x - 2, W - 3 - x, HALL1 + 1 - z)
            if z > 8 and in_ >= 1: put(x, TOP + 1 + min(2, in_ - 0) - 1, z, 'copper_scale') if in_ < 2 else [put(x, TOP + 2, z, 'copper_scale')]
    # 바깥벽 한 겹 더: 안쪽은 벽지, 바깥은 돌기둥과 긴 색유리 창
    for z in range(5, HALL1 + 2):
        for x, o, i in ((1, 0, 2), (W - 2, W - 1, W - 3)):
            for y in range(1, TOP + 2):
                put(x, y, z, 'gold_frieze' if y in (TOP + 1, 6) else 'dark_marble' if y <= 2 else 'facade_stone')
                put(i, y, z, 'facade_stone' if z == 5 else 'gold_frieze' if y in (6, TOP - 1) else 'damask')
            put(x, 0, z, 'dark_marble'); put(x, TOP + 2, z, 'gold_frieze')
            if (z - 5) % 5 == 0:
                for y in range(0, TOP + 1): put(o, y, z, 'dark_marble' if y <= 2 else 'facade_flute')
                put(o, TOP + 1, z, 'gold_frieze'); put(o, TOP + 2, z, 'marble_slab', type='bottom', waterlogged='false')
            elif z < HALL1 and (z - 5) % 5 in (2, 3):
                for y in range(8, 11): put(x, y, z, 'stained_window'); put(i, y, z, 'stained_window')
    for z in (HALL1 + 1,):
        for x in (1, W - 2): [put(x, y, z, 'facade_flute' if y > 2 else 'dark_marble') for y in range(0, TOP + 1)]
    # ---- 바닥
    for z in range(7, HALL1 + 1):
        for x in range(3, W - 3): put(x, 0, z, 'deco_floor')
    for z in range(2, 63):
        for x in range(cx - 2, cx + 3):
            if z < 53 and not (HALL0 + 11 < z < HALL0 + 21 and False): put(x, 0, z, 'casino_carpet')
    for z in list(range(5, HALL1 + 3)):
        for x in (cx - 3, cx + 3): put(x, 0, z, 'gold_frieze') if z % 1 == 0 else None
    # ======== 로비 (z 7~15) ========
    for x in range(3, W - 3):
        for z in range(7, 16): put(x, 9, z, 'coffer'); [put(x, y, z, 'walnut') for y in (10, 11)]
        for y in range(1, TOP): put(x, y, 16, 'dark_marble' if y <= 0 else 'gold_frieze' if y in (8,) else 'damask')
    box(cx - 5, 1, 16, cx + 5, 7, 16, 'air'); d(cx, 8, 15, 'sunburst'); [d(cx + s * 6, y, 15, 'pilaster') for s in (-1, 1) for y in range(1, 9)]
    for x in (cx - 5, cx + 5): col(x, 16, 1, 7)
    for x in range(3, W - 3):
        if abs(x - cx) > 6: d(x, 1, 15, 'wainscot'); d(x, 8, 15, 'cornice')
        if abs(x - cx) > 6: d(x, 1, 7, 'wainscot', 'south') if abs(x - cx) > 4 else None; d(x, 8, 7, 'cornice', 'south')
    for z in range(8, 15):
        for x, f in ((3, 'east'), (W - 4, 'west')): d(x, 1, z, 'wainscot', f); d(x, 8, z, 'cornice', f)
    for y in range(1, 9):
        for x in range(3, W - 3):
            if abs(x - cx) > 4: put(x, y, 6, 'damask' if y != 8 else 'gold_frieze')
    for x in (cx - 13, cx + 13): d(x, 8, 11, 'chandelier')
    for x in range(cx - 4, cx + 5, 4): d(x, 8, 11, 'ceiling_lamp')
    for z in range(8, 15): d(8, 1, z, 'cashier', 'east')            # 환전 창구
    chest(4, 1, 13, 'casino_common', 'east'); d(4, 1, 9, 'chip_pile'); d(6, 1, 14, 'chip_pile', 'west'); d(3, 4, 11, 'sconce', 'east')
    d(33, 1, 13, 'sofa'); d(37, 1, 13, 'sofa'); d(39, 1, 10, 'armchair', 'west'); d(32, 1, 9, 'armchair', 'east'); d(35, 1, 10, 'piano', 'north'); d(41, 1, 14, 'planter') if False else d(40, 1, 14, 'planter'); d(40, 1, 8, 'planter')
    for x in (cx - 6, cx + 6): d(x, 1, 9, 'planter')
    for z in (8, 11): d(cx - 4, 1, z, 'rope_post', 'west') if False else None
    # ======== 게임장 (z 17~49) ========
    for z in range(HALL0 + 1, HALL1 + 1, 5):
        for x in (13, 31): col(x, z, 1, TOP - 1)
    for x in range(3, W - 3):
        for y in range(1, TOP):   # 뒷벽
            put(x, y, HALL1 + 1, 'dark_marble' if y <= 0 else 'gold_frieze' if y in (6, TOP - 1) else 'damask'); put(x, y, HALL1 + 2, 'dark_marble') if math.hypot(x - rx, HALL1 + 2 - rz) > 13.3 and abs(x - rx) < 12 else None
    for s, x in (('east', 3), ('west', W - 4)):
        for z in range(HALL0, HALL1 + 1):
            d(x, 1, z, 'wainscot', s); d(x, 5, z, 'cornice', s); d(x, TOP - 1, z, 'cornice', s)
    # 돔
    for x in range(cx - 9, cx + 10):
        for z in range(33 - 9, 33 + 10):
            q = math.hypot(x - cx, z - 33)
            if q <= 8.3: [put(x, y, z, 'air') for y in range(TOP, TOP + 8)]
            elif q <= 9.6: [put(x, y, z, 'gold_frieze') for y in (TOP, TOP + 1, TOP + 2)]
    mark(cx, TOP + 2, 33, DOME); mark(cx, TOP - 2, 33, CROWN)
    for (dx, dz, y0) in ((cx, 33, TOP + 2), (rx, rz, 14)):   # 돔을 따라 비와 몹을 막는 보이지 않는 껍질
        for x in range(dx - 9, dx + 10):
            for z in range(dz - 9, dz + 10):
                q = math.hypot(x - dx, z - dz)
                if q <= 8.3: put(x, y0 + round(5.4 * math.sqrt(max(0, 1 - (q / 8.6) ** 2))) + 1, z, 'barrier')
    # 2층 회랑
    for z in range(HALL0, HALL1 + 1):
        for x in list(range(3, 13)) + list(range(32, W - 3)):
            put(x, 6, z, 'walnut_panel'); put(x, 7, z, 'air'); put(x, 7, z, 'air')
        put(12, 6, z, 'gold_frieze'); put(32, 6, z, 'gold_frieze'); d(12, 7, z, 'railing', 'west'); d(32, 7, z, 'railing', 'east')
        if z % 4 == 2:
            for x in (5, 9, 35, 39): d(x, 5, z, 'ceiling_lamp')
    for z in range(HALL0 + 2, HALL1, 6):
        for x, f in ((3, 'east'), (W - 4, 'west')): d(x, 9, z, 'sconce', f)
    # 계단: 바깥벽을 따라 뒤로 오른다
    for x0, x1 in ((3, 5), (39, 41)):
        for k in range(6):
            for x in range(x0, x1 + 1):
                for y in range(k + 2, 8): put(x, y, 38 + k, 'air')
                if k < 6: put(x, k + 1, 38 + k, 'marble_stairs', facing='south', half='bottom', shape='straight', waterlogged='false'); [put(x, y, 38 + k, 'dark_marble') for y in range(1, k + 1)]
        xr = x1 + 1 if x0 == 3 else x0 - 1
        for z in range(37, 44): d(xr, 7, z, 'railing', 'west' if x0 == 3 else 'east'); 
        for x in range(x0, x1 + 1): d(x, 7, 36, 'railing', 'south') if False else None
        for y in range(1, 6): [put(x, y, z, 'dark_marble') for z in range(44, 45) for x in range(x0, x1 + 1)]
    # 왼쪽 1층: 슬롯머신
    for z in range(HALL0 + 1, 36, 2):
        slot(4, 1, z, 'east'); stool(5, 1, z)
        if z < 34: slot(8, 1, z, 'west'); stool(7, 1, z); slot(9, 1, z, 'east'); stool(10, 1, z)
    # 오른쪽 1층: 바
    for z in range(HALL0 + 2, 34):
        d(37, 1, z, 'bar', 'west')
        if z % 2 == 0: stool(35, 1, z)
        if z % 1 == 0: d(41, 1, z, 'bottle_shelf', 'west')
    d(37, 2, 21, 'chip_pile', 'west'); put(37, 2, 27, 'lantern', hanging='false', waterlogged='false'); chest(39, 1, 34, 'casino_common', 'north')
    # 가운데: 탁자 여섯, 돔 아래의 스페이드 상
    for z in (20, 27, 39, 45):
        for x in (17, 27):
            d(x, 1, z, 'poker_table')
            for a, b in ((-1, -2), (1, -2), (-1, 2), (1, 2)):
                if R.random() > .2: stool(x + a, 1, z + b)
    d(cx, 1, 33, 'spade_statue'); [d(cx + a, 1, 33 + b, 'chip_pile', f) for a, b, f in ((1, 1, 'north'), (-1, 1, 'east'), (1, -1, 'south'), (-1, -1, 'west'))]
    for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3)): d(cx + a, 1, 33 + b, 'planter')
    for x in (17, 27):
        for z in (20, 45): d(x, TOP - 1, z, 'chandelier')
    for z in (18, 23, 28, 38, 43, 48):   # 기둥마다 벽등, 천장등
        for x, f in ((14, 'east'), (30, 'west')): d(x, 4, z, 'sconce', f)
        d(cx, TOP - 1, z, 'ceiling_lamp') if abs(z - 33) > 9 else None
    # 뒷벽: 보스 방 문과 톱니벽
    box(cx - 3, 1, HALL1 + 1, cx + 3, 6, HALL1 + 3, 'air'); d(cx, 7, HALL1, 'sunburst')
    for z in range(HALL1 + 1, HALL1 + 4):
        for x in range(cx - 3, cx + 4):
            put(x, 0, z, 'casino_carpet' if abs(x - cx) < 3 else 'gold_frieze'); put(x, 7, z, 'gold_frieze')
        for x in (cx - 4, cx + 4): [put(x, y, z, 'dark_marble') for y in range(1, 8)]
    d(cx - 3, 1, HALL1 + 1, 'grand_door', 'north'); 
    for x0 in (14, 27):
        for x in range(x0, x0 + 4):
            for y in range(1, 11): put(x, y, HALL1 + 1, 'walnut' if 2 <= y <= 9 else 'gold_frieze')
        for k, (a, b) in enumerate(((0, 2), (2, 2), (0, 4), (2, 4), (0, 6), (2, 6), (1, 8), (3, 8), (3, 3), (3, 5))):
            if not create: d(x0 + a, b, HALL1, 'gears')
        if create:
            for row in range(3):
                y = 2 + row * 3 if row < 2 else 8
                if row == 2: break
                for a, b, big in ((0, 0, 1), (0, 2, 1), (1, 1, 0), (2, 1, 0), (3, 0, 1), (3, 2, 1)): put(x0 + a, y + b, HALL1, 'create:large_cogwheel' if big else 'create:cogwheel', axis='z', waterlogged='false')
                put(x0 + 1, y + 1, HALL1 - 1, 'create:hand_crank', facing='north', waterlogged='false') if row == 0 else None
    # 금고 (오른쪽 뒤, 계단 뒤편)
    for z in range(45, HALL1 + 1):
        for y in range(1, 6): put(33, y, z, 'dark_marble')
        for x in range(34, W - 3): put(x, 0, z, 'dark_marble')
    for x in range(33, 39):
        for y in range(1, 6): put(x, y, 44, 'dark_marble')
    box(35, 1, 44, 37, 3, 44, 'air'); d(36, 1, 43, 'vault_door')
    for x, z, f in ((35, 48, 'north'), (37, 49, 'east'), (39, 47, 'west')): d(x, 1, z, 'gold_pile', f)
    chest(36, 1, 49, 'casino_vault', 'north'); chest(40, 1, 46, 'casino_vault', 'west'); chest(40, 1, 48, 'casino_vault', 'west'); d(38, 5, 47, 'ceiling_lamp')
    for z in range(45, HALL1 + 1): put(41, 1, z, 'air') if False else None
    # 창고 (왼쪽 뒤)
    for z in range(45, HALL1 + 1):
        for y in range(1, 6): put(11, y, z, 'walnut')
    for x in range(6, 12):
        for y in range(1, 6): put(x, y, 44, 'walnut')
    box(8, 1, 44, 9, 3, 44, 'air')
    for x, y, z in ((4, 1, 49), (5, 1, 49), (4, 2, 49), (9, 1, 49), (10, 1, 49), (10, 2, 49)): put(x, y, z, 'barrel', {'id': 'minecraft:barrel', 'LootTable': 'trick_casino:chests/casino_common'} if (x, y) in ((4, 2), (10, 2)) else None, facing='up', open='false')
    d(7, 5, 47, 'ceiling_lamp'); d(6, 1, 47, 'rubble')
    # 2층 물건
    for z in (20, 27, 33):
        d(6, 7, z, 'sofa', 'south'); d(6, 7, z + 3, 'armchair', 'north'); d(38, 7, z, 'poker_table', 'east'); stool(36, 7, z + 1); stool(40, 7, z - 1)
    for x, z in ((4, 24), (4, 31), (40, 24), (40, 31), (10, 47), (34, 47)): d(x, 7, z, 'planter')
    chest(4, 7, 48, 'casino_common', 'east'); chest(40, 7, 48, 'casino_vault', 'west'); chest(4, 7, 18, 'casino_common', 'east')
    # ======== 정면: 계단처럼 솟은 탑, 차양, 네온, 룰렛 ========
    for x in range(1, W - 1):
        a = abs(x - cx); h = 26 if a <= 5 else 22 if a <= 8 else 18 if a <= 13 else 15
        for y in range(1, h + 1):
            for z in range(3 if a <= 5 else 4 if a <= 13 else 5, 7):
                if g.get((x, y, z), ('',))[0] in ('trick_casino:damask',): continue
                if z == 6 and y < 9 and a > 4: continue
                put(x, y, z, 'gold_frieze' if y in (h, 9) else 'dark_marble' if y <= 2 else 'facade_flute' if a in (5, 8, 13, 21) or a <= 5 and y > 15 else 'facade_stone')
        put(x, 0, 3, 'dark_marble'); put(x, 0, 4, 'dark_marble')
    box(cx - 4, 1, 3, cx + 4, 7, 6, 'air')
    for x in (cx - 4, cx + 4):
        for y in range(1, 8): put(x, y, 6, 'dark_marble')
    for x in range(cx - 4, cx + 5): put(x, 8, 6, 'gold_frieze'); [put(x, 8, z, 'coffer') for z in (3, 4, 5)]
    d(cx - 4, 1, 5, 'grand_door', 'north'); d(cx + 3, 1, 5, 'grand_door', 'north'); d(cx, 5, 5, 'sunburst') if False else None
    for s in (-1, 1):
        for y in range(10, 25): d(cx + s * 7, y, 3, 'pilaster') if y < 22 else None
        for y in range(3, 9): d(cx + s * 9, y, 3, 'pilaster'); d(cx + s * 13, y, 3, 'pilaster')
    mark(cx, 20, 1, WHEEL); mark(cx, 11, 2, NEON)
    for x in range(cx - 8, cx + 9): 
        for y in range(10, 15): put(x, y, 3, 'dark_marble')
    for x in range(cx - 5, cx + 6):
        for y in range(15, 26): put(x, y, 2 if False else 3, 'dark_marble' if math.hypot(x - cx, y - 20) < 5.4 else g[x, y, 3][0].split(':')[1])
    mark(cx - 17, 2, 4, SPADE); mark(cx + 17, 2, 4, HEART)
    # 차양
    for x in range(cx - 10, cx + 11):
        for z in range(0, 3):
            put(x, 8, z, 'coffer'); put(x, 9, z, 'copper_scale') if z else None
        d(x, 9, 0, 'marquee')
    for z in range(1, 3): d(cx - 11, 9, z, 'marquee', 'west'); d(cx + 11, 9, z, 'marquee', 'east'); put(cx - 11, 8, z, 'gold_frieze'); put(cx + 11, 8, z, 'gold_frieze')
    for x in (cx - 10, cx - 5, cx + 5, cx + 10): col(x, 1, 1, 7)
    for x in (cx - 7, cx, cx + 7): d(x, 7, 1, 'ceiling_lamp')
    for x in range(cx - 12, cx + 13):
        for z in range(0, 5): put(x, 0, z, 'casino_carpet' if abs(x - cx) < 3 else 'gold_frieze' if abs(x - cx) == 3 else 'dark_marble')
    for x in (cx - 13, cx + 13): d(x, 1, 1, 'spade_statue')
    for x in (cx - 4, cx + 4): d(x, 1, 0, 'rope_post', 'east') if False else None
    for s in (-1, 1): d(cx + s * 4, 1, 0, 'planter') if False else None
    for s in (-1, 1): d(cx + s * 8, 1, 2, 'planter')
    # ======== 세월 ========
    for hx, hz, r in ((R.randrange(15, 19), R.randrange(19, 23), 1.8), (R.randrange(26, 30), R.randrange(43, 47), 2.1)):
        for x in range(hx - 3, hx + 4):
            for z in range(hz - 3, hz + 4):
                if math.hypot(x - hx, z - hz) < r + R.uniform(-.5, .4):
                    [put(x, y, z, 'air') for y in range(TOP - 1, TOP + 4) if g.get((x, y, z), ('',))[0].split(':')[-1] in ('coffer', 'copper_scale', 'chandelier', 'air')]
        for _ in range(5):
            x, z = hx + R.randrange(-3, 4), hz + R.randrange(-3, 4)
            if not solid(x, 1, z): d(x, 1, z, 'rubble', R.choice(['north', 'east', 'south', 'west']))
    d(cx + 5, 1, 30, 'fallen_chandelier')
    for (x, y, z), (b, p) in list(g.items()):
        if b.endswith('casino_carpet') and R.random() < .05: put(x, y, z, 'dark_marble')
        if b != 'minecraft:air' or z < 8 or z > 76: continue
        near = sum(solid(*a) for a in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y, z + 1), (x, y, z - 1)))
        if y in (4, 5, 8, 11) and near >= 2 and R.random() < .014: put(x, y, z, 'cobweb')
        elif y in (1, 7) and near >= 1 and z < 50 and R.random() < .008: d(x, y, z, 'rubble', R.choice(['north', 'east', 'south', 'west']))
    for p in R.sample(slots, 2): nbt[p] = {'id': 'trick_casino:slot_machine', 'Haunted': True}   # 둘은 미믹이다
    # ======== 사는 것들 ========
    for x, y, z in ((cx - 5, 1, 12), (cx + 5, 1, 13), (16, 1, 24), (28, 1, 24), (20, 1, 37), (24, 1, 42), (6, 1, 24), (34, 1, 30), (7, 7, 24), (37, 7, 30), (37, 7, 22)): mob(x, y, z, 'card_soldier')
    for x, y, z in ((19, 1, 29), (25, 1, 38), (6, 1, 33), (8, 7, 31)): mob(x, y, z, 'dice_bomb')
    mob(cx, 1, 43, 'chip_golem'); mob(36, 1, 47, 'chip_golem')
    for x, y, z, k in ents:
        for h in range(3):
            q = (int(x), int(y) + h, int(z))
            if g.get(q, ('minecraft:air',))[0] != 'minecraft:air': print('막힌 자리', k, q, g[q][0]); put(*q, 'air')
    palette, index, blocks = [], {}, []
    for (x, y, z), s in sorted(g.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
        if s not in index:
            index[s] = len(palette); e = {'Name': s[0]}
            if s[1]: e['Properties'] = dict(s[1])
            palette.append(e)
        e = {'pos': L(3, [x, y, z]), 'state': index[s]}
        if (x, y, z) in nbt: e['nbt'] = nbt[x, y, z]
        blocks.append(e)
    entities = L(10, [{'pos': L(6, [x, y, z]), 'blockPos': L(3, [int(x), int(y), int(z)]), 'nbt': {'id': 'trick_casino:' + k, 'PersistenceRequired': True}} for x, y, z, k in ents])
    return {'DataVersion': 3465, 'size': L(3, [W, H, D]), 'palette': L(10, palette), 'blocks': L(10, blocks), 'entities': entities}, g
def js(path, d): p = ROOT / path; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(d, indent=2, ensure_ascii=False) + '\n')
if __name__ == '__main__':
    if len(sys.argv) > 1:
        _, g = build(7, 'create' in sys.argv)
        pathlib.Path(sys.argv[1]).write_text('\n'.join(f"{x} {y} {z} {b} {','.join(k + '=' + v for k, v in p) or '-'}" for (x, y, z), (b, p) in g.items() if b != 'minecraft:air')); sys.exit()
    for i, seed in enumerate((7, 21)):
        save(ROOT / f'structures/casino_{i + 1}.nbt', build(seed)[0]); save(RES / f'resourcepacks/create_casino/data/trick_casino/structures/casino_{i + 1}.nbt', build(seed, True)[0])
    (RES / 'resourcepacks/create_casino/pack.mcmeta').write_text(json.dumps({'pack': {'pack_format': 15, 'description': 'Casino with Create machinery'}}) + '\n')
    js('worldgen/template_pool/casino.json', {'name': 'trick_casino:casino', 'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {'element_type': 'minecraft:single_pool_element', 'location': f'trick_casino:casino_{i}', 'processors': 'minecraft:empty', 'projection': 'rigid'}} for i in (1, 2)]})
    js('worldgen/structure/casino.json', {'type': 'minecraft:jigsaw', 'biomes': '#trick_casino:has_casino', 'step': 'surface_structures', 'terrain_adaptation': 'beard_thin', 'spawn_overrides': {'monster': {'bounding_box': 'full', 'spawns': [{'type': 'trick_casino:card_soldier', 'weight': 12, 'minCount': 2, 'maxCount': 3}, {'type': 'trick_casino:dice_bomb', 'weight': 6, 'minCount': 1, 'maxCount': 2}, {'type': 'trick_casino:chip_golem', 'weight': 3, 'minCount': 1, 'maxCount': 1}]}}, 'start_pool': 'trick_casino:casino', 'size': 1, 'start_height': {'absolute': 0}, 'project_start_to_heightmap': 'WORLD_SURFACE_WG', 'max_distance_from_center': 80, 'use_expansion_hack': False})
    # 카지노, 폐공장, 극장은 한 묶음에서 하나씩 뽑는다. 따로 두면 서로 붙어서 나온다. 평균 1,150 블록에 한 채, 아무리 가까워도 640 블록 남짓
    js('worldgen/structure_set/buildings.json', {'structures': [{'structure': f'trick_casino:{n}', 'weight': 1} for n in ('casino', 'factory', 'theatre')], 'placement': {'type': 'minecraft:random_spread', 'spacing': 72, 'separation': 40, 'salt': 52415253, 'exclusion_zone': {'other_set': 'minecraft:villages', 'chunk_count': 8}}})
    js('tags/worldgen/structure/casinos.json', {'values': ['trick_casino:casino']})
    js('tags/worldgen/biome/has_casino.json', {'values': ['minecraft:' + b for b in ('plains', 'sunflower_plains', 'forest', 'flower_forest', 'birch_forest', 'dark_forest', 'taiga', 'snowy_plains', 'savanna', 'desert', 'meadow', 'badlands', 'cherry_grove')]})
