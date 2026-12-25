# Hangout — Closed Testing Release Kit (`version 9.0`)

Use this checklist and copy-paste templates to move **Hangout (`com.aistudio.hangout.vkpzmx`)** from **Draft** through **Closed testing** and unlock **Production access**.

---

## 1. Pre-Upload Checklist

- [ ] **Push latest changes to GitHub** so `docs/` is live, then verify both URLs open in a browser:
  - Privacy Policy: `https://nabeelmanzoor-tec.github.io/Hangout/privacy-policy.html`
  - Delete Account: `https://nabeelmanzoor-tec.github.io/Hangout/delete-account.html`
- [ ] **Export your signed AAB** from AI Studio's **Settings / Export / Publish** menu (`com.aistudio.hangout.vkpzmx`, `versionCode 9`, `versionName 9.0`).
- [ ] **Add Play App Signing SHA keys to Firebase** (prevents Google Sign-In errors on Play Store installs):
  1. Play Console → **Protected with Play / App integrity → App signing**
  2. Copy the **App signing key certificate** `SHA-1` and `SHA-256`.
  3. Firebase Console (`gen-lang-client-0468598937`) → **Project settings → Your apps → Hangout (`com.aistudio.hangout.vkpzmx`)** → add both fingerprints.
- [ ] **Finish Default store listing** using `play-store/app-icon-512x512.png`, `play-store/feature-graphic-1024x500.png`, 4+ real phone screenshots, and the copy from `play-store/store-listing.md`.
- [ ] **Complete App content declarations** (Privacy Policy URL, Data Safety + Delete Account URL, App Access below, Content Rating, Target Audience 13+, Ads = No).

---

## 2. Play Console App Access Instructions (copy & paste)

Use this under **Policy and programs → App content → App access → All or some functionality is restricted**:

```text
Hangout offers a free Guest Mode with no login required, plus full cloud features via Google Sign-In or linked email & password. To review immediately without signing in, tap "Continue as Guest" on the welcome screen to explore local events, maps, groups, calendar, chats, and profile settings. Full multi-user syncing and messaging require signing in with a Google account or an email & password linked inside Profile.
```

---

## 3. Release Notes (`version 9.0`, under 500 characters)

Copy and paste into **Closed testing → Create new release → Release notes**:

```text
<en-US>
First closed testing release of Hangout (v9.0):
- Discover local events in list or interactive map view with distance details.
- Join or start groups with organizer edit, reschedule, role transfer, and delete tools.
- RSVP to events, see the participant list, and chat in event group or direct messages.
- Sign in with Google, link an email & password in Profile, or preview in Guest Mode.
- Direct Privacy Policy and Account Deletion links in Profile.
</en-US>
```

---

## 4. Closed Testing Setup Steps in Play Console

1. Open **Test and release → Testing → Closed testing → Manage track** (on **Alpha** or your new track).
2. **Countries / regions:** Select the countries where your testers live → **Save**.
3. **Testers:** Create an email list with **15–20 real Gmail addresses** (having extra testers keeps you safely above the 12-tester minimum if anyone leaves) → **Save** → check the box to attach the list to your track.
4. **Create new release:** Upload your signed `.aab` (`versionCode 9`), paste the release notes above, click **Next → Save → Preview and confirm**.
5. Open **Publishing overview** and click **Send changes for review**.
6. Wait for Google to approve the release (the temporary `(unreviewed)` label clears automatically once approved).

---

## 5. Tester Invite Message (WhatsApp / Email)

Replace `[PASTE_PLAY_OPT_IN_LINK]` with the **Join on the web** link from your Closed testing track after Google approves the release:

```text
Hi! I'm testing my new Android app Hangout (for discovering local events, joining groups, and chatting with people going). Could you please help test it for 14 days?

1. Open this link with your Google account:
[PASTE_PLAY_OPT_IN_LINK]

2. Tap "Become a tester"
3. Download Hangout from Google Play
4. Open it, try exploring events/groups (Guest Mode or Google Sign-In), and keep it installed for 14 days.

If you spot any bugs or have ideas, reply directly or email nabeeljuttm424@gmail.com. Thanks so much!
```

---

## 6. Day-14 Production Access Checklist

- [ ] Confirm Dashboard shows **12+ testers opted-in** for **14 consecutive days**.
- [ ] Keep at least one short feedback thread (WhatsApp/email/Google Form) showing real tester feedback and any fixes you made.
- [ ] Prepare concise answers for Play Console's **Apply for production** questions:
  - How you recruited testers (friends, family, community groups).
  - What features testers tried (event discovery, map view, RSVPs, groups, organizer tools, chats).
  - Any bugs fixed or improvements made during the 14 days.
- [ ] Click **Apply for production** on your Dashboard once eligible.
