# MagDrive Twist (Fabric 1.20.1)

스피드큐브, 플레잉 카드, 카지노 칩, 요요, 발리송, 펜으로 싸우고 버려진 카지노의 보스를 잡는 모드. 전부 jar 하나에 들어 있다. 받는 곳: [Releases](https://github.com/seojoon04120440-rgb/magdrive-twist/releases)

- 조작과 조합법: `RELEASE_NOTES.md`
- 밸런스 숫자: `src/main/java/com/magdrive_twist/TwistConfig.java`, 튜닝 → 수치 식: `item/TuningStats.java`
- 큐브 풀이와 시간표: `cube/SolveScript.java`, `cube/CfopTimeline.java`
- 3D 모델: `client/render/CubeMesh.java` (코드로 만든 메시), 손가락: `client/render/Fingers.java`, `HandDrawer.java`
- 모션 표: `client/anim/Motions.java` → `PoseSolver`(팔 IK) → `CuberAnimation`(playerAnimator)
- 빌드: `./gradlew build` (Java 17), 서버 테스트: `./gradlew runGametest`, 화면 캡처: `./gradlew runShots`
- 게임 밖 미리보기: `JOML=<JOML 클래스 폴더> tools/preview.sh PreviewHands out.png` (`PreviewCube`, `PreviewBody`, `PreviewIcon`)
- 텍스처 생성: `tools/gen_textures.py`
- 소리는 여섯 무기 모두 `tools/gen_sounds.py [이름공간]` 하나로 만든다. 원본은 `tools/foley/` 의 CC0 녹음이고 출처는 [SOUNDS.md](SOUNDS.md)
- 크리에이티브 탭은 `com.cardistry_deck.registry.ModItemGroups` 의 `cardistry_deck:main` 하나뿐이다

## 카디스트리 플레잉 카드 (`com.cardistry_deck`)
- 밸런스 숫자: `DeckConfig.java`, 전투: `combat/FlourishHandler.java`, `AnacondaRelease.java`, `SybilCut.java`
- 카드 메시: `client/render/CardMesh.java`(휘는 카드) → `DeckDrawer.java`(52장 배치) → 손 그립 `CardHands.java`
- 모션 표: `client/anim/CardMotions.java` → `CardSolver`(팔 IK) → `CardistryAnimation`(playerAnimator)
- 월드 효과: `client/fx/CardFx.java`, 화면: `client/gui/DeckCustomScreen.java`
- 미리보기: `tools/preview.sh PreviewCards out.png attack|more`, `PreviewCardBody out.png`
- 카드 그림 생성: `tools/gen_cards.py`(pip cairocffi 필요)

## 트릭 칩 (`com.trick_chip`)
- 밸런스 숫자: `ChipConfig.java`, 전투: `combat/ChipCombat.java`, 도탄: `combat/ChipRicochetHandler.java`, 던진 칩: `entity/TrickChipEntity.java`
- 칩 메시: `client/render/ChipMesh.java` → `ChipDrawer.java`, 손과 너클 롤: `ChipHands.java`
- 모션 표: `client/anim/ChipMotions.java` → `ChipSolver`(팔 IK) → `ChipAnimation`(playerAnimator)
- 월드 효과: `client/fx/ChipFx.java`
- 미리보기: `tools/preview.sh PreviewChips out.png idle|attack`, `PreviewChipBody out.png`

## 그래비티 요요 (`com.trick_yoyo`)
- 밸런스 숫자와 시간표: `YoyoConfig.java`, 전투: `combat/YoyoCombat.java`, 요요가 지나는 길: `combat/YoyoPath.java` (서버 판정과 화면이 같은 식을 쓴다)
- 요요 메시: `client/render/YoyoMesh.java` → `YoyoDrawer.java`, 손: `YoyoHands.java`, 날아간 요요와 줄: `TrickYoyoRenderer.java`
- 모션 표: `client/anim/YoyoMotions.java` → `YoyoSolver`(팔 IK) → `YoyoAnimation`(playerAnimator)
- 월드 효과: `client/fx/YoyoFx.java`, 화면: `client/gui/YoyoTuneScreen.java`
- 미리보기: `tools/preview.sh PreviewYoyo out.png`, `PreviewYoyoHands`, `PreviewYoyoBody`, 그림 생성: `tools/gen_yoyo.py`

## 플리핑 발리송 (`com.flipping_balisong`)
- 밸런스 숫자와 시간표: `BalisongConfig.java`, 전투·패링·연계: `combat/BalisongCombatHandler.java`
- 플립 엔진: `client/anim/Flip.java` (어느 핸들을 어느 손가락으로 잡고 몇 도 돌리는지만 적으면 나머지 자리를 계산한다), 대본 모음: `Flips.java`
- 팔·몸 동작표: `client/anim/BalisongMotions.java` → `ChipSolver`(팔 IK) → `BalisongAnimation`(playerAnimator)
- 메시: `client/render/BalisongMesh.java` (단위 = 인치) → `BalisongDrawer.java`, 손: `BalisongHands.java`, 월드 효과: `client/fx/BalisongFx.java`
- 미리보기: `tools/preview.sh PreviewBalisong out.png`, `PreviewBalisongHands out.png [attack]`, `PreviewBalisongBody`, 그림 생성: `tools/gen_balisong.py`

## 트릭 펜 (`com.trick_pen`)

- 숫자는 전부 `PenConfig`, 서버 진행은 `combat/PenSpinCombatHandler`(회전수·연타·캐치 & 윕·블링크·연계)
- 손가락 대본은 `client/anim/Spin`(엔진)과 `Spins`(동작), 팔과 몸은 `PenMotions`, 모델은 `client/render/PenMesh`(인치 단위 선반 깎기)
- 미리보기: `tools/preview.sh PreviewPen out.png`, `PreviewPenHands out.png [attack]`, `PreviewPenBody`, 그림 생성: `tools/gen_pen.py`

## 버려진 카지노 (`com.trick_casino`)
- 장비: `gear/` — `Affix`(옵션과 범위), `GearRarity`(등급별 옵션 수와 확률), `GearInventory`(플레이어에 붙은 두 칸), `GearEffects`(`Magnetics.strike` 와 `MomentumCore` 가 부른다)
- 몹: `entity/` — 공통 몸체 `CasinoMob` 은 번호 붙은 동작 하나씩을 하고, 자석에 잡히면 그 동작을 놓친다. 보스 `DealerEntity` 의 시간표는 `boss/DealerMove` 하나이고 서버 판정과 화면 동작이 함께 쓴다
- 바닥 예고: `boss/Mark`, `boss/Marks`(서버), `client/fx/CasinoFx`(화면)
- 모델: `client/render/Sculpt` 로 빚은 `SoldierDrawer`, `GolemDrawer`, `DiceDrawer`, `DealerDrawer`, `TableDrawer`, `GearDrawer`. 재질은 `tools/gen_casino.py`
- 건축 블록과 가구: 모양은 `client/render/Decor`, 청크에 굽는 일은 `DecorModel`, 크게 그리는 간판과 돔은 `LandmarkDrawer`. 게임 밖 미리보기는 `tools/PreviewDecor`, 건물 전체는 `tools/PreviewCasinoHall`
- Create 가 있으면 `resourcepacks/create_casino` 의 건물이 대신 쓰인다
- 건물과 월드젠은 `tools/gen_casino_world.py`, 전리품·이름·아이콘은 `tools/gen_casino_data.py`, 음악은 `tools/gen_music.py`

## 화면 표시
- HUD 는 없다. 충전과 준비 완료는 `com.magdrive_twist.client.WeaponSense` 가 빛, 소리, 손떨림으로 알린다

## 무기 연계 (`com.magdrive_twist.momentum`)
- `MomentumCore`(모멘텀, 스왑 버퍼), `Crossover`(연계 아홉), `AnchorField`(카드 말뚝), `SoundGate`(겹치는 소리 조절)

화면 캡처(`runShots`)는 펜이 기본이고, 환경 변수 `SHOTS=balisong` 은 발리송, `SHOTS=yoyo` 는 요요, `SHOTS=chip` 은 칩과 연계, `SHOTS=deck` 은 카드, `SHOTS=cube` 는 큐브

팬이 만든 모드이며 큐브·카드·칩·요요·칼·펜 제조사와 관계가 없습니다. 카드, 칩, 요요, 발리송, 펜의 그림은 모두 직접 그린 것입니다.
