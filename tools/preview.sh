#!/bin/sh
# 게임 밖 미리보기: tools/preview.sh <클래스> <출력.png> (JOML 클래스 폴더가 JOML 변수에 필요)
set -e
cd "$(dirname "$0")/.."
out=${TMPDIR:-/tmp}/magdrive-preview
mkdir -p "$out"
javac -nowarn -encoding UTF-8 -cp "$JOML" -d "$out" src/main/java/com/magdrive_twist/cube/*.java src/main/java/com/trick_casino/boss/*Move.java src/main/java/com/trick_casino/finish/FinishPlan.java src/main/java/com/trick_casino/kit/ShowPlan.java src/main/java/com/trick_casino/ring/RingPlan.java $(ls src/client/java/com/magdrive_twist/client/render/*.java src/client/java/com/magdrive_twist/client/anim/*.java src/client/java/com/cardistry_deck/client/render/*.java src/client/java/com/cardistry_deck/client/anim/*.java src/client/java/com/trick_chip/client/render/*.java src/client/java/com/trick_chip/client/anim/*.java src/client/java/com/trick_yoyo/client/render/*.java src/client/java/com/trick_yoyo/client/anim/*.java src/client/java/com/flipping_balisong/client/render/*.java src/client/java/com/flipping_balisong/client/anim/*.java src/client/java/com/trick_pen/client/render/*.java src/client/java/com/trick_pen/client/anim/*.java src/client/java/com/trick_casino/client/render/*.java src/client/java/com/trick_casino/client/anim/*.java 2>/dev/null | xargs grep -L "net.minecraft\|dev.kosmx\|net.fabricmc") tools/*.java
java -Djava.awt.headless=true -cp "$out:$JOML" "$@"
