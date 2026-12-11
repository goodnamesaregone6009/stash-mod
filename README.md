# Stash (singleplayer)

`/stash` opens a 6-row chest.
- Put items in by shift-clicking them from your inventory (or placing them by hand).
- Left-click an item in the stash: you get a full copy on your cursor, original stays.
- Right-click: a copy of 1 item.
- Shift-click an item in the stash: takes it out normally (removes it).

Singleplayer only: client-environment mod, and the command refuses on dedicated servers.
Contents last for the game session (not saved to disk yet).

## Build
Easiest: generate a fresh project at https://fabricmc.net/develop (Minecraft 26.2, Mojang mappings,
package com.example.stash, mod id "stash"), then replace its src/ folder and fabric.mod.json
with the ones here. Then run:

    ./gradlew build

Jar: build/libs/stash-1.0.0.jar  (NOT the -sources jar). Needs Java 25 and Fabric API in your mods folder.
