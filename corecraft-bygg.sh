#!/bin/bash
# CoreCraft: bygger uten Maven. Bruk: corecraft-bygg.sh <mappe med Paper-bibliotekene>
set -e; cd "$(dirname "$0")"; rm -rf target/cc; mkdir -p target/cc
javac --release 25 -proc:none -nowarn -encoding UTF-8 -cp "$(find "$1" -name '*.jar' | tr '\n' ':')" -d target/cc $(find src/main/java -name '*.java')
cp src/main/resources/*.yml target/cc/; sed -i 's/\${project.version}/1.0.0-corecraft-1/' target/cc/plugin.yml
jar --create --file target/CustomEnchants-corecraft.jar -C target/cc .; ls -l target/CustomEnchants-corecraft.jar
