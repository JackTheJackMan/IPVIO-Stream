# T-657: Sports Hub section on the website home page

Status: done on the website branch (not published), not a change of the app. Asked for by the maintainer.

## Goal

The home page of the website shows more of the Sports Hub: a list of what the hub does and a gallery of its screens.

## Affected files (branch `gh-pages`, local worktree; not pushed)

- `_src/home.py`: the Sports Hub card gets its list (`sh`) and the picture numbers 16, 31, 32, 34, 35, 36, 37.
- `_src/lang/<code>.py` (eight languages): the same list and the picture labels 31, 32, 34 to 37.
- `_src/screens.py`: the click-through preview's Sports tab shows the same screens (no click areas yet).
- `_src/shots.py`: picture labels 31, 32, 34 to 37 (English and German).
- `_src/static/home.css`: style of the list.
- `_src/build.py`: the check that every language has the same number of list entries (`sh`).
- Pictures: `img/shots/16, 31, 32, 34, 35, 36, 37` (1920 x 1080 and small versions), from the maintainer's screenshots.

## Acceptance criteria

- The Sports Hub card lists eight points in all ten languages; the build stops if one language misses an entry.
- The gallery shows the overview big and six screens small; a missing picture is left out, as before.
- No app code, no setting, no key changes.

## Not done

- Channels screen (number 7): not yet in the maintainer's screenshots (still loading when taken).
- Click areas for the new screens in the preview.
- Translations of the new picture labels are assistant translations, not checked by native speakers.
- Publishing the branch `gh-pages` needs the maintainer's approval (CLAUDE.md section 20).

## Test steps (website)

1. Run `python3 _src/build.py` in the `gh-pages` branch: it must finish without "Build stopped".
2. Open the home page, scroll to "Sports Hub": the list has eight points and seven pictures.
3. Open `/de/`, `/fr/` and `/ar/`: the same section in the language, Arabic right to left.
4. On a phone width, the gallery shows three small pictures per row.
