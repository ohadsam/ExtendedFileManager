---
name: release-checklist
description: Run this after implementing any phase or fix in the Extended File Manager repo (ohadsam/extendedfilemanager), before considering the work done. Covers the recurring "wrap up a batch of changes" checklist — 4x persona code review (system architect, UI expert, UX expert, QA architect), version bump, What's New, docs, user guide (assets/help.html) + InfoButton sync, skills, RTL/localization check, security/permission review, CI-green gate, and merge. Invoke by name ("run the release checklist") or whenever a user asks to finish/ship/wrap up/close out a change in this repo.
---

# Release checklist

This repo (a native Android app, Kotlin + Jetpack Compose, built entirely through GitHub Actions
CI since the dev sandbox has no Android SDK and no network access to Google's Maven repo — see
`CLAUDE.md`) has one recurring closing ritual for every batch of changes — a phase from
`docs/PLAN.md`, or a standalone fix. Do not skip a step and do not reorder them — later steps
assume earlier ones are done (the version bump needs the review's fixes already applied; the merge
needs CI green).

If a step turns up nothing to do, say so explicitly and move on — don't pad an entry just to have
written something. This is a new project: don't invent war-stories or "this happened before"
claims that aren't true yet. As real incidents happen, add them to the relevant step below the
same way `system_diagram`'s own release-checklist grew concrete, specific entries over time (see
step 9) — that's how this file is supposed to accumulate value.

## 1. Code review — 4 separate persona passes, every time

Not one merged skim. Each persona looks for different things; do all four, in order:

