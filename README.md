<p align="center">
  <img src="logo.png" alt="Todo Overlay logo" width="160">
</p>

# Todo Overlay

A configurable on-screen checklist for your **Hypixel SkyBlock** daily tasks, inspired by the to-do overlay of NotEnoughUpdates. It shows what is ready, what is done and when it comes back.

Fabric mod for **Minecraft 26.2** (client side). Written with the help of Claude, an AI assistant made by Anthropic.

> Status: early version, not fully tested. Bug reports are welcome in the Issues tab.

## Features

- **Fetchur**: icon of today's item with the quantity drawn on it
- **Puzzler**: 24 h cooldown after you solve the puzzle
- **Commissions**, **Mithril / Glacite / Gemstone Powder** (daily bonus), **Heavy Pearl**
- **Experiments**: charges left (1/3, 2/3...), recharging on its own, synced when you open the Experimentation Table
- **Rift**: free Rift infusions left, one recharged every 4 hours
- **Ubik's Cube**: 2 h cooldown, orange `Ready!` when you have no Rift teleport left
- **Enchanted Time Clock**: one line per clock (Chocolate Factory, Minions, Pet Training, Pet Sitter, Aging Items, Forge, Greenhouse), 48 h cooldown read from the menu
- **Cookie Buff** and **God Potion**, read from the tab list
- Item icons for every line, with support for resource pack item models

Todo Overlay only reads chat messages, open menus, the tab list and your inventory. It does not automate any action.

## Install

1. Install Fabric Loader and Fabric API (0.152.0+26.2 or newer) for Minecraft 26.2, with Java 25.
2. Put `todo-overlay-<version>.jar` in your `mods` folder (the file without `-sources`).

## Commands

| Command | Effect |
| --- | --- |
| `/todo` | help and task list |
| `/todo hide <task>` / `/todo show <task>` | remove or restore a line (`cookie`, `godpot` or any task id) |
| `/todo done <task>` | mark a task as done |
| `/todo reset <task\|all>` | reset a task, or all of them |
| `/todo icons` | toggle icons |
| `/todo hidedone` | hide finished tasks |
| `/todo pos <x> <y>` | move the overlay |
| `/todo toggle` | show or hide the overlay |
| `/todo debug` | print useful messages and menu titles to adjust patterns |
| `/todo tab` | print the tab list lines used for Cookie / Godpot |
| `/todo reload` | reload `config/todooverlay.json` |

Task ids: `fetchur`, `puzzler`, `commissions`, `experiments`, `mithril_powder`, `glacite_powder`, `gemstone_powder`, `rift`, `ubik`, `heavy_pearl`, `clock_chocolate`, `clock_minions`, `clock_pet_training`, `clock_pet_sitter`, `clock_aging`, `clock_greenhouse`.

## Configuration

- Settings and chat patterns (regex): `config/todooverlay.json`
- Progress: `config/todooverlay-state.json`

Default chat patterns are based on messages seen in game. If one stops matching after a game update, use `/todo debug`, then adjust it in the config and run `/todo reload`.

## Build from source

1. Install a Java 25 JDK and a recent Gradle (9.x).
2. In the project folder: `gradle wrapper` (once), then `./gradlew build` (`gradlew.bat build` on Windows).
3. The jar is in `build/libs/` (use the one without `-sources`).

The GitHub Actions workflow also builds the jar on every push (artifact `todo-overlay-jar`).

If versions need updating, check `loader_version` and `fabric_api_version` in `gradle.properties` against https://fabricmc.net/develop.

## License

MIT. This is a fan-made project and is not affiliated with Hypixel or Mojang.
