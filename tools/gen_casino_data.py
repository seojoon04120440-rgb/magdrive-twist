"""카지노의 전리품, 조합법, 이름, 모델 JSON 과 아이콘(128px)."""
import json, math, pathlib, cairocffi as cairo
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'; A = ROOT / 'assets/trick_casino'; DATA = ROOT / 'data/trick_casino'
def js(p, d): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(d, indent=2, ensure_ascii=False) + '\n')
M = 'trick_casino:'
TRICK_FINISH = {'chip_card': (2331226, 16769162), 'card_cube': (4609776, 10154239), 'cube_chip': (15745072, 16765024), 'yoyo_chip': (1098964, 16751328), 'yoyo_card': (16751816, 16774394), 'card_yoyo': (11857472, 16318384), 'balisong_chip': (6187132, 15267071), 'balisong_card': (12587560, 16747152), 'yoyo_balisong': (1791408, 5957887), 'pen_balisong': (1841190, 4190406), 'balisong_pen': (16181452, 9071162), 'pen_chip': (12907263, 8035071), 'pen_card': (16745540, 16730800)}
TAROT = ('fool', 'magician', 'hermit', 'wheel', 'hanged', 'death', 'tower', 'sun'); SKILL = ('drop', 'rain', 'spin', 'hands', 'jackpot', 'vault', 'train', 'golem', 'puppet', 'joker')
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
    pool(1, item(M + 'smoke_bomb', 1, (1, 3)), empty(2)),
    pool(1, gear('gloves', 0, 5), gear('band', 0, 5), gear('gloves', 1, 3), gear('band', 1, 3), empty(12))]})
js(DATA / 'loot_tables/chests/casino_vault.json', {'type': 'minecraft:chest', 'pools': [
    pool((4, 7), item('gold_ingot', 12, (2, 8)), item('emerald', 8, (2, 7)), item('diamond', 4, (1, 3)), item('golden_carrot', 6, (3, 8)), item('golden_apple', 4), item('experience_bottle', 6, (3, 8)), item('ender_pearl', 3, (1, 3))),
    pool(1, gear('gloves', 1, 8), gear('band', 1, 8), gear('gloves', 2, 4), gear('band', 2, 4), gear('gloves', 3, 1), gear('band', 3, 1)),
    pool(1, item(M + 'invitation_piece', 1, (2, 4))),
    pool(1, item(M + 'smoke_bomb', 6, (2, 5)), item(M + 'joker_card', 2), item(M + 'mark_card', 2), item(M + 'step_card', 1), empty(5)),
    pool(1, *[item(M + 'tarot_' + t) for t in TAROT], empty(24)),
    pool(1, item(M + 'roulette_lacquer', 14), item('magdrive_twist:magdrive_cube', 2), item('cardistry_deck:cardistry_deck', 2), item('trick_yoyo:trick_yoyo', 2), item('trick_pen:trick_pen', 2), empty(38))]})
VIP = lambda good: {'type': 'minecraft:chest', 'pools': [
    pool((4, 6) if good else (3, 5), item('gold_ingot', 12, (3, 9) if good else (2, 5)), item('emerald', 8, (3, 8) if good else (1, 4)), item('diamond', 5 if good else 2, (1, 4) if good else (1, 2)), item('golden_carrot', 6, (4, 9)), item('golden_apple', 5 if good else 3), item('experience_bottle', 6, (4, 10)), item('ender_pearl', 3, (1, 4)), *([item('netherite_scrap', 1), item('enchanted_golden_apple', 1)] if good else [])),
    pool(1, *([gear('gloves', 2, 6), gear('band', 2, 6), gear('gloves', 3, 2), gear('band', 3, 2), *[item(M + k, 1, f=[{'function': 'minecraft:set_nbt', 'tag': '{Rarity:3,Curse:"?"}'}]) for k in ('gloves', 'band')]] if good else [gear('gloves', 1, 6), gear('band', 1, 6), gear('gloves', 2, 2), gear('band', 2, 2)])),
    pool(1, *[item(M + 'tarot_' + t) for t in TAROT], empty(10 if good else 40)), pool(1, item(M + 'invitation_piece', 1, (2, 4) if good else (1, 2))), pool(1, item(M + 'joker_card', 3 if good else 1), item(M + 'smoke_bomb', 4, (2, 4)), empty(4))]}
js(DATA / 'loot_tables/chests/vip_safe.json', VIP(False)); js(DATA / 'loot_tables/chests/vip_risk.json', VIP(True)); js(DATA / 'loot_tables/chests/train.json', VIP(True))
def ent(name, *pools): js(DATA / f'loot_tables/entities/{name}.json', {'type': 'minecraft:entity', 'pools': list(pools)})
loot = [{'function': 'minecraft:looting_enchant', 'count': {'min': 0, 'max': 1}}]
ent('card_soldier', pool(1, item('paper', 1, (0, 2), loot)), pool(1, item(M + 'invitation_piece'), cond=chance(.30, .05)), pool(1, item('gold_nugget', 1, (1, 4)), cond=chance(.4)), pool(1, item(M + 'flyer'), cond=chance(.05, .01)), pool(1, item(M + 'train_ticket'), cond=chance(.03, .01)))
ent('dice_bomb', pool(1, item('gunpowder', 1, (1, 2), loot)), pool(1, item(M + 'invitation_piece'), cond=chance(.22, .05)))
ent('chip_golem', pool(1, item('gold_nugget', 1, (4, 11), loot)), pool(1, item(M + 'invitation_piece', 1, (1, 2)), cond=chance(.85, .05)), pool(1, item('gold_ingot', 1, (1, 2)), cond=chance(.35)))
for n in ('vault_keeper', 'conductor'): ent(n, pool(1, item('gold_ingot', 1, (12, 24))), pool(1, item('diamond', 1, (3, 7))), pool(1, item('emerald', 1, (6, 14))), pool(1, item('enchanted_golden_apple', 1), item('golden_apple', 4, (2, 4))))
for n in ('cube_golem', 'puppeteer', 'joker'): ent(n, pool(1, item('gold_ingot', 1, (12, 24))), pool(1, item('diamond', 1, (4, 9))), pool(1, item('emerald', 1, (6, 14))), pool(1, item('enchanted_golden_apple', 2 if n == 'joker' else 1), item('golden_apple', 3, (2, 4))), *([pool(1, item('netherite_ingot', 1, (1, 2)))] if n == 'joker' else []))
ent('cubelet', pool(1, item(M + 'cube_part'), cond=chance(.42, .06)), pool(1, item('redstone', 1, (0, 2), loot)), pool(1, item('iron_nugget', 1, (1, 4)), cond=chance(.4)))
ent('puppet', pool(1, item(M + 'puppet_thread'), cond=chance(.42, .06)), pool(1, item('stick', 1, (0, 2), loot)), pool(1, item('string', 1, (1, 2)), cond=chance(.4)))
def place(name, part, common, lacquer):
    js(DATA / f'loot_tables/chests/{name}.json', {'type': 'minecraft:chest', 'pools': [pool((3, 6), *common, item('bread', 6, (1, 4)), item('experience_bottle', 4, (1, 3)), item('emerald', 4, (1, 3))), pool(1, item(M + part, 1, (1, 2))), pool(1, item(M + 'smoke_bomb', 1, (1, 3)), empty(2)), pool(1, gear('gloves', 0, 4), gear('band', 0, 4), gear('gloves', 1, 4), gear('band', 1, 4), empty(10))]})
    js(DATA / f'loot_tables/chests/{name}_vault.json', {'type': 'minecraft:chest', 'pools': [pool((4, 7), item('gold_ingot', 10, (2, 8)), item('emerald', 8, (2, 7)), item('diamond', 4, (1, 3)), item('golden_carrot', 6, (3, 8)), item('golden_apple', 4), *common), pool(1, item(M + part, 1, (2, 3))), pool(1, gear('gloves', 1, 7), gear('band', 1, 7), gear('gloves', 2, 5), gear('band', 2, 5), gear('gloves', 3, 1), gear('band', 3, 1)), pool(1, *[item(M + 'tarot_' + t) for t in TAROT], empty(20)), pool(1, item(M + lacquer, 1), empty(9))]})
place('factory', 'cube_part', [item('iron_ingot', 12, (2, 7)), item('redstone', 10, (3, 10)), item('copper_ingot', 8, (3, 9)), item('coal', 8, (2, 8))], 'sticker_lacquer')
place('theatre', 'puppet_thread', [item('gold_nugget', 10, (4, 14)), item('string', 10, (2, 7)), item('paper', 6, (1, 5)), item('red_wool', 5, (1, 4)), item('candle', 5, (1, 4))], 'curtain_lacquer')
js(DATA / 'loot_tables/chests/joker.json', {'type': 'minecraft:chest', 'pools': [pool((5, 8), item('gold_ingot', 10, (4, 12)), item('emerald', 8, (4, 10)), item('diamond', 8, (2, 6)), item('netherite_scrap', 3, (1, 2)), item('golden_apple', 6, (1, 3)), item('enchanted_golden_apple', 1), item('experience_bottle', 6, (6, 14))),
    pool(1, gear('gloves', 2, 4), gear('band', 2, 4), gear('gloves', 3, 4), gear('band', 3, 4), *[item(M + k, 2, f=[{'function': 'minecraft:set_nbt', 'tag': '{Rarity:3,Curse:"?"}'}]) for k in ('gloves', 'band')]), pool(1, *[item(M + 'tarot_' + t) for t in TAROT]), pool(1, *[item(M + k) for k in ('all_in_lacquer', 'roulette_lacquer', 'house_lacquer', 'bullion_lacquer', 'ghost_lacquer', 'sticker_lacquer', 'curtain_lacquer')], empty(3)), pool(1, item(M + 'joker_card', 2), item(M + 'smoke_bomb', 3, (3, 6)))]})
ent('dealer', pool(1, item('gold_ingot', 1, (8, 16))), pool(1, item('diamond', 1, (2, 5))), pool(1, item('emerald', 1, (5, 12))), pool(1, item('enchanted_golden_apple', 1), item('golden_apple', 5, (1, 3))))
js(DATA / 'loot_tables/blocks/dealer_table.json', {'type': 'minecraft:block', 'pools': [pool(1, item(M + 'dealer_table'), cond=[{'condition': 'minecraft:survives_explosion'}])]})
js(ROOT / 'data/minecraft/tags/blocks/mineable/axe.json', {'replace': False, 'values': [M + 'dealer_table']})
# ---- 조합 --------------------------------------------------------------------
js(DATA / 'recipes/invitation.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': M + 'invitation_piece'}] * 4, 'result': {'item': M + 'invitation', 'count': 1}})
js(DATA / 'recipes/vip_card.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['GPG', 'PIP', 'GPG'], 'key': {'G': {'item': 'minecraft:gold_ingot'}, 'P': {'item': M + 'invitation_piece'}, 'I': {'item': 'minecraft:ink_sac'}}, 'result': {'item': M + 'vip_card', 'count': 1}})
js(DATA / 'recipes/train_ticket.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'minecraft:paper'}, {'item': 'minecraft:soul_sand'}, {'item': 'minecraft:gold_nugget'}, {'item': M + 'invitation_piece'}], 'result': {'item': M + 'train_ticket', 'count': 1}})
js(DATA / 'recipes/flyer.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'minecraft:paper'}, {'item': 'minecraft:red_dye'}, {'item': 'minecraft:gold_nugget'}], 'result': {'item': M + 'flyer', 'count': 1}})
def shaped(name, pattern, n=1, **key): js(DATA / f'recipes/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern, 'key': {k: {'item': v if ':' in v else 'minecraft:' + v} for k, v in key.items()}, 'result': {'item': M + name, 'count': n}})
shaped('mark_card', [' P ', 'GEG', ' P '], P='paper', G='gold_ingot', E='ender_pearl')
shaped('smoke_bomb', [' S ', 'GIG', ' P '], 4, S='string', G='gunpowder', I='ink_sac', P='paper')
shaped('joker_card', ['RIK', 'IDI', 'KIR'], R='red_dye', K='black_dye', I=M + 'invitation_piece', D='diamond')
shaped('step_card', ['PFP', 'GSG', 'PFP'], P='paper', F='feather', G='gold_ingot', S='slime_ball')
shaped('training_dummy', [' H ', 'SWS', ' I '], H='hay_block', S='stick', W='red_wool', I='iron_ingot')
shaped('display_stand', ['GGG', ' Q ', 'BBB'], G='gold_ingot', Q='quartz_pillar', B='polished_blackstone')
def shapeless(name, *parts): js(DATA / f'recipes/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': v if ':' in v else 'minecraft:' + v} for v in parts], 'result': {'item': M + name, 'count': 1}})
shaped('unstable_core', [' P ', 'PRP', ' P '], P=M + 'cube_part', R='redstone_block'); shapeless('stage_ticket', 'paper', *[M + 'puppet_thread'] * 4)
shapeless('blueprint', 'paper', 'redstone', 'iron_ingot'); shapeless('playbill', 'paper', 'string', 'gold_nugget'); shapeless('joker_mask', M + 'dealer_shard', M + 'cube_shard', M + 'puppet_shard')
shaped('battle_ring', ['RNR', 'GIG', 'BBB'], R='red_wool', N='note_block', G='gold_ingot', I=M + 'invitation_piece', B='polished_blackstone')
# ---- 업적 --------------------------------------------------------------------
def adv(name, icon, parent, frame, crit, nbt=None):
    d = {'display': {'icon': {'item': icon, **({'nbt': nbt} if nbt else {})}, 'title': {'translate': f'advancement.trick_casino.{name}'}, 'description': {'translate': f'advancement.trick_casino.{name}.desc'}, 'frame': frame}, 'criteria': {'done': crit}}
    if parent: d['parent'] = parent
    else: d['display']['background'] = 'minecraft:textures/block/polished_blackstone_bricks.png'
    js(DATA / f'advancements/{name}.json', d)
player = lambda p: [{'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': p}]
adv('find_casino', M + 'flyer', None, 'task', {'trigger': 'minecraft:location', 'conditions': {'player': player({'location': {'structure': M + 'casino'}})}})
kill = lambda e: {'trigger': 'minecraft:player_killed_entity', 'conditions': {'entity': player({'type': M + e})}}
adv('vip', M + 'vip_card', M + 'beat_dealer', 'task', {'trigger': 'minecraft:changed_dimension', 'conditions': {'to': M + 'underground'}})
adv('vault_keeper', M + 'bullion_lacquer', M + 'vip', 'challenge', kill('vault_keeper'))
adv('conductor', M + 'train_ticket', M + 'vip', 'challenge', kill('conductor'))
adv('true_dealer', M + 'house_lacquer', M + 'beat_dealer', 'challenge', {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [M + 'house_lacquer']}]}})
adv('beat_dealer', M + 'invitation', M + 'find_casino', 'challenge', {'trigger': 'minecraft:player_killed_entity', 'conditions': {'entity': player({'type': M + 'dealer'})}})
adv('find_factory', M + 'blueprint', M + 'find_casino', 'task', {'trigger': 'minecraft:location', 'conditions': {'player': player({'location': {'structure': M + 'factory'}})}}); adv('find_theatre', M + 'playbill', M + 'find_casino', 'task', {'trigger': 'minecraft:location', 'conditions': {'player': player({'location': {'structure': M + 'theatre'}})}})
adv('cube_golem', M + 'unstable_core', M + 'find_factory', 'challenge', kill('cube_golem')); adv('puppeteer', M + 'stage_ticket', M + 'find_theatre', 'challenge', kill('puppeteer')); adv('joker', M + 'joker_mask', M + 'beat_dealer', 'challenge', kill('joker'))
# 두 번째 탭: 연계와 링. 보상은 도색
WEAPONS = ['magdrive_twist:magdrive_cube', 'cardistry_deck:cardistry_deck', 'trick_chip:trick_chip', 'trick_yoyo:trick_yoyo', 'flipping_balisong:flipping_balisong', 'trick_pen:trick_pen']
trick = lambda n: {'trigger': M + 'trick', 'conditions': {'trick': n}}
def deed(name, icon, parent, frame, crit, prize=None, xp=0, hidden=False):
    d = {'display': {'icon': {'item': icon}, 'title': {'translate': f'advancement.trick_casino.trick/{name}'}, 'description': {'translate': f'advancement.trick_casino.trick/{name}.desc'}, 'frame': frame}, 'criteria': crit}
    if parent: d['parent'] = M + 'trick/' + parent
    else: d['display'].update(background=M + 'textures/block/noir_damask.png', show_toast=False, announce_to_chat=False); d['requirements'] = [list(crit)]
    if prize: d['rewards'] = {'loot': [M + 'rewards/' + name], 'experience': xp}; js(DATA / f'loot_tables/rewards/{name}.json', {'type': 'minecraft:advancement_reward', 'pools': prize})
    elif xp: d['rewards'] = {'experience': xp}
    js(DATA / f'advancements/trick/{name}.json', d)
