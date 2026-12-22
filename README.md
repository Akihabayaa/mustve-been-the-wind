# Must've Been the Wind

A Fabric mod for **Minecraft Java Edition 26.3**. The Overworld has a changing wind field with regional differences in direction and short gusts.

## Playing

- Glide with an Elytra under open sky. A tailwind increases horizontal speed and a headwind slows you down. The effect follows your actual movement, so a crosswind has little effect.
- Near the ground, at most two short horizontal streaks show which way the wind blows. **White ribbons** mark airborne highways and **cyan spirals** mark rising air. The aerial effects fade in between 8 and 28 blocks of clearance. A low wind rush fades in when you glide with the flow. Debug arrows are independent.
- Rain adds up to 50% to the base wind, and a full thunderstorm adds up to 125%. Storms also shift the direction. Wind changes gradually with the weather and the route overhead.
- Oceans and mountains have stronger winds. Forests, jungles and taigas are calmer. Wind generally strengthens with altitude.
- Watch a visible cape in third person to see the wind. Vanilla hides the cape when wearing an Elytra.
- Crops bend at the tips and vines sway from their upper edges. These animations leave collision and plant growth unchanged.
- Placed banners tilt and flutter with exposed wind. Wall banners have limited travel toward the wall.
- Falling tree leaves drift gently downwind. In dry weather, gusts can sweep fallen leaves into a small spinning column near leaf litter or under a leafy canopy. No blocks are consumed.
- Wildflowers and pink petals shed small airborne petals from 8 blocks/s upward. Stronger wind shortens the interval to at most two petals per second. Minecraft's Decreased particle setting reduces the effect, and Minimal skips the extra petals and leaf swirls.

Flight and capes use biome exposure and sky visibility. Plant movement approximates the regional wind using time, position and height. It can appear under cover. It uses Fabric Indigo and the stock terrain shader. Replacement renderers or shader packs may disable it.

## How the wind works

The simulation combines a regional wind field with local terrain. Loaded heightmaps provide windward, leeward and side profiles at 4 and 20 blocks. Wind turns toward lower terrain, rises against slopes, accelerates over crests and through passes, and slows behind obstacles. Nearby trees increase drag. Surface effects fade with height.

The daylight clock drives heating and nighttime cooling. Biome temperature, height, rain and water moderate the temperature estimate. Warm ground supports stronger thermals. Across sea-level shorelines, the local breeze blows inland by day and offshore at night. A stronger prevailing wind can mask that reversal.

The model uses Z = 0 as the equator. Negative Z is north. Tropical easterlies, mid-latitude westerlies and polar easterlies bias the regional wind. A latitude-dependent rotation turns airflow right in the north and left in the south. Moving low-pressure zones encourage lift and convergence. High pressure favors sinking air. Vanilla weather influences these simulated conditions. The mod leaves Minecraft's rain and cloud schedules alone.

Temperature in °C and sea-level pressure in hPa are gameplay estimates. The heightmap model cannot resolve tunnels, overhangs or individual gaps below the canopy.

## Wind tools

Press **K** in a world or open **Mods → Must've Been the Wind → Configure** with optional [Mod Menu 21.0.0](https://www.curseforge.com/minecraft/mc-mods/modmenu/files/8958984). Press **J** to toggle the readout and **M** for the forecast. All three keys can be rebound in Controls.

### Forecast

The north-up map draws surface blocks, shorelines and shaded relief from loaded chunks. Drag to pan, scroll or use **+ / −** to zoom, and press **Center** to follow your player again. **Show terrain** removes the speed shading while keeping flow lines and readings visible. Hatched regions have no loaded terrain.

Arrows point downwind and labels show speed in blocks per second. The color scale adjusts to the strongest wind in view. Dashed white outlines mark highways and violet outlines mark updrafts. Hover to inspect coordinates, temperature, pressure, speed, heading, lift and highway intensity. Cycle between player height, Y 128 and Y 192. Near the ground the map starts at Y 128.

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

Run `./gradlew build` (Windows PowerShell `.\gradlew.bat build`). The build runs WindChecks and writes the playable JAR to `build/libs/mustve-been-the-wind-1.4.0.jar`. Use `./gradlew runClient` to try it in a development world with Mod Menu.

At game tick zero, one updraft is centered at X 56, Z 65. Test at Y 155 and compare the glide with X 0, Z 0 at the same height. World age advances independently of the daylight clock.

Licensed under CC0-1.0.
