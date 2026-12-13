# SatyamAI

SatyamAI is an Android call-assistant prototype with a private **Chats** area for call summaries, transcripts, follow-up actions, and saved chats, plus a **You** area for voice, language, and assistant instructions. Incoming-call summaries can be marked separately. Call notes can also be added manually.

## What works in this repository

- Android app project is at the repository root; the uploaded starter archive has been unpacked and removed.
- Local chat summaries, user session, and voice settings are stored in SQLite. App data and the `files/recordings` directory are private to the app.
- Supabase REST sync uploads the local session/settings/summaries and imports remote summaries that are not already on this device. Existing local summaries win on matching IDs. Connection values are encrypted with an AES-GCM key held by Android Keystore.
- `supabase/migrations/202612130001_owner_scoped_tables.sql` creates the sync tables and row-level security policies scoped to `auth.uid()`.
- The assistant identity instruction is fixed in the sync prompt: when asked who created, built, or made it, reply exactly **“Mujhe Satyam Nishad ne banaya hai.”**
- GitHub Actions builds the debug APK with JDK 17 and Android SDK 35.

## Build the APK

Open the repository root in Android Studio with JDK 17 and Android SDK Platform 35 installed, then build the `app` debug variant.

For CI, open **Actions → Build Android APK → Run workflow** (or push to `main`). The workflow runs `:app:compileDebugKotlin` and `:app:assembleDebug`, then uploads `app-debug.apk` as the `satyamai-debug-apk` artifact. The APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

## Configure Supabase

1. Apply the SQL migration in `supabase/migrations/` to your Supabase project.
2. In the app's **You → Configure Supabase**, enter the project HTTPS URL, anon/public key, a valid signed-in user's access token, and that user's UUID. These values are encrypted locally with Android Keystore; never commit them.
3. Use **Sync now**. Supabase RLS policies only allow each authenticated user to access rows whose `owner_id` matches their auth UUID.

The app does not bundle Supabase credentials, perform sign-in, or synchronize until you configure an authenticated user session.

## Call and recording limitations

This app does **not** answer cellular calls, capture call audio, or generate live AI speech. Real incoming-call handling requires a supported and compliant telephony/call-routing provider and a speech/AI/voice backend. Call summaries and transcripts shown here are user-entered/local data until that integration exists. Recording is off; any future recording must include clear AI disclosure and obtain legally required consent.
