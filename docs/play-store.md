# Publishing on Google Play

Checked in December 2026. Read the current pages in Play Console before acting; rules change.

## Decide first

1. **Application id.** It is `com.abusaeed.rytmo` and can never change after the first upload.
   Changing it now means a new install: save a backup file first.
2. **Account type.** A personal account created after 13 November 2023 must run a closed test with
   at least 12 testers, opted in for 14 days in a row, before it can ask for production access.
   An organisation account is different but needs a D-U-N-S number.

## What the developer has to do

- [ ] Open a Play Console developer account and verify identity.
- [ ] Fill in the contact address in `privacy-policy.md` and put it at a public web address.
- [ ] Find 12 or more testers with Android phones.
- [ ] Make an upload key and keep it outside this repository, with a copy somewhere safe.

## What has to change in the build

- [ ] Release build as an App Bundle (`.aab`), signed with the upload key. Today's APK is a debug
      build.
- [ ] A new Google sign-in client for the signing key Play uses.
- [ ] The same privacy policy behind the Health Connect "privacy policy" link.

## Declarations in Play Console

- [ ] Data safety form (use the privacy policy as the source).
- [ ] Health apps declaration, with a reason for every Health Connect type the app asks for.
- [ ] Background location: a reason and a short video of the trip recording screen and its consent.
- [ ] Foreground service (location): what it does and why.
- [ ] Usage access: screen time shown to the person, kept on the phone.
- [ ] Content rating and target audience (not for children).

## Store listing

- [ ] Name, short and full description in English and Bangla. No claims about diagnosing,
      treating or preventing disease.
- [ ] Icon 512×512, feature graphic 1024×500, at least four screenshots without real health data.

Sources:
- https://support.google.com/googleplay/android-developer/answer/14151465
- https://support.google.com/googleplay/android-developer/answer/16555673
- https://developer.android.com/health-and-fitness/guides/health-connect/publish/declare-access
