#!/usr/bin/env bash
set -euo pipefail

if [ ! -f certs/keystore.jks ] || [ ! -f certs/truststore.jks ]; then
  ./scripts/generate-certs.sh
fi

mkdir -p out
javac -d out src/*.java
java -cp out Main
