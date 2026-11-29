# KOVA Core

Initial Paper plugin foundation for KOVA SMP.

## Target
- Paper 26.3
- Java 25
- Maven

## Build
Run `mvn clean package`. The plugin JAR will be in `target/`.

## Install
Put `target/kovacore-1.0.0.jar` into the server's `plugins/` folder and restart.

## Implemented in this starter
- `/ec`
- `/craft`
- `/fly`
- `/sign` (opens the sign editor for the sign you are looking at)
- `/spawner` player menu
- `/spawner panel|give|remove|reload` admin-only subcommands
- `/kova` admin GUI to toggle the implemented features

## Important scope note
This is the first buildable foundation, not the complete DonutSMP feature set. The spawner menu is currently a menu shell and the spawner items are not yet connected to virtual mob-drop production, stacking, storage, upgrades, or selling. Economy, auction house, teams, homes, RTP/TPA, leaderboards, crates, chat games, and other planned systems still need their own implementation and testing.

All currently implemented feature toggles are available in `/kova`; further modules will add their own in-game settings panels. No DonutSMP private code or assets are included.