deed('root', M + 'battle_ring', None, 'task', {w.split(':')[1]: {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [w]}]}} for w in WEAPONS})
up = {'chip_card': 'root', 'card_cube': 'chip_card', 'cube_chip': 'card_cube', 'yoyo_chip': 'root', 'yoyo_card': 'yoyo_chip', 'card_yoyo': 'yoyo_card', 'balisong_chip': 'root', 'balisong_card': 'balisong_chip', 'yoyo_balisong': 'balisong_card', 'pen_chip': 'root', 'pen_card': 'pen_chip', 'pen_balisong': 'pen_card', 'balisong_pen': 'pen_balisong'}
for k, p_ in up.items(): deed(k, M + k + '_lacquer', p_, 'goal', {'done': trick(k)}, [pool(1, item(M + k + '_lacquer'))], 30)
deed('master', M + 'master_lacquer', 'root', 'challenge', {k: trick(k) for k in up}, [pool(1, item(M + 'master_lacquer'))], 300)
tarots = [pool(1, *[item(M + 'tarot_' + t) for t in TAROT])]
deed('ring', M + 'battle_ring', 'root', 'task', {'done': trick('ring')}, None, 20); deed('ring_3', M + 'battle_ring', 'ring', 'goal', {'done': trick('ring_3')}, tarots, 60); deed('ring_5', M + 'champion_lacquer', 'ring_3', 'challenge', {'done': trick('ring_5')}, [pool(1, item(M + 'champion_lacquer'))], 200)
deed('one_man_show', M + 'joker_card', 'ring', 'goal', {'done': trick('one_man_show')}, [pool(1, item(M + 'joker_card'))], 100); deed('duel', 'minecraft:golden_sword', 'ring', 'goal', {'done': trick('duel')}, None, 50)
deed('show', 'minecraft:firework_rocket', 'root', 'task', {'done': trick('show')}, None, 10); deed('finisher', M + 'boss_card_hands', 'show', 'goal', {'done': trick('finisher')}, None, 50)
deed('mastery_2', 'minecraft:experience_bottle', 'show', 'task', {'done': trick('mastery_2')}, None, 30); deed('mastery_5', 'minecraft:nether_star', 'mastery_2', 'challenge', {'done': trick('mastery_5')}, tarots, 200)
deed('grand', M + 'joker_mask', 'finisher', 'challenge', {e: kill(e) for e in ('jackpot_mimic', 'vault_keeper', 'conductor', 'dealer', 'cube_golem', 'puppeteer', 'joker')}, [pool(1, gear('gloves', 3, 1)), pool(1, gear('band', 3, 1))], 500)
# ---- 모델 --------------------------------------------------------------------
for n in ('gloves', 'band', 'dealer_table'): js(A / f'models/item/{n}.json', {'parent': 'builtin/entity', 'gui_light': 'front'})
for n in (*(k + '_lacquer' for k in TRICK_FINISH), 'champion_lacquer', 'master_lacquer', 'blueprint', 'playbill', 'cube_part', 'puppet_thread', 'unstable_core', 'stage_ticket', 'dealer_shard', 'cube_shard', 'puppet_shard', 'joker_mask', 'sticker_lacquer', 'curtain_lacquer', 'joker_lacquer', 'invitation_piece', 'invitation', 'golden_invitation', 'flyer', 'all_in_lacquer', 'roulette_lacquer', 'house_lacquer', 'bullion_lacquer', 'ghost_lacquer', 'vip_card', 'train_ticket', 'mark_card', 'smoke_bomb', 'joker_card', 'step_card', 'training_dummy', *('tarot_' + t for t in TAROT), *('boss_card_' + k for k in SKILL)): js(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': M + 'item/' + n}})
for n in ('card_soldier', 'chip_golem', 'dice_bomb', 'cubelet', 'puppet', 'cube_golem', 'puppeteer', 'joker'): js(A / f'models/item/{n}_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
js(A / 'blockstates/dealer_table.json', {'variants': {'': {'model': M + 'block/dealer_table'}}})
js(A / 'models/block/dealer_table.json', {'textures': {'particle': 'minecraft:block/dark_oak_planks'}})
# ---- 건축 블록과 가구 ----------------------------------------------------------
DECOR = dict(dark_marble=('검은 대리석', 'Dark Marble'), light_marble=('크림 대리석', 'Cream Marble'), deco_floor=('별무늬 대리석 바닥', 'Starburst Marble Floor'), casino_carpet=('공작무늬 융단', 'Peacock Carpet'), damask=('다마스크 벽지', 'Damask Wall'), walnut=('호두나무 판', 'Walnut'), walnut_panel=('호두나무 장식판', 'Walnut Panel'), gold_frieze=('금장식 띠', 'Gold Frieze'), coffer=('우물천장', 'Coffered Ceiling'), facade_stone=('석회암 외벽', 'Limestone Facade'), facade_flute=('홈이 팬 외벽', 'Fluted Facade'), copper_scale=('비늘 구리 지붕', 'Copper Scale Roof'), stained_window=('색유리 창', 'Stained Window'), marble_stairs=('검은 대리석 계단', 'Dark Marble Stairs'), marble_slab=('검은 대리석 반 블록', 'Dark Marble Slab'),
    column_base=('기둥 받침', 'Column Base'), column=('대리석 기둥', 'Marble Column'), column_top=('기둥머리', 'Column Capital'), pilaster=('금줄 벽기둥', 'Gilded Pilaster'), wainscot=('호두나무 허리벽', 'Walnut Wainscot'), cornice=('천장 돌림띠', 'Cornice'), railing=('금 난간', 'Gold Railing'), sunburst=('햇살 장식', 'Sunburst Ornament'), grand_door=('활짝 열린 대문', 'Grand Door'), curtain=('붉은 휘장', 'Red Curtain'), marquee=('전구 간판띠', 'Marquee Lights'), sconce=('부채꼴 벽등', 'Fan Sconce'), ceiling_lamp=('천장등', 'Ceiling Lamp'), chandelier=('샹들리에', 'Chandelier'),
    slot_machine=('슬롯머신', 'Slot Machine'), poker_table=('포커 테이블', 'Poker Table'), stool=('벨벳 스툴', 'Velvet Stool'), armchair=('벨벳 안락의자', 'Velvet Armchair'), sofa=('벨벳 소파', 'Velvet Sofa'), bar=('바 카운터', 'Bar Counter'), bottle_shelf=('술병 선반', 'Bottle Shelf'), cashier=('환전 창구', 'Cashier Window'), piano=('그랜드 피아노', 'Grand Piano'), rope_post=('벨벳 줄 기둥', 'Velvet Rope'), planter=('야자 화분', 'Potted Palm'), spade_statue=('스페이드 상', 'Spade Statue'), vault_door=('금고문', 'Vault Door'), chip_pile=('칩 더미', 'Pile of Chips'), gold_pile=('금괴 더미', 'Pile of Gold Bars'), gears=('톱니 장식', 'Wall Gears'), fallen_chandelier=('떨어진 샹들리에', 'Fallen Chandelier'), rubble=('무너진 조각', 'Rubble'),
    noir_damask=('검은 다마스크 벽지', 'Noir Damask Wall'), malachite=('공작석', 'Malachite'), gold_tile=('금 타일', 'Gold Tile'), train_lacquer=('청록 옻칠판', 'Teal Lacquer Panel'), lattice=('접이식 살문', 'Lift Lattice'), sign_safe=('초록 하트 표지', 'Green Heart Sign'), sign_risk=('붉은 다이아 표지', 'Red Diamond Sign'), fish_tank=('수조', 'Fish Tank'), lift_panel=('승강기 단추', 'Lift Panel'), train_seat=('열차 좌석', 'Train Seat'), train_window=('열차 창', 'Train Window'), luggage=('여행 가방 더미', 'Pile of Luggage'), coal_pile=('석탄 더미', 'Pile of Coal'), ghost_lamp=('차장의 등', "Conductor's Lamp"), display_stand=('무기 진열대', 'Weapon Stand'), battle_ring=('트릭 배틀 링', 'Trick Battle Ring'),
    factory_brick=('그을린 벽돌', 'Sooty Brick'), steel_plate=('강철판', 'Steel Plate'), hazard_plate=('경고 줄무늬 강철판', 'Hazard Steel Plate'), factory_floor=('금 간 콘크리트', 'Cracked Concrete'), sheet_roof=('녹슨 골함석', 'Rusty Sheet Roof'), factory_glass=('공장 유리창', 'Factory Window'), steel_stairs=('강철 계단', 'Steel Stairs'), girder=('H 형강', 'Girder'), truss=('트러스', 'Truss'), conveyor=('컨베이어', 'Conveyor'), pipe=('황동 관', 'Brass Pipe'), robot_arm=('조립 팔', 'Assembly Arm'), hook=('사슬 갈고리', 'Chain Hook'), factory_lamp=('갓등', 'Factory Lamp'), cube_crate=('큐브 상자', 'Crate of Cubes'), control_desk=('조종대', 'Control Desk'), press=('스티커 프레스', 'Sticker Press'), assembler=('큐브 조립대', 'Cube Assembler'),
    theatre_wall=('극장 벽지', 'Theatre Wall'), stage_planks=('무대 마루', 'Stage Planks'), night_canvas=('밤하늘 배경막', 'Night Sky Backdrop'), gilded_plaster=('금박 회벽', 'Gilded Plaster'), theatre_seat=('극장 의자', 'Theatre Seat'), footlight=('무대 앞 조명', 'Footlights'), spotlight=('스포트라이트', 'Spotlight'), hanging_puppet=('매달린 인형', 'Hanging Puppet'), prop_tree=('합판 나무', 'Stage Tree'), prop_cloud=('합판 구름', 'Stage Cloud'), opera_box=('특별석 난간', 'Opera Box'), stage_box=('인형극 상자', 'Puppet Stage'), tent_stripe=('천막 줄무늬 천', 'Striped Canvas'), ring_sand=('서커스 모래', 'Circus Sand'), ring_curb=('원형 무대 턱', 'Ring Curb'), bunting=('삼각 깃발', 'Bunting'), balloons=('풍선 다발', 'Balloons'))
CUBES = list(DECOR)[:15] + ['noir_damask', 'malachite', 'gold_tile', 'train_lacquer', 'factory_brick', 'steel_plate', 'hazard_plate', 'factory_floor', 'sheet_roof', 'factory_glass', 'steel_stairs', 'theatre_wall', 'stage_planks', 'night_canvas', 'gilded_plaster', 'tent_stripe', 'ring_sand']; ALL6 = lambda t: {'parent': 'minecraft:block/cube_all', 'textures': {'all': M + 'block/' + t}}
for n in CUBES:
    if n in ('deco_floor', 'casino_carpet'):
        parts = 4 if n == 'deco_floor' else 16
        for k in range(parts): js(A / f'models/block/{n}_{k}.json', ALL6(f'{n}_{k}'))
        js(A / f'blockstates/{n}.json', {'variants': {f'part={k}': {'model': M + f'block/{n}_{k}'} for k in range(parts)}}); js(A / f'models/item/{n}.json', {'parent': M + f'block/{n}_0'})
    elif n in ('marble_stairs', 'steel_stairs'):
        skin = 'dark_marble' if n == 'marble_stairs' else 'steel_plate'
        for suf, par in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')): js(A / f'models/block/{n}{suf}.json', {'parent': 'minecraft:block/' + par, 'textures': {k: M + 'block/' + skin for k in ('bottom', 'top', 'side')}})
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
for n in [d for d in DECOR if d not in CUBES]: js(A / f'models/item/{n}.json', {'parent': 'builtin/entity', 'gui_light': 'front'})
js(A / 'models/block/landmark.json', {'textures': {'particle': M + 'block/gold_frieze'}}); js(A / 'blockstates/landmark.json', {'variants': {'': {'model': M + 'block/landmark'}}})
for n in DECOR: js(DATA / f'loot_tables/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [pool(1, item(M + n), cond=[{'condition': 'minecraft:survives_explosion'}])]})
js(ROOT / 'assets/minecraft/atlases/blocks.json', {'sources': [{'type': 'minecraft:single', 'resource': M + 'entity/casino'}]})
js(ROOT / 'data/minecraft/tags/blocks/mineable/pickaxe.json', {'replace': False, 'values': [M + n for n in DECOR]})
ent('jackpot_mimic', pool(1, item('gold_ingot', 1, (4, 9))), pool(1, item('gold_nugget', 1, (8, 24))), pool(1, item(M + 'invitation_piece', 1, (2, 5))), pool(1, item('diamond', 1, (1, 2)), empty(1)))
for n in ('vault_keeper', 'conductor'): js(A / f'models/item/{n}_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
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
('item.trick_casino.house_lacquer', '하우스 도색', 'House Lacquer'), ('tooltip.trick_casino.house_lacquer', '도자기 흰색에 보랏빛. 맨얼굴의 딜러만 떨어뜨린다', 'Porcelain white and violet. Only the unmasked Dealer drops it'),
('entity.trick_casino.vault_keeper', '금고지기', 'The Vault Keeper'), ('entity.trick_casino.conductor', '차장', 'The Conductor'), ('entity.trick_casino.ghost_train', '유령 열차', 'Ghost Train'), ('item.trick_casino.vault_keeper_spawn_egg', '금고지기 생성 알', 'Vault Keeper Spawn Egg'), ('item.trick_casino.conductor_spawn_egg', '차장 생성 알', 'Conductor Spawn Egg'),
('item.trick_casino.bullion_lacquer', '순금 도색', 'Bullion Lacquer'), ('tooltip.trick_casino.bullion_lacquer', '통째로 순금. 금고지기가 떨어뜨린다', 'Solid gold. Dropped by the Vault Keeper'), ('item.trick_casino.ghost_lacquer', '유령 도색', 'Ghost Lacquer'), ('tooltip.trick_casino.ghost_lacquer', '비치는 듯한 청록빛. 유령 열차의 차장이 떨어뜨린다', 'Spectral teal. Dropped by the Conductor'),
('item.trick_casino.vip_card', 'VIP 카드', 'VIP Card'), ('tooltip.trick_casino.vip_card', '딜러 테이블에 쓰면 승강기가 지하 VIP층으로 내려간다. 가까이 있는 사람도 함께 간다', 'Use on a Dealer Table to ride down to the VIP floor with anyone nearby'), ('item.trick_casino.train_ticket', '유령 승차권', 'Ghost Ticket'), ('tooltip.trick_casino.train_ticket', '밤에 하늘이 트인 곳에서 쓰면 유령 열차가 온다. 문에 우클릭하면 탄다', 'Use under the open night sky to call the ghost train. Right-click its door to board'),
('item.trick_casino.boss_card_vault', '보스 카드 · 금괴 비', 'Boss Card · Bullion Rain'), ('item.trick_casino.boss_card_train', '보스 카드 · 유령 기관차', 'Boss Card · Ghost Engine'), ('tooltip.trick_casino.skill.vault', '보는 곳으로 적을 빨아들이고 금괴를 쏟는다', 'Pulls foes to where you look and buries them in gold'), ('tooltip.trick_casino.skill.train', '유령 기관차가 앞으로 달려 나간다', 'A ghost engine thunders ahead'),
('message.trick_casino.no_underground', '지금은 지하로 갈 수 없어요', 'The way down is closed right now'), ('message.trick_casino.thrown_out', '쓰러져서 밖으로 쫓겨났어요. 물건은 그대로예요', 'You fell and were thrown out. You keep your things'), ('message.trick_casino.panel', '보스를 이겨야 돌아갈 수 있어요', 'Beat the boss to ride back'), ('message.trick_casino.vip_safe', '초록 하트 · 방 %s/%s', 'Green heart · room %s/%s'), ('message.trick_casino.vip_risky', '붉은 다이아 · 방 %s/%s · 더 위험하고 더 좋은 상자', 'Red diamond · room %s/%s · harder, better chest'), ('message.trick_casino.vip_boss', '대금고', 'The Grand Vault'), ('message.trick_casino.room_clear', '문이 열렸어요', 'The way is open'), ('message.trick_casino.vip_done', '금고지기를 이겼어요. 벽의 승강기 단추로 나가요', 'The Vault Keeper falls. Leave by the lift panel on the wall'), ('message.trick_casino.train_done', '차장을 이겼어요. 단추를 누르면 내려요', 'The Conductor falls. Use the panel to get off'), ('message.trick_casino.train_time', '해가 뜨기까지 %s초', '%s seconds until dawn'), ('message.trick_casino.train_gone', '해가 떠서 열차가 사라졌어요', 'Dawn breaks and the train is gone'), ('message.trick_casino.train_night', '밤에, 하늘이 트인 곳에서만 열차가 와요', 'The train only comes at night under open sky'), ('message.trick_casino.train_room', '열차가 설 자리가 없어요. 평평한 곳에서 다시 해 보세요', 'There is no room for the train. Try somewhere flatter'),
('advancement.trick_casino.vip', '더 깊은 곳으로', 'Going Down'), ('advancement.trick_casino.vip.desc', '지하 VIP층이나 유령 열차에 들어가자', 'Enter the VIP floor or the ghost train'), ('advancement.trick_casino.vault_keeper', '금고를 털다', 'Breaking the Bank'), ('advancement.trick_casino.vault_keeper.desc', '금고지기를 쓰러뜨리자', 'Defeat the Vault Keeper'), ('advancement.trick_casino.conductor', '종착역', 'End of the Line'), ('advancement.trick_casino.conductor.desc', '해가 뜨기 전에 차장을 쓰러뜨리자', 'Defeat the Conductor before dawn'),
('item.trick_casino.cursed', '저주받은 %s', 'Cursed %s'), ('screen.trick_casino.cursed', '저주받음', 'Cursed'),
('curse.trick_casino.frail', '저주: 최대 체력이 절반', 'Curse: half your max health'), ('curse.trick_casino.heavy', '저주: 이동 속도 -20%', 'Curse: -20% move speed'), ('curse.trick_casino.leak', '저주: 모멘텀이 세 배 빨리 샌다', 'Curse: momentum drains three times faster'), ('curse.trick_casino.glass', '저주: 받는 피해 +40%', 'Curse: +40% damage taken'), ('curse.trick_casino.hunger', '저주: 배가 빨리 고파진다', 'Curse: constant hunger'),
('item.trick_casino.tarot_fool', '타로 · 광대', 'Tarot · The Fool'), ('item.trick_casino.tarot_magician', '타로 · 마술사', 'Tarot · The Magician'), ('item.trick_casino.tarot_hermit', '타로 · 은둔자', 'Tarot · The Hermit'), ('item.trick_casino.tarot_wheel', '타로 · 운명의 수레바퀴', 'Tarot · Wheel of Fortune'), ('item.trick_casino.tarot_hanged', '타로 · 매달린 사나이', 'Tarot · The Hanged Man'), ('item.trick_casino.tarot_death', '타로 · 죽음', 'Tarot · Death'), ('item.trick_casino.tarot_tower', '타로 · 탑', 'Tarot · The Tower'), ('item.trick_casino.tarot_sun', '타로 · 태양', 'Tarot · The Sun'),
('tarot.trick_casino.fool.good', '무기를 바꾸면 첫 타가 2배', 'First hit after swapping weapons deals double'), ('tarot.trick_casino.fool.bad', '같은 무기로 여덟 번 넘게 치면 35% 약해진다', 'After eight hits with one weapon, -35% damage'),
('tarot.trick_casino.magician.good', '칩·요요·발리송·펜의 궁극기를 써도 모멘텀이 절반 남고, 피해 +10%', 'Chip, yoyo, balisong and pen ultimates leave half your momentum; +10% damage'), ('tarot.trick_casino.magician.bad', '모멘텀이 30 아래면 피해 -15%', 'Below 30 momentum, -15% damage'),
('tarot.trick_casino.hermit.good', '2초쯤 가만히 있으면 사라지고, 그 뒤 첫 타가 3배', 'Stand still for 2s to vanish; the next hit deals triple'), ('tarot.trick_casino.hermit.bad', '그 밖의 피해 -10%', 'All other damage -10%'),
('tarot.trick_casino.wheel.good', '다섯 번에 한 번은 3배로 맞는다', 'One hit in five deals triple'), ('tarot.trick_casino.wheel.bad', '열 번에 세 번은 거의 빗나간다', 'Three in ten barely scratch'),
('tarot.trick_casino.hanged.good', '공중에 떠 있으면 피해 +60%, 떨어져도 안 다친다', '+60% damage in the air and no fall damage'), ('tarot.trick_casino.hanged.bad', '땅에 서 있으면 피해 -20%', '-20% damage on the ground'),
('tarot.trick_casino.death.good', '체력을 잃을수록 세진다 (최대 +120%)', 'The lower your health the harder you hit (up to +120%)'), ('tarot.trick_casino.death.bad', '회복이 절반', 'Healing is halved'),
('tarot.trick_casino.tower.good', '쓰러뜨린 적이 터지고, 그 폭발은 이어진다', 'Fallen foes explode, and the blasts chain'), ('tarot.trick_casino.tower.bad', '받는 피해 +15%', '+15% damage taken'),
('tarot.trick_casino.sun.good', '밝은 곳에서 피해 +30%, 천천히 낫는다', 'In bright light +30% damage and slow healing'), ('tarot.trick_casino.sun.bad', '어두운 곳에서 피해 -20%', '-20% damage in the dark'),
('tooltip.trick_casino.tarot', '우클릭으로 끼기 · 한 장만 · H 장비 화면', 'Right-click to wear · one at a time · H for the gear screen'), ('screen.trick_casino.empty.2', '타로 카드', 'Tarot card'),
('item.trick_casino.boss_card_drop', '보스 카드 · 거대한 칩', 'Boss Card · Giant Chip'), ('item.trick_casino.boss_card_rain', '보스 카드 · 카드 비', 'Boss Card · Card Rain'), ('item.trick_casino.boss_card_spin', '보스 카드 · 도는 바닥', 'Boss Card · Turning Floor'), ('item.trick_casino.boss_card_hands', '보스 카드 · 맨얼굴의 손', 'Boss Card · Unmasked Hands'), ('item.trick_casino.boss_card_jackpot', '보스 카드 · 잭팟', 'Boss Card · Jackpot'),
('tooltip.trick_casino.skill.drop', '보는 곳에 거대한 칩이 떨어진다', 'A giant chip drops where you look'), ('tooltip.trick_casino.skill.rain', '보는 곳에 큰 카드가 쏟아진다', 'Giant cards rain where you look'), ('tooltip.trick_casino.skill.spin', '둘레의 바닥이 큐브처럼 돈다', 'The floor around you turns like a cube'), ('tooltip.trick_casino.skill.hands', '앞으로 큰 손이 줄지어 내리친다', 'Giant hands slam in a line ahead'), ('tooltip.trick_casino.skill.jackpot', '무엇이 나올지 모른다. 큰 기술, 회복, 아니면 꽝', 'Anything can come up: a big skill, healing, or nothing'), ('tooltip.trick_casino.skill', '우클릭으로 쓰기 · %s초마다', 'Right-click to use · every %ss'),
('stake.trick_casino.quick', '빠른 손', 'Quick Hands'), ('stake.trick_casino.quick.desc', '딜러가 거의 쉬지 않는다', 'The Dealer barely rests'), ('stake.trick_casino.glass', '유리 잔', 'Glass'), ('stake.trick_casino.glass.desc', '내가 받는 피해 +50%', 'You take +50% damage'), ('stake.trick_casino.crowd', '구경꾼', 'The Crowd'), ('stake.trick_casino.crowd.desc', '부하가 계속 끼어든다', 'Minions keep joining in'), ('stake.trick_casino.poker', '포커페이스', 'Poker Face'), ('stake.trick_casino.poker.desc', '무릎을 잘 안 꿇는다', 'He rarely kneels'), ('stake.trick_casino.dry', '금주', 'Dry Table'), ('stake.trick_casino.dry.desc', '싸우는 동안 회복이 거의 안 된다', 'Healing is nearly gone'),
('screen.trick_casino.stakes', '판돈 걸기', 'Raise the Stakes'), ('screen.trick_casino.stakes.sub', '카드를 눌러 조건을 거세요. 걸수록 전리품이 좋아집니다', 'Pick conditions. Each one makes the loot better'), ('screen.trick_casino.stakes.none', '조건 없음', 'No conditions'), ('screen.trick_casino.stakes.count', '판돈 %s', 'Stakes %s'), ('tooltip.trick_casino.stakes', '허공에 우클릭하면 판돈을 걸 수 있다', 'Right-click the air to raise the stakes'),
('entity.trick_casino.dealer.true', '하우스', 'The House'), ('entity.trick_casino.dealer.stakes', ' · 판돈 %s', ' · Stakes %s'),
('advancement.trick_casino.true_dealer', '맨얼굴', 'Unmasked'), ('advancement.trick_casino.true_dealer.desc', '세 판 동안 네 번 넘게 맞지 않고 딜러를 몰아붙여, 가면 뒤의 하우스를 쓰러뜨리자', 'Take no more than four hits over three hands, then beat what is behind the mask'),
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
('item.trick_casino.mark_card', '표식 카드', 'Mark Card'), ('tooltip.trick_casino.mark_card', '던져서 꽂고, 다시 쓰면 그 자리로 순간이동. 몹에 꽂으면 등 뒤로 간다. 웅크리고 쓰면 거둬들인다', 'Throw it, then use it again to blink there. Stuck in a mob, you land behind it. Sneak to call it back'),
('item.trick_casino.smoke_bomb', '연막탄', 'Smoke Bomb'), ('tooltip.trick_casino.smoke_bomb', '4초 동안 사라지고 몹은 가짜 나에게 덤빈다. 숨은 채 치는 첫 타는 2배', 'Vanish for 4s while mobs attack a decoy. Your first hit from hiding deals double'),
('item.trick_casino.joker_card', '조커 카드', 'Joker Card'), ('tooltip.trick_casino.joker_card', '죽을 순간에 한 번 대신 죽어 주고, 주변에 카드가 폭발한다', 'Dies in your place once, bursting into cards'),
('item.trick_casino.step_card', '카드 발판', 'Step Card'), ('tooltip.trick_casino.step_card', '공중에서 점프하면 발밑에 카드가 깔린다. 두 번까지. 밟힌 카드는 떨어지며 벤다', 'Jump in mid-air on a card, twice. The card falls and cuts what is below'),
('item.trick_casino.training_dummy', '연습용 더미', 'Training Dummy'), ('entity.trick_casino.training_dummy', '연습용 더미', 'Training Dummy'), ('tooltip.trick_casino.training_dummy', '가슴의 네온판에 피해와 콤보가 뜬다. 멈추면 합계가 나온다. 빈손으로 웅크리고 우클릭하면 거둔다', 'Shows damage and combo on its chest, then the total. Sneak + right-click with an empty hand to pick it up'), ('entity.trick_casino.decoy', '가짜', 'Decoy'), ('entity.trick_casino.mark_card', '표식 카드', 'Mark Card'),
('tooltip.trick_casino.kit_key', '우클릭, 또는 가방에 둔 채 %s 키', 'Right-click, or press %s with it in your bag'), ('tooltip.trick_casino.carry', '가방에 지니고만 있으면 된다', 'Works while it is in your bag'),
('message.trick_casino.mark_blocked', '설 자리가 없어요', 'No room to stand there'), ('message.trick_casino.skill_locked', '숙련도 %s부터 쓸 수 있어요. 이 무기로 몹을 더 쓰러뜨려 보세요', 'Unlocks at mastery %s. Defeat more foes with this weapon'),
('message.trick_casino.mastery', '%s 숙련도 %s!', '%s mastery %s!'), ('message.trick_casino.mastery_open', '%s 숙련도 %s! 숙련 기술이 열렸어요 (%s 키)', '%s mastery %s! New skill unlocked (%s key)'), ('message.trick_casino.mastery_grown', '%s 숙련도 %s! 숙련 기술이 한 단계 자랐어요 (%s 키)', '%s mastery %s! Your skill has grown (%s key)'),
('tooltip.trick_casino.mastery', '숙련도 %s', 'Mastery %s'), ('tooltip.trick_casino.mastery_next', '%s / %s', '%s / %s'), ('tooltip.trick_casino.mastery_max', '끝까지 올렸다', 'Mastered'), ('tooltip.trick_casino.mastery_locked', '숙련도 %s에서 열림: %s', 'Unlocks at mastery %s: %s'),
('weapon.trick_casino.cube', '큐브', 'Cube'), ('weapon.trick_casino.card', '카드', 'Cards'), ('weapon.trick_casino.chip', '칩', 'Chip'), ('weapon.trick_casino.yoyo', '요요', 'Yoyo'), ('weapon.trick_casino.balisong', '발리송', 'Balisong'), ('weapon.trick_casino.pen', '펜', 'Pen'),
('mastery.trick_casino.cube', '큐브 유성', 'Cube Meteor'), ('mastery.trick_casino.cube.desc', '보는 곳에 거대한 큐브를 떨어뜨린다', 'Drops a giant cube where you look'), ('mastery.trick_casino.cube.grown', '거대한 큐브 뒤로 작은 큐브 넷이 더 떨어진다', 'Four smaller cubes follow the giant one'),
('mastery.trick_casino.card', '카드 집', 'House of Cards'), ('mastery.trick_casino.card.desc', '4초 동안 카드가 둘레를 돌며 베고 날아오는 것을 막는다', 'Cards circle you for 4s, cutting foes and stopping projectiles'), ('mastery.trick_casino.card.grown', '끝날 때 카드가 적을 향해 쏟아져 나간다', 'When it ends, the cards shoot out at foes'),
('mastery.trick_casino.chip', '칩 기둥', 'Chip Pillars'), ('mastery.trick_casino.chip.desc', '앞으로 칩 기둥이 줄지어 솟으며 적을 띄운다', 'Pillars of chips erupt ahead and launch foes'), ('mastery.trick_casino.chip.grown', '마지막에 거대한 칩이 덮친다', 'A giant chip crashes down at the end'),
('mastery.trick_casino.yoyo', '세계 일주', 'Around the World'), ('mastery.trick_casino.yoyo.desc', '커다란 요요가 둘레를 돌며 적을 끌어모은다', 'A huge yoyo circles you and drags foes in'), ('mastery.trick_casino.yoyo.grown', '더 오래 돌고, 마지막에 땅을 찍는다', 'Circles longer and slams the ground at the end'),
('mastery.trick_casino.balisong', '그림자 베기', 'Shadow Cut'), ('mastery.trick_casino.balisong.desc', '가까운 적 다섯을 차례로 벤다', 'Cuts five nearby foes one after another'), ('mastery.trick_casino.balisong.grown', '적 여덟을 베고, 상처가 한꺼번에 다시 벌어진다', 'Cuts eight foes, then every wound opens again'),
('mastery.trick_casino.pen', '시그니처', 'Signature'), ('mastery.trick_casino.pen.desc', '앞으로 잉크 획을 그어 가시처럼 솟게 한다', 'A stroke of ink runs ahead and spikes up'), ('mastery.trick_casino.pen.grown', '세 갈래로 긋는다', 'Splits into three strokes'),
('key.trick_casino.mark', '표식 카드 던지기 · 순간이동', 'Mark Card: throw / blink'), ('key.trick_casino.smoke', '연막탄', 'Smoke Bomb'), ('key.trick_casino.skill', '숙련 기술', 'Mastery Skill'), ('key.trick_casino.show', '자랑 모션', 'Flourish'),
('key.trick_casino.gear', '장갑·손목 밴드 화면', 'Gloves & Wristband'),
('item.trick_casino.blueprint', '공장 설계도', 'Factory Blueprint'),
('tooltip.trick_casino.blueprint', '우클릭하면 가장 가까운 폐공장의 지도가 된다', 'Right-click to turn it into a map to the nearest derelict factory'),
('item.trick_casino.factory_map', '폐공장 지도', 'Derelict Factory Map'),
('item.trick_casino.playbill', '극장 포스터', 'Playbill'),
('tooltip.trick_casino.playbill', '우클릭하면 가장 가까운 버려진 극장의 지도가 된다', 'Right-click to turn it into a map to the nearest abandoned theatre'),
('item.trick_casino.theatre_map', '버려진 극장 지도', 'Abandoned Theatre Map'),
('item.trick_casino.cube_part', '큐브 부품', 'Cube Part'),
('tooltip.trick_casino.cube_part', '폐공장의 큐브 조각이 떨어뜨린다. 넷에 레드스톤 블록을 더하면 불안정한 코어', 'Dropped by Cubelets in the factory. Four and a redstone block make an Unstable Core'),
('item.trick_casino.puppet_thread', '인형 실', 'Puppet Thread'),
('tooltip.trick_casino.puppet_thread', '극장의 꼭두각시가 떨어뜨린다. 넷에 종이를 더하면 공연 입장권', 'Dropped by Puppets in the theatre. Four and a sheet of paper make a Stage Ticket'),
('item.trick_casino.unstable_core', '불안정한 코어', 'Unstable Core'),
('tooltip.trick_casino.unstable_core', '폐공장 맨 뒤의 큐브 조립대에 끼우면 큐브 골렘이 깨어난다', 'Fit it in the Cube Assembler at the back of the factory to wake the Cube Golem'),
('item.trick_casino.stage_ticket', '공연 입장권', 'Stage Ticket'),
('tooltip.trick_casino.stage_ticket', '극장 무대의 인형극 상자에 넣으면 인형술사가 나온다', 'Put it in the Puppet Stage on the theatre stage to call the Puppeteer'),
('item.trick_casino.dealer_shard', '가면 조각 · 딜러', 'Mask Shard · Dealer'),
('item.trick_casino.cube_shard', '가면 조각 · 골렘', 'Mask Shard · Golem'),
('item.trick_casino.puppet_shard', '가면 조각 · 인형술사', 'Mask Shard · Puppeteer'),
('tooltip.trick_casino.dealer_shard', '딜러, 큐브 골렘, 인형술사의 조각 셋을 맞추면 조커의 가면이 된다', 'The shards of the Dealer, the Cube Golem and the Puppeteer make the Joker’s Mask'),
('tooltip.trick_casino.cube_shard', '딜러, 큐브 골렘, 인형술사의 조각 셋을 맞추면 조커의 가면이 된다', 'The shards of the Dealer, the Cube Golem and the Puppeteer make the Joker’s Mask'),
('tooltip.trick_casino.puppet_shard', '딜러, 큐브 골렘, 인형술사의 조각 셋을 맞추면 조커의 가면이 된다', 'The shards of the Dealer, the Cube Golem and the Puppeteer make the Joker’s Mask'),
('item.trick_casino.joker_mask', '조커의 가면', 'The Joker’s Mask'),
('tooltip.trick_casino.joker_mask', '우클릭하면 조커의 천막으로 간다. 가까이 있는 사람도 함께 간다', 'Right-click to enter the Joker’s tent with anyone nearby'),
('item.trick_casino.sticker_lacquer', '스티커 도색', 'Sticker Lacquer'),
('tooltip.trick_casino.sticker_lacquer', '주황에 파란 자석빛. 큐브 골렘이 떨어뜨린다', 'Orange with a blue magnetic sheen. Dropped by the Cube Golem'),
('item.trick_casino.curtain_lacquer', '막간 도색', 'Curtain Lacquer'),
('tooltip.trick_casino.curtain_lacquer', '짙은 남보라에 금빛. 인형술사가 떨어뜨린다', 'Midnight violet and gold. Dropped by the Puppeteer'),
('item.trick_casino.joker_lacquer', '조커 도색', 'Joker Lacquer'),
('tooltip.trick_casino.joker_lacquer', '초록에 보랏빛. 조커만 떨어뜨린다', 'Green and violet. Only the Joker drops it'),
('item.trick_casino.boss_card_golem', '보스 카드 · 큐브 유성우', 'Boss Card · Cube Shower'),
('tooltip.trick_casino.skill.golem', '보는 곳에 큐브가 여섯 개 떨어진다', 'Six cubes crash down where you look'),
('item.trick_casino.boss_card_puppet', '보스 카드 · 줄 당기기', 'Boss Card · Pull the Strings'),
('tooltip.trick_casino.skill.puppet', '앞의 적을 줄에 묶어 코앞으로 끌어와 내리찍는다', 'Ties up foes ahead, drags them in and slams'),
('item.trick_casino.boss_card_joker', '보스 카드 · 앙코르', 'Boss Card · Encore'),
('tooltip.trick_casino.skill.joker', '큐브, 칩, 카드, 펜이 차례로 터지고 거대한 칩이 덮친다', 'Cube, chips, cards and ink go off in turn, then a giant chip lands'),
('entity.trick_casino.cube_golem', '큐브 골렘', 'The Cube Golem'),
('entity.trick_casino.puppeteer', '인형술사', 'The Puppeteer'),
('entity.trick_casino.joker', '조커', 'The Joker'),
('entity.trick_casino.cubelet', '큐브 조각', 'Cubelet'),
('entity.trick_casino.puppet', '꼭두각시', 'Puppet'),
('item.trick_casino.cube_golem_spawn_egg', '큐브 골렘 생성 알', 'Cube Golem Spawn Egg'),
('item.trick_casino.puppeteer_spawn_egg', '인형술사 생성 알', 'Puppeteer Spawn Egg'),
('item.trick_casino.joker_spawn_egg', '조커 생성 알', 'Joker Spawn Egg'),
('item.trick_casino.cubelet_spawn_egg', '큐브 조각 생성 알', 'Cubelet Spawn Egg'),
('item.trick_casino.puppet_spawn_egg', '꼭두각시 생성 알', 'Puppet Spawn Egg'),
('message.trick_casino.assembler', '불안정한 코어를 끼우면 깨어날 것 같아요', 'An Unstable Core would fit here'),
('message.trick_casino.stage_box', '공연 입장권을 넣으면 막이 오를 것 같아요', 'A Stage Ticket would start the show'),
('message.trick_casino.altar_busy', '이미 싸우는 중이에요', 'A fight is already on'),
('message.trick_casino.no_place', '가까운 곳에 없어요', 'There is none nearby'),
('message.trick_casino.joker_back', '무대 뒤 · 손님을 다 내보내자', 'Backstage · clear them out'),
('message.trick_casino.joker_boss', '오늘의 주인공', 'The star of the show'),
('message.trick_casino.joker_done', '조커를 이겼어요. 무대 옆의 승강기 단추로 나가요', 'The Joker is beaten. Use a lift panel by the stage to leave'),
('advancement.trick_casino.find_factory', '멈춘 조립 라인', 'The Line Has Stopped'),
('advancement.trick_casino.find_factory.desc', '폐공장을 찾아내자', 'Find the derelict factory'),
('advancement.trick_casino.find_theatre', '빈 객석', 'An Empty House'),
('advancement.trick_casino.find_theatre.desc', '버려진 극장을 찾아내자', 'Find the abandoned theatre'),
('advancement.trick_casino.cube_golem', '다 맞췄다', 'Solved'),
('advancement.trick_casino.cube_golem.desc', '큐브 골렘을 쓰러뜨리자', 'Defeat the Cube Golem'),
('advancement.trick_casino.puppeteer', '줄을 끊다', 'No Strings Attached'),
('advancement.trick_casino.puppeteer.desc', '인형술사를 쓰러뜨리자', 'Defeat the Puppeteer'),
('advancement.trick_casino.joker', '마지막 웃음', 'The Last Laugh'),
('advancement.trick_casino.joker.desc', '가면 조각 셋을 모아 조커를 쓰러뜨리자', 'Gather the three shards and defeat the Joker'),
('item.trick_casino.chip_card_lacquer', '딜링 도색', 'Dealt Lacquer'),
('tooltip.trick_casino.chip_card_lacquer', '초록 테이블에 금빛. 연계 업적의 보상', 'Felt green and gold. Reward for a combo achievement'),
('advancement.trick_casino.trick/chip_card', '칩 → 카드', 'Chip → Cards'),
('advancement.trick_casino.trick/chip_card.desc', '떠 있는 칩을 카드로 맞히자. 보상: 딜링 도색', 'Hit a chip in the air with your cards. Reward: Dealt Lacquer'),
('item.trick_casino.card_cube_lacquer', '자석장 도색', 'Magnet Field Lacquer'),
('tooltip.trick_casino.card_cube_lacquer', '남색에 자석빛. 연계 업적의 보상', 'Indigo with a magnetic glow. Reward for a combo achievement'),
('advancement.trick_casino.trick/card_cube', '카드 → 큐브', 'Cards → Cube'),
('advancement.trick_casino.trick/card_cube.desc', '바닥에 깔린 카드 위에서 큐브를 돌리자. 보상: 자석장 도색', 'Twist the cube over cards on the ground. Reward: Magnet Field Lacquer'),
('item.trick_casino.cube_chip_lacquer', '반발 도색', 'Repulsion Lacquer'),
('tooltip.trick_casino.cube_chip_lacquer', '빨강에 노란 불꽃. 연계 업적의 보상', 'Red with yellow sparks. Reward for a combo achievement'),
('advancement.trick_casino.trick/cube_chip', '큐브 → 칩', 'Cube → Chip'),
('advancement.trick_casino.trick/cube_chip.desc', '엣지 자석이 반발한 직후에 칩을 던지자. 보상: 반발 도색', 'Throw a chip right after the edge magnets push back. Reward: Repulsion Lacquer'),
('item.trick_casino.yoyo_chip_lacquer', '중계점 도색', 'Relay Lacquer'),
('tooltip.trick_casino.yoyo_chip_lacquer', '청록에 분홍빛. 연계 업적의 보상', 'Teal with a pink sheen. Reward for a combo achievement'),
('advancement.trick_casino.trick/yoyo_chip', '요요 → 칩', 'Yoyo → Chip'),
('advancement.trick_casino.trick/yoyo_chip.desc', '떠 있는 칩을 요요로 맞히자. 보상: 중계점 도색', 'Hit a chip in the air with the yoyo. Reward: Relay Lacquer'),
('item.trick_casino.yoyo_card_lacquer', '벚꽃 장막 도색', 'Blossom Veil Lacquer'),
('tooltip.trick_casino.yoyo_card_lacquer', '연분홍에 흰빛. 연계 업적의 보상', 'Blossom pink and white. Reward for a combo achievement'),
('advancement.trick_casino.trick/yoyo_card', '요요 → 카드', 'Yoyo → Cards'),
('advancement.trick_casino.trick/yoyo_card.desc', '돌고 있는 요요에 카드를 쏟자. 보상: 벚꽃 장막 도색', 'Pour your cards into a spinning yoyo. Reward: Blossom Veil Lacquer'),
('item.trick_casino.card_yoyo_lacquer', '새싹 도색', 'Sprout Lacquer'),
('tooltip.trick_casino.card_yoyo_lacquer', '라임색. 연계 업적의 보상', 'Lime. Reward for a combo achievement'),
('advancement.trick_casino.trick/card_yoyo', '카드 → 요요', 'Cards → Yoyo'),
('advancement.trick_casino.trick/card_yoyo.desc', '바닥의 카드 위로 요요를 굴린 뒤 회수하자. 보상: 새싹 도색', 'Roll the yoyo over fallen cards, then bind it. Reward: Sprout Lacquer'),
('item.trick_casino.balisong_chip_lacquer', '건메탈 도색', 'Gunmetal Lacquer'),
('tooltip.trick_casino.balisong_chip_lacquer', '어두운 쇠에 흰 날빛. 연계 업적의 보상', 'Dark steel with a white edge. Reward for a combo achievement'),
('advancement.trick_casino.trick/balisong_chip', '발리송 → 칩', 'Balisong → Chip'),
('advancement.trick_casino.trick/balisong_chip.desc', '떠 있는 칩을 칼로 베자. 보상: 건메탈 도색', 'Slice a chip in the air with the balisong. Reward: Gunmetal Lacquer'),
('item.trick_casino.balisong_card_lacquer', '붉은 날 도색', 'Red Edge Lacquer'),
('tooltip.trick_casino.balisong_card_lacquer', '핏빛에 장밋빛. 연계 업적의 보상', 'Blood red and rose. Reward for a combo achievement'),
('advancement.trick_casino.trick/balisong_card', '발리송 → 카드', 'Balisong → Cards'),
('advancement.trick_casino.trick/balisong_card.desc', '바닥에 깔린 카드 위에서 칼을 휘두르자. 보상: 붉은 날 도색', 'Swing the balisong over cards on the ground. Reward: Red Edge Lacquer'),
('item.trick_casino.yoyo_balisong_lacquer', '심해 도색', 'Deep Sea Lacquer'),
('tooltip.trick_casino.yoyo_balisong_lacquer', '짙은 파랑에 물빛. 연계 업적의 보상', 'Deep blue and aqua. Reward for a combo achievement'),
('advancement.trick_casino.trick/yoyo_balisong', '요요 → 발리송', 'Yoyo → Balisong'),
('advancement.trick_casino.trick/yoyo_balisong.desc', '요요 회수로 맞힌 적에게 3초 안에 아이스픽을 꽂자. 보상: 심해 도색', 'Ice-pick a foe within 3s of hitting it with a yoyo bind. Reward: Deep Sea Lacquer'),
('item.trick_casino.pen_balisong_lacquer', '먹물 도색', 'Ink Lacquer'),
('tooltip.trick_casino.pen_balisong_lacquer', '검정에 청록 잉크빛. 연계 업적의 보상', 'Black with teal ink. Reward for a combo achievement'),
('advancement.trick_casino.trick/pen_balisong', '펜 → 발리송', 'Pen → Balisong'),
('advancement.trick_casino.trick/pen_balisong.desc', '펜을 돌리다가 바로 발리송으로 바꿔 치자. 보상: 먹물 도색', 'Swap from the pen straight into the balisong. Reward: Ink Lacquer'),
('item.trick_casino.balisong_pen_lacquer', '원고지 도색', 'Manuscript Lacquer'),
('tooltip.trick_casino.balisong_pen_lacquer', '낡은 종이에 갈색빛. 연계 업적의 보상', 'Old paper and sepia. Reward for a combo achievement'),
('advancement.trick_casino.trick/balisong_pen', '발리송 → 펜', 'Balisong → Pen'),
('advancement.trick_casino.trick/balisong_pen.desc', '발리송을 휘두르다가 바로 펜으로 바꿔 치자. 보상: 원고지 도색', 'Swap from the balisong straight into the pen. Reward: Manuscript Lacquer'),
('item.trick_casino.pen_chip_lacquer', '서리 도색', 'Frost Lacquer'),
('tooltip.trick_casino.pen_chip_lacquer', '얼음색에 푸른빛. 연계 업적의 보상', 'Ice with a blue sheen. Reward for a combo achievement'),
('advancement.trick_casino.trick/pen_chip', '펜 → 칩', 'Pen → Chip'),
('advancement.trick_casino.trick/pen_chip.desc', '떠 있는 칩을 펜으로 맞히자. 보상: 서리 도색', 'Hit a chip in the air with the pen. Reward: Frost Lacquer'),
('item.trick_casino.pen_card_lacquer', '노을 도색', 'Sunset Lacquer'),
('tooltip.trick_casino.pen_card_lacquer', '주황에 진분홍빛. 연계 업적의 보상', 'Orange and magenta. Reward for a combo achievement'),
('advancement.trick_casino.trick/pen_card', '펜 → 카드', 'Pen → Cards'),
('advancement.trick_casino.trick/pen_card.desc', '펜을 돌린 직후 카드를 날리자. 보상: 노을 도색', 'Throw your cards right after spinning the pen. Reward: Sunset Lacquer'),
('item.trick_casino.champion_lacquer', '챔피언 도색', 'Champion Lacquer'),
('tooltip.trick_casino.champion_lacquer', '하얀 바탕에 순금빛. 배틀 링에서 별 다섯을 딴 사람의 것', 'White and pure gold. For five stars in the Battle Ring'),
('item.trick_casino.master_lacquer', '트릭 마스터 도색', 'Trick Master Lacquer'),
('tooltip.trick_casino.master_lacquer', '색이 천천히 돈다. 열세 연계를 모두 해낸 사람의 것', 'Its color slowly turns. For landing all thirteen combos'),
('advancement.trick_casino.trick/root', '트릭 웨폰', 'Trick Weapons'),
('advancement.trick_casino.trick/root.desc', '여섯 무기 중 하나를 손에 넣자', 'Get one of the six trick weapons'),
('advancement.trick_casino.trick/master', '트릭 마스터', 'Trick Master'),
('advancement.trick_casino.trick/master.desc', '열세 연계를 모두 성공하자. 보상: 색이 도는 트릭 마스터 도색', 'Land all thirteen combos. Reward: the color-turning Trick Master Lacquer'),
('advancement.trick_casino.trick/ring', '첫 별', 'First Star'),
('advancement.trick_casino.trick/ring.desc', '배틀 링에서 별 하나를 따자', 'Earn a star in the Battle Ring'),
('advancement.trick_casino.trick/ring_3', '관객이 일어섰다', 'Standing Crowd'),
('advancement.trick_casino.trick/ring_3.desc', '배틀 링에서 별 셋을 따자. 보상: 타로 카드', 'Earn three stars in the Battle Ring. Reward: a tarot card'),
('advancement.trick_casino.trick/ring_5', '챔피언', 'Champion'),
('advancement.trick_casino.trick/ring_5.desc', '배틀 링에서 별 다섯을 따자. 보상: 챔피언 도색', 'Earn five stars in the Battle Ring. Reward: Champion Lacquer'),
('advancement.trick_casino.trick/one_man_show', '원맨쇼', 'One-Man Show'),
('advancement.trick_casino.trick/one_man_show.desc', '배틀 링 한 판에서 여섯 무기로 모두 맞히자. 보상: 조커 카드', 'Land hits with all six weapons in one Battle Ring bout. Reward: a Joker Card'),
('advancement.trick_casino.trick/duel', '오늘의 승자', 'Winner Tonight'),
('advancement.trick_casino.trick/duel.desc', '배틀 링에서 다른 사람을 이기자', 'Beat another player in the Battle Ring'),
('advancement.trick_casino.trick/show', '박수 한 번', 'A Little Applause'),
('advancement.trick_casino.trick/show.desc', '자랑 모션을 해 보자', 'Perform a flourish'),
('advancement.trick_casino.trick/finisher', '피날레', 'Finale'),
('advancement.trick_casino.trick/finisher.desc', '무릎 꿇은 보스에게 피니시를 하자', 'Perform a finisher on a kneeling boss'),
('advancement.trick_casino.trick/mastery_2', '손에 익다', 'Getting the Feel'),
('advancement.trick_casino.trick/mastery_2.desc', '무기 하나의 숙련 기술을 열자', 'Unlock one weapon’s mastery skill'),
('advancement.trick_casino.trick/mastery_5', '눈 감고도', 'With Eyes Closed'),
('advancement.trick_casino.trick/mastery_5.desc', '무기 하나의 숙련도를 끝까지 올리자. 보상: 타로 카드', 'Max out one weapon’s mastery. Reward: a tarot card'),
('advancement.trick_casino.trick/grand', '막이 내리다', 'Curtain Call'),
('advancement.trick_casino.trick/grand.desc', '미믹, 금고지기, 차장, 딜러, 큐브 골렘, 인형술사, 조커를 모두 쓰러뜨리자. 보상: 전설 장비', 'Defeat the Mimic, the Vault Keeper, the Conductor, the Dealer, the Cube Golem, the Puppeteer and the Joker. Reward: legendary gear'),
('message.trick_casino.ring_busy', '이미 겨루는 중이에요. 그만두려면 웅크리고 우클릭', 'A bout is already on. Sneak + right-click to stop'),
('message.trick_casino.ring_pvp', '이 서버는 PVP가 꺼져 있어요', 'PvP is off on this server'),
('message.trick_casino.ring_duel', '1:1! 먼저 쓰러뜨리거나 점수가 높으면 이겨요', 'One on one! Knock out your rival or score higher'),
('message.trick_casino.ring_paid', '상품을 걸었어요. 90초 동안 콤보를 이어 가세요', 'Playing for a prize. Keep the combo going for 90 seconds'),
('message.trick_casino.ring_free', '연습 경기. 초대장 조각 2장을 들고 누르면 상품이 걸려요', 'Practice bout. Ring it with 2 torn invitations in hand to play for a prize'),
('message.trick_casino.ring_left', '링을 벗어나서 끝났어요', 'You left the ring'),
('message.trick_casino.ring_draw', '비겼어요 · %s : %s', 'A draw · %s : %s'),
('message.trick_casino.ring_win', '이겼어요! · %s : %s', 'You win! · %s : %s'),
('message.trick_casino.ring_lose', '졌어요 · %s : %s', 'You lose · %s : %s'),
('message.trick_casino.ring_record', '신기록! %s점', 'New record! %s'),
('message.trick_casino.ring_score', '%s점 · 최고 %s점', '%s points · best %s'),
('advancement.trick_casino.find_casino', '불 꺼진 간판', 'The Lights Are Out'), ('advancement.trick_casino.find_casino.desc', '버려진 카지노를 찾아내자', 'Find the abandoned casino'), ('advancement.trick_casino.beat_dealer', '하우스는 항상 이긴다?', 'The House Always Wins?'), ('advancement.trick_casino.beat_dealer.desc', '딜러를 쓰러뜨리자', 'Defeat the Dealer'),
]
S = [('ring_rise', '링이 솟아오름', 'The ring rises'), ('ring_count', '셋, 둘, 하나', 'Three, two, one'), ('ring_bell', '종이 울림', 'The bell rings'), ('music_ring', '배틀 링', 'Battle Ring'), ('golem_wake', '큐브 골렘이 깨어남', 'The Cube Golem wakes'), ('cube_hurt', '큐브가 부딪힘', 'Cube clacks'), ('curtain', '막이 오름', 'The curtain rises'), ('puppet_string', '줄이 당겨짐', 'Strings pull taut'), ('puppet_hurt', '나무 인형이 맞음', 'Wooden puppet hurts'), ('puppet_fall', '인형이 무너짐', 'Puppet collapses'), ('joker_laugh', '조커가 웃음', 'The Joker laughs'), ('surprise', '깜짝 상자가 열림', 'A jack-in-the-box springs'), ('music_golem', '폐공장의 박자', 'Factory rhythm'), ('music_puppet', '태엽 왈츠', 'Clockwork waltz'), ('music_joker', '조커의 행진', 'The Joker’s march'), ('music_encore', '앙코르', 'Encore'), ('smoke', '연막이 터짐', 'Smoke bursts'), ('blink', '카드로 옮겨 감', 'Blink'), ('joker', '조커가 웃음', 'The Joker laughs'), ('step_card', '카드를 밟음', 'Card step'), ('dummy_hit', '더미가 맞음', 'Dummy hit'), ('level', '숙련도가 오름', 'Mastery up'), ('showtime', '쇼타임', 'Showtime'), ('card_throw', '카드가 날아옴', 'Cards fly'), ('card_land', '카드가 꽂힘', 'Card lands'), ('card_stab', '큰 카드가 내리꽂힘', 'Giant card stabs'), ('card_vanish', '카드로 흩어짐', 'Scatters into cards'), ('chip_land', '칩이 떨어짐', 'Chip lands'), ('chip_roll', '큰 칩이 굴러옴', 'Giant chip rolls'), ('chip_fall', '머리 위에서 무언가 떨어짐', 'Something falls from above'), ('chip_crash', '거대한 칩이 내리꽂힘', 'Giant chip crashes'), ('soldier_step', '카드 병정이 바스락거림', 'Card Soldier rustles'), ('soldier_hurt', '카드 병정이 맞음', 'Card Soldier hurts'), ('soldier_death', '카드 병정이 흩어짐', 'Card Soldier scatters'), ('spear', '창을 겨눔', 'Spear readied'), ('golem_step', '칩 골렘이 걸음', 'Chip Golem steps'), ('golem_hurt', '칩 골렘이 맞음', 'Chip Golem hurts'), ('golem_death', '칩 더미가 무너짐', 'Chips collapse'), ('golem_raise', '골렘이 팔을 치켜듦', 'Golem raises its fists'), ('golem_slam', '칩 골렘이 내리침', 'Chip Golem slams'), ('dice_hop', '주사위가 구름', 'Die rolls'), ('dice_fuse', '심지가 탐', 'Fuse burns'), ('dice_blast', '주사위가 터짐', 'Die explodes'), ('dealer_bow', '딜러가 인사함', 'The Dealer bows'), ('dealer_windup', '딜러가 패를 섞음', 'The Dealer shuffles'), ('dealer_hurt', '딜러가 맞음', 'The Dealer hurts'), ('dealer_shift', '판이 바뀜', 'The game changes'), ('dealer_all_in', '올인', 'All in'), ('dealer_break', '딜러의 자세가 무너짐', 'The Dealer staggers'), ('dealer_fall', '딜러가 무너짐', 'The Dealer falls'), ('finger_snap', '손가락을 튕김', 'Fingers snap'), ('knife_open', '발리송이 펼쳐짐', 'Balisong opens'), ('blade_rush', '칼날이 지나감', 'Blade rushes past'), ('cube_rise', '큐브가 떠오름', 'Cube rises'), ('floor_turn', '바닥이 돌아감', 'Floor turns'), ('gear_wear', '장비를 낌', 'Gear worn'), ('gear_reroll', '룰렛 구슬이 멈춤', 'Roulette ball settles'), ('table_spin', '룰렛이 돌아감', 'Roulette spins'), ('lacquer', '도색을 입힘', 'Lacquer applied'), ('crit', '치명타', 'Critical hit'), ('gear_fuse', '장비가 합쳐짐', 'Gear fuses'), ('finish_open', '보스를 붙잡음', 'Finisher begins'), ('finish_hit', '피니시', 'Finisher lands'), ('tarot', '타로 카드를 뒤집음', 'Tarot card turns'), ('mask_crack', '가면에 금이 감', 'Mask cracks'), ('unmask', '가면이 깨짐', 'Mask shatters'), ('unmask_wind', '어둠이 술렁임', 'Darkness stirs'), ('hand_slam', '큰 손이 내리침', 'Giant hand slams'), ('void_rise', '바닥이 솟음', 'The floor surges'), ('lift', '승강기가 내려감', 'Lift descends'), ('gate', '살문이 움직임', 'Lattice gate rattles'), ('vault_open', '금고문이 열림', 'Vault door swings open'), ('vault_suck', '금고가 빨아들임', 'The vault inhales'), ('vault_shut', '금고문이 쾅 닫힘', 'Vault door slams'), ('vault_hurt', '금고지기가 맞음', 'Vault Keeper hurts'), ('bar_throw', '금괴가 날아옴', 'Gold bars fly'), ('bar_fall', '금괴가 떨어짐', 'Gold bars drop'), ('train_whistle', '기적 소리', 'Train whistle'), ('train_roll', '열차가 달림', 'Train rolls'), ('train_brake', '열차가 멈춤', 'Train brakes'), ('lantern', '등불을 휘두름', 'Lantern swings'), ('ghost_hurt', '차장이 맞음', 'Conductor hurts'), ('music_vault', '♪ 대금고', '♪ The Grand Vault'), ('music_train', '♪ 종착역', '♪ Last Stop'), ('slot_spin', '릴이 돌아감', 'Reels spin'), ('slot_stop', '릴이 멈춤', 'Reels stop'), ('slot_win', '잭팟', 'Jackpot'), ('mimic_wake', '슬롯머신이 벌떡 일어남', 'Slot machine awakens'), ('mimic_tired', '잭팟 미믹이 헐떡임', 'Jackpot Mimic pants'), ('music_dealer_1', '♪ 첫 번째 패', '♪ First Hand'), ('music_dealer_2', '♪ 판돈을 올려라', '♪ Raise the Stakes'), ('music_dealer_3', '♪ 올인', '♪ All In'), ('music_dealer_4', '♪ 하우스는 항상 이긴다', '♪ The House Always Wins')]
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
icon('house_lacquer', can((0xFFFFFF, 0xD8D0E4, 0xFFFFFF, 0x9A8EB4), (0xD8A8FF, 0x7A34C8), 0xB05CFF))
# ---- 타로와 보스 카드 -----------------------------------------------------------
def frame(c, bg, line, fill=None):
    rr(c, 24, 3, 80, 122, 8); grad(c, 24, 3, 104, 125, *line); c.fill(); rr(c, 27.5, 6.5, 73, 115, 6); grad(c, 27, 6, 60, 122, *bg); c.fill()
    grad(c, 24, 3, 104, 125, *line); c.set_line_width(1.6); rr(c, 31, 10, 66, 108, 4); c.stroke()
def dot(c, x, y, r, h, a=1.): hx(c, h, a); c.new_path(); c.arc(x, y, r, 0, 7); c.fill()
def poly(c, h, *p, a=1.): hx(c, h, a); c.new_path(); [c.line_to(*q) for q in p]; c.close_path(); c.fill()
def line(c, h, w, *p, a=1.): hx(c, h, a); c.set_line_width(w); c.set_line_cap(1); c.set_line_join(1); c.new_path(); [c.line_to(*q) for q in p]; c.stroke()
def rays(c, x, y, r0, r1, n, h, w=.12, a=1., turn=0): [poly(c, h, (x + r0 * math.cos(t - w), y + r0 * math.sin(t - w)), (x + r1 * math.cos(t), y + r1 * math.sin(t)), (x + r0 * math.cos(t + w), y + r0 * math.sin(t + w)), a=a) for t in (turn + i * 2 * math.pi / n for i in range(n))]
def star(c, x, y, r, h, n=4, a=1.): poly(c, h, *[(x + (r if i % 2 == 0 else r * .36) * math.sin(i * math.pi / n), y - (r if i % 2 == 0 else r * .36) * math.cos(i * math.pi / n)) for i in range(2 * n)], a=a)
def plate(c, text, line_):
    rr(c, 40, 104, 48, 13, 3); grad(c, 40, 104, 88, 117, *line_); c.fill(); c.select_font_face('DejaVu Serif', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(10.5); e = c.text_extents(text); hx(c, 0x241408); c.move_to(64 - e[2] / 2 - e[0], 114.4); c.show_text(text)
def sky(c, *stars): c.save(); rr(c, 31, 10, 66, 108, 4); c.clip(); [star(c, x, y, r, 0xFFF4D8, 4, .9) for x, y, r in stars]
def fool(c):
    sky(c, (40, 22, 3), (90, 30, 2.4)); dot(c, 80, 30, 9, 0xFFE27A); poly(c, 0x2E6E5A, (31, 118), (31, 88), (70, 82), (78, 96), (76, 118)); poly(c, 0x3E8E72, (31, 88), (70, 82), (72, 86), (31, 93))
    for i, (h, x, y) in enumerate(((0xE0303E, 44, 34), (0xF4C430, 64, 28), (0x2E7AD8, 80, 42))): poly(c, h, (64 - 9 + i * 6, 50), (x, y), (64 - 1 + i * 6, 50)); dot(c, x, y, 3, 0xFFE27A)
    dot(c, 62, 54, 9, 0xFBE3C8); dot(c, 59, 53, 1.4, 0x2A1810); dot(c, 65.5, 53, 1.4, 0x2A1810); line(c, 0xB01624, 1.4, (58.5, 57.5), (62, 59.4), (65.5, 57.5)); poly(c, 0xE0303E, (50, 84), (54, 62), (62, 62), (62, 84)); poly(c, 0xF4C430, (62, 84), (62, 62), (70, 62), (75, 84)); line(c, 0x2E7AD8, 4, (56, 84), (52, 94)); line(c, 0xE0303E, 4, (68, 84), (78, 90)); line(c, 0xFBE3C8, 3.4, (69, 66), (82, 60)); line(c, 0x8A5A2E, 2, (76, 68), (90, 48)); dot(c, 90, 50, 5.5, 0xB04AC8); c.restore()
def magician(c):
    sky(c, (40, 60, 2.4), (88, 58, 2.4)); line(c, 0xFFE27A, 3, *[(64 + 15 * math.sin(t) , 24 + 6 * math.sin(2 * t)) for t in [i * math.pi / 20 for i in range(41)]]); poly(c, 0x7A1ECC, (42, 100), (52, 56), (76, 56), (86, 100)); poly(c, 0xF6EEFF, (59, 100), (61, 56), (67, 56), (69, 100)); dot(c, 64, 46, 9.5, 0xFBE3C8); poly(c, 0x2A1440, (52, 42), (76, 42), (72, 34), (56, 34)); line(c, 0x7A1ECC, 5, (74, 60), (88, 40)); line(c, 0x7A1ECC, 5, (54, 60), (42, 78)); line(c, 0xF6EEFF, 2.4, (88, 42), (92, 26)); star(c, 92, 24, 6, 0xFFE27A)
    c.rectangle(34, 88, 60, 5); hx(c, 0x6A3A18); c.fill(); dot(c, 46, 84, 4, 0xFFD27A); poly(c, 0xD8E4F0, (56, 88), (60, 76), (64, 88)); rr(c, 72, 78, 9, 10, 1); hx(c, 0xE0303E); c.fill(); c.restore()
def hermit(c):
    sky(c, (42, 26, 2.6), (58, 18, 2), (88, 60, 2), (40, 54, 2)); poly(c, 0xDCE6F4, (31, 118), (31, 100), (52, 88), (97, 104), (97, 118)); poly(c, 0x4A5470, (46, 104), (54, 52), (66, 40), (78, 58), (82, 104)); poly(c, 0x5E6A8A, (54, 52), (66, 40), (78, 58), (68, 66), (58, 64)); dot(c, 64, 56, 6, 0x14161E); dot(c, 62, 56, 1.2, 0xFFE27A); dot(c, 66.4, 56, 1.2, 0xFFE27A); poly(c, 0xC8CCD8, (59, 62), (70, 62), (64, 82)); line(c, 0x8A5A2E, 2.6, (84, 104), (82, 46)); dot(c, 44, 60, 16, 0xFFD25A, .20); dot(c, 44, 60, 9, 0xFFD25A, .45); line(c, 0x4A5470, 5, (58, 66), (46, 54)); rr(c, 39.5, 55, 9, 12, 2); hx(c, 0x3A2A18); c.fill(); star(c, 44, 61, 4.4, 0xFFF4B0, 3); c.restore()
def wheel(c):
    sky(c, (38, 18, 2.6), (90, 18, 2.6), (38, 98, 2.6), (90, 98, 2.6))
    for i in range(16): a = i * math.pi / 8; c.new_path(); c.move_to(64, 56); c.arc(64, 56, 29, a, a + math.pi / 8); c.close_path(); hx(c, 0xB81A2A if i % 2 else 0x18161A); c.fill()
    grad(c, 36, 28, 92, 84, *GOLD); c.set_line_width(4); c.new_path(); c.arc(64, 56, 30, 0, 7); c.stroke(); c.new_path(); c.arc(64, 56, 17, 0, 7); c.stroke(); dot(c, 64, 56, 15, 0x20406A); rays(c, 64, 56, 3, 15, 8, 0xFFE08A, .5); dot(c, 64, 56, 4, 0xFFF4D0); dot(c, 85, 38, 3.4, 0xFFFFFF); c.restore()
def hanged(c):
    sky(c, (40, 96, 2.4), (88, 92, 2.4)); line(c, 0x7A4A22, 6, (36, 20), (92, 20)); line(c, 0x7A4A22, 5, (40, 20), (40, 116)); line(c, 0x7A4A22, 5, (88, 20), (88, 116)); [dot(c, x, 17, 4, 0x4AA05A) for x in (38, 50, 78, 90)]; line(c, 0xE8D8A8, 2, (64, 22), (64, 34)); line(c, 0x2E8AB0, 5.5, (64, 35), (64, 56)); line(c, 0x2E8AB0, 5.5, (64, 56), (76, 46), (66, 44)); poly(c, 0xD8483E, (56, 56), (72, 56), (70, 76), (58, 76)); line(c, 0xD8483E, 4, (58, 74), (50, 64)); line(c, 0xD8483E, 4, (70, 74), (78, 64)); dot(c, 64, 85, 15, 0xFFE27A, .35); rays(c, 64, 85, 10, 17, 12, 0xFFE27A, .16); dot(c, 64, 84, 8, 0xFBE3C8); poly(c, 0x6A3A18, (57, 88), (71, 88), (68, 97), (64, 92), (60, 97)); dot(c, 61, 83, 1.2, 0x2A1810); dot(c, 67, 83, 1.2, 0x2A1810); c.restore()
def death(c):
    sky(c, (86, 24, 2.4)); dot(c, 46, 30, 10, 0xF0F4E8); dot(c, 50, 27, 9, 0x24483C); poly(c, 0x0C1210, (40, 104), (50, 56), (62, 38), (76, 54), (86, 104)); dot(c, 63, 54, 10, 0xF2EEDC); poly(c, 0xF2EEDC, (57, 60), (69, 60), (67, 69), (59, 69)); dot(c, 59, 53, 3, 0x0C1210); dot(c, 67, 53, 3, 0x0C1210); poly(c, 0x0C1210, (63, 57), (61.4, 60.5), (64.6, 60.5)); [line(c, 0x0C1210, .9, (x, 63.5), (x, 68)) for x in (60.5, 63, 65.5)]; line(c, 0x9A6A3A, 3, (84, 106), (76, 28)); c.new_path(); c.move_to(76, 28); c.curve_to(60, 18, 42, 26, 36, 44); c.curve_to(46, 32, 60, 30, 77, 34); c.close_path(); grad(c, 36, 20, 77, 44, (0, 0xFFFFFF), (1, 0x8AA0A8)); c.fill(); [(dot(c, x, 98, 4, 0xF4F0E0), dot(c, x, 98, 1.6, 0xFFD25A)) for x in (42, 52, 74)]; c.restore()
def tower(c):
    sky(c); poly(c, 0x5A2A18, (31, 118), (31, 102), (97, 98), (97, 118)); poly(c, 0x8A8494, (50, 104), (53, 44), (77, 44), (80, 104)); poly(c, 0x6A6474, (66, 104), (66, 44), (77, 44), (80, 104)); [(c.rectangle(x, 38, 5, 7), hx(c, 0x8A8494), c.fill()) for x in (52, 60, 68, 74)]; poly(c, 0xE0B040, (50, 34), (66, 22), (74, 32), (58, 42)); [(c.rectangle(x, y, 5, 8), hx(c, 0xFFB030), c.fill()) for x, y in ((57, 58), (68, 62), (60, 80))]; [poly(c, h, (x - 5, y), (x, y - 13), (x + 5, y)) for x, y, h in ((56, 46, 0xFF6A1E), (64, 44, 0xFFB030), (73, 46, 0xFF6A1E))]; poly(c, 0xFFF4A0, (92, 10), (74, 32), (82, 32), (68, 52), (90, 28), (81, 28)); [line(c, 0xE8D0B0, 3, (x, y), (x + d, y + 8)) for x, y, d in ((42, 70, -3), (87, 64, 3))]; dot(c, 40, 82, 3, 0xE8D0B0); dot(c, 91, 76, 3, 0xE8D0B0); c.restore()
def sun(c):
    sky(c); rays(c, 64, 46, 16, 36, 12, 0xFFB52E, .14); rays(c, 64, 46, 16, 30, 12, 0xFFE27A, .13, 1., math.pi / 12); dot(c, 64, 46, 18, 0xFFD040); dot(c, 64, 46, 15, 0xFFE88A); dot(c, 58, 43, 1.8, 0x8A4A10); dot(c, 70, 43, 1.8, 0x8A4A10); line(c, 0x8A4A10, 1.8, (57, 51), (61, 54), (67, 54), (71, 51)); poly(c, 0x3E9A4A, (31, 118), (31, 98), (97, 94), (97, 118))
    for x, y in ((42, 92), (64, 88), (86, 91)): line(c, 0x2A6A34, 2.4, (x, y), (x, 106)); rays(c, x, y, 3, 8, 9, 0xFFC020, .3); dot(c, x, y, 3.4, 0x6A3A12)
    c.restore()
BGS = dict(fool=(0x5AB8E0, 0xF2E2B8), magician=(0x3A1666, 0xA85AD8), hermit=(0x16203E, 0x5A6E9A), wheel=(0x1A4A6A, 0x2A7A8E), hanged=(0x2A6A7A, 0xA8D8D0), death=(0x24483C, 0x7A9A7A), tower=(0x240E2A, 0x9A2E1E), sun=(0x4AB0E8, 0xFFF0C0))
for n, num, f in (('fool', '0', fool), ('magician', 'I', magician), ('hermit', 'IX', hermit), ('wheel', 'X', wheel), ('hanged', 'XII', hanged), ('death', 'XIII', death), ('tower', 'XVI', tower), ('sun', 'XIX', sun)):
    icon('tarot_' + n, lambda c, n=n, num=num, f=f: (frame(c, ((0, BGS[n][0]), (1, BGS[n][1])), GOLD), f(c), plate(c, num, GOLD)))
def chip_(c, x, y, r, a, b, sq=1.):
    c.save(); c.translate(x, y); c.scale(1, sq); dot(c, 0, 0, r, a)
    for i in range(8): t = i * math.pi / 4; c.new_path(); c.arc(0, 0, r, t - .19, t + .19); c.arc_negative(0, 0, r * .74, t + .19, t - .19); c.close_path(); hx(c, b); c.fill()
    grad(c, -r, -r, r, r, *GOLD); c.set_line_width(r * .07); c.new_path(); c.arc(0, 0, r * .68, 0, 7); c.stroke(); spade(c, 0, 0, r * .36); c.fill(); c.restore()
def mini(c, x, y, a, s, red):
    c.save(); c.translate(x, y); c.rotate(a); rr(c, -8 * s, -11.5 * s, 16 * s, 23 * s, 2.2 * s); hx(c, 0xFFFDF6); c.fill_preserve(); hx(c, 0x8A7A60); c.set_line_width(.8); c.stroke()
    hx(c, 0xC81E2C if red else 0x17151B); spade(c, 0, 0, 5.4 * s); c.fill(); c.restore()
def s_drop(c): [line(c, 0xFFD98A, 2.2, (x, 18), (x, 18 + h), a=.8) for x, h in ((44, 22), (54, 14), (64, 18), (74, 14), (84, 22))]; chip_(c, 64, 62, 27, 0xB81624, 0xFFF4DC, .72); [poly(c, 0xFFC040, (64 + 24 * d, 88), (64 + 34 * d, 78), (64 + 30 * d, 92)) for d in (-1, 1)]; line(c, 0xFFC040, 2.6, (40, 94), (88, 94))
def s_rain(c): [mini(c, x, y, a, s, r_) for x, y, a, s, r_ in ((44, 34, .35, 1., True), (82, 32, -.25, .95, False), (64, 46, .1, 1.35, False), (44, 76, .5, .9, False), (84, 72, .3, 1.05, True))]; [line(c, 0xFF6A6A, 1.8, (x, y), (x + 3, y + 10), a=.8) for x, y in ((56, 78), (68, 82), (74, 52))]
def s_spin(c):
    for i, h in enumerate((0xE02030, 0xFF8A1E, 0xFFD21E, 0x1FA14A)): t = i * math.pi / 2 - .5; c.new_path(); c.move_to(64, 60); c.arc(64, 60, 33, t, t + 1.35); c.close_path(); hx(c, h, .85); c.fill()
    dot(c, 64, 60, 17, 0x17151B); q = [(64, 46), (76, 53), (64, 60), (52, 53)]; poly(c, 0xF4F4F4, *q); poly(c, 0x1F62D8, (52, 53), (64, 60), (64, 74), (52, 67)); poly(c, 0xE02030, (76, 53), (64, 60), (64, 74), (76, 67)); [line(c, 0x17151B, 1.4, a, b) for a, b in (((58, 49.5), (70, 56.5)), ((70, 49.5), (58, 56.5)), ((52, 60), (64, 67)), ((76, 60), (64, 67)), ((58, 56.5), (58, 70.5)), ((70, 56.5), (70, 70.5)))]
def s_hands(c):
    dot(c, 64, 60, 32, 0x8A34E0, .35); dot(c, 64, 60, 22, 0xB05CFF, .35)
    for x, y, h in ((49, 34, 24), (58.5, 27, 30), (68.5, 26, 31), (78, 32, 26)): rr(c, x - 4.4, y, 8.8, h, 4.4); grad(c, x - 5, 0, x + 5, 0, (0, 0xFFFFFF), (1, 0xC4B4E0)); c.fill()
    rr(c, 44.5, 50, 38, 32, 10); grad(c, 44, 0, 83, 0, (0, 0xFFFFFF), (1, 0xB8A6DA)); c.fill(); poly(c, 0xE8DEF6, (46, 66), (32, 56), (30, 62), (44, 80)); rr(c, 48, 80, 31, 12, 3); hx(c, 0x8A34E0); c.fill(); hx(c, 0x7A20D0); spade(c, 64, 66, 9); c.fill()
def s_jack(c):
    rr(c, 34, 38, 60, 44, 6); hx(c, 0x9C1626); c.fill(); grad(c, 34, 38, 94, 82, *GOLD); c.set_line_width(2.6); rr(c, 34, 38, 60, 44, 6); c.stroke(); c.select_font_face('DejaVu Serif', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(23)
    for i in range(3): rr(c, 38 + i * 18, 44, 16, 32, 2); hx(c, 0xFFFBF0); c.fill(); hx(c, 0xD8202E); c.move_to(38.4 + i * 18, 68); c.show_text('7')
    rays(c, 64, 28, 4, 13, 10, 0xFFD25A, .2); dot(c, 64, 28, 5, 0xFFF4B0); [dot(c, x, 92, 3.4, 0xFFC94A) for x in (46, 58, 70, 82)]
for n, f, col in (('drop', s_drop, 0x4A0A12), ('rain', s_rain, 0x3A0C1A), ('spin', s_spin, 0x0E2A4A), ('hands', s_hands, 0x2A0E4A), ('jackpot', s_jack, 0x4A300A)):
    icon('boss_card_' + n, lambda c, f=f, col=col: (frame(c, ((0, 0x141218), (.5, col), (1, 0x0C0B0F)), GOLD), f(c), plate(c, 'BOSS', GOLD)))
icon('bullion_lacquer', can((0xFFE9A0, 0xD8A030, 0xFFF6D0, 0x8A5E14), (0xFFF0B8, 0xB07A20), 0xFFD870)); icon('ghost_lacquer', can((0xC8F6F0, 0x5AB8B4, 0xE8FFFC, 0x2A6E72), (0x9AFFF0, 0x2A9A94), 0x6FF0DC))
def vip(c):
    c.save(); c.translate(64, 64); c.rotate(-.16); c.translate(-64, -64); rr(c, 8, 30, 112, 70, 9); grad(c, 8, 30, 120, 100, (0, 0x3A3742), (.45, 0x131117), (.55, 0x2A2730), (1, 0x08070A)); c.fill(); grad(c, 8, 30, 120, 100, *GOLD); c.set_line_width(2.4); rr(c, 12, 34, 104, 62, 6); c.stroke()
    c.select_font_face('DejaVu Serif', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(30); grad(c, 20, 48, 70, 80, *GOLD); c.move_to(20, 76); c.show_text('VIP'); spade(c, 97, 63, 14); c.fill(); rr(c, 20, 84, 44, 4, 2); c.fill(); c.restore()
icon('vip_card', vip)
def ticket(c):
    c.save(); c.translate(64, 64); c.rotate(.18); c.translate(-64, -64); c.new_path(); c.move_to(8, 36); c.line_to(120, 36); [c.line_to(120 - (4 if i % 2 else 0), 36 + i * 4.4) for i in range(1, 13)]; c.line_to(8, 92); [c.line_to(8 + (4 if i % 2 else 0), 92 - i * 4.4) for i in range(1, 13)]; c.close_path(); grad(c, 8, 36, 120, 92, (0, 0xD8FFF6), (.5, 0x8FE6DA), (1, 0x4AA8A4)); c.fill()
    hx(c, 0x123A40); c.set_line_width(1.8); rr(c, 15, 42, 98, 44, 3); c.stroke(); c.select_font_face('DejaVu Serif', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(11.5); c.move_to(46, 55); c.show_text('ONE WAY')
    c.rectangle(44, 68, 30, 9); c.fill(); c.rectangle(74, 62, 13, 15); c.fill(); c.rectangle(49, 61, 4, 8); c.fill(); [(c.arc(x, 79, 3.6, 0, 7), c.fill()) for x in (50, 60, 70, 82)]; dot(c, 101, 64, 5, 0x123A40); dot(c, 27, 64, 7, 0x123A40); hx(c, 0x8FE6DA); spade(c, 27, 64, 4.6); c.fill(); c.restore()
icon('train_ticket', ticket)
def s_vault(c):
    dot(c, 64, 58, 33, 0x5A6070); grad(c, 34, 28, 94, 88, *GOLD); c.set_line_width(4); c.new_path(); c.arc(64, 58, 31, 0, 7); c.stroke(); c.set_line_width(3); c.new_path(); c.arc(64, 58, 15, 0, 7); c.stroke(); [line(c, 0xD8DEE8, 3.4, (64, 58), (64 + 21 * math.cos(t), 58 + 21 * math.sin(t))) for t in (i * 2 * math.pi / 5 - .3 for i in range(5))]; dot(c, 64, 58, 5.5, 0xFFE08A)
    for x, y in ((44, 94), (64, 96), (84, 94)): poly(c, 0xF0BC48, (x - 9, y + 3), (x - 6, y - 4), (x + 6, y - 4), (x + 9, y + 3))
def s_train(c):
    dot(c, 64, 60, 34, 0x1C5A5E, .8); c.new_path(); c.arc(64, 60, 21, 0, 7); hx(c, 0x0C1418); c.fill(); grad(c, 40, 36, 88, 84, *GOLD); c.set_line_width(3); c.new_path(); c.arc(64, 60, 21, 0, 7); c.stroke(); hx(c, 0x8CFFF0); spade(c, 64, 60, 11); c.fill(); poly(c, 0x0C1418, (57, 40), (54, 22), (74, 22), (71, 40)); poly(c, 0xF0BC48, (52, 22), (76, 22), (74, 27), (54, 27)); [line(c, 0xF0BC48, 2.6, (64 + i * 4, 84), (64 + i * 7.5, 98)) for i in range(-3, 4)]; dot(c, 64, 35, 5, 0xE8FFFC)
for n, f, col in (('vault', s_vault, 0x4A3408), ('train', s_train, 0x0A3438)): icon('boss_card_' + n, lambda c, f=f, col=col: (frame(c, ((0, 0x141218), (.5, col), (1, 0x0C0B0F)), GOLD), f(c), plate(c, 'BOSS', GOLD)))


def mixc(a, b, t): return sum(int((a >> k & 255) * (1 - t) + (b >> k & 255) * t) << k for k in (16, 8, 0))
for k_, (t_, s_) in TRICK_FINISH.items(): icon(k_ + '_lacquer', can((mixc(t_, 0xFFFFFF, .25), mixc(t_, 0, .2), mixc(t_, 0xFFFFFF, .5), mixc(t_, 0, .55)), (s_, mixc(s_, 0, .4)), t_))
icon('champion_lacquer', can((0xFFFFFF, 0xEADFC4, 0xFFFFFF, 0xB49A60), (0xFFD84A, 0xB07A10), 0xFFC020))
def rainbow(c):
    can((0xFFFFFF, 0xE0E0E8, 0xFFFFFF, 0x9A9AA8), (0xFFFFFF, 0xA0A0B0), 0xFFFFFF)(c); c.identity_matrix(); c.set_operator(cairo.OPERATOR_MULTIPLY); g = cairo.LinearGradient(20, 10, 100, 120)
    for i, h in enumerate((0xFF6A7A, 0xFFC04A, 0xF8FF7A, 0x6AF0A0, 0x6AC8FF, 0xB48AFF, 0xFF7AD8)): g.add_color_stop_rgb(i / 6, (h >> 16 & 255) / 255, (h >> 8 & 255) / 255, (h & 255) / 255)
    s = c.get_target(); c.push_group(); c.set_operator(cairo.OPERATOR_SOURCE); c.set_source(g); c.paint(); c.pop_group_to_source(); c.set_operator(cairo.OPERATOR_ATOP); c.paint_with_alpha(.62)
icon('master_lacquer', rainbow)
# ---- 폐공장, 극장, 조커 --------------------------------------------------------
STK = (0xE02030, 0xFF8A1E, 0xFFD21E, 0x1FA14A, 0x1F62D8, 0xF4F4F4)
def iso(c, x, y, r, cols, n=1):
    """아이소메트릭 큐브. cols(face, i, j) = 색"""
    a, b = r * .866, r * .5; dot(c, x, y, r * 1.02, 0x17151B, 0); poly(c, 0x17151B, (x, y - r), (x + a, y - b), (x + a, y + b), (x, y + r), (x - a, y + b), (x - a, y - b))
    for f, (o, u, v, sh) in enumerate((((x, y - r), (a, b), (-a, b), 1.), ((x - a, y - b), (a, b), (0, r), .86), ((x, y), (a, -b), (0, r), .68))):
        for i in range(n):
            for j in range(n):
                g = .09 if n > 1 else .10; h = cols(f, i, j); h = sum(int((h >> k & 255) * sh) << k for k in (16, 8, 0)); P = lambda s_, t_: (o[0] + u[0] * (i + s_) / n + v[0] * (j + t_) / n, o[1] + u[1] * (i + s_) / n + v[1] * (j + t_) / n)
                poly(c, h, P(g, g), P(1 - g, g), P(1 - g, 1 - g), P(g, 1 - g)); poly(c, 0xFFFFFF, P(g, g), P(1 - g, g), P(1 - g, g + .12), P(g, g + .12), a=.28)
icon('cube_part', lambda c: iso(c, 64, 64, 54, lambda f, i, j: (0xFF8A1E, 0x1F62D8, 0xF4F4F4)[f]))
def core(c):
    for k in range(6): dot(c, 64, 64, 62 - k * 7, 0x3FA8FF, .10)
    rays(c, 64, 64, 20, 62, 10, 0x9ADCFF, .06, .8); iso(c, 64, 64, 40, lambda f, i, j: STK[(f * 7 + i * 5 + j * 3 + i * j) % 6], 3)
    [line(c, 0xE8FAFF, 2.4, *q) for q in (((26, 40), (36, 48), (32, 56), (44, 62)), ((100, 84), (90, 78), (96, 70), (84, 66)), ((60, 14), (66, 24), (60, 30)))]
icon('unstable_core', core)
def thread(c):
    grad(c, 40, 0, 88, 0, (0, 0x7A4A22), (.4, 0xC88A4A), (1, 0x5A3214)); rr(c, 34, 14, 60, 13, 4); c.fill(); rr(c, 34, 101, 60, 13, 4); c.fill(); grad(c, 42, 0, 86, 0, (0, 0x9A8AC0), (.4, 0xF4F0FF), (1, 0x7A6AA8)); rr(c, 42, 27, 44, 74, 3); c.fill()
    [line(c, 0x6A5A98, 1.3, (42, 31 + i * 6.2), (86, 35 + i * 6.2), a=.7) for i in range(11)]; hx(c, 0xEDE6FF); c.set_line_width(3); c.new_path(); c.move_to(86, 92); c.curve_to(118, 88, 98, 58, 114, 46); c.curve_to(124, 36, 108, 28, 104, 38); c.stroke()
icon('puppet_thread', thread)
def blueprint(c):
    c.save(); c.translate(64, 64); c.rotate(-.12); c.translate(-64, -64); rr(c, 14, 22, 100, 84, 3); grad(c, 14, 22, 114, 106, (0, 0x2E6EC8), (1, 0x16407E)); c.fill(); [line(c, 0x9AC8FF, .7, (14 + i * 10, 24), (14 + i * 10, 104), a=.35) for i in range(1, 10)]; [line(c, 0x9AC8FF, .7, (16, 22 + i * 10), (112, 22 + i * 10), a=.35) for i in range(1, 8)]
    W_ = 0xF0F8FF; line(c, W_, 2.6, (26, 92), (26, 58), (40, 48), (40, 58), (54, 48), (54, 58), (68, 48), (68, 92), (26, 92)); line(c, W_, 2.2, (74, 92), (74, 36), (82, 36), (82, 92)); line(c, W_, 2, (40, 92), (40, 76), (54, 76), (54, 92))
    a, b = 13, 7.5; X, Y = 97, 62; line(c, W_, 2, (X, Y - 15), (X + a, Y - b), (X + a, Y + b), (X, Y + 15), (X - a, Y + b), (X - a, Y - b), (X, Y - 15)); line(c, W_, 2, (X - a, Y - b), (X, Y), (X + a, Y - b)); line(c, W_, 2, (X, Y), (X, Y + 15)); c.restore()
    grad(c, 0, 16, 0, 30, (0, 0xF4F8FF), (1, 0x7A9AC8)); c.save(); c.translate(64, 64); c.rotate(-.12); c.translate(-64, -64); rr(c, 10, 16, 108, 11, 5.5); c.fill(); c.restore()
icon('blueprint', blueprint)
def halfmask(c, x, y, k, face, ink, joy=True):
    c.save(); c.translate(x, y); c.scale(k, k); c.new_path(); c.move_to(-24, -22); c.curve_to(-10, -28, 10, -28, 24, -22); c.curve_to(27, 6, 16, 26, 0, 32); c.curve_to(-16, 26, -27, 6, -24, -22); c.close_path(); hx(c, face); c.fill_preserve(); hx(c, ink, .5); c.set_line_width(1.4); c.stroke(); s_ = 1 if joy else -1
    for d in (-1, 1): c.save(); c.translate(d * 11, -6); c.rotate(d * s_ * .25); c.scale(1, .55); dot(c, 0, 0, 7, ink); c.restore()
    hx(c, ink); c.set_line_width(4); c.set_line_cap(1); c.new_path(); c.move_to(-12, 11 + 3 * (1 - s_)); c.curve_to(-5, 11 + 10 * s_ + 3 * (1 - s_), 5, 11 + 10 * s_ + 3 * (1 - s_), 12, 11 + 3 * (1 - s_)); c.stroke(); c.restore()
def playbill(c):
    c.save(); c.translate(64, 64); c.rotate(.10); c.translate(-64, -64); rr(c, 24, 8, 80, 112, 3); grad(c, 24, 8, 104, 120, (0, 0x7A1428), (1, 0x3E0812)); c.fill(); grad(c, 24, 8, 104, 120, *GOLD); c.set_line_width(2.4); rr(c, 29, 13, 70, 102, 2); c.stroke()
    halfmask(c, 76, 62, .80, 0xB8A8E8, 0x1E1430, False); halfmask(c, 53, 54, .92, 0xFFF4DC, 0x2A1410); rays(c, 64, 26, 3, 10, 8, 0xFFE08A, .3); c.select_font_face('DejaVu Serif', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(11); hx(c, 0xFFE08A); c.move_to(35, 107); c.show_text('TONIGHT'); c.restore()
icon('playbill', playbill)
def stage_ticket(c):
    c.save(); c.translate(64, 64); c.rotate(-.2); c.translate(-64, -64); c.new_path(); c.move_to(8, 34); c.line_to(120, 34); c.line_to(120, 54); c.arc_negative(120, 64, 8, -math.pi / 2, math.pi / 2); c.line_to(120, 94); c.line_to(8, 94); c.line_to(8, 72); c.arc_negative(8, 64, 8, math.pi / 2, -math.pi / 2); c.close_path(); grad(c, 8, 34, 120, 94, (0, 0xFFF0CC), (.5, 0xEBC88A), (1, 0xC8984E)); c.fill()
    hx(c, 0x6A1020); c.set_line_width(1.8); rr(c, 22, 40, 84, 48, 3); c.stroke(); line(c, 0x6A1020, 1.4, (82, 42), (82, 86)); c.select_font_face('DejaVu Serif', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(13); c.move_to(27, 58); c.show_text('ADMIT'); c.move_to(34, 74); c.show_text('ONE'); halfmask(c, 94, 63, .42, 0x6A1020, 0xFFF0CC); c.restore()
icon('stage_ticket', stage_ticket)
def jokermask(c):
    for d, h, h2 in ((-1, 0x2FA860, 0x166A38), (1, 0x8A34D0, 0x4A1480)):   # 뿔 둘
        c.new_path(); c.move_to(64, 40); c.curve_to(64 + d * 14, 8, 64 + d * 48, 2, 64 + d * 54, 40); c.curve_to(64 + d * 44, 26, 64 + d * 32, 34, 64 + d * 34, 52); c.close_path(); grad(c, 64, 6, 64, 56, (0, h), (1, h2)); c.fill(); dot(c, 64 + d * 54, 45, 7, 0xE8B040); dot(c, 64 + d * 54 - 2, 43, 2.4, 0xFFF4C8)
    c.new_path(); c.move_to(34, 46); c.curve_to(50, 38, 78, 38, 94, 46); c.curve_to(98, 78, 82, 108, 64, 122); c.curve_to(46, 108, 30, 78, 34, 46); c.close_path(); c.save(); c.clip(); grad(c, 34, 40, 94, 120, (0, 0xFFFFFF), (1, 0xCFC4E0)); c.paint(); poly(c, 0x35D070, (64, 36), (100, 36), (100, 126), (64, 126), a=.30); c.restore()
    grad(c, 34, 36, 94, 52, *GOLD); c.set_line_width(6); c.new_path(); c.move_to(33, 48); c.curve_to(50, 39, 78, 39, 95, 48); c.stroke()
    for d in (-1, 1): X = 64 + d * 14; poly(c, 0x1A1024, (X - d * 9, 70), (X, 60), (X + d * 11, 62), (X + d * 3, 74)); poly(c, 0x8A34D0 if d < 0 else 0x1F8A48, (X, 78), (X + 3.4, 88), (X, 100), (X - 3.4, 88)); dot(c, X + d * 1.5, 67.5, 2.2, 0xFFE27A)
    dot(c, 64, 82, 5.4, 0xD8202E); dot(c, 62.4, 80.4, 1.7, 0xFFB0B0); hx(c, 0xB01624); c.set_line_width(4.4); c.set_line_cap(1); c.new_path(); c.move_to(43, 90); c.curve_to(50, 108, 78, 108, 85, 90); c.stroke(); [line(c, 0xFFFFFF, 1.4, (64 + i * 7, 101 - abs(i) * 1.6), (64 + i * 7, 105 - abs(i) * 1.6)) for i in range(-2, 3)]
icon('joker_mask', jokermask)
def shard(name, tint, *cut):
    def d(c):
        X = sum(p_[0] for p_ in cut) / len(cut); Y = sum(p_[1] for p_ in cut) / len(cut)
        c.translate(64 - X, 64 - Y); c.translate(X, Y); c.scale(1.28, 1.28); c.translate(-X, -Y); c.save(); c.new_path(); [c.line_to(*q) for q in cut]; c.close_path(); c.clip(); jokermask(c); c.restore()
        line(c, tint, 2.6, *[q for q in cut if 24 < q[0] < 104 and 30 < q[1] < 120], a=.9)
    icon(name, d)
shard('dealer_shard', 0xFF6A6A, (0, 0), (64, 0), (64, 40), (58, 52), (68, 62), (60, 74), (44, 70), (36, 80), (0, 78)); shard('cube_shard', 0x6FC8FF, (128, 0), (64, 0), (64, 40), (58, 52), (68, 62), (60, 74), (76, 82), (86, 76), (98, 84), (128, 80)); shard('puppet_shard', 0xC89AFF, (0, 78), (36, 80), (44, 70), (60, 74), (76, 82), (86, 76), (98, 84), (128, 80), (128, 128), (0, 128))
icon('sticker_lacquer', can((0xFFB060, 0xE8701A, 0xFFD8A0, 0x8A3A08), (0x9ADCFF, 0x1F62D8), 0xFF8A2A)); icon('curtain_lacquer', can((0x6A54B8, 0x2E2060, 0x9A84E0, 0x140C30), (0xFFE08A, 0xB07A20), 0x6A54B8)); icon('joker_lacquer', can((0x5AF090, 0x1F9A50, 0xB0FFD0, 0x0C4A24), (0xD8A0FF, 0x7A20C8), 0x35D070))
def s_golem(c): [line(c, 0x9ADCFF, 2.2, (x, 18), (x + 6, 18 + h), a=.8) for x, h in ((40, 16), (52, 12), (78, 14), (88, 20))]; iso(c, 64, 58, 27, lambda f, i, j: STK[(f * 7 + i * 5 + j * 3 + i * j) % 6], 3); iso(c, 42, 88, 10, lambda f, i, j: STK[f]); iso(c, 86, 90, 11, lambda f, i, j: STK[f + 3])
def s_puppet(c):
    line(c, 0xC88A4A, 5, (44, 22), (84, 22)); line(c, 0xC88A4A, 5, (64, 15), (64, 30)); [line(c, 0xEDE6FF, 1.4, (46 + i * 12, 23), (x, y)) for i, (x, y) in enumerate(((40, 60), (58, 46), (70, 46), (88, 56)))]; dot(c, 64, 50, 9, 0xD89A5A); poly(c, 0xB81624, (54, 45), (74, 45), (64, 30)); dot(c, 60.5, 50, 1.6, 0x1A1024); dot(c, 67.5, 50, 1.6, 0x1A1024); poly(c, 0xB81624, (56, 60), (72, 60), (77, 80), (51, 80))
    for q in (((56, 62), (44, 68), (40, 60)), ((72, 62), (82, 66), (88, 56)), ((58, 80), (54, 90), (58, 98)), ((70, 80), (76, 89), (72, 98))): line(c, 0xD89A5A, 4.4, *q)
def s_joker(c): rays(c, 64, 58, 18, 40, 12, 0xC84CFF, .12, .7); c.save(); c.translate(64, 60); c.scale(.62, .62); c.translate(-64, -64); jokermask(c); c.restore()
for n, f, col in (('golem', s_golem, 0x0A2A4A), ('puppet', s_puppet, 0x2A1650), ('joker', s_joker, 0x0E3A20)): icon('boss_card_' + n, lambda c, f=f, col=col: (frame(c, ((0, 0x141218), (.5, col), (1, 0x0C0B0F)), GOLD), f(c), plate(c, 'BOSS', GOLD)))
# ---- 트릭 도구 ----------------------------------------------------------------
def mark_card(c):
    c.save(); c.translate(64, 64); c.rotate(.42); c.translate(-64, -64); [(hx(c, 0xB070FF, .10), rr(c, 30 - i * 3, 14 - i * 3, 68 + i * 6, 100 + i * 6, 10 + i * 2), c.fill()) for i in range(1, 5)]
    rr(c, 30, 14, 68, 100, 7); grad(c, 30, 14, 98, 114, (0, 0xFFFDF6), (1, 0xDCD2EA)); c.fill(); grad(c, 30, 14, 98, 114, (0, 0xD8A8FF), (.5, 0x8A3AE0), (1, 0xD8A8FF)); c.set_line_width(3); rr(c, 35, 19, 58, 90, 4); c.stroke(); dot(c, 64, 64, 21, 0x3A1666); c.set_line_width(2.4); hx(c, 0xD8A8FF); c.new_path(); c.arc(64, 64, 16, 0, 7); c.stroke(); [line(c, 0xD8A8FF, 2.4, (64 + 12 * math.cos(t), 64 + 12 * math.sin(t)), (64 + 24 * math.cos(t), 64 + 24 * math.sin(t))) for t in (i * math.pi / 2 for i in range(4))]; hx(c, 0xFFFFFF); spade(c, 64, 64, 8); c.fill(); c.restore()
icon('mark_card', mark_card)
def smoke_bomb(c):
    for x, y, r_, h in ((30, 40, 20, 0x5B4A78), (98, 46, 18, 0x4A3C66), (84, 28, 16, 0x6E5C90), (44, 24, 15, 0x7A689C)): dot(c, x, y, r_, h, .55); dot(c, x - r_ * .25, y - r_ * .3, r_ * .55, 0xB8A8D8, .35)
    g = cairo.RadialGradient(52, 66, 4, 64, 78, 40); [g.add_color_stop_rgb(t, *[(v >> s_ & 255) / 255 for s_ in (16, 8, 0)]) for t, v in ((0, 0x9A8AB4), (.35, 0x3E3450), (1, 0x120E1A))]; c.new_path(); c.arc(64, 80, 36, 0, 7); c.set_source(g); c.fill(); grad(c, 28, 74, 100, 88, *GOLD); c.set_line_width(6); c.new_path(); c.save(); c.translate(64, 80); c.scale(1, .28); c.arc(0, 0, 35, 0, math.pi); c.restore(); c.stroke(); hx(c, 0xF0E8FF); spade(c, 64, 74, 11); c.fill()
    rr(c, 55, 38, 18, 12, 3); grad(c, 55, 0, 73, 0, *GOLD); c.fill(); c.new_path(); c.move_to(64, 40); c.curve_to(64, 26, 78, 28, 80, 16); hx(c, 0xD8C8A0); c.set_line_width(3.4); c.stroke(); rays(c, 81, 14, 3, 12, 8, 0xFFB52E, .3); dot(c, 81, 14, 4.4, 0xFFF4B0)
icon('smoke_bomb', smoke_bomb)
def step_card(c):
    for i, (y, a) in enumerate(((98, .35), (72, .65), (44, 1.))):
        c.save(); c.translate(64 + (i - 1) * 8, y); c.transform(cairo.Matrix(1, -.28, .55, .42, 0, 0)); rr(c, -30, -42, 60, 84, 7); grad(c, -30, -42, 30, 42, (0, 0xFFF6D8), (1, 0xE8C070)); c.push_group(); rr(c, -30, -42, 60, 84, 7); grad(c, -30, -42, 30, 42, (0, 0xFFF9E8), (1, 0xE8C880)); c.fill(); grad(c, -30, -42, 30, 42, *GOLD); c.set_line_width(3); rr(c, -25, -37, 50, 74, 4); c.stroke(); hx(c, 0xC81E2C if i % 2 else 0x17151B); spade(c, 0, 0, 16); c.fill(); c.pop_group_to_source(); c.paint_with_alpha(a); c.restore()
    [line(c, 0xFFE08A, 3, (x, 118 - k), (x, 104 - k), a=.8) for x, k in ((24, 4), (104, 8), (96, 0))]
icon('step_card', step_card)
from PIL import Image
for n in ('joker', 'dummy'):
    f = pathlib.Path(f'/home/claude/prev/icon_{n}.png')
    if f.exists(): im = Image.open(f); im = im.crop(im.getbbox()); k = 124 / max(im.size); im = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS); o = Image.new('RGBA', (128, 128)); o.paste(im, ((128 - im.width) // 2, (128 - im.height) // 2)); o.save(OUT / ('joker_card.png' if n == 'joker' else 'training_dummy.png'))
