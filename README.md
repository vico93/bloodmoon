# Bloodmoon

Bloodmoon is a from-scratch Fabric remake of the [original Forge mod](https://legacy.curseforge.com/minecraft/mc-mods/bloodmoon) for Minecraft Java Edition 26.4. On Bloodmoon nights, players on the Overworld surface encounter extra monsters and mounted groups.

## Bloodmoon encounters

Each night has a 5% chance of a Bloodmoon by default. At sunset, players in the Overworld see a red warning in the action bar above the hotbar: **"A Bloodmoon is rising... the night stirs."** It appears once for that night, rather than in chat history.

## Scheduling

Edit `config/bloodmoon.json`, then restart the game or server. Defaults are:

```json
{
  "nightlyChance": 0.05,
  "moonPhase": "none",
  "nthNight": 0,
  "sendWarning": true
}
```

- `nightlyChance`: a chance between `0` and `1`. Reloading the same night keeps its roll.
- `moonPhase`: guarantee a Bloodmoon on the selected phase. Use `none` to disable, or `full_moon`, `waning_gibbous`, `third_quarter`, `waning_crescent`, `new_moon`, `waxing_crescent`, `first_quarter`, or `waxing_gibbous`.
- `nthNight`: guarantee a Bloodmoon every Nth world night; `0` disables this rule and `1` selects every night. The first sunset is night 1, so `4` selects nights 4, 8, 12, and so on. Time commands use the destination night's number.
- `sendWarning`: show or hide the sunset action-bar warning. It is not repeated for late joiners or after reloading the same selected night.

These triggers are alternatives, matching the original concept: chance **or** the selected phase **or** every Nth night can start the event. For only full-moon events, set `nightlyChance` to `0`, `moonPhase` to `full_moon`, and `nthNight` to `0`. For only every fifth night, use `nightlyChance: 0`, `moonPhase: "none"`, and `nthNight: 5`.

Older configs with only `nightlyChance` still work; add the other options when needed. Invalid settings fall back to defaults and leave the config file intact.

During an event the Overworld moon, sky, and skylight turn red and atmospheric fog turns black. The tint fades in after sunset and out before dawn. The moon keeps its vanilla phase; torchlight and underwater fog keep their normal colors. Clients joining mid-event see the same night as players already there. The server log records when the Bloodmoon begins and ends, and debug logging identifies successful bonus encounters.

- **On land:** phantoms, breezes, pillagers, and heartless creakings. Event phantoms can appear even for well-rested players, but respect the phantom spawning game rule.
- **Horsemen:** zombie horsemen carry iron spears. In desert-like biomes, their roll instead produces a camel husk carrying a spear-wielding husk and a parched archer.
- **Local riders:** skeleton horsemen and cave spider jockeys use a native stray, bogged, or parched where the local monster spawn table includes one, and a skeleton elsewhere. Chicken jockeys carry a baby zombie or its local husk or frostbite variant.
- **Rare encounter:** a pillager riding a ravager has a weight of 1 in 1,001 land encounter rolls. The other four land jockey rolls each have a weight of 50.
- **On water:** an eligible surface-water attempt in an aquatic biome has a 1-in-8 chance of a zombie nautilus carrying a trident-wielding drowned. The nautilus keeps its vanilla biome variant.

These are bonus attempts in dark, loaded areas near surface players. Normal spawning, including its regional variants and caves, keeps its vanilla rules. Peaceful difficulty and disabled monster spawning suppress the event spawns.

## Development

Use JDK 25. Run the `build` Gradle task in IntelliJ IDEA, or run `.\gradlew.bat build` on Windows and `./gradlew build` on macOS or Linux. The build runs the server GameTests and writes `build/libs/<mod_id>-<version>+<mc_version>.jar` (for example, `bloodmoon-1.0.0+26.4.jar`).

Run `runClientGameTest` in IntelliJ to compare an ordinary full moon with a Bloodmoon in an isolated test world. Screenshots are written to `build/run/clientGameTest/screenshots/`.

## Roadmap

- Make the surface spawn rate, distance, and population limit configurable.
- Block sleeping during a Bloodmoon by default, with a setting to allow it. Offer a separate option to remove only event-spawned monsters at dawn (off by default).
- Add biome-specific creakings when a compatible version of [Grafted Creaking](https://github.com/DialingSpoon527/Grafted-Creaking) is installed.

## License

[MIT](LICENSE).
