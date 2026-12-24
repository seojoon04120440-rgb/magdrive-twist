"""카지노의 전리품, 조합법, 이름, 모델 JSON 과 아이콘(128px)."""
import json, math, pathlib, cairocffi as cairo
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'; A = ROOT / 'assets/trick_casino'; DATA = ROOT / 'data/trick_casino'
def js(p, d): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(d, indent=2, ensure_ascii=False) + '\n')
M = 'trick_casino:'
# ---- 전리품 ------------------------------------------------------------------
def item(name, w=1, n=None, f=None, chance=None):
    e = {'type': 'minecraft:item', 'name': name if ':' in name else 'minecraft:' + name, 'weight': w}; fs = []
    if n: fs.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': n[0], 'max': n[1]}})
    if f: fs += f
    if fs: e['functions'] = fs
    return e
def gear(kind, rarity, w): return item(M + kind, w, f=[{'function': 'minecraft:set_nbt', 'tag': '{Rarity:%d}' % rarity}])
def pool(rolls, *entries, cond=None):
    p = {'rolls': rolls if isinstance(rolls, (int, float)) else {'type': 'minecraft:uniform', 'min': rolls[0], 'max': rolls[1]}, 'entries': list(entries)}
    if cond: p['conditions'] = cond
    return p
def chance(c, loot=.02): return [{'condition': 'minecraft:killed_by_player'}, {'condition': 'minecraft:random_chance_with_looting', 'chance': c, 'looting_multiplier': loot}]
empty = lambda w: {'type': 'minecraft:empty', 'weight': w}
js(DATA / 'loot_tables/chests/casino_common.json', {'type': 'minecraft:chest', 'pools': [
    pool((3, 6), item('gold_nugget', 12, (4, 14)), item('paper', 6, (1, 4)), item('bread', 7, (1, 4)), item('baked_potato', 5, (2, 5)), item('emerald', 4, (1, 3)), item('red_dye', 3, (1, 3)), item('experience_bottle', 4, (1, 3)), item('iron_ingot', 6, (1, 4))),
    pool((1, 3), item(M + 'invitation_piece', 1, (1, 2))),
    pool(1, gear('gloves', 0, 5), gear('band', 0, 5), gear('gloves', 1, 3), gear('band', 1, 3), empty(12))]})
js(DATA / 'loot_tables/chests/casino_vault.json', {'type': 'minecraft:chest', 'pools': [
    pool((4, 7), item('gold_ingot', 12, (2, 8)), item('emerald', 8, (2, 7)), item('diamond', 4, (1, 3)), item('golden_carrot', 6, (3, 8)), item('golden_apple', 4), item('experience_bottle', 6, (3, 8)), item('ender_pearl', 3, (1, 3))),
    pool(1, gear('gloves', 1, 8), gear('band', 1, 8), gear('gloves', 2, 4), gear('band', 2, 4), gear('gloves', 3, 1), gear('band', 3, 1)),
    pool(1, item(M + 'invitation_piece', 1, (2, 4))),
    pool(1, item(M + 'roulette_lacquer', 14), item('magdrive_twist:magdrive_cube', 2), item('cardistry_deck:cardistry_deck', 2), item('trick_yoyo:trick_yoyo', 2), item('trick_pen:trick_pen', 2), empty(38))]})
