# Recents glass redesign verification

Run the host-only routing test with Kotlin CLI and Java:

```sh
tests/recents-glass/run.sh
```

The test checks that every visible page remains reachable through the dock or overflow menu,
hidden-page preferences still work, and Search opens a searchable page without navigating to
a hidden one. It does not compile Compose UI or execute Telecom actions.

Device/ROM validation checklist:
- Build Dialer in the normal Lunaris Android 16.2 / Soong build tree.
- Compare light and dark mode with the supplied Calls redesign: header, four filters, grouped
  flat rows, avatar, time and separate search; check large text, long translations and RTL.
- Scroll with a large call history and toggle navigation blur and liquid lens options; check
  no rendering defects and verify the compact and hidden-navigation preferences.
- Verify all four primary filters, available VoIP/recorded/SIM overflow filters, active
  overflow filter reset, no results, search and keyboard dismissal.
- Tap a row to expand, long-press for actions, use call button and long-press for SIM picker,
  verify details, recording playback, reminders and VoIP actions; test swipe and bulk deletion
  against disposable test entries only.
- Switch between Recents, Contacts, Speed dial, Favorites and Voicemail; open and dismiss
  Keypad, Search and Settings.
