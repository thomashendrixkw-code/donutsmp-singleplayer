# DonutSMP Singleplayer

A Fabric mod for **Minecraft Java 1.21.11** that makes a normal singleplayer world look and feel
like you're playing on DonutSMP: the sidebar, `/rtp`, `/baltop`, `/bal`, a tab list with a
player count, and server-style chat. Everything runs locally in your own world. You only need
Fabric API, and cheats don't have to be on.

> Fan-made project, **not affiliated with or endorsed by DonutSMP**. It doesn't connect to any
> server; it only changes how your own singleplayer world looks.

![Sidebar](docs/screenshots/01_hud.png)

## Features

### Sidebar scoreboard
- Looks like the real DonutSMP sidebar: your username on top, then coloured icons with your
  **money, shards, kills, deaths and playtime**. There are no red score numbers.
- Money is formatted like the server: `$999`, `$1.2K`, `$15.3M`, `$2B`.
- Playtime is tracked for real and saved between sessions. You can add an offset or set a fixed value.
- An **old layout** is available too: "DONUT SMP" gradient title, labels, a looping **Keyall**
  countdown, Team and a region/ping footer.

![Old layout](docs/screenshots/13_old_layout_glyphs.png)

### `/rtp`: random teleport
- Chest menu with Overworld, Nether and End, plus a region picker (EU Central, EU West, NA East,
  NA West, Asia, Oceania). Each region sends you to a different part of the world.
- 5-second countdown with ticking sounds. It cancels if you move or take damage.
- Always lands on a **safe spot**: no water, lava, leaves, cactus or void. In the Nether you land
  below the bedrock roof. It works even if you have never been to the Nether or End.
- Chunks load in the background, so the game doesn't freeze. You take no fall damage on landing.

| Menu | Region picker |
|---|---|
| ![RTP menu](docs/screenshots/07_rtp_menu.png) | ![Regions](docs/screenshots/08_rtp_regions.png) |

### `/baltop`: money leaderboard
- 45 player heads per page, ranked by balance, with page arrows.
- About 200 fake players with realistic names and balances (top players have tens of billions).
  Balances slowly change over time.
- **You** appear at the right rank with your own skin, and you move up or down when your money
  changes.
- Items in the menus can't be taken.

![Baltop](docs/screenshots/05_baltop.png)

### Settings (Right Shift)
Change your username, money (`1.5K`, `20M`, `3.2B`… are accepted), shards, kills, deaths,
playtime, region, ping and Keyall timer. You can also switch any sidebar line on or off, pick the
layout and regenerate the leaderboard. Changes apply instantly and are saved.

![Settings](docs/screenshots/04_settings.png)

### Server feel
- Your chat messages, advancements and death messages show your chosen username.
- The tab list has a DonutSMP header and footer with a fake online player count.
- A welcome message is shown when you join your world.

![Tab list](docs/screenshots/02_tablist.png)

## Install

1. Install **Fabric Loader for 1.21.11** with the [Fabric installer](https://fabricmc.net/use/)
   (Client tab).
2. Download **`donutsp-x.y.z.jar`** from the [Releases](../../releases/latest) page.
3. Download **Fabric API** for 1.21.11 from
   [Modrinth](https://modrinth.com/mod/fabric-api/versions?g=1.21.11).
4. Put both jars in your mods folder (`%APPDATA%\.minecraft\mods` on Windows).
5. Start the `fabric-loader-1.21.11` profile and open a singleplayer world.

## Commands

| Command | What it does |
|---|---|
| `/rtp` | Opens the random teleport menu |
| `/rtp overworld` · `/rtp nether` · `/rtp end` | Teleports directly (overworld uses your current region) |
| `/baltop [page]` | Opens the money leaderboard |
| `/bal` · `/balance` · `/money` | Shows your balance |
| `/bal <player>` | Shows a leaderboard player's balance |

**Right Shift** opens the settings. You can rebind it in Options → Controls → *DonutSMP Singleplayer*.

## Configuration

Everything is saved in `.minecraft/config/donutsp.json`. Most options are in the in-game
settings. The file also has a few extras: RTP radius per dimension, max search attempts, cooldown,
fall protection, and the full fake-player list, which you can edit by hand. Edit it while the game
is closed.

## Build from source

You need **JDK 21**.

```powershell
git clone <this repository>
cd donutsp
.\gradlew.bat build
```

The jar is in `build\libs\`. Other tasks:

```powershell
.\gradlew.bat test                 # unit tests
.\gradlew.bat runClient            # start Minecraft with the mod
.\gradlew.bat runClientGameTest    # automated in-game test with screenshots
```

- [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md): code structure, design decisions, mixins and how RTP and the menus work.
- [docs/TESTING.md](docs/TESTING.md): the automated in-game test and a manual checklist.

## License

[MIT](LICENSE)
