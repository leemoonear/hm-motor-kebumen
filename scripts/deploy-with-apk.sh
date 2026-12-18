#!/usr/bin/env bash
# Build web, copy signed release APKs into dist/download/, deploy to Cloudflare Pages.
# APKs must already be built (android ./gradlew :app:assembleCustomerRelease :app:assembleAdminRelease).
# Download URLs after deploy:
#   https://rajawali-motor-app.pages.dev/download/NEW-RAJAWALI-MOTOR-CUSTOMER-release.apk
#   https://rajawali-motor-app.pages.dev/download/NEW-RAJAWALI-MOTOR-ADMIN-release.apk
set -euo pipefail
cd "$(dirname "$0")/.."

npm run build

CUSTOMER_APK="android/app/build/outputs/apk/customer/release/app-customer-release.apk"
ADMIN_APK="android/app/build/outputs/apk/admin/release/app-admin-release.apk"

if [[ -f "$CUSTOMER_APK" && -f "$ADMIN_APK" ]]; then
  mkdir -p dist/download
  cp "$CUSTOMER_APK" dist/download/NEW-RAJAWALI-MOTOR-CUSTOMER-release.apk
  cp "$ADMIN_APK" dist/download/NEW-RAJAWALI-MOTOR-ADMIN-release.apk
  echo "APKs copied to dist/download/"
else
  echo "WARNING: release APKs not found, deploying web only" >&2
fi

npx wrangler pages deploy dist --project-name rajawali-motor-app --branch master

# Setelah deploy berhasil, dorong commit lokal ke GitHub (permintaan pemilik, 2026-12-18).
if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  branch="$(git rev-parse --abbrev-ref HEAD)"
  if [[ -n "$(git status --porcelain)" ]]; then
    echo "WARNING: ada perubahan belum di-commit; GitHub tidak menerima perubahan itu." >&2
  else
    git push origin "$branch" || echo "WARNING: git push gagal; deploy web tetap berhasil." >&2
  fi
fi