1. **System architect.** Re-read every changed/added file. Does it respect the package layout in
   `CLAUDE.md` (data/domain/ui separation)? Does every mutating file operation route through the
   shared confirmation component and emit an audit event (once Phase 3 exists)? Any new dependency
   justified and pinned in `gradle/libs.versions.toml` (no stray version strings inline)? Any new
   background work correctly scoped to WorkManager rather than a raw thread/coroutine that dies
   with the process -- unless it's a short-lived, user-initiated poll (e.g. watching a
   `DownloadManager` download finish) tied to a `ViewModel`'s own scope, where the actual durable
   work is already owned by a system service that survives process death on its own; name which
   case it is rather than assuming WorkManager is always required. Flag anything that quietly
   widens permissions (a new `MANAGE_EXTERNAL_STORAGE` request, a new broad `<uses-permission>`)
   without an in-app justification screen. Also, per `CLAUDE.md`'s conventions: is there new logic
   that duplicates something an existing repository/component already does (should it be promoted
   to `internal` and reused instead)? Is any file/function large enough that it's doing more than
   one job (a real split, like `ui/feature/browse/`'s, not just a threshold dodge)? **Count every
   changed file's top-level/member function count against detekt's `TooManyFunctions` thresholds
   (`thresholdInFiles: 20`, `thresholdInClasses: 25` per `config/detekt/detekt.yml`) by hand** --
   a file sitting a few functions under the limit before a batch can cross it silently; a real
   grep (`grep -cE "^(private |internal )?fun " <file>`) catches this before CI does, and the fix
   is the same file-split this item already calls for. **Any edited `.xml` (manifest, resources,
   `res/xml/*`): grep the file for a literal `--` inside an `<!-- -->` comment.** XML comments
   cannot contain `--` anywhere in their body, even as part of a longer dash -- this compiles
   clean by eye but fails `aapt2` at build time; the Kotlin KDoc "--" em-dash convention this
   project uses everywhere does not carry over to XML, and the fix is a plain hyphen or colon
   instead. **Any edited `.github/workflows/*.yml`: grep every `if:` line for a bare `secrets.`
   reference.** The `secrets` context is not available in a job- or step-level `if:` at all --
   GitHub rejects the *entire workflow file* at parse time, before scheduling any job (the
   tell-tale symptom: the run completes instantly with conclusion "failure", zero jobs ever
   created, and the run's displayed name falls back to the file path because GitHub couldn't even
   read the `name:` field). Route the secret through that step's own `env:` first, then test
   `env.SOME_VAR` in `if:` instead. **Splitting a function/composable out of a file to fix
   `TooManyFunctions` (item above): check every symbol the moved code calls that still lives in
   the old file.** Kotlin's top-level `private` is file-scoped, not package-scoped, unlike Java's
   package-private -- a helper the moved code already called that used to be fine as `private`
   now needs `internal` (or it won't compile at all, caught only by the Kotlin compiler step
   nested inside the "Android Lint" CI step, not by ktlint/detekt). **A deprecated platform API
   call gated behind its own `Build.VERSION.SDK_INT` check still needs its own Lint suppression,
   separate from the Kotlin compiler's.** E.g. `TileService#startActivityAndCollapse(Intent)`:
   `@Suppress("DEPRECATION")` silences the Kotlin compiler's warning, but Android Lint flags the
   same call site under its own issue ID (`StartActivityAndCollapseDeprecated`) regardless of the
   surrounding SDK-version guard -- both annotations are needed together,
   `@Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")`, whenever a deprecated overload
   is the only one available for the branch that must support it. **A repository/ViewModel method
   that already works against this app's own granted SAF trees may already work unchanged against
   an arbitrary external Uri (a share-sheet/"Open with" source) too -- check whether it ever calls
   `PathGuard`/looks up a DocumentsContract document id on the *source* side before writing a new
   code path.** If it only does that on the destination (as `ArchiveRepository.extract()` and
   `FileOperationsRepository.copy()` both do -- they reach the source purely through
   `ContentResolver`/`DocumentFile.fromSingleUri()`, which impose no SAF-provider requirement),
   reuse it as-is rather than duplicating file-I/O logic for the new entry point. Does a non-obvious piece of logic (a
   platform quirk, a workaround, a deliberate scope boundary) have a short comment explaining why,
   and is anything commented that didn't need it (self-explanatory code restated in prose)?
2. **UI expert.** Compose conventions: no business logic inside composables, state hoisted
   correctly, previews (`@Preview`) added for new non-trivial screens, Material 3 components used
   consistently with the rest of the app, dark theme and dynamic color (Android 12+) both checked.
   Icons/spacing consistent with sibling screens.
3. **UX expert.** Is the flow discoverable and forgiving? Every destructive action confirmed
   (item 9 of the product brief) with a warning that actually says what will happen, not a generic
   "Are you sure?". Empty states, loading states, and error states all present — not just the happy
   path. Touch targets sized for mobile. RTL: mirror-check any new screen in Hebrew (see step 4)
   before calling this pass done.
4. **QA architect.** Is the change actually tested (unit tests for new domain/data logic, not
   deferred to "later")? Are edge cases covered (empty folder, permission denied, huge file,
   duplicate names, file deleted externally mid-operation)? Does anything here need a security or
   performance test per `docs/PLAN.md` Phase 20's categories, even ahead of that phase, because this
   change is security/performance-sensitive on its own (hashing, encryption, protected-path checks)?

Fix everything found before moving on. If a pass finds nothing, say so and continue.

## 2. Version + What's New

- Bump `versionName`/`versionCode` in `app/build.gradle.kts` (semver: features → minor, fixes-only
  → patch; bump `versionCode` every release regardless).
- Add an entry to `docs/CHANGELOG.md` (create it on the first release if it doesn't exist yet) —
  short, user-facing highlights, not implementation detail. Also add a matching
  `WhatsNewEntry` (`ui/feature/whatsnew/WhatsNewEntry.kt`, keyed by the new `versionCode`) when
  this batch is user-visible enough to deserve one — the in-app "What's New" sheet Phase 15 built.

## 3. Docs

- `docs/PLAN.md` — tick the phase's checkbox/status, adjust later phases if this batch changed the
  plan's assumptions.
- `CLAUDE.md` — update the package layout / conventions section if this batch introduced a new
  pattern future work should follow.
- `README.md` — update if this batch is user-facing enough to change what a new contributor/user
  needs to know.
- `docs/CHANGELOG.md` — see step 2.

## 4. Localization & RTL (Hebrew + English)

Every batch checks this explicitly, even when the answer is "nothing to do":

- Any new user-facing string added to `values/strings.xml` **and** `values-he/strings.xml` — no
  hardcoded strings in composables.
- Any new screen/component visually checked (or at minimum reasoned through) in RTL layout —
  Compose's `LocalLayoutDirection` should mirror automatically for standard layouts, but anything
  using explicit `start`/`end` vs. `left`/`right`, custom icons implying direction (arrows, chevrons),
  or manual offsets needs an explicit check.
- Once Phase 14 lands full RTL infrastructure, this step also covers running its verification
  routine.

## 5. User guide & info buttons

This app carries its own documentation, and it goes stale exactly like code does if nobody is
assigned to update it — so this step runs every batch, not just when Phase 2 or 18 are the ones
landing:

- **`app/src/main/assets/help_en.html` + `help_he.html`** (the in-app user guide, reached from
  Settings → Help — see Phase 2 and `docs/PLAN.md`; there is no single `assets/help.html`, it's
  these two locale-specific files, kept in sync with each other): does this batch add, change, or
  remove anything a user would notice? If so, its section needs a matching update — a new feature
  gets a new section (with an `id`), a changed flow gets its existing section corrected, a removed
  feature gets its section removed. Verify every TOC/internal anchor still resolves to a real
  section the same way `system_diagram`'s own checklist checks its help file (extract `href="#x"`
  and `id="x"` values, diff them) — a stale anchor is easy to introduce and easy to catch this way.
  **As of v0.46.0 this guide is already several phases stale** (its "Coming soon" section still
  lists CRUD/extract/duplicates/previews/favorites/storage-cleanup as unshipped, though all of
  Phases 3-19 shipped long ago) — catching that whole backlog up is a separate, larger task than
  any single batch's own wrap-up; don't silently patch just the current batch's feature into a
  guide that's already this far behind without flagging the pre-existing gap to the user first.
- **Every `InfoButton`** (the ⓘ contextual-help component from Phase 2): does this batch touch a
  screen that already has one? Re-read its copy against the screen's actual current behavior — an
  info button describing last month's flow is worse than no info button, because it actively
  misleads. Does this batch add a screen or action non-obvious enough to deserve a new one? Add it,
  short and specific, with a link into the relevant `help.html` section — not every screen needs one
  reflexively, but don't skip a genuinely non-obvious new flow either.
- If neither applies (an internal refactor with no user-visible change), say so explicitly and move
  on — this step exists to catch drift, not to force an edit every time.

## 6. Security & permissions review

- Any new file-system access path checked against the protected-path rules (once Phase 11 exists) —
  or explicitly flagged as needing Phase 11 if this batch predates it and touches raw file I/O.
- Any new data written to disk (prefs, cache, DB) — does it belong in `EncryptedSharedPreferences`/
  Keystore-backed storage, or is plaintext genuinely fine for this data?
- Any new dependency checked for known vulnerabilities (once the Phase 11/18 CI scanning job exists,
  confirm it actually ran clean for this change).
- Any new permission with a real "is this actually enforced" story, not just a manifest line — e.g.
  `REQUEST_INSTALL_PACKAGES` only matters once there's real signature verification refusing a
  mismatched install, not just the permission existing.
- **A new secret/credential/keystore dependency (CI signing secrets, API tokens, anything a build
  now reads from the environment) is a human-only provisioning step.** Wire the code to read it
  when present and degrade to today's behavior when absent (never fabricate a placeholder value,
  never commit one, never invent one "to make it work"), then flag exactly what needs provisioning
  and why in `CLAUDE.md` — generating/storing the real thing is a durable, often irreversible
  decision (a lost signing key means no future release can ever update an old install) that belongs
  to whoever owns the repo, not to a sandbox session.

