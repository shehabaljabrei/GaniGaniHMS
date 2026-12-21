#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
if [ ! -d data ]; then
    cp -R data-demo data
fi
mkdir -p target/classes
find src/main/java -name '*.java' > target/sources.txt
javac --release 17 -encoding UTF-8 -d target/classes @target/sources.txt
java -cp target/classes com.ganigani.hms.GaniGaniHMS
