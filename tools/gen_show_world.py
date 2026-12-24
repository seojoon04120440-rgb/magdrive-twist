"""폐공장, 버려진 극장(지상 구조물)과 조커의 천막(지하 방). 방 도우미는 gen_dungeon_world.Room 을 쓴다.

    python3 tools/gen_show_world.py [미리보기.txt 이름]      이름: factory theatre joker_1 joker_2 joker_boss
"""
import math, pathlib, random, sys
import gen_casino_world as G, gen_dungeon_world as U
from gen_casino_world import L, save, ROOT, RES, js
G.OWN |= {'factory_brick', 'steel_plate', 'hazard_plate', 'factory_floor', 'sheet_roof', 'factory_glass', 'steel_stairs', 'girder', 'truss', 'conveyor', 'pipe', 'robot_arm', 'hook', 'factory_lamp', 'cube_crate', 'control_desk', 'press', 'assembler', 'theatre_wall', 'stage_planks', 'night_canvas', 'gilded_plaster', 'theatre_seat', 'footlight', 'spotlight', 'hanging_puppet', 'prop_tree', 'prop_cloud', 'opera_box', 'stage_box', 'tent_stripe', 'ring_sand', 'ring_curb', 'bunting', 'balloons'}
CUBE, GEARS, MASKS, MOON, BIGTOP, JOKER = range(10, 16)
class House(U.Room):
    """땅 위의 건물: 빈 곳은 땅을 파내지 않도록 처음에 비워 둔다."""
    def __init__(s, w, h, l, seed): super().__init__(w, h, l, seed); s.g.clear(); s.ents = []
    def chest(s, x, y, z, table, f): s.put(x, y, z, 'chest', {'id': 'minecraft:chest', 'LootTable': 'trick_casino:chests/' + table}, facing=f, type='single', waterlogged='false')
    def mob(s, x, y, z, kind): s.ents.append((x + .5, float(y), z + .5, kind)); [s.put(x, y + h, z, 'air') for h in range(2) if s.solid(x, y + h, z)]
    def glow(s, xs, y, zs, level):   # 보이지 않는 빛
        for x in xs:
            for z in zs:
                if not s.solid(x, y, z): s.put(x, y, z, 'light', level=level, waterlogged='false')
    def stairs(s, x, y, z, f, b='steel_stairs'): s.put(x, y, z, b, facing=f, half='bottom', shape='straight', waterlogged='false')
    def export(s):
        o = super().export(); o['entities'] = L(10, [{'pos': L(6, [x, y, z]), 'blockPos': L(3, [int(x), int(y), int(z)]), 'nbt': {'id': 'trick_casino:' + k, 'PersistenceRequired': True}} for x, y, z, k in s.ents]); return o
