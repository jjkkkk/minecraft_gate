#!/bin/bash
set -eu
cd "$(dirname "$0")"
W=${WORK_ROOT:-$(realpath ../..)}
V=$W/v278
export PATH="$W/jdk/bin:$PATH"
mkdir -p .build/{server,client,probe}
unzip -oq releases/CharacterGate-2.7.8-Paper26.2.zip "*.jar" -d .build/base
S="${SERVER_CP:-$(sed "s|server/|$W/server/|g" "$W/cp")}:.build/base/server/plugins/*"
C="${CLIENT_CP:-$W/clientlibs/*:$W/v277/lib/*:$V/META-INF/jars/*:$V/newjourneymap.jar:$V/journeymap.jar}:.build/base/client/mods/*"
case ${1:-all} in
server|all) javac -proc:none -cp "$S" -d .build/server gate/*.java MiningGesture.java
 javac -proc:none -cp "$S:$W/server/versions/26.2/*" -d .build/probe probe/Verify.java
 jar cf .build/Verify.jar -C .build/probe . -C probe plugin.yml ;;
esac
case ${1:-all} in
client|all) javac -proc:none -cp "$C" -d .build/client $(find cgmap -name '*.java');;
esac
if [ "${1:-all}" != client ]; then
 f=dev/timca/customenchants/listener/LumberjackListener.class
 mkdir -p ".build/server/$(dirname "$f")"
 unzip -p .build/base/server/plugins/Custom*.jar "$f" > ".build/server/$f"
 java PatchTree.java ".build/server/$f"
fi

if [ "${1:-all}" = all ]; then
 python3 package.py .build/base
 python3 bundle.py
fi
