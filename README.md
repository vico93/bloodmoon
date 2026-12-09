# Bloodmoon

Bloodmoon is a from-scratch Fabric remake of the [original Forge mod](https://legacy.curseforge.com/minecraft/mc-mods/bloodmoon) for Minecraft Java Edition 26.4. On Bloodmoon nights, players on the Overworld surface encounter extra monsters and mounted groups.

## Bloodmoon encounters

Each night has a 5% chance of a Bloodmoon. Set `nightlyChance` in `config/bloodmoon.json` between `0` (never) and `1` (every night), then restart the game or server. Reloading the same night keeps its roll.

- **On land:** phantoms, breezes, pillagers, and heartless creakings. Event phantoms can appear even for well-rested players, but respect the phantom spawning game rule.
- **Horsemen:** zombie horsemen carry iron spears. In desert-like biomes, their roll instead produces a camel husk carrying a spear-wielding husk and a parched archer.
- **Local riders:** skeleton horsemen and cave spider jockeys use a native stray, bogged, or parched where the local monster spawn table includes one, and a skeleton elsewhere. Chicken jockeys carry a baby zombie or its local husk or frostbite variant.
- **Rare encounter:** a pillager riding a ravager has a weight of 1 in 1,001 land encounter rolls. The other four land jockey rolls each have a weight of 50.
- **On water:** an eligible surface-water attempt in an aquatic biome has a 1-in-8 chance of a zombie nautilus carrying a trident-wielding drowned. The nautilus keeps its vanilla biome variant.

These are bonus attempts in dark, loaded areas near surface players. Normal spawning, including its regional variants and caves, keeps its vanilla rules. Peaceful difficulty and disabled monster spawning suppress the event spawns.

## Development

Use JDK 25. Run the `build` Gradle task in IntelliJ IDEA, or run `.\gradlew.bat build` on Windows and `./gradlew build` on macOS or Linux. The build runs the server GameTests and writes `build/libs/<mod_id>-<version>+<mc_version>.jar` (for example, `bloodmoon-1.0.0+26.4.jar`).

## Roadmap

- Make the surface spawn rate, distance, and population limit configurable.
- Block sleeping during a Bloodmoon by default, with a setting to allow it. Offer a separate option to remove only event-spawned monsters at dawn (off by default).
- Tint the moon, sky, and skylight red, with black fog during the event.
- Add biome-specific creakings when a compatible version of [Grafted Creaking](https://github.com/DialingSpoon527/Grafted-Creaking) is installed.

## License

[MIT](LICENSE).
