"""지하 VIP층과 유령 열차의 방(.nbt). 방의 폭·문 자리는 dungeon/Run.java 의 Kind 와 같은 숫자다.

방은 z+ 로 이어진다. 앞쪽(z=0)은 뚫려 있고, 뒷벽(z=끝)의 문은 황동 살문으로 막혀 있다가 방을 비우면 열린다.
    python3 tools/gen_dungeon_world.py [미리보기.txt 방이름]
"""
import json, math, pathlib, random, sys
import gen_casino_world as G
from gen_casino_world import L, save, ROOT
G.OWN |= {'noir_damask', 'malachite', 'gold_tile', 'train_lacquer', 'lattice', 'sign_safe', 'sign_risk', 'fish_tank', 'lift_panel', 'train_seat', 'train_window', 'luggage', 'coal_pile', 'ghost_lamp'}
WHEEL, NEON, DOME, FLOOR, SPADE, HEART, CROWN, SCENERY, VAULT, FIREBOX = range(10)
class Room:
    def __init__(s, w, h, l, seed=1): s.w, s.h, s.l = w, h, l; s.g = {}; s.nbt = {}; s.R = random.Random(seed); s.box(0, 0, 0, w - 1, h - 1, l - 1, 'air')
    def put(s, x, y, z, b, n=None, **p):
        x, y, z = int(x), int(y), int(z)
        if not (0 <= x < s.w and 0 <= y < s.h and 0 <= z < s.l): return
        name = b if ':' in b else ('trick_casino:' if b in G.OWN else 'minecraft:') + b
        if b == 'deco_floor': p['part'] = (z % 2) * 2 + x % 2
        if b == 'casino_carpet': p['part'] = (z % 4) * 4 + x % 4
        s.g[x, y, z] = (name, tuple(sorted((k, str(v)) for k, v in p.items()))); s.nbt.pop((x, y, z), None)
        if n: s.nbt[x, y, z] = n
    def box(s, x0, y0, z0, x1, y1, z1, b, **p): [s.put(x, y, z, b, **p) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1) for z in range(z0, z1 + 1)]
    def d(s, x, y, z, name, f='north'): s.put(x, y, z, name, facing=f)
    def mark(s, x, y, z, kind, f='north'): s.put(x, y, z, 'landmark', {'id': 'trick_casino:landmark'}, facing=f, kind=kind)
    def slot(s, x, y, z, f): s.put(x, y, z, 'slot_machine', {'id': 'trick_casino:slot_machine'}, facing=f)
    def col(s, x, z, y0, y1): s.d(x, y0, z, 'column_base'); [s.d(x, y, z, 'column') for y in range(y0 + 1, y1)]; s.d(x, y1, z, 'column_top')
    def solid(s, x, y, z): return s.g.get((x, y, z), ('minecraft:air',))[0] != 'minecraft:air'
    def export(s):
        palette, index, blocks = [], {}, []
        for (x, y, z), b in sorted(s.g.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
            if b not in index:
                index[b] = len(palette); e = {'Name': b[0]}
                if b[1]: e['Properties'] = dict(b[1])
                palette.append(e)
            e = {'pos': L(3, [x, y, z]), 'state': index[b]}
            if (x, y, z) in s.nbt: e['nbt'] = s.nbt[x, y, z]
            blocks.append(e)
        return {'DataVersion': 3465, 'size': L(3, [s.w, s.h, s.l]), 'palette': L(10, palette), 'blocks': L(10, blocks), 'entities': L(10, [])}
DOORS = (4, 14)
def vip(length, wall, trim, floor_, seed, first=False, runner=True):
    """VIP 방의 껍데기: 벽, 우물천장, 두 갈래 입구, 뒷벽의 두 문과 표지."""
    r = Room(21, 11, length, seed); e = length - 1
    for x in range(21):
        for z in range(length):
            r.put(x, 0, z, floor_ if 0 < x < 20 else 'dark_marble'); r.put(x, 9, z, 'coffer' if 0 < x < 20 else 'gold_frieze'); r.put(x, 10, z, 'dark_marble')
    for z in range(length):
        for x, f in ((0, 'east'), (20, 'west')):
            for y in range(1, 9): r.put(x, y, z, 'dark_marble' if y == 1 else 'gold_frieze' if y in (2, 8) else wall)
    for x in range(21):
        for y in range(1, 9): r.put(x, y, e, 'dark_marble' if y == 1 or any(q - 1 <= x <= q + 3 for q in DOORS) and y < 5 else 'gold_frieze' if y in (5, 8) else wall)
    for q in DOORS:
        for x in range(q, q + 3):
            for y in range(1, 4): r.d(x, y, e, 'lattice')
        for y in range(1, 5): r.d(q - 1, y, e - 1, 'pilaster'); r.d(q + 3, y, e - 1, 'pilaster')
        r.d(q + 1, 5, e - 1, 'sign_safe' if q < 10 else 'sign_risk')
        if runner:
            for z in range(0 if not first else 6, length):
                for x in range(q, q + 3): r.put(x, 0, z, 'casino_carpet')
    if not first:   # 고른 문에서 이어지는 두 갈래
        for z in range(0, 5):
            for y in range(1, 9):
                for x in range(8, 13): r.put(x, y, z, 'dark_marble' if y == 1 else 'gold_frieze' if y in (2, 8) else wall)
            for x in (1, 2, 18, 19):
                for y in range(1, 9): r.put(x, y, z, wall if y > 2 else 'dark_marble')
        for y in range(1, 9): r.d(10, y, 5, 'pilaster', 'south')
        r.d(7, 5, 2, 'sconce', 'west'); r.d(13, 5, 2, 'sconce', 'east')
    for x in range(1, 20):   # 돌림띠
        r.d(x, 8, e - 1, 'cornice')
    for z in range(5 if not first else 1, e):
        r.d(1, 8, z, 'cornice', 'east'); r.d(19, 8, z, 'cornice', 'west')
    for z in range(3, e, 6):
        for x in (5, 15): r.d(x, 8, z, 'ceiling_lamp')
    return r
def lobby():
    r = vip(17, 'malachite', None, 'deco_floor', 3, True); 
    for x in range(21):   # 뒷벽과 승강기
        for y in range(1, 9): r.put(x, y, 0, 'dark_marble' if y == 1 else 'gold_frieze' if y in (2, 8) else 'malachite')
    r.box(8, 1, 1, 12, 5, 1, 'gold_tile'); r.box(9, 1, 1, 11, 4, 1, 'air')
    for x in range(9, 12):
        for y in range(1, 5): r.put(x, y, 0, 'gold_tile')
    r.d(10, 6, 2, 'sunburst', 'south'); r.d(7, 2, 1, 'lift_panel', 'south'); r.d(13, 2, 1, 'lift_panel', 'south')
    for x in (3, 17): r.d(x, 1, 3, 'spade_statue', 'south'); r.d(x, 1, 13, 'planter')
    for x in (6, 14): r.col(x, 7, 1, 8)
    for z, f in ((8, 'east'),): r.d(2, 1, z, 'sofa', 'east'); r.d(18, 1, z, 'sofa', 'west')
    r.d(10, 1, 11, 'planter'); r.d(9, 1, 11, 'rope_post', 'east'); r.d(11, 1, 11, 'rope_post', 'east'); r.d(10, 7, 8, 'chandelier')
    for x, f in ((1, 'east'), (19, 'west')): r.d(x, 5, 5, 'sconce', f); r.d(x, 5, 11, 'sconce', f)
    return r
def baccarat():
    r = vip(27, 'noir_damask', None, 'deco_floor', 4)
    for z in (9, 14, 19): r.d(10, 1, z, 'poker_table', 'east'); [r.d(10 + dx, 1, z + dz, 'stool') for dx, dz in ((-2, -1), (-2, 1), (2, -1), (2, 1))]
    for z in (10, 18): r.d(10, 7, z, 'chandelier')
    for z in (8, 14, 20): r.col(2, z, 1, 8); r.col(18, z, 1, 8)
    for z in (11, 17):
        for x, f in ((1, 'east'), (19, 'west')): r.d(x, 5, z, 'sconce', f); r.d(x + (1 if x == 1 else -1), 1, z, 'armchair', f)
    for x, z in ((8, 23), (12, 23), (8, 7), (12, 7)): r.d(x, 1, z, 'chip_pile' if z > 10 else 'planter')
    return r
def aquarium():
    r = vip(27, 'malachite', None, 'dark_marble', 5, runner=False)
    for z in range(6, 24):   # 물고기가 헤엄치는 벽
        if z % 6 != 2:
            for x, f in ((1, 'east'), (19, 'west')):
                for y in (1, 3, 5): r.d(x, y, z, 'fish_tank', f)
        else: r.col(1, z, 1, 7); r.col(19, z, 1, 7)
    for z in range(6, 24):
        for x in (1, 19): r.put(x, 7, z, 'gold_frieze'); r.d(x, 8, z, 'cornice', 'east' if x == 1 else 'west')
    for a, z, f in ((9, 12, 'west'), (11, 12, 'east'), (9, 13, 'west'), (11, 13, 'east'), (9, 17, 'west'), (11, 17, 'east'), (9, 18, 'west'), (11, 18, 'east')): r.d(a, 1, z, 'fish_tank', f)
    for z in (12, 13, 17, 18): r.box(10, 1, z, 10, 2, z, 'gold_tile'); r.d(10, 3, z, 'planter')
    for z in range(5, 26):
        for x in range(2, 19): r.put(x, 0, z, 'malachite' if (x + z) % 4 == 0 or x in (4, 16) else 'dark_marble')
    for x, z in ((6, 9), (14, 9), (6, 21), (14, 21)): r.d(x, 1, z, 'armchair', 'south' if z < 15 else 'north')
    return r
def lounge():
    r = vip(29, 'damask', None, 'walnut', 6)
    for z in range(8, 20): r.d(18, 1, z, 'bar', 'west') if 9 <= z <= 17 else None; r.d(19, 1, z, 'bottle_shelf', 'west') if 9 <= z <= 17 and z % 1 == 0 else None
    for z in range(9, 18): r.d(19, 3, z, 'bottle_shelf', 'west')
    for z in (9, 11, 13, 15, 17): r.d(16, 1, z, 'stool') if z % 4 == 1 else None
    r.d(5, 1, 10, 'piano', 'east'); r.d(8, 1, 10, 'stool'); r.d(2, 1, 16, 'sofa', 'east'); r.d(5, 1, 16, 'poker_table'); r.d(2, 1, 20, 'armchair', 'east'); r.d(2, 1, 23, 'planter'); r.d(18, 1, 22, 'planter')
    for z in (8, 14, 20, 25):
        for x, f in ((1, 'east'), (19, 'west')): r.d(x, 5, z, 'sconce', f)
    for z in (11, 20): r.d(10, 7, z, 'chandelier')
    for z in range(7, 27):
        for y in range(1, 2): r.d(1, y, z, 'wainscot', 'east')
    r.d(10, 1, 22, 'sofa', 'south'); r.d(10, 1, 24, 'planter')
    return r
def bullion():
    r = vip(27, 'gold_tile', None, 'dark_marble', 7)
    R = r.R
    for x, f in ((1, 'east'), (19, 'west')):
        for z in (10, 18): r.d(x, 1, z, 'vault_door', f)
        for z in (7, 14, 22): r.col(x, z, 1, 8)
    for _ in range(26):
        x, z = R.choice((2, 3, 7, 8, 9, 10, 11, 12, 13, 17, 18)), R.randrange(7, 25)
        if not r.solid(x, 1, z): r.d(x, 1, z, R.choice(('gold_pile', 'gold_pile', 'chip_pile')), R.choice(('north', 'east')))
    for x, z in ((10, 12), (10, 13), (9, 12), (11, 13), (10, 19), (9, 19)): r.d(x, 1, z, 'gold_pile'); 
    for x, z in ((10, 12), (10, 13), (10, 19)): r.put(x, 1, z, 'gold_tile'); r.d(x, 2, z, 'gold_pile', 'east')
    for z in (12, 21): r.d(10, 7, z, 'chandelier')
    return r
def cards():
    r = vip(29, 'light_marble', None, 'deco_floor', 8)
    for z in (10, 17, 24):
        r.mark(1, 1, z, SPADE if z != 17 else HEART, 'east'); r.mark(19, 1, z, HEART if z != 17 else SPADE, 'west')
    for z in (7, 13, 20): r.col(2, z, 1, 8); r.col(18, z, 1, 8)
    for x, z in ((10, 10), (10, 21)): r.d(x, 1, z, 'spade_statue', 'north')
    for x, z in ((8, 15), (12, 15), (9, 16), (11, 14)): r.d(x, 1, z, 'chip_pile')
    for z in (12, 20): r.d(10, 7, z, 'chandelier')
    return r
def boss():
    """둥근 대금고. 폭 33 이라 다른 방보다 양옆으로 6칸씩 넓다."""
    W, H, D = 33, 17, 42; r = Room(W, H, D, 9); cx, cz, o = 16, 23, 6
    for x in range(W):
        for z in range(D):
            q = math.hypot(x - cx, z - cz)
            if q <= 16.6:
                for y in range(H):
                    edge = q > 14.6
                    if y == 0: b = 'gold_tile' if int(q) in (4, 9, 13) else 'dark_marble' if (int(q) + int(math.degrees(math.atan2(z - cz, x - cx)) // 15)) % 2 else 'malachite'
                    elif edge: b = 'dark_marble' if y <= 2 else 'gold_frieze' if y in (3, 9, 14) else 'gold_tile' if y < 9 else 'noir_damask'
                    elif y == 15: b = 'coffer' if q > 9.3 else 'air'
                    elif y == 16: b = 'copper_scale' if q > 9.3 else 'air'
                    else: b = 'air'
                    r.put(x, y, z, b)
    for k in range(14):
        a = math.radians(k * 360 / 14 + 90 + 360 / 28); x, z = round(cx + 13.4 * math.cos(a)), round(cz + 13.4 * math.sin(a))
        if z > 9: r.col(x, z, 1, 14)
        a = math.radians(k * 360 / 14 + 90); x, z = round(cx + 11.5 * math.cos(a)), round(cz + 11.5 * math.sin(a)); r.d(x, 14, z, 'ceiling_lamp')
        x, z = round(cx + 13.2 * math.cos(a)), round(cz + 13.2 * math.sin(a))
        if z > 11 and not r.solid(x, 1, z): r.d(x, 1, z, 'gold_pile', 'north' if k % 2 else 'east')
    r.mark(cx, 15, cz, DOME)
    for x in range(cx - 6, cx + 7):   # 뒤쪽의 대금고문
        for y in range(1, 13):
            for z in range(cz + 13, cz + 15): r.put(x, y, z, 'dark_marble' if z == cz + 14 else 'air')
    r.mark(cx, 6, cz + 13, VAULT); r.d(cx - 6, 2, cz + 13, 'lift_panel'); r.d(cx + 6, 2, cz + 13, 'lift_panel')
    for x in range(o, o + 21):   # 두 문에서 이어지는 입구
        for z in range(0, 10):
            q = math.hypot(x - cx, z - cz)
            if q <= 14.6: continue
            left, right = o + 3 <= x <= o + 7, o + 13 <= x <= o + 17
            for y in range(0, 7):
                hall = (left or right) and 1 <= y <= 4
                r.put(x, y, z, 'air' if hall else 'casino_carpet' if y == 0 and (left or right) else 'coffer' if y == 5 and (left or right) else 'noir_damask' if 2 < y < 6 else 'dark_marble')
    for x in (o + 5, o + 15): r.d(x, 4, 3, 'ceiling_lamp')
    return r
def car(length, seed, deck=False):
    """열차 한 칸. 폭 13, 가운데 통로. 앞 네 칸은 좁은 연결 통로."""
    r = Room(13, 9, length, seed); e = length - 1
    for z in range(length):
        joint = z < 4
        for x in range(13):
            side = x in ((3, 9) if joint else (0, 12)); inside = (3 < x < 9) if joint else 0 < x < 12
            if side or inside: r.put(x, 0, z, 'walnut' if inside and not 5 <= x <= 7 else 'casino_carpet' if inside else 'dark_marble')
            if deck and not joint:
                if side: r.put(x, 1, z, 'train_lacquer'); r.d(x, 2, z, 'railing', 'east' if x == 0 else 'west')
                continue
            if side:
                f = 'east' if x < 6 else 'west'
                for y in range(1, 7):
                    pier = joint and z in (0, 3) or not joint and (z % 4 == 0 or z in (4, e))
                    if y in (3, 4) and not pier: r.d(x, y, z, 'train_window', f)
                    else: r.put(x, y, z, 'gold_frieze' if y == 5 else 'train_lacquer')
                r.put(x, 7, z, 'gold_frieze')
            elif inside: r.put(x, 6 if joint else 7, z, 'walnut_panel'); r.put(x, 7 if joint else 8, z, 'copper_scale') 
        if joint: [r.put(x, 6, z, 'gold_frieze') for x in (3, 9)]; [r.put(x, 7, z, 'air') for x in (3, 9)]
    for x in range(13):   # 칸막이벽
        for y in range(1, 8):
            if not 3 < x < 9 and not (deck and y > 1): r.put(x, y, 4, 'train_lacquer' if y != 5 else 'gold_frieze')
            if not deck: r.put(x, y, e, 'train_lacquer' if y not in (5, 7) else 'gold_frieze')
    if not deck:
        for x in range(5, 8):
            for y in range(1, 4): r.d(x, y, e, 'lattice')
        for y in range(1, 5): r.d(4, y, e - 1, 'pilaster'); r.d(8, y, e - 1, 'pilaster')
        r.d(6, 5, e - 1, 'sunburst')
        for z in range(7, e, 5): r.d(6, 6, z, 'ghost_lamp')
        for x, f in ((1, 'east'), (11, 'west')):
            for z in range(8, e - 1, 8): r.d(x, 5, z, 'sconce', f)
    r.mark(6, 8, length // 2, SCENERY) if not deck else None
    return r
def train1():
    r = car(24, 11)
    for x in range(3, 10):   # 맨 뒤는 막혀 있고 내리는 단추가 있다
        for y in range(0, 7): r.put(x, y, 0, 'train_lacquer' if y else 'dark_marble')
    r.d(6, 2, 1, 'lift_panel', 'south')
    for z in range(7, 22, 3):
        for x in (1, 2, 10, 11): r.d(x, 1, z, 'train_seat', 'north')
    r.d(2, 1, 5, 'luggage'); r.d(10, 1, 5, 'luggage', 'east')
    return r
def train2():
    r = car(30, 12)
    for z in (8, 14, 20): r.d(2, 1, z, 'poker_table', 'north'); r.d(10, 1, z, 'poker_table', 'north'); [r.d(x, 1, z + dz, 'stool') for x in (2, 10) for dz in (-2, 2)]
    for z in range(23, 28): r.d(1, 1, z, 'bar', 'east'); r.d(11, 1, z, 'bottle_shelf', 'west')
    return r
def train3():
    r = car(30, 13)
    for z in (7, 9, 11, 17, 19, 21): r.slot(1, 1, z, 'east'); r.slot(11, 1, z, 'west'); r.d(2, 1, z, 'stool') if z % 4 == 3 else None
    for z in (14, 25): r.d(2, 1, z, 'planter'); r.d(10, 1, z, 'planter')
    r.d(2, 1, 23, 'chip_pile'); r.d(10, 1, 13, 'gold_pile')
    return r
def train4():
    r = car(28, 14); R = r.R
    for z in range(6, 26):
        for x in (1, 2, 10, 11):
            k = R.random()
            if k < .34: r.d(x, 1, z, 'luggage', R.choice(('north', 'east', 'south', 'west')))
            elif k < .40: r.put(x, 1, z, 'barrel', {'id': 'minecraft:barrel', 'LootTable': 'trick_casino:chests/casino_common'}, facing='up', open='false')
            if k < .12: r.put(x, 1, z, 'walnut'); r.d(x, 2, z, 'luggage', R.choice(('north', 'east')))
    return r
def train5():
    r = car(40, 15, True)
    for z in range(4, 40):
        for x in range(1, 12): r.put(x, 0, z, 'gold_tile' if x in (4, 8) else 'dark_marble' if z % 6 else 'train_lacquer')
    for z in range(6, 34, 3): r.d(1 if z % 2 else 11, 1, z, 'coal_pile')
    for x in range(0, 13):
        for y in range(1, 9): r.put(x, y, 39, 'dark_marble' if 1 <= x <= 11 else 'train_lacquer')
    r.mark(6, 1, 38, FIREBOX); r.d(2, 2, 38, 'lift_panel'); r.d(10, 2, 38, 'lift_panel')
    for z in (10, 18, 26, 34):
        for x in (0, 12): r.put(x, 2, z, 'train_lacquer'); r.put(x, 3, z, 'gold_frieze'); r.d(x, 4, z, 'sconce', 'east' if x == 0 else 'west') if False else r.put(x, 4, z, 'soul_lantern', hanging='false', waterlogged='false')
    for x in range(1, 12): r.put(x, 1, 4, 'air') if 3 < x < 9 else None
    r.mark(6, 8, 20, SCENERY)
    return r
ROOMS = dict(vip_lobby=lobby, vip_baccarat=baccarat, vip_aquarium=aquarium, vip_lounge=lounge, vip_bullion=bullion, vip_cards=cards, vip_boss=boss, train_1=train1, train_2=train2, train_3=train3, train_4=train4, train_5=train5)
if __name__ == '__main__':
    if len(sys.argv) > 1:
        g = ROOMS[sys.argv[2]]().g
        pathlib.Path(sys.argv[1]).write_text('\n'.join(f"{x} {y} {z} {b} {','.join(k + '=' + v for k, v in p) or '-'}" for (x, y, z), (b, p) in g.items() if b != 'minecraft:air')); sys.exit()
    for n, f in ROOMS.items(): save(ROOT / f'structures/{n}.nbt', f().export())
    js = G.js
    js('dimension_type/underground.json', {'ultrawarm': False, 'natural': False, 'piglin_safe': True, 'respawn_anchor_works': False, 'bed_works': False, 'has_raids': False, 'has_skylight': False, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': 0.10, 'fixed_time': 18000, 'logical_height': 256, 'height': 256, 'min_y': 0, 'infiniburn': '#minecraft:infiniburn_overworld', 'effects': 'minecraft:the_end', 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0})
    js('dimension/underground.json', {'type': 'trick_casino:underground', 'generator': {'type': 'minecraft:flat', 'settings': {'biome': 'minecraft:the_void', 'lakes': False, 'features': False, 'layers': [], 'structure_overrides': []}}})
    print({n: (f().w, f().h, f().l, len(f().g)) for n, f in ROOMS.items()})
