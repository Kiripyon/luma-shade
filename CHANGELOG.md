# Changelog

All notable changes to Luma Shade are documented here. Entries before 1.0.0 come from the project Luma Shade started from and are kept for reference.
Releases follow [Semantic Versioning](https://semver.org/).

---

## [1.3.8-beta.6] — 2027-01-02

### Fixed
- A phone held sideways now shows one centred column, not notifications on the left half.

## [1.3.8-beta.5] — 2027-01-02

### Added
- Long-press Wi-Fi to pick a network, including entering a password, without leaving the shade (needs Shizuku).
- Long-press Bluetooth to connect or disconnect paired devices (needs Shizuku).

## [1.3.8-beta.4] — 2027-01-02

### Fixed
- The torch now turns on at full brightness unless you pick a lower level on its slider.

## [1.3.8-beta.3] — 2027-01-02

### Fixed
- Games: the top of the screen can be tapped again (needs the accessibility service). Swipe from the very top edge to open the shade while in a game.

## [1.3.8-beta.2] — 2027-01-01

### Fixed
- Notifications that draw their own layout (Uber) no longer show as empty cards.
- No call pop-up once you're on a call, and the call pill appears only after you leave the call screen.
- Material: Circle tiles keep their names inside the circle.
- No strip of wallpaper above the shade.

## [1.3.8-beta.1] — 2027-01-01

### Fixed
- Navigation buttons stay visible and working over Android Settings and afterwards.
- Nothing: the clock is readable and no longer cut off.
- Card outline "None" now works in every style.
- Beta users are now offered the finished release.

## [1.3.7] — 2027-01-01

Everything from the 1.3.7 betas.

### Added
- Dark Glass style.
- Wi-Fi generation icon, White accent, 6 tiles per row, and an optional Location permission for the Wi-Fi name.
- A switch to stop apps being moved to Silent automatically, and a snooze confirmation.

### Changed
- Until you pick your own, One UI uses round white tiles, 6 across when closed and 4 when opened.

### Fixed
- The shade now shows over Android Settings and permission screens (needs the accessibility service).
- Glass and Dark Glass scrolling and Back.
- Notification times, call pop-ups, Android 17 timers and the long-press panel.
- Many theme, layout and readability fixes.

## [1.3.7-beta.20] — 2027-01-01

### Fixed
- The snooze confirmation now shows inside the shade instead of behind it.

## [1.3.7-beta.19] — 2027-01-01

### Fixed
- One UI: Wi-Fi, Bluetooth, Screen cast and Modes icons follow the tile shape; Screen cast and Modes no longer look switched on.
- Card outline "None" now removes One UI's outlines.
- Nothing: the clock is no longer clipped and the brightness icon is visible.
- Cyberpunk: the card time stays on one line.
- Airplane mode no longer sits alone on a full-width row.

### Added
- A short confirmation when you snooze a notification.

## [1.3.7-beta.18] — 2027-01-01

### Fixed
- The shade no longer covers the navigation buttons over Android Settings or afterwards.
- Glass and Dark Glass: swiping up scrolls to notifications without closing the shade.
- Glass previews in Look & feel; readable icons with the White accent.
- Long Wi-Fi and Bluetooth names shrink to fit; Wi-Fi speed no longer cut off.
- Android's own fixed notices are no longer listed in History.
- Readable button and selected-option text in Settings; small spacing fixes.

## [1.3.7-beta.17] — 2027-01-01

### Added
- White accent and 6 tiles per row.

### Changed
- Until you pick your own, One UI uses round white tiles, 6 across when closed and 4 when opened.

## [1.3.7-beta.16] — 2027-01-01

### Fixed
- One UI: Tile shape, Tile columns and the Galaxy Blue accent now apply.
- Tile names shrink to fit before being cut off; Cyberpunk drops the ON/OFF line so names get two lines.
- Wi-Fi panel shows the network name.
- Glass and Dark Glass previews match the real shade.

### Added
- Optional Location permission in Settings, only for the Wi-Fi name.

## [1.3.7-beta.15] — 2027-01-01

### Fixed
- Glass and Dark Glass scrolling and Back, snoozed cards returning, One UI pins and times, History entries, brightness restore, layout fixes.

## [1.3.7-beta.14] — 2027-01-01

### Added
- A switch to stop apps being moved to Silent automatically.

### Fixed
- Undo stays for 6 seconds.
- Long-press menu no longer lists notification settings twice.
- Link to Windows has a computer icon instead of a microphone.
- Dark Glass volume icon stays visible at low levels.
- What's New shows notes for this version.

## [1.3.7-beta.13] — 2027-01-01

### Fixed
- Beta.12 couldn't detect that Android Settings was open, so the shade still didn't show there.

## [1.3.7-beta.12] — 2027-01-01

### Fixed
- The shade now shows over Android Settings and permission screens (needs the accessibility service).

## [1.3.7-beta.11] — 2027-01-01

### Fixed
- Android 17 Clock timers and stopwatches show their running time on cards, pop-ups and pills.

## [1.3.7-beta.10] — 2027-01-01

### Fixed
- One Back press now leaves tile editing.
- Material theme: text and icons on active tiles are readable with a chosen accent colour.
- The diagnostics recording timer stays correct after leaving the page.
- About shows the phone's real Android version.
- Pixel theme no longer shows a made-up temperature; the pill just says Weather.

## [1.3.7-beta.9] — 2026-12-30

### Fixed
- The long-press panel (Wi-Fi, Bluetooth and so on) is closed the next time the shade opens.
- Opening full settings from that panel closes the shade.

## [1.3.7-beta.8] — 2026-12-30

### Fixed
- A new message or media card no longer replaces the pop-up for a ringing call or alarm.

## [1.3.7-beta.7] — 2026-12-27

### Fixed
- Emails padded with blank or invisible characters no longer stretch their card when expanded.

## [1.3.7-beta.6] — 2026-12-27

### Fixed
- A notification card updated by a new message no longer keeps the old message's time.

## [1.3.7-beta.5] — 2026-12-26

### Changed
- The Wi-Fi generation is now shown as a small number on a Wi-Fi icon.

## [1.3.7-beta.4] — 2026-12-26

### Added
- The shade's top bar shows the Wi-Fi generation of the current connection (4, 5, 6, 6E or 7).

## [1.3.7-beta.3] — 2026-12-26

### Fixed
- Swipe-down stopped working in beta.2. The full-screen change from that build is removed, so
  taps along the top of games are blocked again until there is a better fix.

## [1.3.7-beta.2] — 2026-12-26

### Fixed
- Buttons along the top of games and other full-screen apps can be tapped again. While the status
  bar is hidden, Luma's swipe area shrinks to the very edge of the screen.

## [1.3.7-beta.1] — 2026-12-26

### Added
- Dark Glass style: smoky dark modules, rounded-square tiles, a media volume bar beside brightness
  (the torch moves to the small tiles), stronger blur, and a larger player on long-press.

## [1.3.6] — 2026-12-26

Stable release of the 1.3.6 betas; the details are in the beta entries below.

### Highlights
- App rules and keyword rules, quiet hours (with optional Do Not Disturb), notification digest, Now bar.
- Optional dismissed history, layout presets, copy text, Extra Dim strength.
- Pinned and snoozed notifications are remembered across restarts.
- Fixes for hanging call pop-ups, stuck swipes, tapped notifications staying and leftover group cards.

## [1.3.6-beta.21] — 2026-12-23

### Fixed
- Luma could crash while starting (betas 17 to 20), because of the quiet hours Do Not Disturb change.

## [1.3.6-beta.20] — 2026-12-23

### Changed
- Pinned and snoozed notifications are remembered when Luma restarts. Only their keys and snooze
  times are saved, not their text, and they are left out of device backups.
- Swiping away or opening a pinned notification that clears also removes its pin (Undo restores it).

## [1.3.6-beta.19] — 2026-12-23

### Fixed
- Tapping a notification now clears it when the app asks for that, as Android's own shade does.
- A swiped card could freeze part-way or stay put.
- Dismissed grouped notifications could come back as a leftover group card.
- Clear all no longer removes pinned notifications from the system.
- Undone and unsnoozed cards no longer vanish the next time the shade opens.
- Luma asks Android to reconnect its notification listener if it drops.

## [1.3.6-beta.18] — 2026-12-22

### Added
- **Keyword rules can be limited to one app.** In Settings → Notifications → Keyword rules, "Applies
  to" picks Any app or a single app; each rule in the list shows which.
- **Try it.** A box under your keyword rules: type a sample notification and it says which rule
  would catch it, and what that rule does. Pick an app first to test an app-specific rule.

### Changed
- README brought up to date with the 1.3 features.

## [1.3.6-beta.17] — 2026-12-22

### Fixed
- **A call's pop-up stayed after the call ended.** The pop-up for a call (or alarm) has no timeout,
  and nothing told it when Android removed the notification, so after you hung up, or a call was
  screened out, the card with its hang-up button stayed on screen. It now closes as soon as the
  call notification goes, and is skipped if the call is already over before it would appear.
- **Ghost notifications after a missed update.** Each time the shade opens, Luma now checks its
  list against the notifications Android actually has and drops any that have gone, in the shade
  and in the Now bar. These are not added to the dismissed history.

## [1.3.6-beta.16] — 2026-12-21

### Added
- **Copy text.** Long-press a notification → Copy text copies its title and body. A one-time code
  is marked sensitive so Android hides it in the clipboard preview.
- **Quiet hours can switch on Do Not Disturb.** An opt-in switch under Quiet hours sets priority-only
  Do Not Disturb for the same hours and turns it off again at the end. Luma only turns off what it
  turned on: Do Not Disturb that was already on, or that you change yourself, is left alone. Needs
  Do Not Disturb access, which the card links to.
- **Extra Dim strength.** Long-press the Extra Dim tile for a 0–100% slider next to the switch.
  Needs Shizuku, like the toggle.
- **Layout presets.** Settings → Appearance → Layout presets saves your theme, colours, tile shape,
  size and columns, density, backdrop, category bar, enabled tiles and grouping under a name (up
  to 10) and switches back to it later. Rules, pop-ups, quiet hours and permissions are not part
  of a preset.

## [1.3.6-beta.15] — 2026-12-21

### Added
- **Remember dismissed notifications (off by default).** Settings → Notifications keeps the history
  list after a restart for 1, 3 or 7 days. It is saved only in Luma's private storage, left out of
  backups, the settings export and diagnostics, and notifications containing a one-time code are
  never saved. Turning it off, or Clear history now, deletes it at once.

### Changed
- The dismissed history now holds up to 200 entries (was 60).

## [1.3.6-beta.14] — 2026-12-21

### Added
- **Keyword rules.** Settings → Notifications → Keyword rules: hide, silence or stop the pop-up of
  notifications whose title or text contains a word or phrase, in any capitalisation. Hide beats
  Silent beats No pop-ups. Calls, alarms and live items are never affected. Up to 50 rules; they
  are part of the settings backup.

### Changed
- **Device backups no longer restore Luma's settings.** The raw settings file also holds the
  on/off and setup-done flags, so restoring it onto a new phone would skip the setup guide before
  any permission was granted. Use Settings → Back up settings (JSON) to move your settings.

## [1.3.6-beta.13] — 2026-12-19

### Added
- **Now bar on the status bar.** While the shade is closed, a small black pill at the top shows
  the most important live item (call, screen recording, timer, then navigation) with a ticking
  time. Tap it to open the shade. On phones with a camera hole at the top centre it wraps around
  it. Hidden on the lock screen, while an app hides the status bar, and when nothing is live.
  Settings → Now bar & pop-ups → Show on the status bar (on by default).
- **Notification digest.** A new "Digest" choice in App rules: that app's notifications wait
  quietly (no pop-up, not in the shade) and all appear together at your digest times, 12 pm and
  6 pm by default, changeable at the top of App rules. Live items like timers are never held.

## [1.3.6-beta.12] — 2026-12-19

### Changed
- **Style is picked on the home screen only.** The style strip there already switches looks in
  one tap, so the same chips are no longer repeated in Look & feel.
- **Tidier settings pages.** The summary pill floating at the top right of each page (it repeated
  what the page shows) is gone. Background styles are chips that no longer get cut off
  ("Frost…", "Opaq…"), without the duplicate style and percentage tags; the "Window blur is on"
  note only appears when blur is off. "Run the setup guide again" moved to the bottom of About.

### Fixed
- **Blur coming and going between pull-downs.** It always worked while a diagnostics recording
  (or screen recording) was running. While recording, Luma asks Android to confirm each frame
  reaching the screen, which changes how frames are handed over. Luma now does the same whenever
  the shade is open with a blur style. Nothing extra is drawn, and it stops when the shade closes.

## [1.3.6-beta.11] — 2026-12-19

### Fixed
- **Blur only on the first pull-down.** Luma keeps one shade window and re-uses it; the blur was
  set on it while still hidden, and left in place when it hid, so Android could skip it on later
  openings. The blur is now cleared as the shade hides and set again after it's visible.

## [1.3.6-beta.10] — 2026-12-19

### Changed
- **Blurry with Block system shade on uses thick dark glass.** On some devices Android never
  draws the blur behind Blurry on screen in that mode (it appears in screenshots and recordings
  only), which left it see-through. It's now a thick dark glass that's easy to read on its own.
  Turn Block system shade off for real blur. Known limitation; Frosted and Liquid are unchanged.
- **Battery icon in the header** (One UI and Glass) next to the percentage: bars by level, a bolt
  while charging, red when low.
- The blur repaint while the shade is open is back to about 10 times a second (every frame
  didn't help and cost more battery).

## [1.3.6-beta.9] — 2026-12-19

### Fixed
- **Code-like headings in open groups** ("Messenger Orca 700 Other@…"). These were apps'
  internal channel IDs. One UI and Glass no longer show channel headings in open groups; the
  other themes skip them when an ID looks like a code.
- The count on an open group is now the same quiet grey pill as on a closed one, instead of a
  bright "2 new" chip.
- **Blurry style still see-through (try 3).** Screenshots and screen recordings make Android draw
  the blur, so they never show the problem; on screen it only appeared while the shade kept
  redrawing (a slow drag, the brightness slider). The open shade now redraws on every frame while
  a blur style is on (was 10 a second), and stops as soon as it closes. Uses more battery while
  the shade is open.

## [1.3.6-beta.8] — 2026-12-18

### Fixed
- **Blurry style still see-through.** On the affected Pixel the blur only drew at strength 75 or
  below (Transparent 39, Liquid 60 and Frosted 75 worked; Blurry asked for 100+). Blurry now uses
  70–80, and every style is capped at 80 so sharper screens don't hit the same limit. Blurry's
  dark glass is a little thicker again to keep it the easiest to read.

## [1.3.6-beta.7] — 2026-12-18

### Fixed
- **Blurry style showing no blur.** Its blur strength (120–160) was above what some devices
  draw (every style at 115 or less worked). It now uses 100–112 with a slightly thicker dark
  glass, so it stays the heaviest, easiest-to-read style.

## [1.3.6-beta.6] — 2026-12-18

### Added
- **Edge lighting** (Settings → Now bar & pop-ups): the screen's edges glow in the app's colour
  when a notification arrives, either with pop-ups or instead of them (calls still pop up).
  Follows quiet hours and app rules, skips silent notifications and doesn't run with the screen
  off. "Try it" shows it straight away. Off by default.
- **Next alarm in the header**: "⏰ 7:00 am" beside the date when an alarm is set (with the day
  if it's more than a day away). Tap it to open your alarms.

### Fixed
- **Blur disappearing once the shade settles** (seen with Block system shade on): Android only
  drew the blur on frames where the shade redrew, so it vanished when the panel sat still and
  came back for a moment on a slow drag, a new notification, or while screen recording. While
  the shade is open with a blur style, Luma now repaints about 10 times a second; it stops as
  soon as the shade closes.

## [1.3.6-beta.5] — 2026-12-18

### Added
- **Swipe to snooze.** A short swipe on a notification or group leaves it resting to one side
  with a Snooze button: 15 minutes, 1 hour, or this evening (tomorrow morning once it's late).
  Tap the card to slide it back. A longer swipe still dismisses.
- **Swipe to dismiss sensitivity** (Settings → Gestures): Gentle, Normal or Responsive.

### Changed
- **Harder to swipe away by accident.** Dismissing now needs a clear swipe (40% of the card on
  Normal, was 28%), and a quick flick only counts once the card has moved a fair way, so a
  slightly sideways scroll no longer throws a notification away. Responsive keeps the old feel.
- History search is always there (it used to appear only after three entries) and matches app
  names, not just package IDs.
- **Diagnostics moved to About**, next to Device info, instead of Motion. The home cards now read
  "Animations, speed" and "Updates, backup, diagnostics".

## [1.3.6-beta.4] — 2026-12-18

### Fixed
- **Discord status updates show who they're from.** Discord titles them with your own name and
  puts the friend in the conversation shortcut ("Berry updated their status"). Luma now reads
  that shortcut label, as Android's own shade does.

## [1.3.6-beta.3] — 2026-12-18

### Changed
- Starting a diagnostics recording re-reads the notifications already in the shade, so reports
  also cover ones that arrived earlier. Still no names or message text in reports.

## [1.3.6-beta.2] — 2026-12-18

### Fixed
- **Logos cut off.** Notification pictures that are logos on a see-through background (RAA,
  Excel) now fit inside a soft circle instead of being cropped, without a duplicate app badge.
  Contact photos are unchanged.
- **Discord status updates showing your name**, second try: Luma also checks the conversation
  title and the people attached to the notification. Diagnostics now record which of these hold
  a different name (never the names themselves).

### Changed
- The download card's Open button is a dark pill, matching History and Clear all.

## [1.3.6-beta.1] — 2026-12-18

### Added
- **App rules** (Settings → Notifications → App rules). For each app choose its alerts
  (Default, No pop-ups, Silent, Hidden) and grouping (Default, Together, Separate). Silent apps go
  to the Silent section even if they are chat apps; Hidden apps don't show in Luma. Live items in
  the Now bar (timers, calls) are never hidden. Rules are included in settings backups.
- **"Luma rules for this app"** in a notification's long-press menu jumps straight to that app.
- App rules lists apps that notified you in the last day first, with when they last did. Only app
  names and times are kept, on the phone, for a week.
- **Quiet hours** (Settings → Now bar & pop-ups): no pop-ups between two times, for example
  10 pm to 7 am. Calls and alarms still pop up, and notifications still arrive in the shade.

### Fixed
- **Your own name on a friend's update.** Some chat notifications (Discord status updates) carry
  your name as the title and the friend's only on the message. Luma now shows the sender's name
  and photo in that case.
- The Now bar description no longer mentions downloads.
- **Download complete card** (One UI and Glass): a file-type icon with the app's badge,
  "Download complete" as the title, the full file name and an Open button.

## [1.3.5] — 2026-12-18

Stable release of everything in 1.3.5-beta.1 to beta.6.

### Highlights
- **Now bar** for timers, calls, navigation, screen recordings and Live Updates; downloads keep
  their full card.
- **New home screen** with a live preview of your style, a setup note and a one-tap style strip.
- **Settings redesign**, a new "Now bar & pop-ups" page, and settings backup and restore.
- **Groups look like single notifications**, with sender photos (or the app icon) in open groups.
- **Earbuds battery card** with a gauge for left, case and right.
- **Calmer list:** headings only when needed, a quiet Clear all, and one-line silent notifications.

## [1.3.5-beta.6] — 2026-12-17

### Changed
- **Earbuds card polish.** A drawn earbuds icon on a blue gradient replaces the plain headphones,
  and status words like "Fully charged •" are dropped from the title, since the gauges show it.
- **Calmer notification list.** Section headings (Conversations, Notifications, Silent) only appear
  once there are more than four notifications, and their counts are plain grey numbers.
  Clear all is a dark pill like History instead of a bright white one.
- **Compact silent notifications.** In One UI and Glass, silent ones ("… is running") are a single
  line with a small icon; tap the arrow to see them in full.

## [1.3.5-beta.5] — 2026-12-17

### Fixed
- **Letters instead of icons in open groups.** Messages with no sender photo (ChatGPT, for example)
  now show the app's icon instead of a letter.

### Changed
- **Earbuds battery card.** Notifications like "Left 96% Case 85% Right 94%" (Pixel Buds and others)
  show a headphones icon and a coloured gauge for each part, in the One UI and Glass themes.

## [1.3.5-beta.4] — 2026-12-17

### Changed
- **New home screen.** A live preview of your shade style at the top with the on/off switch and
  Open shade, a short note of anything left to set up, a style strip to switch looks in one tap,
  and shorter names on the settings cards so none are cut off.
- **Grouped notifications look like single ones.** A collapsed group now shows the sender's photo
  with the app badge, the name and time, and the newest message, plus a small count. The stacked
  edge under the card is gone (it stays in the Nothing and Cyberpunk themes).
- **Photos in expanded groups.** Each message in an open group shows the sender's photo (or their
  initial) beside it, instead of a blank gap.

## [1.3.5-beta.3] — 2026-12-17

### Fixed
- **Downloads shrank to a small pill until they finished.** Downloads, uploads and other plain
  progress notifications now stay as full cards in the feed, with their progress bar and actions.
  The Now bar keeps timers, calls, navigation, screen recordings and Live Updates.
- **Blank icon on some Now bar pills.** The app icon now contrasts with the theme colour behind it.

## [1.3.5-beta.2] — 2026-12-16

### Fixed
- **Clock timers missing from the Now bar.** A running Clock timer is a quiet, ongoing
  notification, so with "Hide silent notifications" (or "Hide ongoing notifications") on it was
  filtered out before the Now bar saw it. Live items now always show. Clock apps' timers and
  stopwatches are also recognised by app, however the app labels them. Diagnostics reports record
  whether each notification was treated as live.

## [1.3.5-beta.1] — 2026-12-16

### Added
- **Now bar:** live things (a running timer or stopwatch, a call, navigation, a download or delivery,
  a screen recording, Android's Live Updates) show as slim pills above the notifications instead
  of full cards. Clocks tick in the pill. Tap a pill to open its full card with its buttons (Stop,
  Pause…); tap again to fold it away. Clocks only tick while the shade is open.
- **Back up and restore settings** (Settings → About): saves your theme, tiles, layout and
  notification rules to a file you choose, and loads one back. No notifications or personal data
  are included; on/off state, setup progress and diagnostics are never restored.

### Changed
- **Settings redesign.** Every page is simpler and more modern: short plain names in sentence case
  ("Tiles per row", "Block Android's pull-down") with one-line descriptions instead of paragraphs;
  quiet headings instead of blue ALL-CAPS labels, and no headings that just repeat the page name;
  rows separated by space instead of divider lines; one-word option buttons ("Short / Standard /
  Tall", "3 / 4 / 5"); clearer sorting choices ("By type", "By priority", "One list…").
- **Permissions page:** each permission has a coloured icon, a green tick when granted or an
  **Allow** button, and "Needed" / "Recommended" as a small word instead of a squeezed badge.
- **New "Now bar & pop-ups" page** (eight settings pages now): the Now bar switch, pop-ups and
  sign-in codes. Haptics moved to Motion & performance, "Hide status bar" to Look & feel, and the
  About page's device panel is now called "Device info".
- **Sections are labelled:** when there's more than one kind, notifications are split under
  **Conversations** (messages from people), **Notifications**, **Pinned** and **Silent** headings.

## [1.3.4] — 2026-12-16 (stable)

Everything from 1.3.4-beta.1 to beta.6, plus:

### Fixed
- **Media output opened Sound settings behind the switcher.** The "did the switcher appear?" check
  only looked at system-type windows; the switcher on a Pixel isn't one. It now notices any new
  window.

### Highlights of 1.3.4
- Screen recording with phone sound, microphone or both.
- Other apps' Quick Settings tiles (pressed via Shizuku).
- Side-by-side notifications and Quick Settings on unfolded / wide screens.
- Media output button opens Android's own "play on" switcher.
- One-tap smart replies in the shade and in pop-ups.
- Notifications grouped by app (Samsung-style, compact, with a switch to turn it off).
- Glass theme throughout (cards and header), settings pages restyled, first-run setup guide.

## [1.3.4-beta.6] — 2026-12-16

### Fixed
- **Expanded groups cut off the first letter of each line** (the rows still clipped to the big
  card corners). Rows now have a small inner margin and gentle corners, still lined up with the
  group header.

## [1.3.4-beta.5] — 2026-12-16

### Changed
- **Expanded groups are cleaner (One UI / Glass):** each message is a plain row under the group
  header, lined up with its title, instead of an outlined card inside the card with the app's icon
  repeated and divider lines between everything. Swipe, tap, expand and reply work as before.

## [1.3.4-beta.4] — 2026-12-16

### Changed
- **Compact grouped notifications:** a collapsed group is now about the size of a single card. The
  newest message's title sits in the top row next to the app icon and the "N new" label (no extra
  app-name line), its message gets one line, and the next message shows as one preview line. No
  "+N more" line, since the label already says how many.

## [1.3.4-beta.3] — 2026-12-16

### Fixed
- **Grouped notifications look tidier:** the count label ("2 new") uses the accent colour with
  dark text so it's readable; the stacked cards below show as slim slivers in the card's own
  colour instead of a dark bar; and the next couple of messages show as one-line previews
  ("Name  message") instead of only "+1 more".
- **Media output opened Sound settings instead of the switcher.** Luma now tries each way Android
  versions accept to open System UI's output switcher (the newer "show output switcher" action and
  the original one, sent directly and through Shizuku), checks that the switcher actually appeared,
  and only falls back to Settings if none did. It also works from buttons that didn't know which
  app was playing. Each attempt is recorded in diagnostics.

## [1.3.4-beta.2] — 2026-12-16

### Added
- **App tiles:** the tile editor lists Quick Settings tiles from your other apps (smart home, VPN,
  timers, garage doors…). With Shizuku, tapping one presses it exactly like Android's own Quick
  Settings would (Luma adds it there behind the scenes first if needed); without Shizuku it opens
  the app. Luma can't read these tiles' on/off state, so they don't light up.
- **Unfolded / tablet layout:** on screens 600 dp and wider, notifications and Quick Settings show
  side by side instead of one at a time (both panel modes).
- **Media output:** the player's output chip (and a new speaker button on the Glass player) opens
  Android's own "play on" switcher for the app that's playing, via Shizuku; without it, the
  previous Settings fallbacks.
- **Smart replies:** message pop-ups (without expanding) and expanded notifications in the shade
  show one-tap replies: the app's own suggestions plus Android's suggested replies. Tapping one
  sends it straight away.
- **Group Notifications by App** switch (Settings → Notifications), on by default.

### Changed
- Settings code split into smaller files (home, setup guide, shared components). No visible change.

## [1.3.4-beta.1] — 2026-12-16

### Added
- **Phone sound in screen recordings.** "Record with Audio" now offers **Phone** (sound from
  apps: music, videos, games), **Mic**, or **Both** mixed together; your last choice is
  remembered. Uses Android's playback capture: some apps don't allow it, and calls are never
  recorded. The recorder was rebuilt on Android's video/audio encoders to make this possible.
- **Setup guide** on first launch: notification access, display over other apps, the
  status-bar swipe (with the "Allow restricted settings" tip and an App info shortcut),
  brightness/rotation and Shizuku, as numbered steps that tick off. Existing installs that
  already have the essentials skip it; reopen it from Settings → About.

### Changed
- **Glass theme all the way through:** notification cards and grouped cards use the same
  frosted glass with a bright rim as the Control Center; the header clock is bolder and its
  buttons sit in small glass circles.
- **Notifications group by app** (Samsung-style): several notifications from one app stack into
  one card, even when the app doesn't tag them as a group. Ongoing items (calls, timers,
  navigation, Live Updates) stay separate.
- **Settings pages match the settings home:** the same raised cards without outlines, and each
  page's header shows its category's coloured icon.

## [1.3.3] — 2026-12-15 (stable)

Everything from 1.3.3-beta.1 to beta.10. Highlights:

- **Screen Record tile works on every phone:** Luma records itself, with "Record with Audio" /
  "Record without Audio", a Stop notification, and optional **Show Taps While Recording** (Shizuku).
- **Camera access / Mic access tiles** switch directly with Shizuku; **Sync tile** toggles auto-sync.
- **Swipe away** silenced and non-dismissable notifications.
- **Media:** YouTube (and similar apps) show the video name instead of "Unknown Title".
- **Glass theme:** crisper (bright rims, round buttons, capsule brightness), and it now applies in
  Separate panel mode too.
- **Backdrop:** the chosen style sticks when you move the transparency slider; several blur fixes,
  and a "Window blur" section in diagnostics reports.
- **Back** closes the shade after a status-bar swipe (without Shizuku the first press can be
  swallowed by Android's own pull-down; see below).

### Known limitations
- **Blur with Block system shade on (some Pixels):** the backdrop blur may only appear once the open
  panel is touched. With Block system shade off it works as expected.
- **Without Shizuku:** if Android grabs the status-bar swipe, the first Back press may do nothing.

## [1.3.3-beta.10] — 2026-12-15

### Fixed
- **Backdrop blur with Block system shade on.** Diagnostics from a Pixel 11 Pro Fold showed blur
  enabled and set at full strength while the screen stayed sharp: after Android grabbed the
  status-bar swipe, its blocked pull-down stayed half-alive on top of Luma, which stopped the blur
  being drawn (and took the first Back press) until the panel was touched. Once Luma has settled
  open, it now lifts the block for a moment, closes Android's pull-down properly, and puts the
  block straight back.

## [1.3.3-beta.9] — 2026-12-15

### Fixed
- **Media title for YouTube (and similar apps).** When an app leaves the standard title empty,
  Luma now falls back to its display title, its session description, and finally its own media
  notification, instead of showing "Unknown Title". Same for the artist/channel line.

### Added
- **Diagnostics report: "Window blur" section.** Shows the backdrop style, whether Luma and
  Android think window blur is on, Battery Saver, heat level and (with Shizuku) Android's blur
  developer setting, so a report can say exactly why the backdrop isn't blurred.

## [1.3.3-beta.8] — 2026-12-14

### Changed
- **Glass theme is crisper.** Every glass piece now has a thin bright rim (strongest at the
  top-left) instead of a faint outline; single switches are round buttons and the brightness
  slider a full capsule with a clean white fill; the blurry colour blobs behind the modules and
  the album-colour smear on the media player are gone (colour now comes from the real blurred
  background); titles are bolder and secondary text brighter.

### Fixed
- **Backdrop blur with Block system shade on (found it!).** When Android grabs the status-bar swipe,
  part of its own pull-down stayed on top of Luma, because Luma skipped closing it while the
  system shade was "blocked". On a Pixel that stopped the blur being drawn until the panel was
  touched. Luma now closes Android's pull-down after every takeover (a few quick tries when it's
  blocked).

## [1.3.3-beta.7] — 2026-12-14

### Fixed
- **Backdrop blur, take three.** Android can switch window blur off and on at runtime, and Luma
  only checked once, when the shade opened. If blur was briefly off at that moment the shade
  stayed sharp until the panel was nudged. Luma now follows Android's blur on/off listener and
  updates the shade (and its panel transparency) the moment blur is available.

## [1.3.3-beta.6] — 2026-12-14

### Fixed
- **Backdrop blur shows as soon as the shade is open.** The blur was set while the shade's window
  was still appearing, and Android didn't apply it: the shade stayed sharp until the panel was
  nudged, so every style except Opaque looked the same. Luma now re-applies the blur each time
  the shade settles open.

## [1.3.3-beta.5] — 2026-12-14

### Changed
- **Camera access and Mic access tiles** switch directly with Shizuku (lit = access allowed, like
  Android's own tiles). If the phone doesn't allow it, or without Shizuku, they open privacy
  settings as before.

### Fixed
- **Sync tile** now turns account auto-sync on and off. It was missing Android's sync
  permissions (normal ones, granted at install), so it always opened Settings instead.

## [1.3.3-beta.4] — 2026-12-14

### Added
- **Screen Record tile works on every phone.** Luma now records the screen itself (Android's own
  recorder can only be started from its own Quick Settings). Tap the tile and choose
  **Record with Audio** (microphone) or **Record without Audio**; Android then asks for consent as
  usual. A notification with a Stop button shows while recording, and tapping the tile again stops
  it. Videos are saved to Movies/Luma Shade.
- **Show Taps While Recording** (Settings → Quick Settings, needs Shizuku): shows a dot wherever you
  touch during a recording, then puts Android's setting back.
- New permissions, used only by the recorder: microphone (asked the first time you pick
  "Record with Audio") and the screen-capture / microphone foreground-service types.

### Fixed
- **Backdrop blur shows when the shade is open.** The blur strength was updated but Android only
  applies it with the next drawn frame, and a settled shade doesn't redraw, so the blur only
  appeared while dragging it closed or when a notification arrived. Luma now redraws once after
  each blur change.

## [1.3.3-beta.3] — 2026-12-14

### Fixed
- **Backdrop style sticks:** moving the transparency slider no longer switches the chosen
  style (Frosted, Liquid, Blurry…) to whichever one matched the new value.
- **Glass theme in Separate panel mode:** the Quick Settings page now uses the Glass Control
  Center too (it only applied in Together mode, so it looked as if the setting hadn't stuck).
- **Back handling** checks which window really has focus, and diagnostics now record Back presses.

### Known limitation
- **Without Shizuku** (or with Block system shade off), if Android's own pull-down grabs the
  status-bar swipe, it can keep input focus after Luma closes it, so the first Back press may do
  nothing and a second one closes the shade. With Shizuku and Block system shade on this doesn't happen.

## [1.3.3-beta.2] — 2026-12-14

### Fixed
- **Without Shizuku (or with "Block system shade" off), a swipe from the top opened Luma and
  then immediately closed it again:** Android's own pull-down came down on top and took focus,
  which Luma treated as "the user left". Focus loss right after a status-bar swipe is now
  ignored, and Android's pull-down is closed via the accessibility service when Shizuku isn't
  available. Found by the emulator test, now that it can run the accessibility service.

### CI
- Benchmarks run again: one test at a time with trace cleanup and a larger emulator disk (the
  traces filled the emulator's storage and took it offline). The status-bar swipe test keeps
  accessibility services running (UiAutomation was suppressing them).

## [1.3.3-beta.1] — 2026-12-14

### Added
- **Swipe away any notification.** Non-dismissable ones (foreground services, "displaying
  over other apps") are hidden in Luma — including their updates — until the app removes
  them. Hiding them doesn't count towards auto-quieting.

### Fixed
- **Battery:** the Wi-Fi name lookup (a Shizuku process) ran on every tile refresh, including
  every volume change. It now runs only when the Wi-Fi connection changes, or every 30 s at most.

## [1.3.2] — 2026-12-14

Stable release of 1.3.2-beta.17: finger-following Quick Settings, Samsung-style notification
cards, Glass theme, new settings layout, Hide Silent / Show One-Time Codes / Hide Status Bar
options, Live Updates, opening an app closes the shade, pop-up and alarm fixes, media colour fix.

## [1.3.2-beta.17] — 2026-12-14

### Added
- **Show One-Time Codes** (Settings → Notifications, Android 15+, off by default). Android
  hides 2FA codes from notification-access apps to prevent code theft; with this on, Luma is
  allowed to receive them (RECEIVE_SENSITIVE_NOTIFICATIONS app-op via Shizuku) and shows the
  message with its Copy code button. Codes stay on the phone and never appear in diagnostics.
- **Copy code on pop-ups:** a code in a new message can be copied straight from the pop-up.

### Changed
- Copied codes are marked sensitive, so keyboard/clipboard previews hide them.

## [1.3.2-beta.16] — 2026-12-14

### Fixed
- **Shade couldn't be opened while an alarm pop-up was showing.** The status-bar strip was
  switched off under any pop-up — and alarm pop-ups stay until handled. The strip now just
  shrinks to the status bar while a pop-up shows, so both the pop-up and the swipe work.
- **Pop-ups move into the shade when it opens** instead of staying on top of it.

## [1.3.2-beta.15] — 2026-12-13

### Fixed
- **Section headers ("Silent 2", "Pinned") readable:** the count badge was light text on a
  light pill; it now uses the same colours as Clear all, and the header lines up with the
  notification count row instead of touching the screen edge.

## [1.3.2-beta.14] — 2026-12-13

### Fixed
- **Media player lost its play button and progress colour** with black-and-white album art:
  the colour fallback used a mangled value (often transparent). It now falls back to white.
- **Music players no longer also appear as a notification** in the list (the player card
  shows them, as on Android) — they used to be hidden only when "Hide Sticky" was on.

## [1.3.2-beta.13] — 2026-12-13

### Fixed
- **Press-and-hold on a notification no longer breaks the shade.** The menu took focus, which
  closed the shade underneath a still-open, invisible menu. Menus no longer take focus and
  close whenever the shade closes.
- **Apps were being silenced without asking.** Luma's adaptive sorting quieted an app after
  ~4 quick swipe-aways (e.g. a few promos). It now needs sustained evidence, never applies to
  Live Updates (order/ride tracking) or urgent alerts, and those are never filed as Silent.
- **"Quieted Automatically" list** in Settings → Notifications shows apps Luma quieted, each
  with a Restore button.

## [1.3.2-beta.12] — 2026-12-13

### Added
- **Hide Status Bar When Open** (Settings → Notifications, on by default): the clock and
  status/notification icons at the top of the screen are cleared while the shade is pulled
  down and come back when it closes (via Shizuku; the system-shade block is kept).

## [1.3.2-beta.11] — 2026-12-13

### Changed
- **Backdrop styles look different even without blur:** Frosted has a milky light tint,
  Blurry a deep dark one, Liquid Glass an accent-tinted body with a stronger sheen.
- **Settings shows whether window blur is on.** Android turns window blur off for all apps
  in Battery Saver (and with Reduce transparency); the Look & feel page now says so.

## [1.3.2-beta.10] — 2026-12-13

### Fixed
- **Backdrop styles now look different.** The panel was ~78% solid grey for every style, so
  the window blur barely showed. Blurry, Liquid Glass, Frosted and Transparent now let
  progressively different amounts of the blur through (Opaque stays solid); if Android has
  window blur off (e.g. Battery Saver), the panel stays readable.
- **Screen cast / Modes cards no longer cut off** at the bottom of full Quick Settings, and
  are slightly smaller.

### Changed
- **Torch tile uses a torch icon** (on and off versions) instead of a lightning bolt.

## [1.3.2-beta.9] — 2026-12-13

### Changed
- **Glass is more colourful:** every switch lights up in its own colour when on (Wi-Fi/BT
  blue, data/hotspot green, airplane orange, Do Not Disturb indigo, Battery Saver yellow,
  recording red…), the media module takes its colour from the album art, the Do Not Disturb
  pill turns indigo when on, and a soft blue/pink/purple colour wash sits behind the modules.

## [1.3.2-beta.8] — 2026-12-13

### Added
- **Hide Silent Notifications** (Settings → Notifications): hides the Silent section's
  notifications from the shade. Off by default.

### Changed
- Silent notifications no longer pop up (as on Android), unless they're a Live Update.

## [1.3.2-beta.7] — 2026-12-13

### Changed
- **Live Updates pop up.** Android 16 order-tracking / ride notifications ("promoted ongoing"
  or ProgressStyle) now pop up once when they first appear, instead of being skipped like
  other ongoing notifications.

### Diagnostics
- Each received notification records its type (template, ongoing/promoted, custom layout,
  has title/text) — never app names or content — to track down notifications that don't show.

## [1.3.2-beta.6] — 2026-12-13

### Changed
- **New settings layout.** The single long scroll is replaced by a compact home screen —
  Luma Shade wordmark with a running/off status and the master switch, an "Open shade"
  button beside a permissions status pill, and a two-column grid of category cards (Look &
  feel, Quick tiles, Notifications, Gestures, Motion & performance, Permissions & access,
  About & updates) each showing its current setting. Each card opens its own page; back
  returns to the grid. All existing settings are kept.

## [1.3.2-beta.5] — 2026-12-13

### Added
- **Glass theme** (Settings → shade style → Glass): a Control Center-style layout with
  frosted rounded modules — a connectivity square (Airplane, Mobile Data, Wi-Fi, Bluetooth
  bubbles in their own colours), a square media player, rotation and cast squares, a wide
  Do Not Disturb pill, a tall finger-following brightness slider and a torch, then every
  other tile as rounded squares. Notifications below as frosted cards. Uses Android's icons.

## [1.3.2-beta.4] — 2026-12-13

### Fixed
- **Opening an app closes the shade.** Any other app coming to the front (from a pop-up, a
  notification, an alarm…) now closes Luma Shade; before, only going home did.
- **Pop-ups can be tapped anywhere.** The invisible status-bar strip sat over the top of the
  pop-up; it now lets touches through while a pop-up is showing.
- **No phantom opening:** a touch on the status bar that Android cancels without the finger
  moving down (e.g. an app opening) no longer opens the shade.

## [1.3.2-beta.3] — 2026-12-13

### Changed
- **Notifications show more text, like Samsung's:** two lines in compact mode too (was one),
  more room for text beside the arrow, and expanding a notification shows the app's full long
  text (BigText / Inbox style) instead of only the short line.

## [1.3.2-beta.2] — 2026-12-13

### Added
- **Wi-Fi card shows the network name** instead of "Connected" (read via Shizuku — no
  location permission needed).
- **Full Quick Settings: Screen cast and Modes cards** (Smart View / Modes & Routines on
  Samsung), like One UI's big cards.
- **Delivery / rideshare notifications:** Android 16 Live Updates (segmented progress, e.g.
  Uber Eats order tracking) now show their progress bar, and notifications that only provide
  their own custom layout are shown with that layout instead of being blank or dropped.

## [1.3.2-beta.1] — 2026-12-13

### Changed
- **Quick Settings follows your finger.** The second pull reveals the full Quick Settings
  page in step with the finger (over the real height difference) while the notifications
  fade, then springs open or closed on release depending on position and speed. Same on the
  way up. Previously a 56 dp pull flipped it in one jump.
- **Notification cards line up** with the media card and tile panel (no longer edge to edge).
- **Samsung-style cards in compact mode too** (smaller icon, one line of text).

## [1.3.1] — 2026-12-13

Stable release of the 1.3.1 betas (beta.15): status-bar swipe, Samsung-style notifications
and pop-ups, wavy seek bar, all-tiles view, tile fixes, Wallet, timers, readable Clear all.

## [1.3.1-beta.15] — 2026-12-13

### Added
- **Open out every tile, One UI style.** In expanded Quick Settings, drag the tile panel (or
  its handle) down to see all tiles with their names, four per row; drag up or tap the handle
  to fold it back to two rows.

## [1.3.1-beta.14] — 2026-12-13

### Changed
- **One UI notifications look like Samsung's:** separate pill-shaped cards with a gap between
  them, a large app icon (or round contact photo), bold title with the time beside it, two
  lines of text, thumbnail and chevron on the right. The app-name header line and the snooze
  button are gone from the collapsed card (snooze is still on long-press).

## [1.3.1-beta.13] — 2026-12-13

### Changed
- **Wavy media seek bar** (as in Android's media player / Android Auto): the played part is a
  moving wave while music plays, flattening when paused; drag to seek as before.

### Fixed
- **"Clear all" was hard to read** (light text on a light pill) — now uses the same colours
  as an "on" tile.

## [1.3.1-beta.12] — 2026-12-13

### Fixed — Quick Settings tiles audit
Tiles were matched by loose name checks, so several did the wrong thing:
- **Night Light** toggled Dark Mode → now toggles Night Light.
- **Data Saver** toggled mobile data → now toggles Data Saver.
- **Protect Battery** toggled Battery Saver → opens battery settings.
- **Extra Dim** did nothing → toggles Extra Dim.
- **Alarm** opened Settings → opens your alarms.
- **Device Controls** → Android's device controls (or Google Home / SmartThings).
- **Quick Share** → Quick Share receive screen (Samsung: Quick Share app).
- **Link to Windows** → the Link to Windows app (or its Play Store page).
- **Scan QR** → the system QR scanner, else Google Lens, else the camera.
- **Quick Note** → your notes app.
- **Hotspot** → hotspot settings (the old shell command doesn't exist).
- **Camera / Mic access** → privacy settings (system-only switches).
- **Screen Record** → explains that Android only allows its own Quick Settings to start it
  (Samsung: opens the recorder app).
- Wi-Fi uses the current `cmd wifi` command; tile on/off states fixed for the above.
- Samsung-only tiles (Smart View, Dolby, Secure Folder, …) are no longer offered on other phones.

## [1.3.1-beta.11] — 2026-12-13

### Fixed
- **Wallet tile** opens your default tap-to-pay app (Google Wallet / Samsung Wallet) instead
  of the main Settings screen.
- **Tiles that open a screen close the shade** (Wallet, Internet/Bluetooth/NFC panels,
  settings shortcuts) — the screen used to open hidden behind the shade.

## [1.3.1-beta.10] — 2026-12-13

### Fixed
- **Ringing timer/alarm notifications were thrown away.** The Clock app's "Time's up" alert
  uses only a custom layout (no title or text), and Luma dropped every notification without
  either. Urgent alerts and notifications with buttons are now kept (titled "Ringing" /
  "Incoming call" when they have no title), so they pop up with their Stop / +1 min buttons
  and appear in the shade.

### Diagnostics
- Report records each pop-up decision (shown / skipped and why) — no app names or content.

## [1.3.1-beta.9] — 2026-12-13

### Changed
- **New notification pop-up.** Redesigned after Android 16 / One UI heads-ups: contact photo
  with app badge (or app icon), app · conversation · time, bold title, two lines of text,
  picture thumbnail. Beyond the system ones:
  - drag down on it to expand in place (full text, large picture, action buttons);
  - a hairline countdown shows how long it stays — touching pauses it, expanding keeps it;
  - urgent alerts (timer/alarm going off, incoming call) stay until handled, buttons shown;
  - springs in and slides out; swipe up to tuck away, sideways to clear;
  - inline reply now actually opens the keyboard (the pop-up takes focus only while replying);
  - long-press for Turn off / Settings / Snooze.

## [1.3.1-beta.8] — 2026-12-13

### Fixed
- **"Block system shade" off: Android's pull-down stayed open over Luma.** Luma ignored the
  system shade appearing while its own shade was already open (which it now always is after a
  swipe from the top). After a status-bar swipe Luma now keeps closing Android's pull-down for
  about 2 seconds (via Shizuku), only after a swipe — heads-up pop-ups are left alone.

## [1.3.1-beta.7] — 2026-12-13

### Fixed
- **Timer, alarm and incoming-call alerts pop up.** Luma's pop-ups skipped every ongoing
  notification, so a timer going off (an ongoing update of the running-timer notification)
  never showed — and with the system shade blocked, Android's own pop-up is hidden too.
  Urgent alerts (full-screen alerts, calls, ringing alarms) now pop up once each.

## [1.3.1-beta.6] — 2026-12-13

### Diagnostics
- Notification taps are recorded in the diagnostics report (whether the open was sent or
  refused — no app names or notification content), to track down taps not opening apps.

## [1.3.1-beta.5] — 2026-12-13

### Changed
- **Phone's own notification pop-ups with "Block system shade" off.** Luma now only closes
  the system pull-down right after you swipe down from the status bar, so the system's
  heads-up pop-ups (drawn in the same system window) are left alone. The setting explains
  the trade-off: blocked = no system pull-down but only Luma's pop-ups; not blocked = the
  phone's own pop-ups, with a possible brief flash of the system pull-down.

## [1.3.1-beta.4] — 2026-12-13

### Changed
- **One UI: pulling down again opens the full Quick Settings page** — notifications fade
  away while Quick Settings is expanded and come back when you swipe up, as in Samsung's shade.
- **Header:** edit, power and settings icons are white; the clock is larger, medium weight,
  pure white with fixed-width digits (crisper on the blurred background).
- **Settings cog opens the phone's Settings** (as in the system shade). Press and hold it
  for Luma Shade's own settings.

## [1.3.1-beta.3] — 2026-12-13

### Added
- **Drag down on a notification to expand it** (full preview, actions, picture), and on a
  collapsed group to show all of its notifications. Works when the list is scrolled to the
  top, like Android's own shade; otherwise dragging down still scrolls the list.

## [1.3.1-beta.2] — 2026-12-13

### Fixed
- **No notification pop-ups at all.** Android hides its own heads-up pop-ups while the
  system pull-down is blocked ("Block system shade"), so turning Luma's pop-ups off left
  none. Luma's pop-ups now turn on automatically whenever the system shade is blocked;
  the switch only applies when it isn't.

## [1.3.1-beta.1] — 2026-12-13

### Fixed
- **Separate panel mode can now be selected.** Choosing it was saved but read back as
  Together every time.
- **Theme names no longer clipped** ("Cyberpunk"): the theme picker wraps onto a second line.
- **Tile editor:** Wi-Fi and Bluetooth are no longer listed — on One UI they always have
  their own cards.

### Changed
- **Mobile data icon:** up/down transfer arrows (crossed out when off) instead of signal bars.

## [1.3.0] — 2026-12-13

Shade-only, and the status-bar swipe finally works.

### Fixed
- **Swiping down from the status bar opens Luma Shade.** Two causes, found with on-device
  diagnostics: the top capture strip was laid out *below* the status bar (Android 11+
  inset fitting), and Android's own status-bar gesture handling takes the swipe away a few
  milliseconds in. The strip now covers the status bar, and a taken-over swipe finishes
  opening instead of snapping shut.
- The shade always opens at the top (tiles and brightness first).
- Heads-up pop-ups no longer blur the whole screen.

### Changed
- **Luma Shade no longer replaces your normal notifications.** Its own pop-up cards and the
  media pop-up are off by default ("Luma Shade Pop-ups" switch to turn them back on);
  Android's own notifications are untouched.
- **Quick tiles scroll sideways:** the collapsed row and expanded grid page through all
  tiles, with page dots.
- Volume slider removed from the shade (use the volume keys).
- Two-step Quick Settings pull; tighter Conversations/Alerts spacing; search buttons removed;
  swipe a media card away to dismiss it.
- Accessibility settings row explains the status-bar swipe and Android's "restricted
  settings" step; diagnostics report shows gesture-capture status.

## [1.2.0-beta.1] — 2026-12-12 — Native Feel (beta)

Built on 1.1. Focus: perceived responsiveness, native-quality motion and real-device
measurement. No design changes. Full audit: `docs/PERFORMANCE-1.2.md`.

### Motion
- Separate springs for opening, closing, system dismissals (Home/Recents/app launch:
  faster, no overshoot) and Quick Settings expand/collapse (no bounce).
- Gentle rubber-band stretch when pulling past fully open.
- Interrupting an animation keeps its speed as well as its position.
- The hidden shade starts preparing the moment your finger touches the top edge.

### Haptics (previously not working at all)
- System-standard haptics for tile toggles, slider detents, long presses, the
  open/close commit point and expand/collapse. No vibration permission; follows
  Android's touch-feedback setting; can be turned off in Performance & Motion.

### System integration
- Never opens over the lock screen (1.1 could open invisibly underneath it).
- Recovers cleanly if Android removes the overlay (e.g. overlay permission revoked).
- Keyboard resizes the shade instead of covering inline replies.

### Diagnostics
- Settings → Developer diagnostics (off by default): record, use the shade, export a
  sanitised performance report (frame timing, missed deadlines, P50–P99, gesture and
  overlay latency, refresh rates, memory, lifecycle and dismissal events, fold state).

### Testing & build
- Macrobenchmark suite (FrameTimeline frame overruns per preset, blur on/off, warm/cold),
  gesture/lifecycle regression tests, generated Baseline Profile, unit-tested physics.
- Versioned stable/beta releases with monotonic version codes and rollback builds.

---

## [1.1.0] — 2026-12-12 — Fluid Update (Luma Shade)

Focus: responsiveness and fluidity. No new shade features; appearance unchanged.
Details, audit and device-test list: `docs/PERFORMANCE-1.1.md`.

### Motion & gestures
- The shade now follows your finger from the first few pixels of a swipe and finishes
  (or cancels) from the speed you let go at. Any touch interrupts a running animation.
- One coordinator (`ShadeMotionController`) owns every open/close; simultaneous close
  triggers (Home + Back + focus loss…) produce a single animation.
- Swipe-up closes from the header, handle, collapsed tiles, or once the notification list
  reaches its end; the list scrolls first, as on the system shade.
- Removed the 120 ms input lockouts and the 145 ms delay after closing.

### Dismissal
- Home, Recents and assistant close the shade (system broadcast and accessibility
  launcher detection using the device's actual home app); Home/Recents keys act on key-down.
- Locking the phone hides the shade instantly. Opening a notification, Back, tapping
  outside and another window taking focus all close it through the same path.

### Performance
- Shade window and UI are created once and kept warm; hidden = no input, no drawing,
  no recomposition, no refresh-rate request.
- Panel motion is a GPU layer transform (no per-frame recomposition or layout).
- Nothing heavy runs on the main thread when the shade opens; notification re-scan
  throttled; media position ticks inside the media card only; app icons/labels cached.
- Capture strips no longer hold the display at its maximum refresh rate all day.
- Blur follows the panel in a few steps (or only once settled) with a tinted fallback.
- Foldables: strip/blocker heights and refresh rate update on fold/unfold; panel is capped
  at 720 dp and centred on wide screens.

### Settings
- New **Performance & Motion** section: Quality / Balanced / Performance presets, plus
  animation duration, blur intensity, keep shade preloaded, prefer high refresh rate and
  reduced motion.

### Build
- CI ships an R8-optimised release APK (resource shrinking, baseline profile installed by
  profileinstaller, debug logs stripped) signed with the existing key, so it installs over
  1.0. A debug APK with the same signature is attached as a fallback.
- New `benchmark.yml` emulator smoke test + motion benchmark.

### Fixed
- Theme no longer depends on AppCompat (build error).
- Top ~20 dp of the open shade could not be touched (accessibility strip stayed on top).

---

## [1.9.36] — 2026-10-06

### Added & Enhanced (One UI 9, Pixel Expressive, Nothing OS 3.0 & Cyberpunk HUD Theme Polish)
- **One UI 9 Alignment**:
  - Notification and stacked group cards styled with authentic One UI 9 24dp squircle geometry, frosted hairline outline (`outlineVariant` 0.25f alpha), and 14dp squircle action buttons.
  - Quick connectivity wide cards enhanced with smooth squircle morphing and high-contrast typography.
- **Pixel / Android 16 Material 3 Expressive Alignment**:
  - Rendered borderless tonal container surfaces for notification cards, search bar, and connectivity cards matching Google Material You / M3 Expressive.
  - Notification action chips styled as 50% stadium pills with dynamic `secondaryContainer` fills and `onSecondaryContainer` contrast.
- **Nothing OS 3.0 Alignment**:
  - Pure black and dark geometric cards with crisp 1dp wireframe borders.
  - Active connectivity wide cards and grid tiles feature Nothing OS signature red glyph dot indicator (`#D71920`).
  - High-contrast monochrome active tiles with uppercase tracking and dot matrix spacing.
- **Cyberpunk 2077 HUD Alignment**:
  - Signature chamfered corner containers (`ChamferedCornerShape`) across wide connectivity cards and individual tile cards.
  - Neon cyan `#00F0FF` borders, monospace telemetry headers (`// WIFI`, `SYS // CONNECTED`), and monospace action buttons.

---

## [1.9.35] — 2026-10-06

### Added & Enhanced (Smart OTP / 2FA Engine, Status Bar Brightness Scrub & Multi-Stream Volume Mixer)
- **Smart OTP / 2FA Extraction & VIP Alert Highlighting**:
  - Resilient OTP detector (`OtpDetector.kt`) matching standard 4–8 digit verification codes, hyphenated codes (`123-456`), and prefixed patterns (`G-123456`) across SMS, 2FA apps, banking, and authorization alerts.
  - One-tap "Copy code: $otpCode" action chip rendered directly on notification cards with clipboard copy, toast feedback, and light tactile pulse.
  - VIP urgency detection for high-priority transaction, security, and alert messages with dedicated accent badge across One UI 9, Pixel, Nothing OS, and Cyberpunk themes.
  - Group notification header badges indicating nested VIP or OTP items at a glance.
- **LineageOS / crDroid Horizontal Status Bar Brightness Scrub**:
  - Horizontal drag gesture along the top status bar edge seamlessly adjusting screen brightness from 4% to 100% without opening the shade.
  - Directional drag lock avoiding vertical shade pull conflicts.
  - Continuous tactile tick feedback during brightness adjustments.
  - Direct integration into `GestureOverlay.kt`, `ShadeService.kt`, and `SuperShadeAccessibilityService.kt`.
- **Full Multi-Stream Volume Mixer & Alarm Stream**:
  - Added dedicated Alarm volume slider to the Sound Mode Quick Tile detail sheet (`QuickTileDetailSheet.kt`), matching Samsung SoundAssistant and LineageOS.
  - Live query and synchronized volume control across Media, Ring, Notification, System, and Alarm audio streams.

---

## [1.9.34] — 2026-10-06

### Added & Enhanced (Live Search, Anthropic Loops, 120Hz Physics, One UI 9 / Pixel Hierarchy & Reply Tracking)
- **In-Shade Live Notification Search & Contextual Filtering**:
  - Live header search toggle with theme-adaptive search bar container (`NotificationFeedSearchBar`).
  - Real-time multi-field query matching across title, text, subtext, app package, category, and action buttons.
  - Contextual `Clear (N)` action dismissing only filtered dismissible notifications while preserving pinned and unmatching items.
  - Dedicated zero-match state (`EmptySearchResultView`) with quick filter clear.
- **Adaptive Priority & Self-Correcting Feedback Loops (`AdaptivePriorityLoop`)**:
  - Autonomous scoring loop observing clicks, replies, pins, snoozes, fast dismisses, and clears with decay.
  - Automatic demotion of noisy channels to Silent and promotion of engaged apps to Alerting.
  - Wired inline reply actions into interaction telemetry.
- **120Hz Refresh Rate Lock & Fling Physics Momentum**:
  - `preferredRefreshRate = 120f` overlay lock preventing LTPO throttling to 60Hz.
  - High-velocity downward flick gesture detector (`> 750dp/s`).
  - Momentum dismiss spring physics preserving release speed.
- **Theme-Adaptive Priority Sections & Stacked Visuals**:
  - Structured `PINNED` -> `CONVERSATIONS` -> `ALERTS` -> `SILENT` sections with One UI 9, Pixel, Nothing OS, and Cyberpunk headers.
  - Forwarded channel hiding and reply actions to child notifications in stacked groups.

---

## [1.9.27] — 2026-09-27

### Added & Enhanced (One UI 8.5/9 & Pixel Android 16 M3E Alignment, Settings Restructuring & UX Polish)
- **Maximized Notification Viewport & Cleaned Separate Mode**:
  - Removed duplicate Quick Settings grid, tucked handle, and tucked pill bar from page 0 in Separate mode (`ShadeRoot.kt`), freeing full vertical display space for notification alerts and feed scrolling.
  - Simplified `nestedScrollConnection` by eliminating the tuck pre-scroll interceptor that previously caused scroll friction and jitter.
- **Streamlined Settings Architecture**:
  - Completely removed the redundant Quick Controls modal (`TilePreferencesActivity`) and its duplicate "SuperShade Active" toggle. Long-pressing the system quick settings tile now opens SuperShade settings directly.
  - Removed "Customize Tiles" buttons and redundant `TileEditorSheet` from settings, since tile customization and reordering is performed directly and naturally inside SuperShade.
  - Promoted notification density, sticky/ongoing notification suppression, and hidden notification categories into a dedicated, first-class **Section 6: Notifications**.
  - Cleaned up obsolete `isQuickControlsTucked` and `setQuickControlsTucked` states across `ShadeState.kt` and `ShadeViewModel.kt`.
- **Bluetooth & Wi-Fi Detail Sheets**:
  - Added live query of paired Bluetooth devices (`bondedDevices`) with contextual hardware icons, connection badges, and quick-connect triggers.
  - Added live Wi-Fi signal RSSI telemetry with visual status indicators.
- **Tactile Micro-Interactions**:
  - Added spring compression bounce (`0.88f` / `0.85f`) and haptic feedback to media transport buttons (Play/Pause, Skip Next, Skip Previous).
  - Enhanced One UI integrated "A" squircle auto-brightness badge in `BrightnessSlider.kt`.
  - Animated chevrons with press nudge mechanics on connectivity cards.

---

## [1.9.0] — 2026-09-15

### Added & Enhanced (One UI 8 Settings Hub, Precision Gestures & Notification Polish)
- **Modern Redesigned Settings UI**:
  - Implemented sleek One UI 8 Hero Header with live status badge ("Active • Swipe down from status bar to open" vs "Setup required"), app emblem, and embedded Master Toggle switch.
  - Added Quick Action Hub with primary "Open Shade" and tonal "Customize Tiles" buttons.
  - Unified Permissions & System Integration Hub: Clean 5-service island card grouping Notification Access, Overlay, Accessibility, System Settings, and Shizuku with direct action pills and status badges.
  - Visual Gestures & Controls Card: Diagram explaining the 72%/28% status bar pull split, tactile haptic feedback indicator, and native system panel suppression toggle.
  - Appearance & Theming Hub: Single-choice segmented button rows for Shade Style (One UI, Pixel, Pure Material) and Theme Mode (System, Dark, Light, AMOLED), plus interactive accent swatches with active selection rings.
- **Precision Status Bar Gestures & Haptics**:
  - Refined status bar touch capture zone in both `GestureOverlay` and `SuperShadeAccessibilityService` to strictly encompass the status bar region (`h + 6dp`) to eliminate touch occlusion on top app navigation bars.
  - Added immediate mechanical clock-tick haptic feedback (`CLOCK_TICK`) when the user crosses the pull threshold.
  - Automatic gesture overlay bypass when the shade overlay is already open to avoid consuming touches.
  - Screen rotation and display resizing listener dynamically re-attaches touch bounds in `SuperShadeAccessibilityService`.
- **Quick Settings & Notification Polish**:
  - Dynamic content sizing on `QuickSettingsGrid` using `Modifier.animateContentSize()` with low-bouncy spring spec to eliminate font/display scale clipping.
  - Added trailing chevron to connectivity wide cards for clearer affordance.
  - Proportional trash icon scaling and alpha feedback on notification dismiss swipe backgrounds.
  - Redesigned "Clear all" button as a Samsung One UI pill chip with `ClearAll` icon.
  - Injected `ShadeWindowManager` into `MainActivity` and `TilePreferencesActivity` for instant guaranteed shade opening.

## [1.8.9] — 2026-09-15

### Fixed & Enhanced (Gestures, Quick Settings Toggles, Categorization & Direct Installer)
- **Responsive Notification Swipe-to-Dismiss**:
  - Configured relaxed `positionalThreshold` (35% of total card distance) on `SwipeToDismissBoxState` for both single and grouped notification cards.
  - Enabled bidirectional swipe dismissal (`enableDismissFromStartToEnd` & `enableDismissFromEndToStart`) with matching directional delete indicator backgrounds.
- **Enhanced Notification Categorization Engine**:
  - Added new `Productivity` (Tasks, Calendar, Notes, Reminders) and `Media` categories to `ShadeCategory`.
  - Overhauled `CategoryEngine` with comprehensive heuristics across popular messaging, social, email, streaming, and productivity apps.
  - Prevented user-facing Samsung apps (Samsung Pay, Notes, Health, Wearable) from being misclassified into the "System" category.
  - Cleaned up `CategoryBar`: empty categories with 0 notifications are dynamically hidden to prevent clutter, and the bar is suppressed when no notifications exist.
- **Direct Shade Presentation & Overlay Lifecycle**:
  - Registered `ShadeWindowManager` and `HeadsUpOverlay` as shared singletons in `AppModule`.
  - Injected `ShadeWindowManager` into `SuperShadeAccessibilityService` and `SuperShadeTileService` so the shade overlay presents immediately without failing due to Android 14+ background Foreground Service restrictions.
  - Extended status bar touch capture zone by +36dp below the bezel in both `GestureOverlay` and `SuperShadeAccessibilityService` with relaxed swipe thresholds (18f move threshold, 0.75 ratio).
- **Reliable Quick Settings Toggles**:
  - Restored Bluetooth toggling on Samsung One UI by switching from `cmd bluetooth` to `svc bluetooth`.
  - Added `canRunPrivileged` check in `StatusBarGovernor` to resolve async Shizuku service binding race conditions.
  - Added optimistic UI state updates with automatic 250ms driver verification query.
  - Fixed QuickSettingsGrid layout using chunked rows to prevent constraint overflows.
- **In-App Direct Update Installer**:
  - Integrated system `DownloadManager` in `UpdateDialog` with status-bar download progress and tap-to-install completion.
  - Added `REQUEST_INSTALL_PACKAGES` permission in `AndroidManifest.xml` for direct APK installation.

## [1.8.8] — 2026-09-15

### Added & Enhanced (Dynamic Color Palette, One UI 8 Connectivity Cards & Rich Tile Subtitles)
- **Personalization & Accent Color Palette**:
  - Added modern Color Palette engine supporting Galaxy Blue (`#2575FC`), Emerald (`#10B981`), Violet (`#8B5CF6`), Amber (`#F59E0B`), Coral (`#F43F5E`), and Dynamic Monet.
  - Interactive circular color swatches in Settings with active ring indicator and accent preview.
  - Seamless colorScheme propagation across One UI, Pixel, Pure Material, and in-app settings surfaces.
- **One UI 8 Dual Connectivity Cards**:
  - When expanded in One UI mode, two prominent wide connectivity cards (Wi-Fi and Bluetooth) are rendered at the top of the Quick Settings island matching Samsung One UI 8 layout.
  - Integrated circular icon badges, primary accent activation state, and responsive spring touch animations.
  - Long-pressing either card directly opens the corresponding system settings screen.
- **Real-Time Rich Tile Subtitles**:
  - Added connected Bluetooth device name queries via `BluetoothAdapter.bondedDevices`.
  - Added sound mode status subtitles ("Sound", "Vibrate", "Mute") via `AudioManager.ringerMode`.
  - Added Auto-rotate ("Auto rotate" / "Portrait") and Wi-Fi hotspot active indicator.

## [1.8.7] — 2026-09-15

### Added & Enhanced (One UI 8 & Android 16 Island Architecture & AMOLED Theming)
- **One UI 8 Island Card Architecture**:
  - Enclosed Quick Settings grid in a unified 26dp rounded island card with frosted translucent background and delicate outline border (`surfaceContainer`).
  - Enclosed dual brightness & volume pill sliders in a matching 24dp rounded island container with consistent padding and alignment.
  - Notification cards and notification groups upgraded to elevated `surfaceContainer` floating islands with subtle borders, eliminating flat background blending and enhancing readability.
- **Deep AMOLED & Material You Palette Refinement**:
  - Redesigned AMOLED mode with true black (`#000000`) canvas paired with rich dark graphite (`#111317`) island containers and crisp edges, saving battery on Galaxy Dynamic AMOLED 2X displays.
  - Updated standard One UI dark palette to a modern frosted glass aesthetic (`Color(0xEB121418)`).
- **Haptic & Visual Interaction Polish**:
  - Added responsive tactile haptic feedback to Quick Settings tiles and category chips on tap.
  - Category filter chips upgraded with rounded pill backgrounds and subtle inactive border strokes.
  - Replaced legacy volume and send icons with modern `AutoMirrored` vector drawables.

## [1.8.6] — 2026-09-15

### Fixed & Enhanced (GitHub Releases, In-App Auto-Update & MediaCard Polish)
- **GitHub Release CI & In-App Auto-Update Overhaul**:
  - Removed hardcoded local Termux path from repository `gradle.properties` that was causing GitHub Actions `assembleRelease` jobs to fail on Ubuntu runners with `Specified AAPT2 executable does not exist`. Release builds and published APKs now succeed cleanly.
  - Hardened semantic version comparison in `UpdateInfo` to sanitize pre-release suffixes, build tags, and non-numeric characters so updates are accurately detected.
  - Added `UpdateCheckResult` (`UpdateAvailable`, `UpToDate`, `Error`) and reactive `isChecking` flow to `UpdateRepository`.
  - Added visual loading indicator to "Check for updates" button in Settings and contextual Toast notifications confirming up-to-date status or connectivity issues on manual check.
- **Media Player & MediaCard Visual Polish**:
  - Full-bleed background color adapted dynamically from track artwork via `Palette` with smooth spring transition.
  - Layered translucent album art backdrop with dual gradient scrim for improved contrast and readability.
  - Animated favorite "Like" button with bouncy spring scale effect and haptic confirmation.
  - Redesigned 56dp elevated primary play/pause transport button with accent color theming.
  - Added album title display from `MediaMetadata.METADATA_KEY_ALBUM`.
- **Status Bar Clock Two-Part Hierarchy**:
  - Refined clock display in `StatusBarRow` with large primary digits and lighter AM/PM suffix matching Samsung One UI 8 typography.
  - Synchronized status bar refresh ticker to clean 60-second intervals.

## [1.8.5] — 2026-09-14

### Added & Enhanced (Tactile Pill Sliders, Interactive Header, Quick Power Menu & 12-Tile Expanded Grid)
- **Modern One UI Tactile Pill Sliders (`BrightnessSlider` & `VolumeSlider`)**:
  - Replaced legacy thin 4dp lines with 44dp rounded pill tracks (`RoundedCornerShape(22.dp)`) featuring active progress fill, smooth spring physics, and full touch/drag responsiveness.
  - **Brightness Pill**:
    - Embedded dynamic sun icon (low/medium/high) with contrast color adaptation.
    - Real-time brightness percentage indicator (e.g. `82%` or `Auto 82%`).
    - Integrated Auto-brightness toggle with vibrant active state styling and haptic feedback.
    - Drag anywhere across the pill or tap to set exact brightness level instantly.
  - **Volume Pill**:
    - Embedded dynamic speaker icon (off/down/up) with tap-to-mute/unmute and long-press to open system Volume Panel (`Settings.Panel.ACTION_VOLUME`).
    - Real-time volume percentage indicator or "Mute" status.
    - Integrated Volume Mixer button for multi-stream volume adjustments.
- **Interactive System Status Bar Header (`StatusBarRow`)**:
  - **Clickable Clock**: Tapping launches Alarm / Clock app (`AlarmClock.ACTION_SHOW_ALARMS`, Samsung Clock package fallback).
  - **Clickable Date**: Tapping launches Calendar (`ACTION_MAIN` with `CATEGORY_APP_CALENDAR`, Samsung Calendar fallback).
  - **Clickable Battery**: Tapping opens Battery Settings (`Settings.ACTION_POWER_USAGE_SUMMARY`).
  - **Top-Right Quick Actions**:
    - Power button: Opens the Quick Power Menu dialog.
    - Settings button: Single-tap opens SuperShade Settings; long-press opens Android System Settings.
- **Quick Power Menu (`PowerMenuDialog`)**:
  - One UI style modal dialog with direct actions:
    - **Power Off**: Executes shutdown via Shizuku shell (`svc power shutdown`).
    - **Restart**: Executes system reboot via Shizuku shell (`svc power reboot`).
    - **Lock Screen**: Triggers immediate lock via `AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN`.
    - **System Dialog**: Invokes Android's native system power dialog via `AccessibilityService.GLOBAL_ACTION_POWER_DIALOG`.
- **Expanded 12-Tile Quick Settings Grid (`QuickSettingsGrid`)**:
  - Expanded mode now scales to 12 tiles (3 rows of 4) with animated height interpolation.
  - Added NFC and Mobile Hotspot to default quick tiles.

## [1.8.4] — 2026-09-14

### Added & Enhanced (System Quick Settings Tile, Tap Customization & Long-Press Controls Menu)
- **SuperShade Quick Settings Tile (`SuperShadeTileService`)**:
  - Integrated native Android Quick Settings tile service registered with `BIND_QUICK_SETTINGS_TILE` and active tile state reporting (`STATE_ACTIVE` / `STATE_INACTIVE`).
  - Tile displays live subtitle feedback: "Active", "Disabled", "Tap to Open", or "Tap for Menu".
  - One-tap "Add Tile to System Quick Settings" button in Settings on Android 13+ (API 33+) via `StatusBarManager.requestAddTileService`.
- **Customizable Single-Tap Action**:
  - Configurable tile single-tap action via `ShadeSettings.qsTileTapAction`:
    - **Toggle On/Off**: Instant toggle of SuperShade replacement and native status bar expansion.
    - **Open Shade**: Instantly collapses the native system Quick Settings panel and pulls down SuperShade.
    - **Show Menu**: Displays the interactive quick controls dialog.
- **Interactive Long-Press Quick Controls Dialog (`TilePreferencesActivity`)**:
  - Registered with `android.service.quicksettings.action.QS_TILE_PREFERENCES` for native long-press support from Android SystemUI / Samsung Quick Panel.
  - Presents a modal bottom sheet dialog with:
    - Primary "Open SuperShade Now" launch action.
    - Master "SuperShade Active" switch with instant status reflection.
    - Segmented selector for single-tap behavior ("Toggle", "Open Shade", "Show Menu").
    - "Block System Status Bar" switch to toggle Samsung One UI suppression.
    - Direct shortcut to open full application settings.

## [1.8.3] — 2026-09-14

### Added & Fixed (Full-Height Pull-Down & Native Status Bar Restoration)
- **Full-Height Edge-to-Edge Shade Pull-Down**:
  - Replaced the restrictive `0.93f` height limit with `.fillMaxSize()` on the shade root container and added `FLAG_LAYOUT_NO_LIMITS` to `ShadeWindowManager`.
  - The notification panel now pulls all the way down to 100% full screen height, unlocking maximum vertical space for notifications on large screens and Galaxy S-series displays.
  - Integrated `navigationBarsPadding()` across the shade layout so bottom notifications, the "Clear all" action, and the dismiss drag handle adaptively clear 3-button navigation bars and gesture navigation pills.
  - Added bidirectional swipe gestures on the Quick Settings chevron handle: swipe down to expand Quick Settings, swipe up to collapse Quick Settings, or swipe up when collapsed to smoothly dismiss the panel.
- **Clean Native Status Bar Restoration When SuperShade is Disabled**:
  - Added `enableExpansionBlocking()` and reflection-based fallback in `StatusBarGovernor` ensuring `cmd statusbar send-disable-flag none` executes synchronously without binder-lifecycle race conditions.
  - `SuperShadeAccessibilityService` now reacts dynamically to `settings.isActive`: when SuperShade is toggled OFF, it instantly detaches the `TYPE_ACCESSIBILITY_OVERLAY` catchment strip, disables SystemUI window state interception, and restores native status bar expansion. When re-enabled, it smoothly re-attaches.
  - `ShadeService` monitors `settings.isActive` to cleanly stop itself and guarantee native status bar restoration upon service destruction.
  - `MainActivity` actively drives `StatusBarGovernor` on "Enable SuperShade" and "Block System Shade" toggle changes for immediate, responsive state transitions.

## [1.8.2] — 2026-09-14

### Fixed & Enhanced (Samsung One UI 8 & Android 16 Status Bar Override)
- **Zero-Flicker Android 16 Window Context Architecture**:
  - Implemented `createWindowContext(display, TYPE_ACCESSIBILITY_OVERLAY, null)` in `SuperShadeAccessibilityService`, resolving Android 12+/16 window token restrictions and ensuring the `TYPE_ACCESSIBILITY_OVERLAY` (Layer ~33) attaches reliably above the system status bar.
  - Expanded top bezel gesture catchment strip to 48dp+ in both `GestureOverlay` and `SuperShadeAccessibilityService` to match Samsung Galaxy S-series display metrics and prevent touches leaking to SystemUI.
- **Pure Java Shizuku `ShadeCommanderService` & StatusBar Governor**:
  - Rewrote `ShadeCommanderService` into clean Java with `@Keep` constructors (`public ShadeCommanderService()` and `public ShadeCommanderService(Context)`) and lifecycle `destroy()`.
  - Fixed `InstantiationException` in `ShizukuServiceStarter` caused by Kotlin runtime reflection linkage in secondary dex files.
  - Successfully applies `cmd statusbar send-disable-flag statusbar-expansion` (`mDisabled1=0x10000`) so the native One UI panel is completely blocked from pulling down while SuperShade is enabled.
- **Samsung One UI Separate Quick Settings Swipe Gesture**:
  - Swiping down from the **top-right edge** (> 72% screen width) opens SuperShade with the Quick Settings grid pre-expanded, mirroring Samsung One UI 6/7/8's native separate panel gesture.
  - Swiping down from the **center or left** opens the primary notifications-first view with compact 1-row Quick Settings.
- **Samsung SystemUI Panel Event Interception**:
  - Added deep interception for Samsung One UI class events (`SecPanelTouchDispatcher`, `SecQuickStatusBarHeader`, `NotificationShadeWindowView`, `CentralSurfaces`).

## [1.8.1] — 2026-09-14

### Added & Overhauled (Heads-Up Popup 2D Gestures, OS Notification Settings & Notification Backend)
- **Heads-Up Popup 2D Gestures & Interactions**:
  - Implemented 2D multi-touch gesture detection engine in `HeadsUpOverlay`:
    - **Swipe Up (< -36dp)**: Dismisses and hides popup toast while safely preserving the notification in the notification shade.
    - **Swipe Left or Right (> 110dp)**: Cancels and dismisses notification from the Android system via `NotificationRepository.cancelAndRemove()`.
    - **Hold Down / Long-Press**: Pauses auto-dismiss countdown timer, vibrates with haptic confirmation, and unfolds native OS notification controls.
- **Native OS Notification Controls on Long-Press**:
  - Integrated full OS settings controls on heads-up popups, standard notification cards, and grouped notification cards:
    - "Notification settings": Launches system app notification preferences (`Settings.ACTION_APP_NOTIFICATION_SETTINGS`).
    - "Turn off notifications": Directly opens channel-level settings (`Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS`) for the specific notification channel.
    - Snooze options: Quick-snooze directly from the menu for 15 minutes, 1 hour, or 4 hours.
- **Interactive Popup Actions & Inline Replies**:
  - Added direct inline reply text field with send button for messaging notifications via Android `RemoteInput`.
  - Added actionable buttons directly to the heads-up banner for quick actions without needing to open the shade.
- **Notification Spam Prevention & Repository Filtering**:
  - Filtered ongoing system services (`FLAG_ONGOING_EVENT`), non-clearable foreground tasks, group summaries, and SuperShade's own status notifications from generating heads-up popups.
  - Theme-aware styling matching active One UI, Pixel, or Pure Material design systems.

## [1.8.0] — 2026-09-14

### Added & Overhauled (Samsung One UI 8 & Android 16 Alignment, Pure Material Theme & Layout Overhaul)
- **Zero-Flicker Status Bar Suppression (Android 16 & Samsung One UI 8)**:
  - Added `TYPE_ACCESSIBILITY_OVERLAY` gesture capture in `SuperShadeAccessibilityService` positioned at window layer ~33 (above `TYPE_STATUS_BAR` layer ~28), preventing SystemUI from ever receiving top-edge `ACTION_DOWN` gestures.
  - Resolved logic inversion where Accessibility Service skipped interception when Shizuku was connected; now unconditionally collapses native panels (`GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE` + `cmd statusbar collapse`).
  - Added `TYPE_WINDOWS_CHANGED` listener to catch Samsung Quick Panel expansion events.
  - Immediate system panel collapse on `ShadeWindowManager.show()` to eliminate peeking.
  - Adjusted `GestureOverlay` to the full status bar height (`status_bar_height` dimen) for reliable swipe detection when accessibility service is initializing.
- **Notification Visibility & Layout Overhaul**:
  - Expanded shade panel height from `fillMaxHeight(0.72f)` to `fillMaxHeight(0.93f)` (~828dp on Galaxy S24/S25/S26 Ultra), providing 550dp+ of clean vertical space for notifications.
  - Created expandable Quick Settings: 1-row compact mode (4 tiles, 84dp) with smooth spring animation to 2-row full mode (8 tiles, 168dp), toggled via interactive chevron.
  - Consolidated Brightness and Volume sliders into a compact side-by-side row (only ~40dp high), saving over 60dp of vertical height.
- **Pure Material System Theme**:
  - Introduced `ShadeTheme.PureMaterial` powered by Android dynamic coloring (`dynamicDarkColorScheme` / `dynamicLightColorScheme`) matching the system wallpaper on Android 12+.
  - Added AMOLED pure black mode (`#000000`) for OLED power savings while maintaining vibrant Monet accent hues.
  - Material 3 Expressive shapes with rounded cards and pill sliders.
  - Upgraded `OneUiTheme` to match Samsung One UI 8 (squircle 22dp, One UI typography, surface containers).
  - Upgraded `PixelTheme` with authentic Google Pixel Material You typography, dark surfaces, and shapes.

## [1.7.0] — 2026-09-11

### Fixed & Enhanced (Sliders, Zero-ADB Architecture & Media)
- **Brightness & Volume Sliders Fully Functional**:
  - Live brightness adjustment during drag with auto-brightness permission handling (`WRITE_SETTINGS` / `Settings.ACTION_MANAGE_WRITE_SETTINGS`).
  - Added direct fallback via Shizuku shell when `WRITE_SETTINGS` is not granted.
  - Eliminated volume slider drag fighting and snap-back by adding an `isDragging` guard and real-time `AudioManager` synchronization.
  - Tapping the volume icon opens Google's native floating Volume Panel (`Settings.Panel.ACTION_VOLUME`) with one-tap mute fallback.
- **Media Controls & Scrubbing Fixes**:
  - Resolved seek slider thumb fighting by decoupling `seekPreview` from the 1-second position ticker during user dragging.
  - Eliminated fatal bitmap recycling crashes by removing manual `oldArt.recycle()` calls and enabling GC native bitmap lifecycle.
  - Added support for loading album art from `METADATA_KEY_ART_URI` / `METADATA_KEY_ALBUM_ART_URI`.
- **Zero-ADB & Zero-Shizuku Native Shade Replacement**:
  - Introduced `SuperShadeAccessibilityService` using `GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE` (API 31+) to instantly collapse the system shade and open SuperShade without ADB or root.
  - Refactored `GestureOverlay` from an intrusive 56dp strip into an ultra-thin 4dp top-edge trigger with `FLAG_LAYOUT_IN_SCREEN` so toolbar buttons, back arrows, and tabs in underlying apps are never blocked.
  - Animated exit transition preserved in `ShadeWindowManager` with smooth 260ms delay before view detachment.
  - Added camera cutout/notch support with `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS`.
- **Quick Settings & System Toggles Without Shizuku**:
  - Cleaned default tiles to ensure Flashlight, Auto-Rotate, DND, Airplane, Battery Saver, Location, and Dark Mode are all accessible.
  - Removed artificial 50% opacity dimming on `FULL_TOGGLE` tiles when Shizuku is disconnected.
  - Direct non-root tile execution: Auto-Rotate via `WRITE_SETTINGS`, DND via `NotificationCollector`/`NotificationManager`, Sound mode via `AudioManager`, and Wi-Fi / Mobile Data / NFC via official native floating slice panels (`Settings.Panel.*`).
  - Real-time reactive state tracking via system `BroadcastReceiver`s and `ContentObserver`s (0ms latency instead of 5-second polling).
- **Notification Improvements**:
  - Fixed fatal `NoSuchMethodError` on inline replies by updating `PendingIntent.send(context, 0, intent)` with foreground receiver flags.
  - Native framework `snoozeNotification` and `cancelAllNotifications` hooked through `NotificationCollector`.
  - Fixed 1-on-1 direct message conversation formatting in `ShadeNotification`.
  - Refined `CategoryEngine` to prioritize calls and prevent misclassifying user consumer apps into "System".
  - Connected AMOLED black theme styling directly to the shade root surface.

## [1.2.5] — 2026-09-02

### Added & Improved
- Full App Dark Mode support in Settings with System / Dark / Light / AMOLED Black options
- Material 3 dynamic color scheme and pitch-black AMOLED styling
- Live Notification Center reload upon opening the shade
- Real application icons rendered on every notification card
- Multi-field fallback parser for notification titles, body text, and action buttons
- Intelligent notification group filtering to prevent missing standalone group alerts

## [1.2.4] — 2026-09-02

### Fixed & Enhanced
- Gesture overlay now spans the full status bar area with responsive raw coordinate tracking
- Automatic system statusbar disable flag execution on Shizuku connection
- Real privileged toggles for Wi-Fi, Bluetooth, Dark Mode, Auto-Rotate, Airplane Mode, Location, NFC, Mobile Data, DND, and Battery Saver
- Live system state querying so QS tiles accurately reflect real device states
- Tap notification cards to open apps directly and dismiss the shade
- "Open Shade Preview" button in settings for direct testing
- Automatic foreground service restart on app resume if active

## [1.2.3] — 2026-09-01

### Added
- Panel height capped at 72% screen height with scrim tap to dismiss
- Swipe-to-dismiss red delete background
- "Clear all" button with notification counter header
- Notification card animation and media track timer
- Dual brightness icons (dim and high)

## [1.0.0] — 2026-09-01

### Added
- Custom notification shade overlay replacing the system shade via ShizukuPlus
- Category bar with spring animations (All, Messages, Social, Email, Calls, Alarms, System, Apps)
- One UI and Pixel theme support with live switching
- Quick Settings grid with full toggle support via `cmd statusbar click-tile`
- Brightness slider with auto-brightness disable
- Media player card with real MediaController transport controls and album art
- Swipe-to-dismiss notifications with expandable action buttons
- Heads-Up notification overlay for incoming alerts
- In-app update checker against GitHub Releases
- What's New sheet shown automatically after version upgrades
- Shizuku permission auto-grant on connection
- Foreground service with persistent shade gesture detection

### Technical
- Built on ShizukuPlus backend for privileged shell operations
- Compose BOM 2026.02.00, Material3, Koin DI, DataStore preferences
- GitHub Actions CI/CD: debug builds on push, signed release APK on tag
