#!/bin/sh
set -eu
cd "$(dirname "$0")"
game='heroes/Heroes Battle-1.0.0.jar'
api='heroes_student_task/libs/heroes_task_lib-1.0-SNAPSHOT.jar'
# A fresh classes directory prevents removed classes from entering the JAR.
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/main" "$work/test" heroes/jars
javac --release 21 -encoding UTF-8 -cp "$api" -d "$work/main" heroes_student_task/src/programs/*.java
javac --release 21 -encoding UTF-8 -cp "$game" -d "$work/test" heroes_student_task/test/*.java
jar --create --file "$work/obf.jar" -C "$work/main" .
cp "$work/obf.jar" heroes/jars/obf.jar
cd heroes
java -cp "../$game:$work/test" HeroesChecks
