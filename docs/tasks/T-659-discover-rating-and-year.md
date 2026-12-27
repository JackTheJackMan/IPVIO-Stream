# T-659: Discover asks for rating and period

## Goal
Maintainer: choose a rating and a year in Discover; the user can always answer "Any".

## Approved plan
Two more questions after "Movie or series?". Rating: Any, 6, 7, 8 (TMDB, at least 20 votes). Period: Any, last 2 years, 2020 and
later, 2010s, 2000s, before 2000. The pool cache gets the year (format 2, rebuilt once). Approved by the maintainer.

## Changes
`DiscoverLogic.kt`, `DiscoverScreenLogic.kt`, `DiscoverFlowLogic.kt`, `DiscoverFlow.kt`, `DiscoverScreen.kt`,
`DiscoverPool.kt`, `DiscoverPoolLogic.kt`, `DictT377.kt`, tests. The plan said "New (2025-2026)"; the label is
"Last 2 years" so that it does not go stale.

## Acceptance criteria and device test steps
1. Discover > "Let's go": six questions; "Any" is preselected on rating and period; Back walks all six.
2. "8 and up" and "2010s": every result has that rating and a year from 2010 to 2019.
3. A narrow choice shows "Show any year" / "Show any rating"; each widens the results.
4. Leave and reopen: "Same as last time" lists rating and period when they were not "Any".
5. First opening after the update: results appear (the cache is rebuilt once).
6. Phone: the six step numbers fit the width. TV with Arabic or Russian: no label cut.

## Risks
Titles without a year or with fewer than 20 votes are left out when a choice is made. "More like this" ignores both choices
(as it ignores the genre). The row on the Android TV home screen ignores them too.

## Documentation
CHANGELOG, B-987, TESTING T538, FEATURES, ADR 0011 (unchanged: the cache is versioned), WEBSITE row.

## Test results
`testDebugUnitTest` 4,849 tests, 0 failed, 3 skipped; `assembleDebug` succeeded. behaviour-check, ui-check, focus-check,
untranslated-check, protected-check clean. Android Lint not run.

## Status
Implemented, not device tested.
