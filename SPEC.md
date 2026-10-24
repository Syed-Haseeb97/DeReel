# Unplug — Product & Technical Specification

## Product goal

Unplug is an Android-first digital-wellbeing app intended to help users reduce compulsive social-media browsing while retaining access to the limited social functionality they deliberately choose to keep. The initial project direction is a clean native Android foundation; this document describes the intended product direction and the next implementation milestones, not features already shipped.

## Current status

- Native Android application using Kotlin and Jetpack Compose.
- Application ID / namespace on the native rebuild branch: `com.haseeb.unplug`.
- The current native screen is a placeholder.
- Firebase project `unplug-haseeb-20261024` exists, with Google and Email/Password providers enabled and Firestore provisioned. Firebase SDK integration, media upload, and production user flows are not implemented yet.
- CI run #72 produced a debug APK; real-device installation and launch must be verified separately.

## Initial product requirements

### Identity and access
- Support email/password authentication.
- Support Google sign-in.
- Use Firebase Authentication for identity.
- Keep authentication errors understandable and provide loading, success, and retry states.
- Never store passwords directly in application data.

### Data
- Use Cloud Firestore for user-owned application data.
- Start with a minimal user profile and preferences model; add collections only when a concrete feature needs them.
- Enforce access with Firestore Security Rules so signed-in users can access only their own private records unless a future feature explicitly requires shared access.
- Do not rely on client-side checks as the security boundary.

### Media
- Cloudinary is selected for user-uploaded images.
- Cloudinary cloud name: `niysidnj`.
- Unsigned upload preset: `unplug_unsigned`, fixed folder `unplug`, allowed formats `jpg`, `png`, and `webp`.
- The requested 5 MB limit cannot be enforced by an upload preset. A client-side size check can be bypassed; enforce it on a trusted server if this becomes a production requirement.
- Keep Firebase Storage disabled while the Firebase project remains on the Spark plan.
- Do not upload private media without clear user intent and an appropriate access policy.

### Privacy and safety
- Collect the minimum data needed for the feature being built.
- Do not commit service-account credentials, private keys, signing keystores, passwords, or local machine configuration.
- Treat `google-services.json` as app configuration rather than a server credential; still review repository visibility and Firebase API restrictions before committing it.
- Use production-mode Firestore rules and test both authorized and unauthorized access before release.
- Configure a release signing key locally or in a protected CI secret store. Never commit the keystore or its passwords.

## Firebase environment

- Android application ID: `com.haseeb.unplug`
- Intended Firestore region: `asia-south1` (Mumbai)
- Authentication providers: Google and Email/Password
- Firebase Storage: disabled; the project remains on the Spark plan.
- Image uploads: use Cloudinary; configure credentials and upload security before implementation.
- Add SHA-1 fingerprints for every signing certificate used for Google sign-in, starting with the local debug key.
- Re-download `google-services.json` after enabling Google sign-in so it contains the current OAuth client configuration.

## Implementation sequence

1. Confirm the native rebuild branch and package ID are the intended base for development.
2. Create the Firebase project and register the Android app with the exact ID above.
3. Add the local debug SHA-1 and enable Google and Email/Password providers.
4. Firestore is provisioned in production mode in `asia-south1` with closed default rules; define and verify restrictive collection rules before using real user data.
5. Use Cloudinary for image uploads; keep Firebase Storage disabled unless the project owner later approves billing setup.
6. Place the downloaded configuration at `app/google-services.json` in the local native project and configure the Google Services Gradle plugin and Firebase SDK dependencies as required.
7. Implement and test authentication states.
8. Define the minimum Firestore schema and security rules, then test user isolation.
9. Add Cloudinary image upload after the unsigned preset is configured; apply a client-side 5 MB check and document that it is not an abuse-resistant server limit.
10. Build, install, and verify the app on a physical Android device; record any launch or runtime failures.
11. Set up release signing and CI secrets without committing private signing material.

## Acceptance criteria for Firebase integration

- The app builds with the correct Firebase Android configuration.
- Email/password sign-up, sign-in, and sign-out work.
- Google sign-in works on a physical device with the relevant SHA-1 registered.
- Firestore is created in the selected region and unauthorized reads/writes are denied by rules.
- Image upload is either verified against the selected provider or explicitly deferred.
- No signing secrets, service-account keys, or passwords are present in Git history.
- The app launches on a physical Android device and the tested flows are documented.

## Out of scope for the initial setup

- Production release publication.
- Broad analytics or tracking by default.
- Complex social features before the native foundation, authentication, and access controls are verified.
- Any claim that Firebase is fully integrated before the build and physical-device checks pass.