def factory(seed=5, create=False):
    W, H, D = 39, 34, 66; r = House(W, H, D, seed); R = r.R; cx = 19; x0, x1, z0, z1 = 3, 35, 8, 62; TOP = 12
    # ---- 몸통: 벽돌 벽, 강철 기둥, 큰 유리창
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            side = x in (x0, x1) or z in (z0, z1)
            r.put(x, 0, z, 'factory_floor')
            for y in range(1, TOP + 1):
                if not side: r.put(x, y, z, 'air'); continue
                k = (z - z0) % 6 if x in (x0, x1) else (x - x0) % 8
                r.put(x, y, z, 'steel_plate' if y in (1, TOP) or k == 0 else 'factory_glass' if (y in (4, 5, 6, 8, 9, 10) and k not in (0, 1, (5 if x in (x0, x1) else 7))) else 'factory_brick')
    for z in range(z0, z1 + 1, 6):   # 바깥 기둥
        for x in (x0 - 1, x1 + 1):
            for y in range(0, TOP + 1): r.put(x, y, z, 'steel_plate') if y == 0 else r.d(x, y, z, 'girder', 'east')
    # ---- 톱니 지붕: 앞은 유리, 뒤로 비스듬히
    for z in range(z0, z1 + 1):
        k = (z - z0) % 11; h = TOP + 1 + (0 if k == 0 else max(0, 5 - k // 2))
        top = TOP + 5 - k // 2
        for x in range(x0 - 1, x1 + 2):
            for y in range(TOP + 1, TOP + 7): r.put(x, y, z, 'air') if x0 < x < x1 else None
            if k == 0:
                for y in range(TOP + 1, TOP + 6): r.put(x, y, z, 'steel_plate' if (x - x0) % 8 == 0 or y == TOP + 5 or x in (x0 - 1, x1 + 1) else 'factory_glass')
            r.put(x, top + (1 if k == 0 else 0), z, 'sheet_roof')
            if k % 2 == 0 and k: r.put(x, top + 1, z, 'sheet_roof') if False else None
            if x in (x0, x1):
                for y in range(TOP + 1, top): r.put(x, y, z, 'factory_brick')
    for z in range(z0 + 5, z1, 11):   # 트러스와 등
        for x in range(x0 + 1, x1): r.d(x, TOP, z, 'truss')
        for x in (8, 14, 24, 30): r.d(x, TOP - 1, z, 'factory_lamp')
    for z in range(z0 + 10, z1 - 3, 11):
        for x in range(x0 + 1, x1): r.d(x, TOP, z, 'truss')
        for x in (11, 27): r.d(x, TOP - 1, z, 'hook')
    # ---- 정면: 문과 매달린 큐브
    for x in range(cx - 9, cx + 10):
        for y in range(1, 25):
            a = abs(x - cx); top = 24 if a <= 6 else 19
            if y > top: continue
            r.put(x, y, z0, 'steel_plate' if y in (top, 1, 13) or a in (6, 9) else 'hazard_plate' if y == 8 and a <= 6 else 'factory_brick')
            if 13 < y and z0 + 1 < D: r.put(x, y, z0 + 1, 'factory_brick' if y < top else 'steel_plate')
    r.box(cx - 4, 1, z0, cx + 4, 7, z0, 'air')
    for s in (-1, 1):
        for y in range(1, 8): r.d(cx + s * 5, y, z0 - 1, 'girder')
        for y in range(8, 25): r.d(cx + s * 6, y, z0 - 1, 'pipe')
        for y in range(1, 19): r.d(cx + s * 9, y, z0 - 1, 'pipe')
    for x in range(cx - 1, cx + 2):   # 큐브를 매단 팔
        for z in range(1, z0): r.put(x, 25, z, 'steel_plate') if x == cx else (r.d(x, 25, z, 'girder', 'north') if z % 3 == 0 else None)
    for z in range(2, z0): r.d(cx, 24, z, 'truss', 'east')
    r.mark(cx, 18, 3, CUBE)
    for x in range(cx - 7, cx + 8):
        for z in range(0, z0): r.put(x, 0, z, 'hazard_plate' if abs(x - cx) == 5 else 'steel_plate' if abs(x - cx) < 5 else 'factory_floor')
    for x, z, n in ((cx - 7, 5, 'cube_crate'), (cx + 7, 4, 'cube_crate'), (cx + 7, 6, 'cube_crate'), (cx - 7, 2, 'robot_arm')): r.d(x, 1, z, n)
    # ---- 굴뚝 둘
    for X, Z, top in ((8, 52, 32), (8, 41, 28)):
        for x in range(X - 2, X + 3):
            for z in range(Z - 2, Z + 3):
                q = math.hypot(x - X, z - Z)
                if q > 2.5: continue
                for y in range(TOP + 1, top): r.put(x, y, z, 'air' if q < 1.3 and y > TOP + 1 else 'steel_plate' if y in (TOP + 6, top - 1, top - 6) else 'factory_brick')
    # ---- 안: 두 줄의 조립 라인
    for X, s in ((11, 1), (27, -1)):
        for z in range(13, 41): r.d(X, 1, z, 'conveyor')
        r.d(X, 1, 12, 'press', 'north'); r.d(X, 1, 41, 'cube_crate')
        for z in range(16, 40, 6): r.d(X - s * 2, 1, z, 'robot_arm', 'west' if s > 0 else 'east') if z != 28 else r.d(X - s * 2, 1, z, 'control_desk', 'west' if s < 0 else 'east')
        for z in range(13, 41):
            r.put(X + s * 2, 0, z, 'hazard_plate'); r.put(X, 0, z, 'steel_plate')
    for z in range(z0 + 1, 42):
        for x in range(cx - 3, cx + 4): r.put(x, 0, z, 'steel_plate' if abs(x - cx) < 3 else 'hazard_plate')
    # ---- 둘러싼 발판과 계단
    for z in range(z0 + 1, 42):
        for x in (4, 5, 6, 32, 33, 34): r.put(x, 6, z, 'steel_plate')
        for x, f in ((6, 'west'), (32, 'east')): r.d(x, 7, z, 'railing', f)
        if z % 6 == 2:
            for x in (6, 32): [r.d(x, y, z, 'girder') for y in range(1, 6)]
    for s, X in ((1, 4), (-1, 33)):
        for k in range(6):
            for x in (X, X + 1):
                for y in range(k + 2, 9): r.put(x, y, 41 - 5 + k, 'air')
                r.stairs(x, 6 - k, 36 + k, 'north'); [r.put(x, y, 36 + k, 'steel_plate') for y in range(1, 6 - k)]
    # 앞쪽 위의 조종실
    for x in range(7, 32):
        for z in range(z0 + 1, 13): r.put(x, 6, z, 'steel_plate') if abs(x - cx) > 0 or True else None
        r.d(x, 7, 12, 'railing', 'south') if abs(x - cx) > 2 else None
    for x in (cx - 2, cx - 1, cx, cx + 1, cx + 2): r.d(x, 7, 12, 'control_desk', 'north')
    for x in (cx - 6, cx + 6): r.d(x, 7, 10, 'cube_crate'); 
    r.chest(cx - 4, 7, 9, 'factory', 'south'); r.chest(cx + 4, 7, 9, 'factory', 'south'); r.d(cx, 7, 9, 'gears', 'south') if False else None
    for x in (cx - 8, cx + 8): r.d(x, 5, 11, 'factory_lamp')
    # ---- 뒤: 골렘의 조립장 (z 43~61)
    Z = 51
    for x in range(x0 + 1, x1):
        for z in range(42, z1):
            q = math.hypot(x - cx, z - Z); r.put(x, 0, z, 'hazard_plate' if 9.5 < q <= 10.5 else 'steel_plate' if q <= 9.5 and int(q) % 3 != 2 else 'factory_floor')
    r.d(cx, 1, 58, 'assembler', 'north')
    for s in (-1, 1): r.d(cx + s * 3, 1, 59, 'robot_arm', 'south' if False else 'north'); r.d(cx + s * 6, 1, 60, 'press', 'north'); r.chest(cx + s * 9, 1, 60, 'factory_vault', 'north'); r.d(cx + s * 11, 1, 60, 'cube_crate')
    r.mark(cx, 5, 61, GEARS)
    for x in (cx - 4, cx + 4): r.d(x, TOP - 1, Z, 'factory_lamp')
    for x, f in ((4, 'east'), (34, 'west')):   # 벽의 관
        for y in range(1, TOP): r.d(x, y, 47, 'pipe'); r.d(x, y, 55, 'pipe'); r.d(x, y, 57, 'pipe')
    if create:   # 크리에이트가 있으면 진짜 톱니가 돈다
        for x in (5, 33):
            for z in range(44, 60, 3):
                r.put(x, 3, z, 'create:shaft', axis='x', waterlogged='false'); r.put(x, 4, z + 1, 'create:large_cogwheel', axis='x', waterlogged='false'); r.put(x, 7, z, 'create:cogwheel', axis='x', waterlogged='false')
        for x in range(cx - 6, cx + 7): r.put(x, 0, 42, 'create:industrial_iron_block')
        for x, z in ((9, 44), (29, 44), (10, 44), (28, 44)): r.put(x, 1, z, 'create:brass_casing'); r.put(x, 2, z, 'create:andesite_casing') if z == 44 and x in (9, 29) else None
    r.glow((9, 19, 29), 5, (46, 53, 59), 12); r.glow((19,), 5, (16, 26, 36), 10)
    # ---- 어질러진 것
    for _ in range(26):
        x, z = R.randrange(7, 32), R.randrange(14, 42)
        if not r.solid(x, 1, z) and abs(x - cx) > 3: r.d(x, 1, z, R.choice(('rubble', 'rubble', 'cube_crate')), R.choice(('north', 'east', 'south', 'west')))
    for z in range(20, 40, 9): r.d(4 if z % 2 else 34, 7, z, 'cube_crate')
    r.chest(4, 7, 14, 'factory', 'east'); r.chest(34, 7, 30, 'factory', 'west'); r.chest(8, 1, 10, 'factory', 'south')
    for x, y, z in ((cx - 2, 1, 16), (cx + 2, 1, 22), (cx, 1, 30), (15, 1, 36), (23, 1, 38), (5, 7, 22), (33, 7, 26), (14, 1, 24), (24, 1, 18), (cx, 7, 10)): r.mob(x, y, z, 'cubelet')
    return r
def theatre(seed=6, create=False):
    W, H, D = 41, 36, 70; r = House(W, H, D, seed); R = r.R; cx = 20; x0, x1 = 3, 37; TOP = 16
    wall = lambda y, a=0: 'dark_marble' if y == 1 else 'gold_frieze' if y in (2, 8, TOP) else 'theatre_wall'
    # ---- 몸통
    for x in range(x0, x1 + 1):
        for z in range(6, 67):
            side = x in (x0, x1) or z in (6, 66)
            r.put(x, 0, z, 'dark_marble')
            for y in range(1, TOP + 1): r.put(x, y, z, (wall(y) if side else 'air') if y < TOP else 'coffer' if not side else 'gold_frieze')
            r.put(x, TOP + 1, z, 'copper_scale'); inner = min(x - x0, x1 - x, z - 6, 66 - z)
            if inner >= 3: r.put(x, TOP + 2, z, 'copper_scale')
    for z in range(6, 67):   # 바깥 외벽
        for x in (x0 - 1, x1 + 1):
            for y in range(0, TOP + 2): r.put(x, y, z, 'dark_marble' if y < 2 else 'gold_frieze' if y in (8, TOP + 1) else 'facade_flute' if (z - 6) % 5 == 0 else 'stained_window' if (z - 6) % 5 in (2, 3) and y in (4, 5, 6, 10, 11, 12) else 'gilded_plaster' if (z - 6) % 5 in (2, 3) and y in (5, 12) else 'facade_stone')
    # 무대 탑
    for x in range(x0 + 2, x1 - 1):
        for z in range(42, 66):
            edge = x in (x0 + 2, x1 - 2) or z in (42, 65)
            for y in range(TOP, 25): r.put(x, y, z, ('gold_frieze' if y == 24 else 'facade_stone' if edge and (x + z) % 6 else 'facade_flute') if edge else 'air')
            r.put(x, 25, z, 'copper_scale')
    # ---- 로비 (z 7~14)
    for x in range(x0 + 1, x1):
        for z in range(7, 15):
            r.put(x, 0, z, 'deco_floor'); r.put(x, 9, z, 'coffer')
            for y in (10, 11, 12, 13, 14, 15): r.put(x, y, z, 'walnut')
        for y in range(1, TOP): r.put(x, y, 15, wall(y) if y != TOP else 'gold_frieze')
    r.box(cx - 3, 1, 15, cx + 3, 5, 15, 'air')
    for s in (-1, 1):
        for y in range(1, 7): r.d(cx + s * 4, y, 14, 'pilaster')
        r.d(cx + s * 11, 8, 11, 'chandelier'); r.d(cx + s * 13, 1, 14, 'sofa'); r.d(cx + s * 8, 1, 13, 'planter'); r.d(cx + s * 5, 1, 10, 'rope_post', 'east')
    for z in range(8, 14): r.d(8, 1, z, 'cashier', 'east')
    r.chest(5, 1, 12, 'theatre', 'east'); r.d(33, 1, 10, 'piano', 'west'); r.d(cx, 6, 14, 'sunburst'); r.d(28, 1, 9, 'hanging_puppet') if False else None
    for x in range(x0 + 1, x1): r.d(x, 8, 14, 'cornice') if abs(x - cx) > 1 else None
    # ---- 객석 (z 16~40)
    for z in range(8, 43):
        for x in range(cx - 1, cx + 2): r.put(x, 0, z, 'casino_carpet')
    for z in range(16, 43):
        for x in range(x0 + 1, x1):
            if abs(x - cx) > 1: r.put(x, 0, z, 'stage_planks')
    for i, z in enumerate(range(18, 34, 3)):
        for x in range(8, 33):
            if abs(x - cx) > 2 and x not in (13, 27): r.d(x, 1, z, 'theatre_seat', 'south') if R.random() > .07 else r.d(x, 1, z, 'rubble')
    # 특별석: 양옆 두 층
    for z in range(17, 38):
        for x, o, f in ((4, 5, 'east'), (36, 35, 'west')):
            r.put(x, 6, z, 'gilded_plaster'); r.put(o, 6, z, 'gilded_plaster'); r.d(o, 7, z, 'opera_box', f)
            r.put(x, 11, z, 'gilded_plaster'); r.d(x, 12, z, 'opera_box', f)
            if z % 4 == 0: r.d(x, 5, z, 'sconce', f); r.d(x, 10, z, 'sconce', f); r.d(x, 7, z, 'theatre_seat', f)
        if z in (17, 37):
            for x in (5, 35): [r.d(x, y, z, 'column' if 1 < y < 5 else 'column_base' if y == 1 else 'column_top') for y in range(1, 6)]
    for z in (17, 23, 30, 37):
        for x in (6, 34): r.col(x, z, 1, 5)
    # 뒷발코니와 계단
    for x in range(4, 37):
        for z in range(16, 21): r.put(x, 6, z, 'gilded_plaster')
        r.d(x, 7, 20, 'railing', 'south')
    for x in range(8, 33):
        if x % 2 == 0 and abs(x - cx) > 1: r.d(x, 7, 17, 'theatre_seat', 'south')
    for k in range(6):
        for x in (4, 5):
            for y in range(6 - k + 1, 10): r.put(x, y, 21 + k, 'air')
            r.put(x, 6 - k, 21 + k, 'marble_stairs', facing='north', half='bottom', shape='straight', waterlogged='false'); [r.put(x, y, 21 + k, 'dark_marble') for y in range(1, 6 - k)]
    r.chest(36, 7, 18, 'theatre', 'west'); r.chest(cx, 7, 17, 'theatre', 'south')
    # 돔 샹들리에
    for x in range(cx - 9, cx + 10):
        for z in range(28 - 9, 28 + 10):
            q = math.hypot(x - cx, z - 28)
            if q <= 8.3:
                for y in range(TOP, TOP + 9): r.put(x, y, z, 'air')
                r.put(x, TOP + 2 + round(5.4 * math.sqrt(max(0, 1 - (q / 8.6) ** 2))) + 1, z, 'barrier')
            elif q <= 9.6: [r.put(x, y, z, 'gold_frieze') for y in (TOP, TOP + 1, TOP + 2)]
    r.mark(cx, TOP + 2, 28, U.DOME)
    for x, z in ((cx - 4, 28), (cx + 4, 28), (cx, 24), (cx, 32)): r.d(x, TOP - 1, z, 'chandelier') if False else None
    # ---- 무대 (z 42~65), 한 칸 높다
    for x in range(x0 + 1, x1):
        for z in range(42, 66):
            r.put(x, 1, z, 'stage_planks')
        r.d(x, 2, 42, 'footlight') if abs(x - cx) > 5 and abs(x - cx) < 14 else None
        if abs(x - cx) < 6: r.put(x, 1, 41, 'marble_stairs', facing='south', half='bottom', shape='straight', waterlogged='false')
    for x in range(x0, x1 + 1):   # 액자처럼 두른 무대틀
        a = abs(x - cx)
        for y in range(1, TOP + 1):
            if a > 13 or y > 12 + (1 if a < 9 else 0): r.put(x, y, 42, 'gold_frieze' if a == 14 or y in (13 + (1 if a < 9 else 0),) else 'gilded_plaster')
    for s in (-1, 1):
        for y in range(2, 13):
            for q in (12, 13): r.d(cx + s * q, y, 43, 'curtain')
        for y in range(1, 13): r.d(cx + s * 14, y, 41, 'pilaster')
    for x in range(cx - 13, cx + 14): r.d(x, 12, 43, 'curtain'); r.d(x, 11, 43, 'curtain') if abs(x - cx) > 6 else None
    r.mark(cx, 12, 41, MASKS)
    for z in (46, 52, 58):   # 무대 위 조명과 인형
        for x in range(x0 + 3, x1 - 2): r.d(x, 15, z, 'truss')
        for x in (10, 15, 25, 30): r.d(x, 14, z, 'spotlight', 'south' if z > 50 else 'north')
        for x in (8, 12, 18, 22, 28, 32): 
            if R.random() < .75: r.d(x, 14, z, 'hanging_puppet', R.choice(('north', 'east', 'south', 'west')))
    for x in range(x0 + 1, x1):   # 뒷배경
        for y in range(2, 15): r.put(x, y, 65, 'night_canvas')
    r.mark(cx, 2, 63, MOON); r.d(cx, 2, 60, 'stage_box', 'north')
    for x, z in ((9, 60), (12, 62), (31, 61), (28, 62)): r.d(x, 2, z, 'prop_tree')
    for x, y in ((9, 9), (14, 11), (30, 10), (25, 12)): r.d(x, y, 62, 'prop_cloud')
    r.chest(6, 2, 63, 'theatre_vault', 'north'); r.chest(34, 2, 63, 'theatre_vault', 'north'); r.d(5, 2, 50, 'luggage', 'east'); r.d(35, 2, 52, 'luggage', 'west'); r.d(5, 2, 47, 'balloons'); r.d(35, 2, 47, 'balloons')
    if create:   # 크리에이트: 막을 감아올리는 기계
        for x in (5, 35):
            for z in (54, 57): r.put(x, 2, z, 'create:brass_casing'); r.put(x, 3, z, 'create:large_cogwheel', axis='x', waterlogged='false'); r.put(x, 4, z + 1, 'create:cogwheel', axis='x', waterlogged='false')
        for x in range(cx - 13, cx + 14): r.put(x, 14, 44, 'create:shaft', axis='x', waterlogged='false')
    # ---- 정면: 큰 가면과 기둥, 차양
    for x in range(x0 - 1, x1 + 2):
        a = abs(x - cx); top = 24 if a <= 8 else 20 if a <= 13 else TOP + 2
        for y in range(0, top + 1):
            for z in (5, 6):
                r.put(x, y, z, 'dark_marble' if y < 3 else 'gold_frieze' if y in (top, 9) else 'facade_flute' if a in (8, 13, 18) else 'stained_window' if z == 5 and (a in (10, 11) and y in (4, 5, 6, 11, 12, 13, 14, 15, 16) or a in (15, 16) and y in (4, 5, 6, 11, 12, 13, 14)) else 'gilded_plaster' if a <= 7 and 10 <= y < 23 and a % 7 == 0 else 'theatre_wall' if a < 7 and 10 < y < 23 else 'facade_stone')
    r.box(cx - 3, 1, 5, cx + 3, 6, 6, 'air'); r.d(cx - 3, 1, 5, 'grand_door'); r.d(cx + 2, 1, 5, 'grand_door')
    r.mark(cx, 13, 4, MASKS)
    for q in (8, 13, 18):
        for sg in (-1, 1): [r.d(cx + sg * q, y, 4, 'pilaster') for y in range(10 if q == 8 else 1, 24 if q == 8 else 20 if q == 13 else 18)]
    for x in range(cx - 9, cx + 10):
        for z in range(1, 5): r.put(x, 8, z, 'coffer'); r.put(x, 9, z, 'copper_scale') if z > 1 else r.d(x, 9, z, 'marquee')
        for z in range(0, 5): r.put(x, 0, z, 'casino_carpet' if abs(x - cx) < 3 else 'gold_frieze' if abs(x - cx) == 3 else 'dark_marble')
    for z in range(2, 5): r.d(cx - 10, 9, z, 'marquee', 'west'); r.d(cx + 10, 9, z, 'marquee', 'east'); r.put(cx - 10, 8, z, 'gold_frieze'); r.put(cx + 10, 8, z, 'gold_frieze')
    for x in (cx - 9, cx - 5, cx + 5, cx + 9): r.col(x, 1, 1, 7)
    for x in (cx - 7, cx, cx + 7): r.d(x, 7, 2, 'ceiling_lamp')
    for s in (-1, 1): r.d(cx + s * 7, 1, 3, 'planter'); r.d(cx + s * 12, 1, 4, 'rubble')
    r.glow((8, 14, 20, 26, 32), 6, (46, 52, 58, 62), 14); r.glow((12, 20, 28), 5, (18, 26, 34), 9)
    for s in (-1, 1):   # 무대 옆 조명 기둥
        for z in (47, 55):
            for y in range(2, 11): r.d(cx + s * 15, y, z, 'girder', 'east')
            for y in (4, 7, 10): r.d(cx + s * 14, y, z, 'spotlight', 'west' if s > 0 else 'east')
    # ---- 거미줄과 부스러기, 사는 것들
    for (x, y, z), (b, p) in list(r.g.items()):
        if b == 'minecraft:air' and 7 < z < 64 and y in (5, 7, 10) and sum(r.solid(*a) for a in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y, z + 1), (x, y, z - 1))) >= 2 and R.random() < .02: r.put(x, y, z, 'cobweb')
    for x, y, z in ((cx - 5, 1, 9), (cx + 6, 1, 11), (cx, 1, 22), (cx, 1, 34), (cx - 6, 1, 38), (cx + 7, 1, 38), (12, 7, 18), (28, 7, 18), (cx - 6, 2, 47), (cx + 6, 2, 49), (13, 1, 26)): r.mob(x, y, z, 'puppet')
    return r
