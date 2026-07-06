#!/usr/bin/env bash
set -euo pipefail

mkdir -p certs

# Demo-only self-signed certificate for local mTLS testing.
# Do not use this for production.
keytool -genkeypair \
  -alias rmi-node \
  -keyalg RSA \
  -keysize 2048 \
  -validity 365 \
  -keystore certs/keystore.jks \
  -storepass password \
  -keypass password \
  -dname "CN=localhost, OU=Demo, O=AAST, L=Alexandria, ST=Alexandria, C=EG" \
  -ext "SAN=ip:127.0.0.1,ip:127.0.1.1,dns:localhost"

keytool -exportcert \
  -alias rmi-node \
  -keystore certs/keystore.jks \
  -storepass password \
  -file certs/rmi-node.cer

keytool -importcert \
  -alias rmi-node \
  -file certs/rmi-node.cer \
  -keystore certs/truststore.jks \
  -storepass password \
  -noprompt

echo "Generated demo mTLS keystore and truststore in ./certs"
