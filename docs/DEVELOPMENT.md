# Development notes

| | |
|---|---|
| Minecraft | 1.21.11 |
| Fabric Loader | 0.20.1 (works with ≥ 0.17) |
| Fabric API | 0.141.7+1.21.11 |
| Java | 21 |
| Mappings | Official Mojang mappings (`loom.officialMojangMappings()`). Yarn ends at 1.21.11. |
| Build | Fabric Loom 1.14.10, Gradle 9.2.1 (wrapper included) |

## Design decisions

Every colour is in `common/Colors.java`.

1. **Sidebar: the new layout is the default** and is copied pixel for pixel from a real DonutSMP
   screenshot. The username is on top in `#FCFCFC`. Each line below is a coloured icon, a space
   and the value in `#FCFCFC`: `$ 24.4M`, `★ 277`, `🗡 59`, `☠ 144`, `⌚ 7d 3h`. There are no labels,
   no Keyall/Team lines and no footer. The icon colours were sampled from the screenshot: `#00FC00`,
   `#A303F9`, `#FC0000`, `#F97603`, `#FCE300`. The **old layout** (DONUT SMP gradient title, labels,
   coloured values, Keyall, Team) is still in Settings → *Layout*. The region/ping footer can be
   turned on in either layout.
2. **Icons** are white textures tinted with the line colour. Their shapes are traced from the
   screenshot (the `$` is the vanilla font glyph). The Unicode glyphs are still available
   (Settings → *Texture icons* OFF).
3. **Number formatting** truncates and never rounds up. `1,250 → 1.2K` and
   `999,999 → 999.9K` (never `1000K`). Values above T keep the T suffix.
4. **Regions** are 60° sectors around 0,0, inside the configured overworld radius. EU Central is
   0–60°, EU West is 60–120°, and so on. Picking a region in the `/rtp` menu also sets the fake
   ping to that region's typical ping (EU Central 24 ms … Oceania 296 ms). You can still override
   the ping in Settings.
5. **Keyall and playtime** run on integrated-server ticks, so they pause when the game is paused,
   like the world does. Both are saved, so they carry on after a restart.
6. **Fake heads** are plain player heads (the vanilla default, Steve). There are no network
   lookups unless you enable *Look up real skins*. Your own head shows your skin.
7. **Chat**: with *Username in chat/messages* on, your chat message is cancelled and re-broadcast
   as a system message, `Username: message`. Chat signing does not matter in singleplayer.
8. The same toggle makes advancement, death and join/leave messages use your username, through
   `PlayerMixin`. Your real account name, UUID and save data are untouched.
9. The **HUD only shows in singleplayer**. Its data (Keyall, playtime) comes from the integrated
   server.
10. Deaths go up by one automatically when you die (toggle: *Auto-count deaths*). Kills, shards
    and money are manual.
11. Menu titles are dark gray (the vanilla container title colour) in small caps:
    `ʀᴀɴᴅᴏᴍ ᴛᴇʟᴇᴘᴏʀᴛ`, `ꜱᴇʟᴇᴄᴛ ᴀ ʀᴇɢɪᴏɴ`, `ʙᴀʟᴀɴᴄᴇ ᴛᴏᴘ`. Fillers are gray glass for `/rtp` and
    black glass for `/baltop`, with no tooltip.

## Where each feature lives