# ======== 조커의 천막 ============================================================
def tent(length, seed, w=21, h=11, last=False):
    r = U.Room(w, h, length, seed); e = length - 1; c = w // 2
    for x in range(w):
        for z in range(length):
            r.put(x, 0, z, 'ring_sand' if abs(x - c) > 2 else 'casino_carpet'); a = abs(x - c)
            y = 9 - (1 if a > 5 else 0) - (1 if a > 8 else 0)
            for q in range(y, h): r.put(x, q, z, 'tent_stripe' if q == y else 'dark_marble')
            if a == c or z == e and not last:
                for q in range(1, y): r.put(x, q, z, 'hazard_plate' if False else 'gold_frieze' if q in (1, 7) else 'tent_stripe')
    for x in range(9, 12):
        for y in range(1, 4): r.d(x, y, e, 'lattice')
    for y in range(1, 5): r.d(8, y, e - 1, 'pilaster'); r.d(12, y, e - 1, 'pilaster')
    for z in range(3, e, 4):
        for x, f in ((1, 'east'), (w - 2, 'west')): r.d(x, 6, z, 'bunting', f); r.d(x, 6, z + 1, 'bunting', f)
        for x in range(2, w - 2): r.d(x, 7, z, 'bunting') if (x - 2) % 1 == 0 and z % 8 == 3 else None
        if z + 2 >= e: continue
        r.d(c, 8, z + 2, 'ceiling_lamp')
        for x in (4, w - 5): r.d(x, 7, z + 2, 'ceiling_lamp')
    return r
