# T-657 – Remote key configuration: the user chooses in an interactive menu what long OK, long Back, long Menu and similar remote keys do in the player (e.g. long OK = last channel, long Back = exit, long Menu = quick menu)

## Goal

Let the user decide, in an interactive settings menu, what a long press on a remote key does in the player. Examples: long OK = last channel, long Back = exit, long Menu = quick menu.

This extends the existing colour-key binding system (`ColourKeyLogic.kt`, T-160c) with more triggers. It is the next step of the plan in `docs/tasks/T-207-issue-240-configurable-shortcuts-plan.md`, which decided: reuse the binding list, same action list, same storage string, same runner. Long OK in live TV is hard-wired today (T-173, `LongOkLogic.kt`, register B-164, not device tested).

Out of scope for this task: long press on channel up/down (T-207 says no, because it repeats for zapping) and new player actions beyond the existing action list (T-207 step 4).

## Changes

Planned; each file to be confirmed in the ANALYZE step before implementation.

- `app/src/main/java/com/ipvio/stream/ColourKeyLogic.kt`: more trigger slots (long OK in live TV, long Back, long Menu, later long number keys), defaults (long OK in live TV = last channel, all new slots empty). Storage name stays for compatibility. Reason: the binding model.
- `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`: long OK, long Back and long Menu read their binding instead of calling a fixed action. Reason: player key handling. Note that this is a player-core change (section 5).
- `app/src/main/java/com/ipvio/stream/RemoteNav.kt` (TBD, verify): runner for the new trigger actions. Reason: one runner for TV, phone page and backup.
- `app/src/main/java/com/ipvio/stream/MainActivity.kt` / `RemoteHub` (TBD, verify): wiring of the new triggers. Reason: same runner as the colour keys.
- Settings screen with the "Color keys" block (TBD, verify file): becomes "Shortcuts" with one list of triggers and one action picker per trigger. Reason: user-facing configuration.
- Phone remote page (TBD, verify file): same list on the phone. Reason: the phone can already edit the colour keys.
- `app/src/main/java/com/ipvio/stream/Dict*.kt` (TBD): new English labels with translations in all UI languages. Reason: the UI has ten languages (CLAUDE.md section 4).
- `app/src/test/java/com/ipvio/stream/ColourKeyLogicTest.kt` (TBD, verify name): JVM tests for old 8-line strings, new slots, defaults. Reason: CLAUDE.md section 17.
- `docs/BEHAVIOUR-REGISTER.md`: new entries for the configurable long-press behaviour, with device test steps. Also B-164 stays not device tested until checked on a device. Reason: CLAUDE.md section 7a.

## Not changed

- SharedPreferences names and keys: `ipvio_general`, key `colour_keys`. The new slots are appended to the same stored string. No new preference file or key.
- Backup JSON keys and `Backup.kt` list `NAMES`. The binding string is read and written as it is today.
- Phone-remote routes and parameters: `/r`, `/b/CODE`.
- Manifest components (activities, receivers, services).
- German UI texts used as translation keys (`I18nCore`, `DictJ`, `DictNl5`). New texts are added as English column entries only in the way the existing dictionaries do.
- Digits, channel up/down, play/pause, Menu key default behaviour, and short press of OK. Only the long-press path changes.
- `LongOkLogic.kt` (T-207 step 2 says it stays untouched; the long OK action is read from the binding instead).
- Playlist sources (Xtream, Stalker, M3U) and EPG.

## Acceptance criteria

1. A new settings list shows every long-press trigger with its current action and lets the user pick another action from the same list used by the colour keys.
2. With default settings, long OK in live TV still switches to the last watched channel (same as B-164).
3. A long press on Back or Menu in the player runs the action chosen by the user, and a short press keeps its current behaviour.
4. Empty trigger slots do nothing. A long press with no binding behaves as before the change.
5. Triggers do not run while a menu, panel, dialog, the guide or the channel list is open.
6. An existing `colour_keys` string with 8 lines is read unchanged; a backup made before the change restores without loss.
7. A backup made after the change contains the new slots and restores them on another device.
8. The phone remote page shows and edits the same list as the TV settings.
9. All new texts exist in every UI language with English labels; no German label is shown on an English device.
10. JVM tests for the logic (old string, new slots, defaults, empty slot) pass in CI.
11. `docs/BEHAVIOUR-REGISTER.md`, `docs/FEATURES.md`, `CHANGELOG.md` and `docs/WEBSITE.md` are updated in the same pull request.
12. `.claude/scripts/behaviour-check.sh`, `.claude/scripts/ui-check.sh` and `.claude/scripts/focus-check.py` run and their results are reported.

## Risks

- Player key handling is shared by every overlay. A wrong branch can change the short press of OK, Back or Menu.
- Long-press timing differs between remotes (Fire TV, Google TV, Mi Box). The system long-press time and the repeat-count rule in `LongOkLogic` may not be the same on every device.
- Which keys a Fire TV remote delivers to the app is **unverified** beyond the keys already used.
- Long Back may compete with the existing rule that holding Back ends Simple Mode (B-441 and related entries). **Unverified** until checked in the register.
- Long Menu may compete with the quick menu. **Unverified** which key the quick menu uses on each remote.
- Step 2 (player change) depends on T-173 (B-164) being device tested first. Without that, a failure cannot be placed.
- Ten UI languages: new strings need translations; machine translations are **unverified** until checked by native speakers.
- Simple Mode: the new behaviour must be off or unchanged there (to be confirmed in ANALYZE).

## Documentation

- `docs/FEATURES.md`: a new entry for configurable remote keys.
- `docs/BEHAVIOUR-REGISTER.md`: new entries and the check of B-164 and any affected Back and Menu entries.
- `docs/PLAYER.md`: the long-press triggers in the player.
- `docs/TESTING.md`: the new JVM test class.
- `CHANGELOG.md`: entry under `## Unreleased`.
- `docs/WEBSITE.md`: a row for the new settings page and the new menu path (CLAUDE.md section 20).
- `docs/tasks/T-207-issue-240-configurable-shortcuts-plan.md`: link to this task.

## Test results

- Behaviour check (`.claude/scripts/behaviour-check.sh`): not run
- UI check (`.claude/scripts/ui-check.sh`): not run
- Focus check (`.claude/scripts/focus-check.py`): not run
- Untranslated check (`untranslated-check.py`): not run
- JVM unit tests: not run (Gradle is not available in this environment)
- Device test on TV (Android TV / Google TV / Fire TV): not run
- Device test on phone and phone remote page: not run

## Status

Needs maintainer approval before implementation.

planned
