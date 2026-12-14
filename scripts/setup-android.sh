#!/usr/bin/env bash
set -e
cd "$(dirname "$0")/.."
npm install
[ -d android ] || npx cap add android
node scripts/prepare-sounds.js --android
python3 scripts/patch_manifest.py
python3 scripts/apply-icon.py
cp native/*.java android/app/src/main/java/com/cybertech/islamictasks/
npx cap sync android
echo "تم تجهيز مشروع أندرويد."
