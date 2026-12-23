<img src="icon.png" alt="" width="96" align="right">

# Must've Been the Wind

A Fabric mod for **Minecraft Java Edition 26.3, 26.4 and 26.4.1**. Ride a tailwind with your Elytra, find rising air along mountain slopes and plan a route on a live wind map. Wind also moves leaves, smoke, crops, banners and capes across the Overworld.

| Key | Action |
| --- | --- |
| **K** | Open settings, speedometer controls and wind tests |
| **J** | Toggle local wind measurements |
| **M** | Open the terrain and wind forecast |

**Dropped item drift, projectile drift and wind-driven fire start off.** Enabling fire can put wooden builds within reach of embers across a gap.

## Playing

- Glide with an Elytra under open sky. A tailwind increases horizontal speed and a headwind slows you down. The effect follows your actual movement, so a crosswind has little effect.
- Updrafts support an established glide. Positive lift starts above 5 blocks/s of horizontal travel and ramps up smoothly to 20 blocks/s. At full speed your wings receive up to 45% of the air's upward acceleration. The forecast and wind readout show the strength of the air current.
- Near the ground, at most two short horizontal streaks show which way the wind blows. **White ribbons** mark airborne highways and **cyan spirals** mark rising air. The aerial effects fade in between 8 and 28 blocks of clearance. A low wind rush fades in when you glide with the flow. Debug arrows are independent.
- Rain adds up to 50% to the base wind, and a full thunderstorm adds up to 125%. Storms also shift the direction. Wind changes gradually with the weather and the route overhead.
- Oceans and mountains have stronger winds. Forests, jungles and taigas are calmer. Wind generally strengthens with altitude.
- Watch a visible cape in third person to see the wind. Vanilla hides the cape when wearing an Elytra.
- Watch waves move downwind through crops, grass and ferns. Plant roots stay fixed, and vines sway from their upper edges.
- Hanging lanterns pivot from their chains in strong wind. Hanging signs swing with their text. These animations leave collision, lighting and plant growth unchanged.
- Placed banners tilt and flutter with exposed wind. Wall banners have limited travel toward the wall.

![Wind moving a hanging sign and lantern above a field](docs/field.png)

Flight, capes, banners, hanging signs and smoke use local airflow. For performance, plants and lanterns share one regional wind sample near the camera. Plants can move under cover. Lanterns need skylight. Natural wind turns smoothly and the wave phase follows a local origin, so moving far from spawn does not speed up the animation. Hanging signs use the block entity renderer, so distant signs may disappear sooner than ordinary blocks.

## Rain, snow and sandstorms

![Sand grains blowing across the desert during thunder](docs/sandstorm.png)

Open **K → Weather**. Choose **Rain settings** or **Thunderstorm settings** and tune rain, snow, blowing sand and rolling shrubs independently. Density ranges from 0% to 250% and size from 25% to 200%. For rain, size controls streak width. The settings change visual effects without changing which type of weather the biome receives.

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

## Settings

![K settings categories and display controls](docs/settings.png)

Press **K** and hover over controls for help. Visual and audio settings are personal. Set an effect slider to 0% to switch it off.

