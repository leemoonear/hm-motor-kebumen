// Single source of truth for the Android APKs hosted on this website.
//
// Developer update flow (scripts/deploy-with-apk.sh):
// 1. Bump versionCode/versionName in android/app/build.gradle.
// 2. Build release APKs: ./gradlew :app:assembleCustomerRelease :app:assembleAdminRelease
// 3. Update the constants below so the UI label matches the shipped APK.
// 4. Run scripts/deploy-with-apk.sh — it copies the signed release APKs to
//    dist/download/ and deploys them to Cloudflare Pages (production).
// Customers download from these URLs and install over the previous version
// (same signing certificate, so app data is preserved).
export const APP_RELEASE = {
  versionName: '2.4.6',
  versionCode: 15,
  updatedAt: '17 Desember 2026',
  customerApkUrl: '/download/NEW-RAJAWALI-MOTOR-CUSTOMER-release.apk',
  adminApkUrl: '/download/NEW-RAJAWALI-MOTOR-ADMIN-release.apk',
} as const
