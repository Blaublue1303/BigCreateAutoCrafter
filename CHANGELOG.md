# Changelog

> **AI disclosure:** This mod was made with the help of AI (Claude by Anthropic). Analysis, code and texts were largely written by the AI and are tested and published by Blaublue1303.

## [0.5.0]

Made with the help of AI (Claude by Anthropic). Install 0.5.0 on client and server to get everything; 0.4.0 can still connect. Profiles are kept.

**New**
- **Recipes with more than 9 different ingredients** can be ordered at the Stock Keeper on your regions. Create stops at 9 item types per order; region orders now get room for every ingredient of the recipe. Hover the "[+n]" below the order to see the items that do not fit into the 9 slots.
- **Several crafts in one order without a Repackager:** if all ingredients come from one packager, it now packs craft by craft, so every craft arrives in its own package(s). Works for up to 64 crafts per order (server setting `maxCraftsWithoutRepackager`, 0 = off). With ingredients from several packagers you still need a Repackager for more than one craft.
- **The recipe is on every package** of an order for a region. Packages from other storages no longer have to wait for the one that carries the recipe.
- **Clear messages** to the owner when a package cannot be put in: items of something else are left in the crafters, or the package holds several crafts and needs a Repackager.

**Fixes**
- Regions of up to 9 crafters could start with a half-filled grid when the ingredients came from several packagers. They now wait for the whole order, as bigger regions already did.
- Items left behind in the crafters could be mixed into the next big recipe. The package now waits until the crafters are empty.

## [0.4.0]

Made with the help of AI (Claude by Anthropic). Client and server both need 0.4.0. Profiles from older versions are kept.

**New**
- **Shared profiles:** click a profile's icon in the profile menu (or use `/bcac share`) and every player on the server can craft on its regions, in the Stock Keeper and with Factory Gauges. Only the owner can change it. Server setting `allowSharing`.
- **See your setups in the world:** hold Ctrl and look at a Mechanical Crafter. The whole connected group is outlined and its profile, region and address are shown. Green = yours, blue = shared by someone else, yellow = not registered yet. Client setting `highlightRegions`.
- **Find a region again:** right-click a card in the profile menu. The menu closes, the crafters are outlined for 15 seconds and you see how far away they are.
- **"All profiles · Auto"** at the Stock Keeper: uses the smallest fitting region of all your profiles, so you no longer have to switch.
- **Equal setups take turns:** with an automatic choice, equally big regions that each have an address get orders alternately. Client setting `alternateRegions`.
- **Regions can be renamed:** click the name in the profile menu. An empty name goes back to the size.
- The menu tooltip shows the shape of a region and the crafter where the result comes out (gold).
- **`/bcac check`** names the usual reasons why a setup does not craft: no rotation, arrows without one common exit, items left in the crafters, no address, crafters gone. Ctrl + right-click on a registered group shows the same.
- The choice at the Stock Keeper is remembered per world and server.

**Fixes**
- Two recipes for different regions could end up in one order. An order has only one address, so one of them arrived at the wrong crafters. All recipes of an order now use the same region; if a recipe does not fit there, the "+" tells you to send the order first.

## [0.3.0]

Made with the help of AI (Claude by Anthropic).

**New settings**
- Server: `regionCheckSeconds` (how often stored regions are compared with the real crafters, default 5, higher saves server time), `warningIntervalSeconds` (time between two chat warnings, default 60) and `chatWarnings` (switch the chat warnings off; the server log keeps them).
- Client: `scrollToSwitch` (switch the profile by scrolling over the tag; can be turned off if it gets in the way).
- Includes everything from 0.2.1.

## [0.2.1]

Made with the help of AI (Claude by Anthropic).

**Fixes**
- The "gave up waiting" chat message now shows the wait time from the server config instead of a fixed "5 minutes".
- A finished wait is cleared as soon as the package with the recipe has been unpacked.
- Profiles that cannot be decoded (for example written by a newer version) are no longer deleted on the next save; they are kept in the save file unchanged.
- Server check of recipe patterns sent by clients: patterns longer than the largest region the config allows, or without any item, are left to Create's own handling.
- The warning-throttle map no longer grows without limit.
- Clients forget the selected profile when leaving a world; the Factory Gauge address field and the JEI handler no longer assume their objects exist.

## [0.2.0]

Made with the help of AI (Claude by Anthropic). Contains everything from 0.1.7, which was not uploaded on its own.

**Fixes**
- Orders whose ingredients come from several packagers (storages) without a Repackager are now crafted correctly. Before, only the first package carried the recipe and Create filled the others into the crafters one after another, which put items into the wrong crafters "after a while" (multiplayer report). Now all packages of an order use the same recipe. A package without recipe waits in the packager of a registered region until the package with the recipe arrives (0.1.7).
- The owner of a setup gets a chat message when a package waits or cannot be used, instead of a silent wrong craft (0.1.7).
- The region check every 5 seconds no longer loads chunks (0.1.7).

**New**
- Ctrl + right-click takes the package address from a Frogport on the packager in front of the crafters, so you no longer have to type it in.
- Server config `splitOrderWaitSeconds` (default 300): how long a package without recipe waits for the one with the recipe. While it waits, that packager unpacks nothing else. 0 = do not wait.
- Client config `tagOffsetY`: moves the profile tag at the Stock Keeper down, e.g. when another mod draws at the same place.
- All config entries have names in the config screen (English and German).

**Compatibility**
- Runs with NeoForge 21.1.219 or newer, the same minimum as Create 6.0.10 (before: 21.1.250). Tested automatically with 21.1.219.
- If a future Create update changes code this mod needs, the game still starts. The affected feature switches back to Create's own behaviour (the JEI "+" shows a hint) and the log names it, instead of the game refusing to start.

**Other**
- Logo, link to the CurseForge page, longer description and AI note in the mod list.
- The client test (real Minecraft window: Stock Keeper, JEI, profile menu, Factory Gauge) now runs on every change in GitHub Actions, next to 32 GameTests.
- Releases are built and uploaded to CurseForge automatically.

## [0.1.6]

- Stored regions stay in line with the real crafters: checked every 5 seconds, fixed and synced when the setup changed. Name and address are kept.
- A package is not unpacked into a crafter group that is not completely reachable; it waits and is tried again.

## [0.1.5]

- Small recipes are placed at the output of a big setup (the crafter whose arrow points out of the group) instead of the top left corner.
- Network protocol 5: client and server need 0.1.5 or newer.

## [0.1.4]

- License metadata changed to MIT, the license file is included in the jar. No code changes.