def joker1():
    r = tent(26, 31); 
    for x in range(21):
        for y in range(1, 9): r.put(x, y, 0, 'gold_frieze' if y in (1, 7) else 'tent_stripe')
    for x in (7, 13): r.d(x, 2, 1, 'lift_panel', 'south')
    r.mark(3, 1, 14, U.SPADE, 'east'); r.mark(17, 1, 14, U.HEART, 'west')
    for x, z, n in ((3, 5, 'balloons'), (17, 5, 'balloons'), (3, 9, 'stage_box'), (17, 9, 'cube_crate'), (4, 19, 'press'), (16, 19, 'armchair'), (18, 20, 'luggage'), (2, 20, 'luggage'), (6, 22, 'balloons'), (14, 22, 'balloons'), (16, 3, 'prop_tree'), (4, 3, 'prop_tree')):
        if n != 'stage_box': r.d(x, 1, z, n, 'east' if x < 10 else 'west')
    for x in (6, 14):
        for z in (4, 8, 12, 16): r.d(x, 1, z, 'rope_post', 'north' if False else 'east')
    for x, z in ((5, 11), (15, 11), (5, 17), (15, 17)): r.d(x, 6, z, 'hanging_puppet')
    r.d(10, 5, 24, 'sunburst')
    return r
def joker2():
    r = tent(30, 32)
    for x, z, n, f in ((2, 7, 'cube_crate', 'east'), (2, 8, 'cube_crate', 'east'), (18, 8, 'luggage', 'west'), (18, 12, 'prop_tree', 'west'), (2, 13, 'prop_tree', 'east'), (18, 18, 'cube_crate', 'west'), (2, 20, 'luggage', 'east'), (2, 22, 'balloons', 'east'), (18, 24, 'balloons', 'west'), (3, 25, 'robot_arm', 'east'), (17, 26, 'spade_statue', 'west'), (18, 15, 'chip_pile', 'west'), (2, 17, 'gold_pile', 'east')): r.d(x, 1, z, n, f)
    r.mark(1, 1, 10, U.HEART, 'east'); r.mark(19, 1, 21, U.SPADE, 'west')
    for x, z in ((6, 9), (14, 14), (7, 20), (15, 24), (10, 26)): r.d(x, 6, z, 'hanging_puppet', 'east')
    return r
