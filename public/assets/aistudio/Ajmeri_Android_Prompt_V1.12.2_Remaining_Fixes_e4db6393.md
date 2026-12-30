# Android prompt: remaining fixes (session message, App Links, tree full screen) -> V1.12.2

Paste everything inside the box into AI Studio.

```
Context: Ajmeri Community Android app (Kotlin, Jetpack Compose, supabase-kt 3.2.x, package com.example), currently versionName 1.12.1. Fixes 1, 3 and 4 and step 1 of Fix 5 are already done. Do ONLY the parts below in ONE pass, then ONE build and APK delivery.

Shared rules:
- Do NOT change anything not listed here: no other layouts, features, navigation, data calls, filters, sorting or text content.
- Do NOT change any SQL, RLS or Edge Function. Do not touch signingConfigs. Do not touch .env or any Secrets value (SUPABASE_URL, SUPABASE_ANON_KEY, LOGIN_ALLOWED_ORIGIN, PWA_ORIGIN) and never replace them with placeholders.
- Keep the architecture and the AppStrings.kt pattern: every new string in BOTH Gujarati and English. Gujarati stays the default.
- VERIFY FIRST: if an item is already done, change nothing and say "already done" with file and line.
- Bump versionName to "1.12.2" and versionCode to 1122.

=== PART A: Session ended message and refresh race (feature/auth) ===
Finding: the banner reason SIGNED_OUT_ELSEWHERE comes from AuthViewModel.observeSupabaseSessionStatus (SessionStatus.NotAuthenticated while signed in and not user initiated) and from verifyActiveSession when no current user exists. This happens when the server revoked the session (for example the same account logged out of the web app with global scope, or a Supabase session time-box or single-session setting) and the library's token refresh was rejected.
1. Friendlier text for reason SIGNED_OUT_ELSEWHERE, both languages: "You were signed out because this account was logged out on another device or the session expired. Please sign in again." Keep the small grey reason code under it.
2. Avoid self-inflicted refresh races: before any explicit auth.refreshCurrentSession() call (the 401 retry path and the on-resume path), re-read auth.currentSessionOrNull(). If the access token or refresh token is different from the one used by the failed request, the library has already refreshed: simply retry the request and do NOT call refreshCurrentSession(). Only call it when the token is unchanged and is expired or has under 60 seconds left. Serialize all explicit refresh calls with one shared Mutex.
3. Keep: transient errors never sign the user out, and the Reconnecting screen on cold start.
4. Unit tests: token already changed by the library means no explicit refresh; unchanged expired token means exactly one refresh; two concurrent callers result in one refresh.

=== PART B: Fix 5 steps 2 and 3 (App Links) ===
1. Print the SHA-256 signing fingerprint of the key that signs the APK you build, and give me the exact assetlinks.json content (package com.aistudio.ajmericommunity.kvrxmp) to host at https://resplendent-pony-50f294.netlify.app/.well-known/assetlinks.json. Earlier fingerprint was B6:EC:1C:5B:4A:64:4F:C8:AD:AE:9A:7E:47:CD:2E:3A:30:19:AD:6F:0A:14:34:5C:B9:F9:9C:87:7B:3E:9C:3F. If the current key is different, say so clearly and give both in the JSON.
2. Only if trivial: a button on the Account screen that opens this app's system "Open by default" settings (ACTION_APPLICATION_DETAILS_SETTINGS). Skip if not trivial.

=== PART C: Fix 6 family tree full screen (feature/tree/FamilyTreeScreen.kt and FamilyTreeCanvasView.kt) ===
Cause: full screen is a separate Dialog window (decorFitsSystemWindows = false, FamilyTreeScreen.kt around line 604). Inside it statusBarsPadding() and navigationBarsPadding() often return 0, so buttons sit under the status bar, cutout and gesture bar, and fit and centre use the whole window including hidden areas. "Go to me" calls isFullScreen = false when the user is not in the loaded tree, and panning is not limited.
1. Replace the Dialog with an in-screen full screen mode: hide the screen's top bar and the app's bottom bar (hoist an onFullScreenChanged callback to AjmeriApp, which hides AjmeriBottomBar and the rail) and use system immersive mode (WindowInsetsControllerCompat: hide system bars, transient bars on swipe). Always restore system bars on exit, Back, leaving the screen, dispose and rotation. Keep the full screen flag across rotation (rememberSaveable).
2. Place all floating controls (orientation, exit full screen, Go to me, zoom in, zoom out, fit, center on root) inside the safe area using WindowInsets.safeDrawing (system bars plus display cutout), in portrait and landscape. Nothing may be clipped or sit under a system bar or notch.
3. Fit-to-screen, Go to me and center-on-node must centre on the visible area (the canvas minus insets), not the whole window.
4. Go to me stays in full screen. If the user is not in the loaded tree, reload the tree around them without leaving full screen.
5. Limit panning: keep at least 25 percent of the tree's bounding box inside the visible area. Pinch and double-tap zoom keep working with the existing min and max zoom.
6. Compact the zoom controls so the stack fits a 360 x 640 dp screen and does not overlap the Go to me pill. The person detail bottom sheet must respect the navigation bar inset.
7. Back exits full screen first, then leaves the tree.
8. Unit tests for the pan clamp and the visible-area centre math. All tests must pass.

=== BUILD AND DELIVER APK (once, after all parts) ===
1. Run assembleDebug and fix any build errors until it succeeds. Do not skip features. Run the unit tests and make them pass.
2. Delete the whole APK_DOWNLOAD/ folder and every old .apk in the project.
3. Create APK_DOWNLOAD/ and copy app/build/outputs/apk/debug/app-debug.apk to APK_DOWNLOAD/ajmeri-community.apk.
4. Delete the build/ folders (app/build and root build/), .gradle/ and other caches. Keep only the source code (including the Gradle wrapper, .env, .env.example and any signing files), APK_DOWNLOAD/ and google-services.json. NEVER delete or overwrite .env or the Secrets values.
5. If the APK is over 40 MB, use ndk abiFilters arm64-v8a only and remove unused dependencies, then rebuild.
6. Verify the APK exists and is larger than 1 MB. Print its size and the total project size.
7. Report: whether the build succeeded, the APK path and size, any warnings, the unit test result, the files changed per part (or "already done"), the signing fingerprint and assetlinks.json content, and anything you could not do. If the build cannot run in your environment, say so and do NOT claim an APK was produced.

Stop after the report and wait for me.
```
