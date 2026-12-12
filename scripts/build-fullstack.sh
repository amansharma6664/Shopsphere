#!/usr/bin/env bash
# Builds the React app, bundles it inside the Spring Boot JAR and prints how to run it.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

echo "==> Building frontend"
cd "$ROOT/frontend"
npm install
VITE_API_URL=/api npm run build

echo "==> Copying frontend into the backend"
rm -rf "$ROOT/backend/src/main/resources/static"
mkdir -p "$ROOT/backend/src/main/resources/static"
cp -R dist/. "$ROOT/backend/src/main/resources/static/"

echo "==> Building backend JAR"
cd "$ROOT/backend"
mvn -DskipTests clean package

echo
echo "Done. Start the whole shop with:  java -jar backend/target/shopsphere.jar"
