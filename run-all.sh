#!/usr/bin/env bash
set -e

if ! command -v npm >/dev/null 2>&1; then
  echo "npm is required. Install Node.js before running this script."
  exit 1
fi

if ! command -v gradle >/dev/null 2>&1 && [ ! -x "./payment-manager/gradlew" ]; then
  echo "Gradle is required. Install Gradle or add the Gradle wrapper to payment-manager/."
  exit 1
fi

echo "Installing JS dependencies..."
npm install

echo "Running JS examples..."
npm run test-all-js

echo "Running payment-manager tests..."
cd payment-manager
if [ -x "./gradlew" ]; then
  ./gradlew test
else
  gradle test
fi
