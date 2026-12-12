#!/usr/bin/env bash
set -euo pipefail

echo "Accepting Android SDK licenses..."
yes | sdkmanager --licenses >/dev/null || true

echo "Generating Gradle Wrapper..."
if [ ! -f ./gradlew ]; then
  gradle wrapper --gradle-version 8.9 --distribution-type bin
fi
chmod +x ./gradlew

echo "Checking Gradle..."
./gradlew --version

echo "Dev container is ready."
echo "Build debug APK with: ./gradlew assembleDebug"
