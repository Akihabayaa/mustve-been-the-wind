# Must've Been the Wind

A Fabric mod for **Minecraft Java Edition 26.3**. The Overworld has a changing wind field with regional differences in direction and short gusts.

## Playing

- Glide with an Elytra under open sky. A tailwind increases horizontal speed and a headwind slows you down. The effect follows your actual movement, so a crosswind has little effect.
- Look for **white streaks** following fast air through winding highways. A low wind rush fades in when you glide with the flow. **Cyan spirals** mark rising air. Try circling inside one to extend a glide. Both effects start above sea level + 4 blocks and reach full strength at sea level + 27.
- Rain adds up to 50% to the base wind, and a full thunderstorm adds up to 125%. Storms also shift the direction. Wind changes gradually with the weather and the route overhead.
- Oceans and mountains have stronger winds. Forests, jungles and taigas are calmer. Wind generally strengthens with altitude.
- Watch a visible cape in third person to see the wind. Vanilla hides the cape when wearing an Elytra.
- Crops bend at the tips and vines sway from their upper edges. These animations leave collision and plant growth unchanged.

Flight and capes use biome exposure and sky visibility. Plant movement approximates the regional wind using time, position and height. It can appear under cover. It uses Fabric Indigo and the stock terrain shader. Replacement renderers or shader packs may disable it.

## Wind tools

Press **K** in a world or open **Mods → Must've Been the Wind → Configure** with optional [Mod Menu 21.0.0](https://www.curseforge.com/minecraft/mc-mods/modmenu/files/8958984). Press **J** to toggle the readout and **M** for the forecast. All three keys can be rebound in Controls.

### Forecast

The north-up map samples a 13 × 13 grid around the player every 16 blocks. Arrows point downwind. The color scale adapts to the strongest wind on the map. A white bar marks a highway and a purple square marks lift. Hover to inspect coordinates, wind speed, heading, lift and highway intensity. Cycle between player height, Y 128 and Y 192. Near the ground the map starts at Y 128.

**Now**, **+30s** and **+60s** show exposed air at the selected height with current weather held constant. Unloaded terrain uses neutral biome exposure. Local shelter can make the HUD calmer than the forecast.

### Testing and effects

Open **K → Wind controls**. Air streaks and flight audio are independently switchable and on by default. The audio uses the Players volume channel.

In a private single-player world, select **Steady**, **Highway** or **Updraft** and set a speed from 0 to 40 blocks per second and a compass bearing. **Tailwind** and **Headwind** set a fixed direction from your current facing. Fly under open sky to feel the change. The override replaces natural weather and biome effects for flight, capes, the map and wind indicators. Plant shaders still use their own approximate regional wind.

Select **Natural** to restore normal wind. Leaving the world or opening it to LAN also clears the override.

### Debug tools

- **Wind readout** shows direction of travel (0° north, 90° east), horizontal wind speed, available upward acceleration, Y level and the current per-tick glide modifier. Speed uses a diagnostic scale of 10 blocks per second per unit of wind strength. Player speed also depends on pitch and momentum.
- **Air block arrows** draw a vector at each exposed air block within the selected spherical radius (1–8 blocks, default 3). Blue is light wind, green and yellow are intermediate, and red is strongest. Longer arrows indicate stronger horizontal wind. Upward tilt shows lifting air. Calm, sheltered blocks have no wind vector. Large radii cost more to render.
- **Local test cape** previews a teal cape on your own player, even without an account cape. Take off your Elytra and use F5 for a rear view. The preview leaves your account and other players' views unchanged.

Debug tools start off. Presentation settings persist in `config/mustve-been-the-wind.json`. Manual wind overrides are temporary.

## Installation

Use Java 25, Minecraft 26.3, Fabric Loader 0.20.1 or later and Fabric API for 26.3 (built with 0.170.0+26.3). Put Fabric API and the mod JAR in the mods folder. For multiplayer, install both on the client and server and check the server's movement rules.

## Development

Run `./gradlew build` (Windows PowerShell `.\gradlew.bat build`). The build runs WindChecks and writes the playable JAR to `build/libs/mustve-been-the-wind-1.2.0.jar`. Use `./gradlew runClient` to try it in a development world with Mod Menu.

At game tick zero, one updraft is centered at X 56, Z 65. Test at Y 155 and compare the glide with X 0, Z 0 at the same height. World age advances independently of the daylight clock.

Licensed under CC0-1.0.
