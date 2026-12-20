# Testing

## Automated in-game test
`.\gradlew.bat runClientGameTest` starts the dev client and creates a world. It then checks the
welcome message, `/bal` formatting, chat username, `/baltop` (45 heads, paging, rank moves with
money, items can't be taken via pickup, shift-click, Q, swap, double-click or middle-click), the
`/rtp` menus, region switching, cancel-on-move, safe landings in the Overworld, Nether and End,
display-name replacement and the Keyall loop. It saves screenshots to
`build\run\clientGameTest\screenshots`; reference shots are in `docs\screenshots`. If you run
`clean` first, add `--no-configuration-cache`.

## Manual checklist

**HUD**
- [ ] The sidebar is on the right, vertically centred, with the vanilla background opacity. There are **no red score numbers**.
- [ ] New layout (default) matches `docs/screenshots/01_hud.png`: username on top, then `$ 24.4M`, star, sword, skull and clock lines with white values.
- [ ] Settings → *Layout* "Old" shows the `DONUT SMP` gradient title, labels, Keyall (ticking) and Team, as in `docs/screenshots/13_old_layout_glyphs.png`.
- [ ] Toggling each line off and on works. *Region footer* adds `EU Central (24ms)`. *HUD* OFF restores the vanilla scoreboard.
- [ ] Set the Keyall duration to `10s` and save (the countdown is visible in the old layout). After it hits 0 you get the `KEYALL »` chat message and a level-up sound, and it restarts.

**Settings and persistence**
- [ ] Right Shift opens the settings over the world. Esc or Cancel discards; Save applies to the HUD and `/baltop` immediately.
- [ ] Money accepts `1500`, `1.5K`, `20M`, `3.2B`, `1T` and shows a live preview. Invalid input turns red and disables Save.
- [ ] The username is validated (3–16, `A-Z a-z 0-9 _`).
- [ ] Quit the game, restart: values, tracked playtime and the Keyall time left are all kept.
- [ ] Right Shift is listed under Controls → *DonutSMP Singleplayer* and can be rebound.

**/rtp**
- [ ] The menu can't be looted: click, shift-click, drag, Q, number keys, F, double-click, middle-click.
- [ ] Overworld → region menu → pick a region: the menu closes, `Teleporting in 5…` appears in the action bar with a tick each second, and the footer region changes.
- [ ] Moving more than about 1 block, or taking damage, cancels with a red message.
- [ ] Overworld lands on dry land, never in water, lava, leaves or ocean. Nether lands below the roof on solid ground with no lava. End lands on an island, never over the void. All of this works without ever having visited the Nether or End, and you take no fall damage.

**/baltop**
- [ ] 45 heads per page, `#1` at top left, arrows at the bottom, page info in the middle.
- [ ] Your entry shows your username, your skin and your money, at the right rank. Change your money in Settings, reopen `/baltop`, and the rank moves.
- [ ] Items can't be taken.

**/bal**
- [ ] `/bal` with $12,500,000,000 prints `You have $12.5B`. `/bal <fake>` prints `<fake> has $…`. An unknown name gives a red error.
