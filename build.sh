#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mode=${1:-all}
case "$mode" in server|client|all) ;; *) exit 2;; esac
mkdir -p .build
if [[ "$mode" != client ]]; then
  rm -rf .build/server .build/probe
  mkdir -p .build/server .build/probe
  S=${SERVER_CP:-.deps/server/*}
  javac -encoding UTF-8 -proc:none -cp "$S" -d .build/server gate/*.java MiningGesture.java $(find dev addon -name '*.java')
  if [[ -n "${PAPER_INTERNAL:-}" ]]; then
    javac -proc:none -cp "$S:$PAPER_INTERNAL:.build/server" -d .build/probe probe/Verify.java
    jar cf .build/Verify.jar -C .build/probe . -C probe plugin.yml
  fi
fi
if [[ "$mode" != server ]]; then
  rm -rf .build/client
  mkdir -p .build/client
  javac -encoding UTF-8 -proc:none -cp "${CLIENT_CP:-.deps/client/*}" -d .build/client $(find cgmap cafe -name '*.java')
fi
if [[ "$mode" == all ]]; then
  python3 package.py
  python3 bundle.py
fi