## 7. Skills — including a self-review of this checklist

Check whether `.claude/skills/` need updating given the change. **Then, explicitly and every time,
ask whether this checklist itself needs updating** — did this batch teach it something new (a real
gotcha, a recurring pattern, a step that was missing or wrong)? If so, add a concrete section the
way this file's steps are written (specific, not generic). If not, say so explicitly.

## 8. Tests

- Add/extend unit tests for any new domain/data logic (MockK + Turbine + coroutines-test, per
  `CLAUDE.md`).
- Note in the PR/summary which parts still need instrumented/E2E coverage (Phase 20) if this batch
  can't get it yet.
- **This sandbox cannot run any Gradle task locally** (no Android SDK, no network to Google's Maven
  repo — see `CLAUDE.md`). "Tests pass" means CI (`android-ci.yml`) is green on the pushed branch,
  not a local run. Push, then watch/wait for CI rather than claiming success from a local build.

## 9. Merge

This repo's convention: feature branch → push → open (or update) a PR → CI green → merge into
`main`. Do not push directly to `main` except for the very first bootstrap commit that established
it (the repo started empty). If `main` has moved since the branch was cut and a merge conflict
appears, resolve it for real — don't force-push over someone else's work.

## Store - update "OS APPs & Downs" (every shipped version)
The owner's app store (repo `ohadsam/os_app_store`, https://ohadsam.github.io/os_app_store/) must always show this app's latest version.
1. After the release is live (APK release / Pages deployed), find the app's entry in `web/data/apps.json` (its `source` block says which file here holds the version).
2. Preferred: trigger the store's sync - GitHub Actions -> "Sync catalog" -> Run workflow in `ohadsam/os_app_store` (or `mcp__github__actions_run_trigger` workflow `sync-catalog.yml`). It reads this repo's version + CHANGELOG and updates version, update date and what's-new.
3. If this session can write to the store repo instead: edit the entry (`version`, `updated`, `whatsNew` he + en, `links` if the APK name/URL changed, new `shots`), run `npm test` there, push to `main`.
4. If the change is user-visible, re-capture screenshots (`web/art/shots/<id>/`) from this app's e2e/journey images.
5. A changed APK file name, package id, min Android, platforms or install flow also changes the entry (`links.apk`, `apk.*`, `platforms`). Say in the report that the store was updated (or why not).

## Done means

- All four persona review passes ran and every finding was fixed, not just noted.
- Version bumped, changelog updated.
- All doc surfaces reviewed (even if some needed no change — say so).
- `assets/help.html` and every `InfoButton`'s copy checked against this batch's actual behavior
  (even if the answer was "nothing to do").
- Localization/RTL checked for any new string or screen.
- Security/permissions review done for any new file-system or storage access.
- Skills reviewed, including this checklist itself.
- New logic has unit tests; CI (`android-ci.yml`) is green on the pushed branch — not just "would
  probably pass locally."
- Branch pushed, PR opened/updated (or merged, per the convention above).

## Publish the APK (when a version is meant to be installed)
Run the **Release build** workflow (`release.yml`) after CI is green on `main` and `versionCode` was bumped: it needs the four `KEYSTORE_*` / `KEY_*` Actions secrets and publishes `ExtendedFileManager.apk` (+ `.sha256`) to GitHub Releases; verify `releases/latest/download/ExtendedFileManager.apk` downloads and its checksum matches. Then the store step above.
