# FilOS

A native Android file manager (Kotlin + Jetpack Compose) with advanced filtering/grouping,
duplicate-file detection, previews, favorites, a full audit trail, and Hebrew/English support.
Formerly "Extended File Manager" (EFM) -- the GitHub repo, package id (`com.efm.filemanager`),
and release APK filename all still use the old name; only the in-app brand (name, icon, colors,
illustrations) changed.

- Full requirements-to-phase roadmap: [`docs/PLAN.md`](docs/PLAN.md)
- Architecture, conventions, and this repo's sandbox constraints: [`CLAUDE.md`](CLAUDE.md)
- Release process: [`.claude/skills/release-checklist/SKILL.md`](.claude/skills/release-checklist/SKILL.md)

## Download (Android)

Latest signed APK: https://github.com/ohadsam/ExtendedFileManager/releases/latest/download/ExtendedFileManager.apk (checksum: `.../ExtendedFileManager.apk.sha256`). Android asks once to allow installing from your browser; install steps with pictures: the OS APPs & Downs store (https://ohadsam.github.io/os_app_store/).

## Status

Phase 0 (project foundation), Phase 1 (core read-only browsing), Phase 2 (Settings screen),
Phase 3 (core file operations: create/rename/move/copy/delete with confirmation, undo-able trash,
audit logging), Phase 4 (compress/extract, with a conflict policy and Extract & Replace), Phase 5
(a shared filter/sort/group-by spec plus global full-text search), Phase 6 (a background,
WorkManager-driven duplicate finder with grouped results and bulk delete), Phase 7 (image/
video/audio/PDF preview, with inline thumbnails and a swipeable full-screen viewer), and Phase 8
(list/compact/detailed/grid view modes, chosen from Settings or a Browse toolbar quick-toggle), and
Phase 9 (favorites with nested collections, a reusable colored tag catalog with a Manage Tags
screen, lock-against-deletion, free-text notes, and the same multi-select quick-actions reachable
from Browse/Search/Duplicates/Preview alike), and Phase 10 (storage optimization advisor: a
Storage Advisor screen scans for large-unused/junk/temporary-file recommendations -- reviewed,
staged for later, dismissed, or deleted, with Settings-tunable thresholds, including a periodic
staged-review nudge folded into the daily insights notification once Phase 17 built the
notification infrastructure it needed), and Phase 11 (security hardening) are done — CI is green
end-to-end, including a successful `assembleDebug`. A protected-path guard now
refuses to create/rename/move/copy/delete/extract into Android/data, Android/obb, or another
app's private storage, and rejects any traversal-unsafe name, across every mutating repository;
CI also now builds a real, minified `assembleRelease` on every push (with its R8/ProGuard mapping
uploaded as an artifact), catching a shrink/obfuscation failure immediately instead of only at an
actual release, and CI submits the project's dependencies to GitHub's Dependency Graph on every
push, turning on Dependabot vulnerability alerts (once enabled for this repo under Settings → Code
security -- a one-time manual step, same kind of gap as Phase 10's Play Console declaration). A new
password-and-biometric-gated, Keystore-encrypted Vault (its own drawer entry) is also live --
"Add to Vault" is reachable from every screen that shows files (Browse, Duplicates, Favorites,
Search, Preview), moving a file in, encrypted at rest, until you export it back out (to any folder
you choose) or remove it for good. In response to the 68 alerts that Dependabot flagged, most
AndroidX/3rd-party dependencies in `gradle/libs.versions.toml` were audited and bumped to their
current stable release (`security-crypto` chief among them, off a years-old alpha onto `1.1.0`);
a few (`media3`, `core-ktx`, `lifecycle`, `navigation-compose`, the Compose BOM, and `hilt`) hit a
wall at their very latest -- needing either a newer Kotlin than this project compiles with, or a
`compileSdk` that needs AGP 9 -- so each stopped one notch short, or stayed put outright, grouped
with Kotlin and the AGP 9 jump itself for a separate follow-up slice, since a jump that size can't
be pre-verified without a local build; that slice is tracked on its own and doesn't block Phase 11
itself, which closes out with ProGuard reviewed and found to need nothing beyond its existing
crash-readability baseline rule -- CI's real `assembleRelease` shrinks and obfuscates clean with
zero missing-class warnings. Phase 12 (logs) is also done: a new Logs screen (its own
drawer entry, also reachable from Settings) shows the app's diagnostic log, newest first --
`Timber` now backs onto a Room-backed store instead of just Logcat, starting with every failed
file operation -- entries older than 7 days are purged automatically in the background, a
"Clear logs" action empties it on demand, a filter menu narrows it to just warnings or
errors when that's all you need, and an Export action writes the currently-filtered log out as
plain text via the system "Save As" picker. Phase 13 (audit trail) is also done: every
file operation this app makes was already being recorded (since Phase 3); that record is now
hash-chained for tamper-evidence, and a new Audit log screen (its own drawer entry, also reachable
from Settings) lists every entry newest-first, warning if the chain is ever broken, with a filter
to show only failed operations, a search box to find entries by file name, and an Export action
to write the currently filtered/searched entries out as plain text. Phase 14 (localization &
responsiveness) is now in progress: a code-level audit found the app's RTL handling already
consistent across every screen (mirrored icons, start/end-only padding, locale-aware formatting),
with one small fix landed (a breadcrumb bar's separator); adaptive foldable/tablet layouts have
since landed too (a tablet/unfolded-foldable-width screen now gets an always-visible nav drawer
instead of a hamburger, at Material's own 840dp breakpoint) -- an actual visual RTL/font-scale/
tablet-layout pass is still open, needing a real device this sandbox doesn't have. Phase 15
(versioning & updates) is now done: a "What's New" sheet shows once after an upgrade (never on
a fresh install), and Settings gained a new "About" section with a "Check for updates" button --
this app's first and only network access, and strictly opt-in (never automatic). It checks GitHub
Releases for a newer version, downloads it through the system DownloadManager, and verifies the
downloaded file is signed with this app's own certificate before ever offering to install it,
refusing outright on a mismatch rather than trusting the download blindly. The same section can
also share the app itself via WhatsApp or email (distinct from sharing files, which Phase 16
already covers), falling back to the system share sheet if WhatsApp isn't installed. Phase 16
(cloud upload & sharing) is done too: a new "Share"
action -- now on every screen that shows files, not just Browse -- opens the system share sheet
for selected files, and a new "Upload to…" action reuses the same destination picker as Move/Copy
to upload to any folder -- including a Google Drive folder -- in the background, with a status
banner (queued/uploading/failed, with Retry/Dismiss) above the file list. Phase 17 (daily insights
& smart notifications) is now done: what used to be the
"Storage Advisor" screen is "Insights" everywhere it shows to the user, and now also flags files
with an unrecognized or suspicious double extension (like "invoice.pdf.exe") as worth a look --
a hygiene nudge, not a security verdict -- alongside a new "Duplicates" category folding in
Phase 6's duplicate-scan results, all with the same multi-select delete/dismiss actions. A daily
background job re-runs the cheap part of that scan once a day, adds in whatever duplicates are
already cached, and posts one summary notification ("Worth a look -- N item(s) found") that
opens straight into the Insights screen when tapped. A Settings "Insights" section controls both
pieces -- "Run daily insights" and "Notify me" (which triggers the real notification-permission
request on Android 13+). That daily job now also triggers its own fresh duplicate rescan, but only
when the file index has actually changed since the last time it ran one -- otherwise it just
reuses Phase 6's own last-cached count, never a redundant rescan. Phase 18 (statistics dashboard)
is done too: a new "Statistics" screen (own
nav-drawer entry) shows eight widgets -- storage used (with a trend sparkline once there's at
least two days of history), a by-file-type size breakdown, largest files, recently modified,
most populated folders, duplicate-group count + reclaimable space, how many files Insights has
flagged, and a total operations-recorded count -- all reusing data that already exists elsewhere
in the app wherever possible. Every widget now taps through somewhere: Duplicates/
Insights/Operations jump straight to their owning screen, and the by-type/largest-files/
recently-modified widgets open a new global file list (optionally filtered to one file type,
sorted by size or by recency depending which widget it came from) that didn't exist in this app
before. The by-type widget also has its first chart -- a horizontal stacked bar (not a donut,
since a donut's every-slice-at-once display can't guarantee all seven category colors stay
distinguishable from each other, checked with the `dataviz` skill's own color validator) with a
legend swatch per category. The dashboard's own full-tree walk is skipped entirely when nothing's
changed since the last time it ran, reusing Phase 17's existing "has the file index changed"
signal rather than re-walking just to get the same numbers back, and the daily storage snapshot
records itself automatically (piggybacking on Phase 17's own once-a-day job) even on a day the
user never opens Statistics. Every widget now taps through, most-populated-folders included --
each row opens its own folder straight in Browse. A "Trends by type" card closes out the phase --
one small, single-hue sparkline per file category rather than one combined multi-line chart,
since the by-type widget's seven-color palette was only ever validated for a stacked bar's
touching-segment comparisons, not the stricter all-pairs check a simultaneous multi-series chart
would need. Phase 19 (customizable
home dashboard) is now done too: a new "Dashboard" screen shows four cards -- storage used,
duplicates, insights, and a favorites quick-access list -- every one reusing an already-live
data source, no new scanning. A pencil icon now enters an edit mode where you can hide any
widget, drag to reorder the rest, and toggle each one between its full content and a
trimmed-down compact form (all three persisted) -- reordering reuses the exact same
drag-gesture-drives-a-swap technique the Favorites screen's own collection list already uses.
Three built-in templates ("Cleanup focus," "Quick access," "At a glance") are a tap away in
edit mode too, each an explicit starting point you can keep customizing afterward, not a
locked layout. You can also save your own current arrangement as a named layout, switch back
to it later, and rename or delete a saved one too, each from that same menu. Dashboard is now
the app's start destination -- Browse is still one tap away in the drawer, just no longer
first. An automatic low-storage widget landed next: it's enabled by default like any
other card, but only actually appears once free space (checked against a device-level
`StatFs` reading, since nothing else in this app tracks real free space) drops below a
threshold you can change in Settings -- a widget that surfaces itself, not one you have to
notice and turn on. Layout export/import and the separate home-screen widget family close out
Phase 19 for good: any saved layout can be exported as a small text file via the
share-sheet-adjacent `CreateDocument` picker and imported back (on this device or another) as a
new saved layout, and three real Android home-screen widgets (storage-at-a-glance, a 3-button
quick-actions row, and recent files) can now be added via the OS's own "Add widget" picker, each
tapping through to its owning screen. A new "long-press the launcher icon" static-shortcuts menu
(Favorites/Duplicates/Search) rounds out the same follow-up. Phase 20 (test & release
hardening) has now started: CI generates a Jacoco coverage
report for the debug variant's unit tests on every push (not yet a pass/fail gate -- that
needs real numbers to set a threshold against first, which this sandbox can't produce without
running Gradle locally), and a new emulator-based UI test (`ScreenshotJourneyTest` +
`.github/workflows/ui-tests.yml`) walks every drawer screen on a real Android emulator in CI and
uploads a genuine screenshot of each. See `docs/PLAN.md` for the full phase list.

## Building

This project is built and tested via GitHub Actions (`.github/workflows/android-ci.yml`). To build
locally you'll need the Android SDK (compileSdk 35) and JDK 17:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```