| Category | Controls |
| --- | --- |
| **Display** | Flight speed, local wind readout and separate switches for ground streaks, highway ribbons and updraft spirals. Flight speed measures 3D travel in blocks per second while gliding or flying in Creative. |
| **Gameplay** | Elytra speed, lift, dropped items, projectile drift, fire spread and the natural wind model. See [gameplay rules](#optional-gameplay). |
| **Blocks & cloth** | Swing strength for hanging lanterns and signs, banner flutter and capes. |
| **Vegetation** | Independent movement strength for crops, grass and ferns, vines and synchronized field waves. |
| **Particles** | Tree leaf drift, flower petals, leaf swirls, beach swirls, dust devils, ambient biome particles and campfire smoke. |
| **Weather** | Rain, snow, blowing sand and shrubs by weather and biome. |
| **Sound** | Tailwind volume, ambient master switch, mountain whistles, forest rustle, storm howl and indoor volume. |
| **Forecast** | Open the map and toggle speed colors, flow lines, local readings and highway and updraft contours. |
| **Testing** | Manual wind presets, air block arrows and radius, a test cape and local measurements. |

### Leaves and dust devils

At full drift, falling vanilla leaves accelerate toward the local wind speed. Leaves can still flutter, fall and hit obstacles. Wildflowers shed white and yellow petals in strong wind. Pink petals shed pink ones. Leaf swirls only form on actual leaf litter. Their center stays within 2.5 blocks of the source and they stop if it is removed. A leafy canopy alone cannot trigger one. Look for sand swirls on exposed beach sand or sand near water. Wind carries these columns along and lift helps them last longer. The effects leave blocks intact.

**Dust devils** occasionally form on exposed inland sand, red sand or terracotta in deserts and badlands. Look around midday when the estimated air temperature reaches 30 °C and wind reaches 2 blocks/s. They require strong daytime heating and dry weather. These narrow vortices are separate from shoreline swirls and rain-triggered sandstorms.

Set individual particle rates to zero to disable them. Minecraft's **Decreased** and **Minimal** particle settings also reduce or suppress extra particles.

## How the wind works

The simulation combines a regional wind field with local terrain. Loaded heightmaps provide windward, leeward and side profiles at 4 and 20 blocks. Wind turns toward lower terrain, rises against slopes, accelerates over crests and through passes, and slows behind obstacles. Nearby trees increase drag. Surface effects fade with height.

The daylight clock drives heating and nighttime cooling. Biome temperature, height, rain and water moderate the temperature estimate. Warm ground supports stronger thermals. Across sea-level shorelines, the local breeze blows inland by day and offshore at night. A stronger prevailing wind can mask that reversal.

The model uses Z = 0 as the equator. Negative Z is north. Tropical easterlies, mid-latitude westerlies and polar easterlies bias the regional wind. A latitude-dependent rotation turns airflow right in the north and left in the south. Moving low-pressure zones encourage lift and convergence. High pressure favors sinking air. Vanilla weather influences these simulated conditions. The mod leaves Minecraft's rain and cloud schedules alone.

Wind highways and thermals use moving, smoothly varying noise at several scales. The older layout placed lanes about 96 blocks apart and thermals in 112-block cells, which made the forecast visibly repetitive. The map still samples arrows at regular intervals for readability. A forced steady wind deliberately produces matching readings across the map.

Temperature in °C and sea-level pressure in hPa are gameplay estimates.

### Wind around buildings

Open **K → Gameplay → Structures** in a private world. All six effects start enabled. Try **Steady** wind at 20 blocks/s toward east (90°) and use **J** or air block arrows to compare locations. The test speed sets the incoming wind. The map shows exposed wind while the HUD includes local obstacles.

| Switch | What to look for |
| --- | --- |
| Wind shadows | Stand east of a wall. The wind gradually recovers with distance. |
| Narrow passages | Wind speeds up between nearby parallel walls along the passage. |
| Indoor drafts | Open a west-facing door or remove a window pane. A second opening on the opposite wall strengthens the draft. |
| Courtyard shelter | Surround an open yard with walls on four sides to reduce airflow. |
| Tunnel flow | A long narrow tunnel with daylight at both ends directs wind along its axis. |
| Wake vortices | Look for small rotating currents in the lee of obstacles. |

The model samples only loaded blocks. Outdoor probes extend up to 10 blocks. Under a roof, four straight probes check for daylight up to 28 blocks away at sample height and one block above. Tunnels need two opposite visible exits, at least 12 blocks between them and a length of at least three times their width. Bends, very long tunnels and rooms away from the opening can stay calm. Geometry is cached for up to four ticks (0.2 s at 20 TPS), with 8,192 slots per sampling thread. Disabling all six switches restores the old sky check.

## Wind tools

Press **K** in a world or open **Mods → Must've Been the Wind → Configure** with optional [Mod Menu 21.0.0](https://www.curseforge.com/minecraft/mc-mods/modmenu/files/8958984). Press **J** to toggle the readout and **M** for the forecast. All three keys can be rebound in Controls.

### Forecast

![Wind speed, direction and highway contours in the forecast](docs/forecast.png)

The north-up map draws surface blocks, shorelines and shaded relief from loaded chunks. Drag to pan, scroll or use **+ / −** to zoom, and press **Center** to follow your player again. **Show terrain** removes the speed shading while keeping flow lines and readings visible. Hatched regions have no loaded terrain.

Arrows point downwind and labels show speed in blocks per second. The color scale adjusts to the strongest wind in view. Dashed white outlines mark highways and violet outlines mark updrafts. Hover to inspect coordinates, temperature, pressure, speed, heading, lift and highway intensity. Cycle between player height, Y 128 and Y 192. Near the ground the map starts at Y 128.

**Now**, **+30s** and **+60s** show exposed air at the selected height with current weather held constant. Unloaded terrain uses neutral biome exposure. Local shelter can make the HUD calmer than the forecast.

### Testing and effects

Open **K → Testing → Wind controls**. Air streaks and flight audio are independently switchable and on by default. The audio uses the Players volume channel.

In a private single-player world, select **Steady**, **Highway** or **Updraft** and set a speed from 0 to 40 blocks per second and a compass bearing. **Tailwind** and **Headwind** set a fixed direction from your current facing. Fly under open sky to feel the change. The override replaces natural weather and biome effects for flight, capes, the map and wind indicators. The terrain animations also follow the test wind.

Select **Natural** to restore normal wind. Leaving the world or opening it to LAN also clears the override.

### Debug tools

- **Wind readout** shows direction of travel (0° north, 90° east), horizontal wind speed, available upward acceleration, Y level and the current per-tick glide modifier. Speed uses a diagnostic scale of 10 blocks per second per unit of wind strength. Player speed also depends on pitch and momentum.
- **Air block arrows** draw a vector at each exposed air block within the selected spherical radius (1–8 blocks, default 3). Blue is light wind, green and yellow are intermediate, and red is strongest. Longer arrows indicate stronger horizontal wind. Upward tilt shows lifting air. Calm, sheltered blocks have no wind vector. Large radii cost more to render.
- **Local test cape** previews a teal cape on your own player, even without an account cape. Take off your Elytra and use F5 for a rear view. The preview leaves your account and other players' views unchanged.

Debug tools start off. Manual wind overrides are temporary. Client preferences persist in `config/mustve-been-the-wind.json` and `config/mustve-been-the-wind-biomes.json`.

## Optional gameplay

Open **K → Gameplay** in a private world. These settings carry across saves in the same Minecraft installation. Elytra speed changes and lift start enabled and can be turned off separately. Opening a world to LAN disables item drift, projectile drift and wind-driven fire.

**Gameplay → Natural wind** controls weather, gusts, highways, thermals, biome exposure, altitude, terrain, coastal breezes, temperature, pressure, Coriolis deflection and wind belts. These switches affect natural airflow. Use Natural in Wind controls to leave manual test mode.

![Natural wind settings](docs/natural-wind.png)

- **Dropped items** drift sideways in open air. Grounded items and items in water or lava keep their ordinary movement.
- **Projectile drift** adds a small wind acceleration to exposed arrows, tridents and thrown projectiles such as snowballs and eggs. Gravity still applies.
- **Wind-driven fire** redirects some vanilla spread attempts downwind through clear air. Starting at 4 blocks/s embers can reach two blocks downwind. At 20 blocks/s or more they can reach three. Vanilla fire rules, rain checks and flammability still apply.

On a dedicated server, the administrator can edit `config/mustve-been-the-wind-gameplay.json` and restart the server. Remote players cannot change the server's settings. The defaults are

```json
{
  "projectiles": false,
  "fire": false,
  "items": false,
  "flight": true,
  "uplift": true,
  "disabled": []
}
```

The server sends its rules to compatible clients on join. Use matching versions on both sides. To turn off individual features, put their names in `disabled`. Natural wind accepts `WEATHER`, `GUSTS`, `HIGHWAYS`, `THERMALS`, `BIOMES`, `ALTITUDE`, `TERRAIN`, `COASTS`, `TEMPERATURE`, `PRESSURE`, `CORIOLIS` and `BELTS`. Structure options are `SHELTER`, `PASSAGES`, `OPENINGS`, `COURTYARDS`, `TUNNELS` and `VORTICES`. Each side samples its own loaded blocks. Chunk boundaries, tick differences and recent edits can temporarily produce different readings.

## Installation

Use Java 25 and Fabric Loader 0.20.1 or later. Download **one** mod JAR matching your exact Minecraft version from [GitHub Releases](https://github.com/Akihabayaa/mustve-been-the-wind/releases/latest). Put it and the matching Fabric API in your mods folder. Remove older copies of the wind mod. For multiplayer, install matching builds on the client and server.

| Minecraft | Mod JAR | Fabric API used for the build | Optional Mod Menu used for testing |
| --- | --- | --- | --- |
| 26.3 | `mustve-been-the-wind-mc26.3-1.9.1.jar` | 0.170.0+26.3 | 21.0.0 |
| 26.4 | `mustve-been-the-wind-mc26.4-1.9.1.jar` | 0.169.4+26.4 | 22.0.0-rc.3 |
| 26.4.1 | `mustve-been-the-wind-mc26.4.1-1.9.1.jar` | 0.170.1+26.4.1 | 22.0.0-rc.3 |

### Sodium and Iris

Tested on Minecraft 26.3 with the built-in Fabric renderer, Sodium 0.9.4 alone, and Iris 1.12.3 with Sodium 0.9.3 and 0.9.4. The active pack test used a small test shader that reads the mod's wind uniforms.

Both are optional. Fabric Indigo and Sodium animate crops, vines, grass, ferns and lanterns directly. With Iris installed and shaders off, the Sodium terrain animations remain available. An active shader pack supplies its own terrain program and can take over foliage and lantern animation. If your pack already waves plants, use its settings to adjust them.

For shader authors, Iris can provide two optional per-frame uniforms. Declare them in the pack's terrain vertex program.

```glsl
uniform vec4 mbtwWind;   // east and south speed in blocks/s, wave phase at eye, lantern strength
uniform vec4 mbtwPlants; // crops, vines, grass and field wave strength

// Pass a camera-relative position in world axes and the pack's own tip weight.
vec2 windBend(vec3 relativePos, float tip, float strength) {
    float speed = length(mbtwWind.xy);
    vec2 dir = mbtwWind.xy / max(speed, 0.001);
    float wave = sin(mbtwWind.z - 0.42 * dot(relativePos.xz, dir));
    return tip * strength * dir * min(1.4, speed * 0.085)
        * (0.09 + 0.05 * mbtwPlants.w * wave);
}
```

Strengths range from 0 to 2 with 1 as the default. Apply the same displacement to the pack's shadow pass where appropriate. Without the mod the uniforms default to zero.

## Development

Run `./gradlew build` (Windows PowerShell `.\gradlew.bat build`) for the default 26.3 target. Pass `"-Pminecraft_version=26.4"` or `"-Pminecraft_version=26.4.1"` to any build or integration command to select another target. The build runs physics checks and exercises the production multiplayer policy codec, LAN restrictions, remote overrides and disconnect handling. It writes version-specific JARs to `build/libs/`. GitHub Actions builds each target separately.

### Wind API for Fabric mods

Add the JAR to your compile classpath and declare a Fabric dependency on `mustve-been-the-wind` version `>=1.9.0`. Call the read-only API on the thread that owns the level. Use the server for gameplay decisions.

```java
import com.example.dynamicwind.api.WindApi;

// Inside a tick callback with a Level and BlockPos
var wind = WindApi.local(level, pos);
double speed = wind.speed();       // horizontal blocks/s
double bearing = wind.bearing();   // toward, clockwise from north
var exposed = WindApi.forecast(level, pos, 30); // seconds ahead
```

Immutable samples also provide `east()` and `south()` in blocks/s, `lift()` in blocks/s² before glide scaling, and `highway()` from 0 to 1. Both calls return calm outside the Overworld. Unloaded columns return calm locally and neutral terrain for forecasts. Forecasts hold weather constant and skip structure probes.

### Integration test and profiling

With default gameplay settings, run `./gradlew --no-configuration-cache -I gradle/windIntegration.gradle runClient`. This opens a temporary Fabric test world, checks the join packet and compares client and integrated-server samples. The log reports median and 95th percentile times for 256 queries across a 16 × 16 grid. The cold run clears the geometry cache before each batch. The warm run reuses the same grid within a tick. These timings exclude rendering and world ticking. Use the regular build command without the init script for distribution.

In one 1.9.0 development run on Minecraft 26.3 with Java 25, 101 batches after 150 warmup batches gave the following timings. Hardware, world geometry and other mods will affect results.

| 256 samples | Median | 95th percentile |
| --- | ---: | ---: |
| Regional forecast | 0.269 ms | 0.293 ms |
| Local, cold cache | 0.531 ms | 0.590 ms |
| Local, warm cache | 0.307 ms | 0.389 ms |

With steady eastward wind of 20 blocks/s, the integrated server and client both measured 0 behind glass, 8.57 through the window, 0 after fitting a pane, 25.14 in an open passage and 22.8 in the covered tunnel. Dedicated server and LAN policy checks ran in process. A separate remote client was not part of this test.

Licensed under CC0-1.0.