def ent(name, *pools): js(DATA / f'loot_tables/entities/{name}.json', {'type': 'minecraft:entity', 'pools': list(pools)})
loot = [{'function': 'minecraft:looting_enchant', 'count': {'min': 0, 'max': 1}}]
ent('card_soldier', pool(1, item('paper', 1, (0, 2), loot)), pool(1, item(M + 'invitation_piece'), cond=chance(.30, .05)), pool(1, item('gold_nugget', 1, (1, 4)), cond=chance(.4)), pool(1, item(M + 'flyer'), cond=chance(.05, .01)))
ent('dice_bomb', pool(1, item('gunpowder', 1, (1, 2), loot)), pool(1, item(M + 'invitation_piece'), cond=chance(.22, .05)))
ent('chip_golem', pool(1, item('gold_nugget', 1, (4, 11), loot)), pool(1, item(M + 'invitation_piece', 1, (1, 2)), cond=chance(.85, .05)), pool(1, item('gold_ingot', 1, (1, 2)), cond=chance(.35)))
ent('dealer', pool(1, item('gold_ingot', 1, (8, 16))), pool(1, item('diamond', 1, (2, 5))), pool(1, item('emerald', 1, (5, 12))), pool(1, item('enchanted_golden_apple', 1), item('golden_apple', 5, (1, 3))))
js(DATA / 'loot_tables/blocks/dealer_table.json', {'type': 'minecraft:block', 'pools': [pool(1, item(M + 'dealer_table'), cond=[{'condition': 'minecraft:survives_explosion'}])]})
js(ROOT / 'data/minecraft/tags/blocks/mineable/axe.json', {'replace': False, 'values': [M + 'dealer_table']})
# ---- 조합 --------------------------------------------------------------------
js(DATA / 'recipes/invitation.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': M + 'invitation_piece'}] * 4, 'result': {'item': M + 'invitation', 'count': 1}})
js(DATA / 'recipes/flyer.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'minecraft:paper'}, {'item': 'minecraft:red_dye'}, {'item': 'minecraft:gold_nugget'}], 'result': {'item': M + 'flyer', 'count': 1}})
# ---- 업적 --------------------------------------------------------------------
def adv(name, icon, parent, frame, crit, nbt=None):
    d = {'display': {'icon': {'item': icon, **({'nbt': nbt} if nbt else {})}, 'title': {'translate': f'advancement.trick_casino.{name}'}, 'description': {'translate': f'advancement.trick_casino.{name}.desc'}, 'frame': frame}, 'criteria': {'done': crit}}
    if parent: d['parent'] = parent
    else: d['display']['background'] = 'minecraft:textures/block/polished_blackstone_bricks.png'
    js(DATA / f'advancements/{name}.json', d)
player = lambda p: [{'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': p}]
adv('find_casino', M + 'flyer', None, 'task', {'trigger': 'minecraft:location', 'conditions': {'player': player({'location': {'structure': M + 'casino'}})}})
adv('beat_dealer', M + 'invitation', M + 'find_casino', 'challenge', {'trigger': 'minecraft:player_killed_entity', 'conditions': {'entity': player({'type': M + 'dealer'})}})
# ---- 모델 --------------------------------------------------------------------
for n in ('gloves', 'band', 'dealer_table'): js(A / f'models/item/{n}.json', {'parent': 'builtin/entity', 'gui_light': 'front'})
for n in ('invitation_piece', 'invitation', 'golden_invitation', 'flyer', 'all_in_lacquer', 'roulette_lacquer'): js(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': M + 'item/' + n}})
for n in ('card_soldier', 'chip_golem', 'dice_bomb'): js(A / f'models/item/{n}_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
js(A / 'blockstates/dealer_table.json', {'variants': {'': {'model': M + 'block/dealer_table'}}})
js(A / 'models/block/dealer_table.json', {'textures': {'particle': 'minecraft:block/dark_oak_planks'}})
# ---- 건축 블록과 가구 ----------------------------------------------------------
DECOR = dict(dark_marble=('검은 대리석', 'Dark Marble'), light_marble=('크림 대리석', 'Cream Marble'), deco_floor=('별무늬 대리석 바닥', 'Starburst Marble Floor'), casino_carpet=('공작무늬 융단', 'Peacock Carpet'), damask=('다마스크 벽지', 'Damask Wall'), walnut=('호두나무 판', 'Walnut'), walnut_panel=('호두나무 장식판', 'Walnut Panel'), gold_frieze=('금장식 띠', 'Gold Frieze'), coffer=('우물천장', 'Coffered Ceiling'), facade_stone=('석회암 외벽', 'Limestone Facade'), facade_flute=('홈이 팬 외벽', 'Fluted Facade'), copper_scale=('비늘 구리 지붕', 'Copper Scale Roof'), stained_window=('색유리 창', 'Stained Window'), marble_stairs=('검은 대리석 계단', 'Dark Marble Stairs'), marble_slab=('검은 대리석 반 블록', 'Dark Marble Slab'),
    column_base=('기둥 받침', 'Column Base'), column=('대리석 기둥', 'Marble Column'), column_top=('기둥머리', 'Column Capital'), pilaster=('금줄 벽기둥', 'Gilded Pilaster'), wainscot=('호두나무 허리벽', 'Walnut Wainscot'), cornice=('천장 돌림띠', 'Cornice'), railing=('금 난간', 'Gold Railing'), sunburst=('햇살 장식', 'Sunburst Ornament'), grand_door=('활짝 열린 대문', 'Grand Door'), curtain=('붉은 휘장', 'Red Curtain'), marquee=('전구 간판띠', 'Marquee Lights'), sconce=('부채꼴 벽등', 'Fan Sconce'), ceiling_lamp=('천장등', 'Ceiling Lamp'), chandelier=('샹들리에', 'Chandelier'),
    slot_machine=('슬롯머신', 'Slot Machine'), poker_table=('포커 테이블', 'Poker Table'), stool=('벨벳 스툴', 'Velvet Stool'), armchair=('벨벳 안락의자', 'Velvet Armchair'), sofa=('벨벳 소파', 'Velvet Sofa'), bar=('바 카운터', 'Bar Counter'), bottle_shelf=('술병 선반', 'Bottle Shelf'), cashier=('환전 창구', 'Cashier Window'), piano=('그랜드 피아노', 'Grand Piano'), rope_post=('벨벳 줄 기둥', 'Velvet Rope'), planter=('야자 화분', 'Potted Palm'), spade_statue=('스페이드 상', 'Spade Statue'), vault_door=('금고문', 'Vault Door'), chip_pile=('칩 더미', 'Pile of Chips'), gold_pile=('금괴 더미', 'Pile of Gold Bars'), gears=('톱니 장식', 'Wall Gears'), fallen_chandelier=('떨어진 샹들리에', 'Fallen Chandelier'), rubble=('무너진 조각', 'Rubble'))
CUBES = list(DECOR)[:15]; ALL6 = lambda t: {'parent': 'minecraft:block/cube_all', 'textures': {'all': M + 'block/' + t}}
for n in CUBES:
    if n in ('deco_floor', 'casino_carpet'):
        parts = 4 if n == 'deco_floor' else 16
        for k in range(parts): js(A / f'models/block/{n}_{k}.json', ALL6(f'{n}_{k}'))
        js(A / f'blockstates/{n}.json', {'variants': {f'part={k}': {'model': M + f'block/{n}_{k}'} for k in range(parts)}}); js(A / f'models/item/{n}.json', {'parent': M + f'block/{n}_0'})
    elif n == 'marble_stairs':
        for suf, par in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')): js(A / f'models/block/{n}{suf}.json', {'parent': 'minecraft:block/' + par, 'textures': {k: M + 'block/dark_marble' for k in ('bottom', 'top', 'side')}})
        v = {}; Y = dict(east=0, south=90, west=180, north=270)
        for f, y in Y.items():
            for half in ('bottom', 'top'):
                for sh in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                    r = y; left = sh.endswith('left')
                    if half == 'bottom' and left: r -= 90
                    if half == 'top' and sh.endswith('right'): r += 90
                    e = {'model': M + 'block/' + n + ('_inner' if 'inner' in sh else '_outer' if 'outer' in sh else '')}
                    if half == 'top': e['x'] = 180
                    if r % 360: e['y'] = r % 360
                    if len(e) > 1: e['uvlock'] = True
                    v[f'facing={f},half={half},shape={sh}'] = e
        js(A / f'blockstates/{n}.json', {'variants': v}); js(A / f'models/item/{n}.json', {'parent': M + 'block/' + n})
    elif n == 'marble_slab':
        for suf, par in (('', 'slab'), ('_top', 'slab_top')): js(A / f'models/block/{n}{suf}.json', {'parent': 'minecraft:block/' + par, 'textures': {k: M + 'block/dark_marble' for k in ('bottom', 'top', 'side')}})
        js(A / f'blockstates/{n}.json', {'variants': {'type=bottom': {'model': M + 'block/marble_slab'}, 'type=top': {'model': M + 'block/marble_slab_top'}, 'type=double': {'model': M + 'block/dark_marble'}}}); js(A / f'models/item/{n}.json', {'parent': M + 'block/' + n})
    else: js(A / f'models/block/{n}.json', ALL6(n)); js(A / f'blockstates/{n}.json', {'variants': {'': {'model': M + 'block/' + n}}}); js(A / f'models/item/{n}.json', {'parent': M + 'block/' + n})
for n in list(DECOR)[15:]: js(A / f'models/item/{n}.json', {'parent': 'builtin/entity', 'gui_light': 'front'})
js(A / 'models/block/landmark.json', {'textures': {'particle': M + 'block/gold_frieze'}}); js(A / 'blockstates/landmark.json', {'variants': {'': {'model': M + 'block/landmark'}}})
for n in DECOR: js(DATA / f'loot_tables/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [pool(1, item(M + n), cond=[{'condition': 'minecraft:survives_explosion'}])]})
js(ROOT / 'assets/minecraft/atlases/blocks.json', {'sources': [{'type': 'minecraft:single', 'resource': M + 'entity/casino'}]})
js(ROOT / 'data/minecraft/tags/blocks/mineable/pickaxe.json', {'replace': False, 'values': [M + n for n in DECOR]})
ent('jackpot_mimic', pool(1, item('gold_ingot', 1, (4, 9))), pool(1, item('gold_nugget', 1, (8, 24))), pool(1, item(M + 'invitation_piece', 1, (2, 5))), pool(1, item('diamond', 1, (1, 2)), empty(1)))
js(A / 'models/item/jackpot_mimic_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
# ---- 이름 --------------------------------------------------------------------
T = [
('item.trick_casino.gloves.0', '낡은 딜러 장갑', 'Worn Dealer Gloves'), ('item.trick_casino.gloves.1', '숙련자의 장갑', "Adept's Gloves"), ('item.trick_casino.gloves.2', '마술사의 장갑', "Magician's Gloves"), ('item.trick_casino.gloves.3', '딜러의 황금 손', "The Dealer's Golden Hands"),
('item.trick_casino.band.0', '낡은 손목 밴드', 'Worn Wristband'), ('item.trick_casino.band.1', '하트 손목 밴드', 'Wristband of Hearts'), ('item.trick_casino.band.2', '다이아 손목 밴드', 'Wristband of Diamonds'), ('item.trick_casino.band.3', '올인 손목 밴드', 'All-In Wristband'),
('item.trick_casino.gloves', '장갑', 'Gloves'), ('item.trick_casino.band', '손목 밴드', 'Wristband'),
('item.trick_casino.invitation_piece', '초대장 조각', 'Torn Invitation'), ('item.trick_casino.invitation', '딜러의 초대장', "Dealer's Invitation"), ('item.trick_casino.golden_invitation', '황금 초대장', 'Golden Invitation'),
('item.trick_casino.flyer', '카지노 전단지', 'Casino Flyer'), ('item.trick_casino.casino_map', '버려진 카지노 지도', 'Abandoned Casino Map'),
('item.trick_casino.all_in_lacquer', '올인 도색', 'All-In Lacquer'), ('item.trick_casino.roulette_lacquer', '룰렛 도색', 'Roulette Lacquer'),
('item.trick_casino.card_soldier_spawn_egg', '카드 병정 생성 알', 'Card Soldier Spawn Egg'), ('item.trick_casino.chip_golem_spawn_egg', '칩 골렘 생성 알', 'Chip Golem Spawn Egg'), ('item.trick_casino.dice_bomb_spawn_egg', '주사위 폭탄 생성 알', 'Dice Bomb Spawn Egg'),
('block.trick_casino.dealer_table', '딜러 테이블', 'Dealer Table'),
('entity.trick_casino.card_soldier', '카드 병정', 'Card Soldier'), ('entity.trick_casino.chip_golem', '칩 골렘', 'Chip Golem'), ('entity.trick_casino.dice_bomb', '주사위 폭탄', 'Dice Bomb'), ('entity.trick_casino.dealer', '딜러', 'The Dealer'), ('entity.trick_casino.dealer.hard', '딜러 · 어려움', 'The Dealer · Hard'), ('entity.trick_casino.jackpot_mimic', '잭팟 미믹', 'Jackpot Mimic'), ('item.trick_casino.jackpot_mimic_spawn_egg', '잭팟 미믹 생성 알', 'Jackpot Mimic Spawn Egg'), ('message.trick_casino.slot', '초대장 조각 하나를 걸어야 돌아가요', 'It takes one torn invitation to spin'), ('message.trick_casino.fuse_need', '%s 장비가 두 개 더 필요해요', 'You need two more %s pieces'), ('message.trick_casino.fuse', '장비 셋이 %s(으)로 바뀌었어요', 'Three pieces became %s'), ('message.trick_casino.fuse_up', '등급 상승! %s', 'Upgraded! %s'), ('entity.trick_casino.shot', '날아온 패', 'Flying Hand'),
('rarity.trick_casino.common', '일반', 'Common'), ('rarity.trick_casino.rare', '희귀', 'Rare'), ('rarity.trick_casino.epic', '영웅', 'Epic'), ('rarity.trick_casino.legendary', '전설', 'Legendary'),
('affix.trick_casino.link', '무기 연계 시간 +%s초', 'Swap window +%ss'), ('affix.trick_casino.gain', '모멘텀 획득 +%s%%', 'Momentum gain +%s%%'), ('affix.trick_casino.keep', '모멘텀 감소 느려짐 %s%%', 'Momentum decay -%s%%'), ('affix.trick_casino.power', '무기 피해 +%s%%', 'Weapon damage +%s%%'), ('affix.trick_casino.crit', '치명타 확률 %s%%', 'Critical chance %s%%'), ('affix.trick_casino.leech', '준 피해의 %s%% 회복', 'Heal %s%% of damage'), ('affix.trick_casino.cross', '연계 직후 피해 +%s%%', 'After crossover +%s%%'), ('affix.trick_casino.speed', '이동 속도 +%s%%', 'Move speed +%s%%'), ('affix.trick_casino.health', '최대 체력 +%s', 'Max health +%s'), ('affix.trick_casino.guard', '받는 피해 -%s%%', 'Damage taken -%s%%'), ('affix.trick_casino.slayer', '처치 시 모멘텀 +%s', 'Momentum on kill +%s'), ('affix.trick_casino.boss', '보스 피해 +%s%%', 'Boss damage +%s%%'), ('affix.trick_casino.luck', '장비 행운 +%s%%', 'Gear luck +%s%%'),
('tooltip.trick_casino.unrolled', '손에 넣으면 옵션이 정해진다', 'Options are rolled once you pick it up'),
('tooltip.trick_casino.unique.0', '열 번 맞힐 때마다 카드 부채가 날아간다', 'Every 10th hit throws a fan of cards'), ('tooltip.trick_casino.unique.1', '모멘텀이 50% 빨리 차고, 90 이상이면 피해 +20%', 'Momentum fills 50% faster; at 90+ deal +20% damage'),
('tooltip.trick_casino.gear', '우클릭으로 끼기 · H 장비 화면', 'Right-click to wear · H for the gear screen'),
('tooltip.trick_casino.invitation_piece', '네 장을 모으면 초대장. 딜러 테이블에서 장비 옵션을 다시 굴릴 때도 쓴다', 'Four make an invitation. Also the stake for re-rolling gear at a Dealer Table'), ('tooltip.trick_casino.invitation', '딜러 테이블에 놓으면 딜러가 온다', 'Place it on a Dealer Table to call the Dealer'), ('tooltip.trick_casino.golden_invitation', '더 빠르고 강한 딜러. 전설 장비가 확정으로 나온다', 'A faster, stronger Dealer who always drops a legendary'),
('tooltip.trick_casino.flyer', '우클릭하면 가장 가까운 버려진 카지노의 지도가 된다', 'Right-click to turn it into a map to the nearest abandoned casino'), ('tooltip.trick_casino.all_in_lacquer', '검은 바탕에 금빛', 'Black and gold'), ('tooltip.trick_casino.roulette_lacquer', '짙은 붉은색에 장밋빛 금', 'Deep red and rose gold'), ('tooltip.trick_casino.lacquer', '왼손에 무기를 들고 우클릭. 한 번 더 쓰면 벗겨진다', 'Right-click with a weapon in the other hand. Use again to remove'),
('message.trick_casino.worn', '%s 착용', 'Wearing %s'), ('message.trick_casino.lacquer', '왼손에 여섯 무기 중 하나를 드세요', 'Hold one of the six weapons in the other hand'), ('message.trick_casino.no_casino', '가까운 곳에 카지노가 없어요', 'There is no casino nearby'), ('message.trick_casino.peaceful', '평화로움에서는 딜러가 오지 않아요', 'The Dealer does not come on Peaceful'), ('message.trick_casino.busy', '딜러가 이미 판을 벌이고 있어요', 'The Dealer is already playing'), ('message.trick_casino.table', '초대장을 놓기 · 장비로 우클릭: 옵션 다시 굴리기 · Shift+우클릭: 같은 등급 셋 합치기', 'Place an invitation · Use gear to re-roll it · Sneak-use to fuse three of a rarity'), ('message.trick_casino.price', '초대장 조각이 %s개 필요해요', 'You need %s torn invitations'), ('message.trick_casino.rerolled', '옵션을 다시 굴렸어요', 'Options re-rolled'),
('screen.trick_casino.gear', '장비', 'Gear'), ('screen.trick_casino.total', '합친 옵션', 'Total options'), ('screen.trick_casino.none', '장갑이나 손목 밴드를 끼면 옵션이 여기에 모여요. 카지노의 몹이 떨어뜨립니다.', 'Wear gloves or a wristband to see their options here. Casino mobs drop them.'), ('screen.trick_casino.empty.0', '장갑', 'Gloves'), ('screen.trick_casino.empty.1', '손목 밴드', 'Wristband'), ('screen.trick_casino.count', '옵션 %s개', '%s options'),
('key.trick_casino.gear', '장갑·손목 밴드 화면', 'Gloves & Wristband'),
('advancement.trick_casino.find_casino', '불 꺼진 간판', 'The Lights Are Out'), ('advancement.trick_casino.find_casino.desc', '버려진 카지노를 찾아내자', 'Find the abandoned casino'), ('advancement.trick_casino.beat_dealer', '하우스는 항상 이긴다?', 'The House Always Wins?'), ('advancement.trick_casino.beat_dealer.desc', '딜러를 쓰러뜨리자', 'Defeat the Dealer'),
]
S = [('card_throw', '카드가 날아옴', 'Cards fly'), ('card_land', '카드가 꽂힘', 'Card lands'), ('card_stab', '큰 카드가 내리꽂힘', 'Giant card stabs'), ('card_vanish', '카드로 흩어짐', 'Scatters into cards'), ('chip_land', '칩이 떨어짐', 'Chip lands'), ('chip_roll', '큰 칩이 굴러옴', 'Giant chip rolls'), ('chip_fall', '머리 위에서 무언가 떨어짐', 'Something falls from above'), ('chip_crash', '거대한 칩이 내리꽂힘', 'Giant chip crashes'), ('soldier_step', '카드 병정이 바스락거림', 'Card Soldier rustles'), ('soldier_hurt', '카드 병정이 맞음', 'Card Soldier hurts'), ('soldier_death', '카드 병정이 흩어짐', 'Card Soldier scatters'), ('spear', '창을 겨눔', 'Spear readied'), ('golem_step', '칩 골렘이 걸음', 'Chip Golem steps'), ('golem_hurt', '칩 골렘이 맞음', 'Chip Golem hurts'), ('golem_death', '칩 더미가 무너짐', 'Chips collapse'), ('golem_raise', '칩 골렘이 팔을 치켜듦', 'Chip Golem raises its fists'), ('golem_slam', '칩 골렘이 내리침', 'Chip Golem slams'), ('dice_hop', '주사위가 구름', 'Die rolls'), ('dice_fuse', '심지가 탐', 'Fuse burns'), ('dice_blast', '주사위가 터짐', 'Die explodes'), ('dealer_bow', '딜러가 인사함', 'The Dealer bows'), ('dealer_windup', '딜러가 패를 섞음', 'The Dealer shuffles'), ('dealer_hurt', '딜러가 맞음', 'The Dealer hurts'), ('dealer_shift', '판이 바뀜', 'The game changes'), ('dealer_all_in', '올인', 'All in'), ('dealer_break', '딜러의 자세가 무너짐', 'The Dealer staggers'), ('dealer_fall', '딜러가 무너짐', 'The Dealer falls'), ('finger_snap', '손가락을 튕김', 'Fingers snap'), ('knife_open', '발리송이 펼쳐짐', 'Balisong opens'), ('blade_rush', '칼날이 지나감', 'Blade rushes past'), ('cube_rise', '큐브가 떠오름', 'Cube rises'), ('floor_turn', '바닥이 돌아감', 'Floor turns'), ('gear_wear', '장비를 낌', 'Gear worn'), ('gear_reroll', '룰렛 구슬이 멈춤', 'Roulette ball settles'), ('table_spin', '룰렛이 돌아감', 'Roulette spins'), ('lacquer', '도색을 입힘', 'Lacquer applied'), ('crit', '치명타', 'Critical hit'), ('gear_fuse', '장비가 합쳐짐', 'Gear fuses'), ('slot_spin', '릴이 돌아감', 'Reels spin'), ('slot_stop', '릴이 멈춤', 'Reels stop'), ('slot_win', '잭팟', 'Jackpot'), ('mimic_wake', '슬롯머신이 벌떡 일어남', 'Slot machine awakens'), ('mimic_tired', '잭팟 미믹이 헐떡임', 'Jackpot Mimic pants'), ('music_dealer_1', '♪ 첫 번째 패', '♪ First Hand'), ('music_dealer_2', '♪ 판돈을 올려라', '♪ Raise the Stakes'), ('music_dealer_3', '♪ 올인', '♪ All In')]
for i, lang in ((1, 'ko_kr'), (2, 'en_us')): js(A / f'lang/{lang}.json', {**{t[0]: t[i] for t in T}, **{'subtitles.trick_casino.' + s[0]: s[i] for s in S}, **{'block.trick_casino.' + n: v[i - 1] for n, v in DECOR.items()}, 'block.trick_casino.landmark': ('카지노 상징물', 'Casino Landmark')[i - 1]})
# ---- 아이콘 -------------------------------------------------------------------
OUT = A / 'textures/item'; OUT.mkdir(parents=True, exist_ok=True)
def hx(c, h, a=1.): c.set_source_rgba((h >> 16 & 255) / 255, (h >> 8 & 255) / 255, (h & 255) / 255, a)
def grad(c, x0, y0, x1, y1, *stops):
    g = cairo.LinearGradient(x0, y0, x1, y1)
    for t, h in stops: g.add_color_stop_rgb(t, (h >> 16 & 255) / 255, (h >> 8 & 255) / 255, (h & 255) / 255)
    c.set_source(g)
def rr(c, x, y, w, h, r): c.new_sub_path(); c.arc(x + w - r, y + r, r, -math.pi / 2, 0); c.arc(x + w - r, y + h - r, r, 0, math.pi / 2); c.arc(x + r, y + h - r, r, math.pi / 2, math.pi); c.arc(x + r, y + r, r, math.pi, 1.5 * math.pi); c.close_path()
def spade(c, x, y, r):
    c.save(); c.translate(x, y); c.scale(r, -r); c.new_path(); c.move_to(0, 1); c.curve_to(-.2, .55, -1, .2, -1, -.35); c.curve_to(-1, -.85, -.3, -.9, -.08, -.42); c.curve_to(-.1, -.8, -.2, -.95, -.36, -1.05); c.line_to(.36, -1.05); c.curve_to(.2, -.95, .1, -.8, .08, -.42); c.curve_to(.3, -.9, 1, -.85, 1, -.35); c.curve_to(1, .2, .2, .55, 0, 1); c.close_path(); c.restore()
def icon(name, draw):
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, 128, 128); c = cairo.Context(s); draw(c); s.write_to_png(str(OUT / f'{name}.png')); (OUT / f'{name}.png.mcmeta').unlink(missing_ok=True); return s
GOLD = ((0, 0xFFF0B8), (.35, 0xE0A93A), (.6, 0xFFE08A), (1, 0xA8741E))
def card(c, base, line, clip=None):
    c.save(); c.translate(64, 64); c.rotate(-.20); c.translate(-64, -64)
    if clip: clip(c); c.clip()
    rr(c, 28, 10, 72, 108, 8); grad(c, 28, 10, 100, 118, *base); c.fill()
    grad(c, 28, 10, 100, 118, *line); c.set_line_width(2.6); rr(c, 33, 15, 62, 98, 5); c.stroke(); c.set_line_width(1.2); rr(c, 37, 19, 54, 90, 3); c.stroke()
    spade(c, 64, 60, 19); c.fill()
    for y, k in ((28, 1), (100, -1)):
        c.set_line_width(2); c.move_to(46, y); c.curve_to(54, y - 7 * k, 74, y - 7 * k, 82, y); c.stroke()
    c.restore()
BLACK = ((0, 0x34313A), (.5, 0x17151B), (1, 0x0C0B0F))
def torn(c): c.move_to(20, 0); c.line_to(110, 0); c.line_to(108, 58); [c.line_to(108 - i * 9, 58 + (7 if i % 2 else -2) + i * 2.4) for i in range(1, 10)]; c.line_to(20, 78); c.close_path()
def piece(c): c.translate(6, 24); card(c, BLACK, GOLD, torn)
def seal(c, h): c.arc(88, 96, 15, 0, 7); g = cairo.RadialGradient(84, 91, 2, 88, 96, 16); [g.add_color_stop_rgb(t, *[(v >> s & 255) / 255 for s in (16, 8, 0)]) for t, v in h]; c.set_source(g); c.fill(); hx(c, 0x3A0408, .55); spade(c, 88, 96, 7.5); c.fill()
icon('invitation_piece', piece)
icon('invitation', lambda c: (card(c, BLACK, GOLD), seal(c, ((0, 0xF04A4A), (.6, 0xB81624), (1, 0x7A0A14)))))
icon('golden_invitation', lambda c: (card(c, ((0, 0xFFF4C4), (.3, 0xF0BC48), (.55, 0xFFE79A), (1, 0xB07A20)), ((0, 0x6A3A08), (1, 0x3A1E04))), seal(c, ((0, 0x4A4450), (.6, 0x1C1A20), (1, 0x08070A)))))
def flyer(c):
    c.translate(64, 64); c.rotate(.12); c.translate(-64, -64); c.move_to(26, 10); c.curve_to(50, 14, 78, 6, 102, 11); c.line_to(103, 117); c.curve_to(80, 121, 50, 113, 25, 118); c.close_path(); grad(c, 26, 10, 103, 118, (0, 0xF7EACB), (.55, 0xEBD6A6), (1, 0xD2B27C)); c.fill()
    hx(c, 0xA8182A); c.rectangle(33, 20, 63, 17); c.fill(); c.select_font_face('DejaVu Sans', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(13.5); hx(c, 0xFFF0CC); c.move_to(37, 33.5); c.show_text('CASINO')
    for i in range(24): a = i * math.pi / 12; c.move_to(64, 70); c.arc(64, 70, 27, a, a + math.pi / 12); c.close_path(); hx(c, 0x18161A if i % 2 else 0xB81A2A); c.fill()
    grad(c, 40, 46, 90, 96, *GOLD); c.arc(64, 70, 12, 0, 7); c.fill(); c.set_line_width(3); c.new_path(); c.arc(64, 70, 28, 0, 7); c.stroke(); hx(c, 0x6A4A20, .75); [(c.rectangle(38, y, w, 3), c.fill()) for y, w in ((103, 52), (109, 36))]
icon('flyer', flyer)
def can(body, cap, label):
    def d(c):
        c.translate(64, 64); c.rotate(.22); c.translate(-64, -64); rr(c, 40, 40, 48, 80, 7); grad(c, 40, 0, 88, 0, (0, body[1]), (.25, body[0]), (.45, body[2]), (.7, body[1]), (1, body[3])); c.fill()
        grad(c, 40, 0, 88, 0, *GOLD); c.rectangle(40, 44, 48, 5); c.fill(); c.rectangle(40, 110, 48, 5); c.fill(); spade(c, 64, 80, 17); c.fill()
        rr(c, 46, 27, 36, 14, 4); grad(c, 46, 0, 82, 0, (0, 0x6A6E78), (.35, 0xE2E6EE), (1, 0x5A5E68)); c.fill(); rr(c, 54, 11, 20, 18, 4); grad(c, 54, 0, 74, 0, (0, cap[1]), (.4, cap[0]), (1, cap[1])); c.fill(); hx(c, 0x101014); c.arc(57, 18, 2.4, 0, 7); c.fill()
        hx(c, label, .85); [(c.arc(x, y, r, 0, 7), c.fill()) for x, y, r in ((44, 15, 4), (34, 10, 5.5), (33, 20, 3.6), (22, 14, 5), (24, 25, 3))]
    return d
icon('all_in_lacquer', can((0x4A4650, 0x17151B, 0x6A6470, 0x08070A), (0xFFE08A, 0xB07A20), 0xF0BC48)); icon('roulette_lacquer', can((0xE0404E, 0x8E1020, 0xFF7A82, 0x4E0610), (0xFFC0A0, 0xB0604A), 0xD82A3A))
