# MagDrive Twist (Fabric 1.20.1)

스피드큐브로 싸우는 무기 모드. 받는 곳: [Releases](https://github.com/seojoon04120440-rgb/magdrive-twist/releases)

- 조작과 조합법: `RELEASE_NOTES.md`
- 밸런스 숫자: `src/main/java/com/magdrive_twist/TwistConfig.java`, 튜닝 → 수치 식: `item/TuningStats.java`
- 큐브 풀이와 시간표: `cube/SolveScript.java`, `cube/CfopTimeline.java`
- 3D 모델: `client/render/CubeMesh.java` (코드로 만든 메시), 손가락: `client/render/Fingers.java`, `HandDrawer.java`
- 모션 표: `client/anim/Motions.java` → `PoseSolver`(팔 IK) → `CuberAnimation`(playerAnimator)
- 빌드: `./gradlew build` (Java 17), 서버 테스트: `./gradlew runGametest`, 화면 캡처: `./gradlew runShots`
- 게임 밖 미리보기: `JOML=<JOML 클래스 폴더> tools/preview.sh PreviewHands out.png` (`PreviewCube`, `PreviewBody`, `PreviewIcon`)
- 텍스처·소리 생성: `tools/gen_textures.py`, `tools/gen_sounds.py`

팬이 만든 모드이며 큐브 제조사와 관계가 없습니다.
