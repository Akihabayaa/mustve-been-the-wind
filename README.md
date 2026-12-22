<img src="icon.png" alt="" width="96" align="right">

# Must've Been the Wind

A Fabric mod for **Minecraft Java Edition 26.3**. Ride a tailwind with your Elytra, find rising air along mountain slopes and plan a route on a live wind map. Wind also moves leaves, smoke, crops, banners and capes across the Overworld.

| Key | Action |
| --- | --- |
| **K** | Open settings, speedometer controls and wind tests |
| **J** | Toggle local wind measurements |
| **M** | Open the terrain and wind forecast |

**Projectile drift and wind-driven fire start off.** Enabling fire can put wooden builds within reach of embers across a gap.

## Playing

- Glide with an Elytra under open sky. A tailwind increases horizontal speed and a headwind slows you down. The effect follows your actual movement, so a crosswind has little effect.
- Updrafts support an established glide. Positive lift starts above 5 blocks/s of horizontal travel and ramps up smoothly to 20 blocks/s. At full speed your wings receive up to 45% of the air's upward acceleration. The forecast and wind readout show the strength of the air current.
- Near the ground, at most two short horizontal streaks show which way the wind blows. **White ribbons** mark airborne highways and **cyan spirals** mark rising air. The aerial effects fade in between 8 and 28 blocks of clearance. A low wind rush fades in when you glide with the flow. Debug arrows are independent.
- Rain adds up to 50% to the base wind, and a full thunderstorm adds up to 125%. Storms also shift the direction. Wind changes gradually with the weather and the route overhead.
- Oceans and mountains have stronger winds. Forests, jungles and taigas are calmer. Wind generally strengthens with altitude.
- Watch a visible cape in third person to see the wind. Vanilla hides the cape when wearing an Elytra.
- Crops bend at the tips and vines sway from their upper edges. These animations leave collision and plant growth unchanged.
- Placed banners tilt and flutter with exposed wind. Wall banners have limited travel toward the wall.

Flight and capes use biome exposure and sky visibility. Plant movement approximates the regional wind using time, position and height. It can appear under cover. It uses Fabric Indigo and the stock terrain shader. Replacement renderers or shader packs may disable it.

## Rain, snow and sandstorms

![Sand grains blowing across the desert during thunder](docs/sandstorm.png)

Open **K → Biomes and smoke → Weather particles**. Choose **Rain** or **Thunder** and tune rain, snow, blowing sand and rolling shrubs independently. Density ranges from 0% to 250% and size from 25% to 200%. For rain, size controls streak width. The settings change visual effects without changing which type of weather the biome receives.

Use **All biomes** for defaults, **Here** for your current biome or **Biome >** to pick any biome registered in the current world. Each changed row overrides its default for that biome and weather only. **Reset this page** clears that selection's overrides. The settings are local to your client.

For a heavy desert sandstorm, choose **desert → Thunder**, raise sand density to **200%**, keep grain size at **100%**, and turn shrubs off if you prefer a clear ground view.

![Example desert thunderstorm overrides for grains and shrubs](docs/weather-controls.png)

| Setting | During rain | During thunder |
| --- | --- | --- |
| **Angled rain** | Rain streaks lean downwind and end on the terrain. | Stronger winds tilt the rain and a second layer of drops builds up. |
| **Soft snowfall** | Cold areas get sparse, slowly rotating flakes that drift gently even in strong winds. | More flakes fall, a little faster. |
| **Sand** | Many small windblown grains skim dry ground. | Denser streams of grains rise higher. |
| **Shrubs** | Small shrubs roll along the terrain. | More shrubs tumble downwind. |

Dry biomes use Minecraft's precipitation flag, including modded biomes that disable precipitation. Dust picks up the surface block's map color. Water and blocks without a map color produce no dust. Shrubs are visual effects and leave the world intact.

Turning off angled rain or soft snowfall restores the corresponding vanilla precipitation. To hide falling rain or snow instead, keep the effect enabled and set its density to zero. Vanilla ground splashes and weather sounds remain. Minecraft's **Minimal** particle setting keeps vanilla snow and skips sandstorms. The **Drifting snow** slider controls ambient snow in clear weather.

## Personal effects

![K settings for flight, particles, weather and optional gameplay](docs/settings.png)

Open **K** to adjust the following settings. Each player controls their own visuals and audio.

