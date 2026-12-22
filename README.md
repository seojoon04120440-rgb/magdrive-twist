# MagDrive Twist (Fabric 1.20.1)

스피드큐브와 플레잉 카드로 싸우는 무기 모드. 무기 두 개가 jar 하나에 들어 있다. 받는 곳: [Releases](https://github.com/seojoon04120440-rgb/magdrive-twist/releases)

- 조작과 조합법: `RELEASE_NOTES.md`
- 밸런스 숫자: `src/main/java/com/magdrive_twist/TwistConfig.java`, 튜닝 → 수치 식: `item/TuningStats.java`
- 큐브 풀이와 시간표: `cube/SolveScript.java`, `cube/CfopTimeline.java`
- 3D 모델: `client/render/CubeMesh.java` (코드로 만든 메시), 손가락: `client/render/Fingers.java`, `HandDrawer.java`
- 모션 표: `client/anim/Motions.java` → `PoseSolver`(팔 IK) → `CuberAnimation`(playerAnimator)
- 빌드: `./gradlew build` (Java 17), 서버 테스트: `./gradlew runGametest`, 화면 캡처: `./gradlew runShots`
- 게임 밖 미리보기: `JOML=<JOML 클래스 폴더> tools/preview.sh PreviewHands out.png` (`PreviewCube`, `PreviewBody`, `PreviewIcon`)
- 텍스처·소리 생성: `tools/gen_textures.py`, `tools/gen_sounds.py`

## 카디스트리 플레잉 카드 (`com.cardistry_deck`)
- 밸런스 숫자: `DeckConfig.java`, 전투: `combat/FlourishHandler.java`, `AnacondaRelease.java`, `SybilCut.java`
- 카드 메시: `client/render/CardMesh.java`(휘는 카드) → `DeckDrawer.java`(52장 배치) → 손 그립 `CardHands.java`
- 모션 표: `client/anim/CardMotions.java` → `CardSolver`(팔 IK) → `CardistryAnimation`(playerAnimator)
- 월드 효과: `client/fx/CardFx.java`, 화면: `client/gui/DeckCustomScreen.java`, `client/hud/DeckHud.java`
- 미리보기: `tools/preview.sh PreviewCards out.png attack|more`, `PreviewCardBody out.png`
- 카드 그림·소리 생성: `tools/gen_cards.py`(pip cairocffi 필요), `tools/gen_card_sounds.py`
- 화면 캡처는 카드가 기본이고, 큐브는 환경 변수 `SHOTS=cube`

팬이 만든 모드이며 큐브·카드 제조사와 관계가 없습니다. 카드 앞뒷면은 모두 직접 그린 그림입니다.