def ring():
    """원형 무대: 반지름 14.5 의 모래판, 계단식 객석, 붉고 흰 천막."""
    W, H, D = 45, 24, 52; r = U.Room(W, H, D, 33); cx, cz, o = 22, 29, 12
    for x in range(W):
        for z in range(D):
            q = math.hypot(x - cx, z - cz)
            if q > 21.6: continue
            step = 0 if q <= 16.5 else 1 + int((q - 16.5) / 1.7)
            for y in range(H):
                wall_ = q > 20.6
                if y <= step: b = 'ring_sand' if y == 0 and q <= 14.6 else 'gold_frieze' if y == step and step else 'dark_marble'
                elif wall_: b = 'gold_frieze' if y in (10, 11) else 'tent_stripe' if y < 12 else 'air'
                elif y == 12 and q > 17: b = 'tent_stripe'
                else: b = 'air'
                r.put(x, y, z, b)
            if q <= 21 and q > 17: r.put(x, 13, z, 'dark_marble')
    for x in range(W):   # 천막 위로 새지 않게
        for z in range(D):
            q = math.hypot(x - cx, z - cz)
            if q <= 17.2: r.put(x, min(H - 1, 13 + round(9 * (1 - q / 17.2) ** 1.4)), z, 'barrier')
    n = 64
    for k in range(n):
        a = k * 2 * math.pi / n; x, z = round(cx + 15.5 * math.cos(a)), round(cz + 15.5 * math.sin(a))
        if not (z < cz - 11 and abs(x - cx) < 4) and not r.solid(x, 1, z): r.d(x, 1, z, 'ring_curb', 'east' if abs(math.cos(a)) > .72 else 'north')
    for x in range(W):   # 객석의 빈 의자
        for z in range(D):
            q = math.hypot(x - cx, z - cz); s = 1 + int((q - 16.5) / 1.7)
            if q > 16.8 and q < 20.3 and z > cz - 13 and (x * 3 + z) % 2 == 0 and not r.solid(x, s + 1, z): r.d(x, s + 1, z, 'theatre_seat' if r.R.random() < .82 else 'balloons', ('west' if x > cx else 'east') if abs(x - cx) > abs(z - cz) else 'north' if z > cz else 'south')
    for k in range(8):
        a = math.radians(k * 45 + 22.5); x, z = round(cx + 16.6 * math.cos(a)), round(cz + 16.6 * math.sin(a))
        if z > 14: [r.put(x, y, z, 'air') for y in range(1, 12)]; r.col(x, z, 1, 11); r.d(round(cx + 13 * math.cos(a)), 11, round(cz + 13 * math.sin(a)), 'spotlight', 'north')
    r.mark(cx, 12, cz, BIGTOP); r.mark(cx, 5, cz + 20, JOKER)
    for y in range(1, 12):
        for x in range(cx - 4, cx + 5):
            for z in range(cz + 17, cz + 21): r.put(x, y, z, 'air') if math.hypot(x - cx, z - cz) < 20.6 else None
    r.box(cx - 5, 1, cz + 17, cx + 5, 1, cz + 19, 'gold_tile'); r.mark(cx, 2, cz + 19, JOKER); r.put(cx, 5, cz + 20, 'tent_stripe')
    for x in (cx - 5, cx + 5): r.put(x, 2, cz + 17, 'gold_tile'); r.d(x, 3, cz + 17, 'lift_panel') if False else r.d(x, 2, cz + 16, 'lift_panel')
    for x in range(o, o + 21):   # 들어오는 길
        for z in range(0, 14):
            q = math.hypot(x - cx, z - cz); hall = abs(x - cx) <= 2
            if q <= 16.6 and not hall: continue
            if abs(x - cx) <= 4 or z < 8:
                for y in range(0, 8): r.put(x, y, z, 'air' if hall and 1 <= y <= 5 else 'casino_carpet' if hall and y == 0 else 'tent_stripe' if y < 7 and y > 0 else 'dark_marble')
    for z in (4, 9): r.d(cx, 5, z, 'ceiling_lamp')
    return r