| Page | Controls |
| --- | --- |
| **Speedometer** | Enabled by default. Shows your smoothed 3D travel speed in blocks per second while gliding or flying in Creative. Diving counts toward your speed. |
| **Leaves and swirls** | Adjust vanilla falling leaf drift from 0 to 100%. Set flower, leaf swirl and sand swirl rates separately from 0 to 200%. |
| **Biomes and smoke** | Set desert sand, drifting snow, forest leaves, cherry grove petals and badlands dust independently from 0 to 200%. Toggle campfire smoke drift separately. |
| **Environmental audio** | Toggle ambient wind and adjust overall volume, mountain whistles, forest rustle, storm howls and indoor volume. Shelter softens the sound. |
| **Wind controls** | Toggle air streaks and the Elytra tailwind sound separately. Both start on. |

At full drift, falling vanilla leaves accelerate toward the local wind speed. Leaves can still flutter, fall and hit obstacles. Wildflowers shed white and yellow petals in strong wind. Pink petals shed pink ones. Dry gusts can gather leaf litter or leaves beneath trees into moving swirls. Look for sand swirls on exposed beach sand or sand near water. Wind carries these columns along and lift helps them last longer. The effects leave blocks intact.

Set individual particle rates to zero to disable them. Minecraft's **Decreased** and **Minimal** particle settings also reduce or suppress extra particles.

## How the wind works

The simulation combines a regional wind field with local terrain. Loaded heightmaps provide windward, leeward and side profiles at 4 and 20 blocks. Wind turns toward lower terrain, rises against slopes, accelerates over crests and through passes, and slows behind obstacles. Nearby trees increase drag. Surface effects fade with height.

The daylight clock drives heating and nighttime cooling. Biome temperature, height, rain and water moderate the temperature estimate. Warm ground supports stronger thermals. Across sea-level shorelines, the local breeze blows inland by day and offshore at night. A stronger prevailing wind can mask that reversal.

The model uses Z = 0 as the equator. Negative Z is north. Tropical easterlies, mid-latitude westerlies and polar easterlies bias the regional wind. A latitude-dependent rotation turns airflow right in the north and left in the south. Moving low-pressure zones encourage lift and convergence. High pressure favors sinking air. Vanilla weather influences these simulated conditions. The mod leaves Minecraft's rain and cloud schedules alone.

Wind highways and thermals use moving, smoothly varying noise at several scales. The older layout placed lanes about 96 blocks apart and thermals in 112-block cells, which made the forecast visibly repetitive. The map still samples arrows at regular intervals for readability. A forced steady wind deliberately produces matching readings across the map.

Temperature in °C and sea-level pressure in hPa are gameplay estimates. The heightmap model cannot resolve tunnels, overhangs or individual gaps below the canopy.

## Wind tools

Press **K** in a world or open **Mods → Must've Been the Wind → Configure** with optional [Mod Menu 21.0.0](https://www.curseforge.com/minecraft/mc-mods/modmenu/files/8958984). Press **J** to toggle the readout and **M** for the forecast. All three keys can be rebound in Controls.

### Forecast

![Wind speed, direction and highway contours in the forecast](docs/forecast.png)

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

Debug tools start off. Manual wind overrides are temporary. Client preferences persist in `config/mustve-been-the-wind.json` and `config/mustve-been-the-wind-biomes.json`.

## Optional gameplay

In a private single-player world, **K → Projectile drift** and **K → Wind-driven fire** apply to the integrated server. These preferences carry across saves in the same Minecraft installation. Opening a world to LAN disables both effects.

- **Projectile drift** adds a small wind acceleration to exposed arrows, tridents and thrown projectiles such as snowballs and eggs. Gravity still applies.
- **Wind-driven fire** redirects some vanilla spread attempts downwind through clear air. Starting at 4 blocks/s embers can reach two blocks downwind. At 20 blocks/s or more they can reach three. Vanilla fire rules, rain checks and flammability still apply.

On a dedicated server, the administrator can edit `config/mustve-been-the-wind-gameplay.json` and restart the server. Remote players cannot change the server's settings. The defaults are

```json
{
  "projectiles": false,
  "fire": false
}
```

## Installation

Use Java 25, Minecraft 26.3, Fabric Loader 0.20.1 or later and Fabric API for 26.3 (built with 0.170.0+26.3). Put Fabric API and the mod JAR in the mods folder. For multiplayer, install both on the client and server and check the server's movement rules.

## Development

Run `./gradlew build` (Windows PowerShell `.\gradlew.bat build`). The build runs WindChecks and writes the playable JAR to `build/libs/mustve-been-the-wind-1.7.0.jar`. Use `./gradlew runClient` to try it in a development world with Mod Menu.

Licensed under CC0-1.0.
