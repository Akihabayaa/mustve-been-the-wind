# Must've Been the Wind

A Fabric mod for **Minecraft Java Edition 26.3**. The Overworld has a changing wind field with regional differences in direction and short gusts.

## Playing

- Glide with an Elytra under open sky. A tailwind increases horizontal speed and a headwind slows you down. The effect follows your actual movement, so a crosswind has little effect.
- Look for rising air above sea level + 12 blocks. Columns drift slowly and have soft edges. Try circling in one to extend a glide. Lift fades as you climb.
- Oceans and mountains have stronger winds. Forests, jungles and taigas are calmer. Wind generally strengthens with altitude.
- Watch a visible cape in third person to see the wind. Vanilla hides the cape when wearing an Elytra.
- Crops bend at the tips and vines sway from their upper edges. These animations leave collision and plant growth unchanged.

Flight and capes use biome exposure and sky visibility. Plant movement approximates the regional wind using time, position and height. It can appear under cover. It uses Fabric Indigo and the stock terrain shader. Replacement renderers or shader packs may disable it.

## Installation

Use Java 25, Minecraft 26.3, Fabric Loader 0.20.1 or later and Fabric API for 26.3 (built with 0.170.0+26.3). Put Fabric API and the mod JAR in the mods folder. For multiplayer, install both on the client and server and check the server's movement rules.

## Development

Run `./gradlew build` (Windows PowerShell `.\gradlew.bat build`). The build runs WindChecks and writes the playable JAR to `build/libs/mustve-been-the-wind-1.0.0.jar`. Use `./gradlew runClient` to try it in a development world.

The horizontal wind repeats every 24,000 game ticks. At game tick zero, one updraft is centered at X 96, Z 132. Test at Y 155 and compare the glide with X 0, Z 0 at the same height. World age advances independently of the daylight clock.

Licensed under CC0-1.0.