MAKE = dict(factory=factory, theatre=theatre, joker_1=joker1, joker_2=joker2, joker_boss=ring)
if __name__ == '__main__':
    if len(sys.argv) > 1:
        g = MAKE[sys.argv[2]](**({'create': True} if 'create' in sys.argv else {})).g
        pathlib.Path(sys.argv[1]).write_text('\n'.join(f"{x} {y} {z} {b} {','.join(k + '=' + v for k, v in p) or '-'}" for (x, y, z), (b, p) in g.items() if b != 'minecraft:air')); sys.exit()
    for n in ('joker_1', 'joker_2', 'joker_boss'): save(ROOT / f'structures/{n}.nbt', MAKE[n]().export())
    for n, f, mob, spots, salt, many in (('factory', factory, 'cubelet', ('plains', 'sunflower_plains', 'forest', 'birch_forest', 'taiga', 'snowy_plains', 'savanna', 'desert', 'badlands', 'windswept_hills', 'old_growth_pine_taiga'), 71400231, 'factories'), ('theatre', theatre, 'puppet', ('plains', 'sunflower_plains', 'forest', 'flower_forest', 'birch_forest', 'dark_forest', 'meadow', 'savanna', 'taiga', 'cherry_grove', 'snowy_plains'), 93115077, 'theatres')):
        for i, seed in enumerate((5, 17)): save(ROOT / f'structures/{n}_{i + 1}.nbt', f(seed).export()); save(RES / f'resourcepacks/create_casino/data/trick_casino/structures/{n}_{i + 1}.nbt', f(seed, True).export())
        js(f'worldgen/template_pool/{n}.json', {'name': f'trick_casino:{n}', 'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {'element_type': 'minecraft:single_pool_element', 'location': f'trick_casino:{n}_{i}', 'processors': 'minecraft:empty', 'projection': 'rigid'}} for i in (1, 2)]})
        js(f'worldgen/structure/{n}.json', {'type': 'minecraft:jigsaw', 'biomes': f'#trick_casino:has_{n}', 'step': 'surface_structures', 'terrain_adaptation': 'beard_thin', 'spawn_overrides': {'monster': {'bounding_box': 'full', 'spawns': [{'type': 'trick_casino:' + mob, 'weight': 10, 'minCount': 2, 'maxCount': 3}]}}, 'start_pool': f'trick_casino:{n}', 'size': 1, 'start_height': {'absolute': 0}, 'project_start_to_heightmap': 'WORLD_SURFACE_WG', 'max_distance_from_center': 80, 'use_expansion_hack': False})
        js(f'worldgen/structure_set/{n}.json', {'structures': [{'structure': f'trick_casino:{n}', 'weight': 1}], 'placement': {'type': 'minecraft:random_spread', 'spacing': 36, 'separation': 14, 'salt': salt}})
        js(f'tags/worldgen/structure/{many}.json', {'values': [f'trick_casino:{n}']}); js(f'tags/worldgen/biome/has_{n}.json', {'values': ['minecraft:' + b for b in spots]})
    print({n: (lambda q: (q.w, q.h, q.l, len(q.g)))(f()) for n, f in MAKE.items()})