```
src/main/java/com/donutsp/              <- runs on the integrated server + shared code
├── mixin/PlayerMixin.java               display name -> your username in server messages
├── DonutSP.java                         entrypoint: config, commands, events, chunk ticket type
├── common/
│   ├── Colors.java                      ALL colours (edit here)
│   ├── DonutFormat.java                 $12.5B formatting + 1.5K/20M parsing (+ main() demo)
│   ├── DurationFormat.java              "2d 4h", "47m 13s", parsing "1h 30m"
│   ├── SmallCaps.java, Text.java        small caps + gradient/colour helpers
│   ├── Messages.java                    DonutSMP-style chat messages
│   ├── Region.java                      regions, sectors, typical ping
│   ├── ServerTicker.java                playtime, Keyall loop, drift, autosave, RTP ticking
│   ├── ServerFeel.java                  chat name, join message, welcome message
│   ├── FakeOnline.java, Profile.java, Sounds.java
├── config/  DonutConfig.java, ConfigManager.java     config/donutsp.json (Gson)
├── command/ RtpCommand, BaltopCommand, BalanceCommand
├── gui/     LockedChestMenu (click-proof chest), RtpMenus, BaltopMenu, MenuItems
├── rtp/     RtpManager (warmup, cancel, teleport), SafeSpotFinder (async chunk search), RtpDimension
└── leaderboard/ Leaderboard (ranking + drift), FakePlayerGenerator (seeded names/balances)

src/client/java/com/donutsp/client/     <- client only
├── DonutSPClient.java                   keybind, HUD registration, tab list header/footer
├── hud/SidebarHud.java                  the sidebar (vanilla sidebar geometry)
├── gui/SettingsScreen.java              Right Shift settings screen
└── mixin/ GuiMixin, PlayerTabOverlayMixin

src/main/resources/assets/donutsp/       lang/en_us.json, textures/gui/*.png (8x8 icons), icon.png
src/test/java/                           JUnit tests (formatting, generator)
src/gametest/java/                       automated in-game test (not shipped in the jar)
```

### Fabric API hooks used (no mixin needed)
- HUD: `HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, …)` draws our sidebar
  when enabled and falls back to the vanilla scoreboard otherwise.
- Keybind: `KeyBindingHelper` + `KeyMapping.Category.register(donutsp:main)`, the 1.21.9+ category API.
- Commands: `CommandRegistrationCallback` (no `.requires` = permission level 0).
- Ticking: `ServerTickEvents.END_SERVER_TICK`, `ClientTickEvents.END_CLIENT_TICK`.
- Chat: `ServerMessageEvents.ALLOW_CHAT_MESSAGE`.
- RTP cancel / fall protection / death count: `ServerLivingEntityEvents.AFTER_DAMAGE`, `ALLOW_DAMAGE`, `AFTER_DEATH`.
- Teleport: `ServerPlayer.teleport(new TeleportTransition(level, pos, Vec3.ZERO, yaw, pitch, DO_NOTHING))`.
  This works for dimensions you never visited.

### Mixins (three in total, all small)
| Mixin | Why |
|---|---|
| `PlayerMixin` (server side) → `Player#getDisplayName` (`@ModifyExpressionValue` on `getName()`) | No API exists for a player's display name. Advancement, death and join/leave messages are built from it, so only the inner name is swapped for your username. Team colours and the hover card stay. |
| `PlayerTabOverlayMixin` → `PlayerTabOverlay#getNameForDisplay` | No API exists for the tab-list name. It swaps the name of *your* entry (matched by UUID) for your configured username. |
| `GuiMixin` → `Gui#renderTabList` (`@ModifyExpressionValue` on `isLocalServer()`) | Vanilla hides the tab list in singleplayer when you're alone. With the DonutSMP tab list on, this makes the check read `false`, so Tab shows the header/footer. Uses MixinExtras, which ships with Fabric Loader. |

### How the GUIs stay click-proof
`LockedChestMenu` extends `ChestMenu`, and its `clicked(...)` **never calls `super`**. Pickup,
shift-click (`QUICK_MOVE`), drag (`QUICK_CRAFT`), drop (`THROW`), hotbar/offhand swap (`SWAP`),
double-click (`PICKUP_ALL`) and creative middle-click (`CLONE`) therefore do nothing on the
server. Plain clicks on menu slots go to a handler. `quickMoveStack` returns empty, and
`canDragTo`/`canTakeItemForPickAll` return false. The vanilla click handler sees that the client's
prediction is wrong and re-syncs the slots, so items snap back at once.

### How RTP avoids freezing
`SafeSpotFinder` registers its own chunk ticket type (`donutsp:rtp`) and keeps up to 3 candidate
chunks in flight. Each tick it calls `ServerChunkCache.getChunkNow`, which never blocks, so
loading and generation happen on the chunk worker threads. 16 random columns are tested per loaded
chunk. Once a spot is found, the 5×5 chunks around it are pre-loaded the same way, which removes
the usual lag spike when you arrive in a new dimension. The search runs *during* the warmup, so the
teleport usually fires right at 0.
