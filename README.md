# Must've Been the Wind

A Fabric mod for **Minecraft Java Edition 26.3**. The Overworld has a changing wind field with regional differences in direction and short gusts.

## Playing

- Glide with an Elytra under open sky. A tailwind increases horizontal speed and a headwind slows you down. The effect follows your actual movement, so a crosswind has little effect.
- Look for rising air above sea level + 12 blocks. Columns drift slowly and have soft edges. Try circling in one to extend a glide. Lift fades as you climb.
- Oceans and mountains have stronger winds. Forests, jungles and taigas are calmer. Wind generally strengthens with altitude.
- Watch a visible cape in third person to see the wind. Vanilla hides the cape when wearing an Elytra.
- Crops bend at the tips and vines sway from their upper edges. These animations leave collision and plant growth unchanged.

Flight and capes use biome exposure and sky visibility. Plant movement approximates the regional wind using time, position and height. It can appear under cover. It uses Fabric Indigo and the stock terrain shader. Replacement renderers or shader packs may disable it.

## Wind tools

Press **K** in a world or open **Mods → Must've Been the Wind → Configure** with optional [Mod Menu 21.0.0](https://www.curseforge.com/minecraft/mc-mods/modmenu/files/8958984). Press **J** to toggle the wind readout directly. Both keys can be rebound in Controls.

- **Wind readout** shows direction of travel (0° north, 90° east), horizontal wind speed, available upward acceleration, Y level and the current per-tick glide modifier. Speed uses a diagnostic scale of 10 blocks per second per unit of wind strength. Player speed also depends on pitch and momentum.
- **Air block arrows** draw a vector at each exposed air block within the selected spherical radius (1–8 blocks, default 3). Blue is light wind, green and yellow are intermediate, and red is strongest. Longer arrows indicate stronger horizontal wind. Upward tilt shows lifting air. Calm, sheltered blocks have no wind vector. Large radii cost more to render.
- **Local test cape** previews a teal cape on your own player, even without an account cape. Take off your Elytra and use F5 for a rear view. The preview leaves your account and other players' views unchanged.

All tools start off. Settings persist locally in `config/mustve-been-the-wind.json`.

## Installation

Use Java 25, Minecraft 26.3, Fabric Loader 0.20.1 or later and Fabric API for 26.3 (built with 0.170.0+26.3). Put Fabric API and the mod JAR in the mods folder. For multiplayer, install both on the client and server and check the server's movement rules.

## Development

Run `./gradlew build` (Windows PowerShell `.\gradlew.bat build`). The build runs WindChecks and writes the playable JAR to `build/libs/mustve-been-the-wind-1.1.0.jar`. Use `./gradlew runClient` to try it in a development world with Mod Menu.

The horizontal wind repeats every 24,000 game ticks. At game tick zero, one updraft is centered at X 96, Z 132. Test at Y 155 and compare the glide with X 0, Z 0 at the same height. World age advances independently of the daylight clock.

Licensed under CC0-1.0.
