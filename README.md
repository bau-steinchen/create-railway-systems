# Create: Railway Systems

**English** | [Deutsch](README.de.md)

An addon for [Create](https://github.com/Creators-of-Create/Create) that brings modern railway systems to Minecraft. It starts with **German light signals** (H/V, Ks and Sh) and their supplementary signals (Zs1, Zs2, Zs2v, Zs3, Zs3v, Zs6, Zs7, Zs8), which display the state of Create's train signals the way the real ones do, plus **traffic lights** with a configurable arm and a programmable controller.

## Requirements

| | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.215 or newer |
| Create | 6.0.9 or newer |

## Installation

1. Install NeoForge for Minecraft 1.21.1.
2. Put Create (NeoForge 1.21.1) into the `mods` folder.
3. Put `create_railway_systems-<version>.jar` into the `mods` folder.

## Contents (v0.1.0)

### German H/V and Sh light signals

| Block | Aspects |
|---|---|
| H/V light main signal | Hp0 (stop), Hp1 (proceed), Hp2 (proceed at reduced speed) |
| H/V light distant signal | Vr0 (expect stop), Vr1 (expect proceed), Vr2 (expect reduced speed) |
| H/V main signal with distant signal on the mast | Hp + Vr, distant signal dark when Hp0 |
| Light shunting signal (dwarf signal) | Sh0 (stop, movement prohibited), Sh1 (movement permitted) |
| Signal mast | Standard mast: two plates with rungs in between |
| Light signal mast | Slim mast: a single pole |
| Lattice signal mast | Wide square lattice mast: corner posts with diagonal braces |

### German H/V semaphore signals

| Block | Aspects |
|---|---|
| Semaphore main signal (one arm) | Hp0 (arm horizontal), Hp1 (arm raised 45°) |
| Semaphore main signal (two arms) | Hp0 (upper arm horizontal, lower arm hanging along the mast), Hp1 and Hp2 (both arms raised 45°; told apart at night by the lantern) |

The arms swing smoothly into their new position and reach beyond the block; the hitbox stays within the signal's blocks. At night a lantern shows red (Hp0), green (Hp1) or green above yellow (Hp2). Semaphore signals are three blocks tall and have no supplementary signals yet.

### German Ks signals

| Block | Aspects |
|---|---|
| Ks main signal | Hp0 (stop), Ks1 (proceed), optionally with Zs3 |
| Ks distant signal | Ks1, flashing Ks1 with Zs3v, Ks2 (expect stop), with Ne 2 board |
| Ks multi-section signal | Hp0, Ks1, flashing Ks1 with Zs3v, Ks2, optionally with Zs3 |

### Supplementary signals on main signals

| Signal | Appearance | When it is lit |
|---|---|---|
| Zs1 substitute signal | H/V: three white lights in an A shape, Ks: flashing white light | Signal shows stop and receives redstone |
| Zs7 caution signal | three yellow lights in a V shape | Signal shows stop and receives redstone |
| Zs8 opposite track substitute signal | diagonal row of white lights, flashing (in the Zs6 housing) | Signal shows stop and receives redstone |
| Zs2 route indicator | white letter A–Z | Signal shows proceed and receives redstone |
| Zs2v route pre-indicator | yellow letter on the distant signal | Announced main signal shows its Zs2 |
| Zs6 opposite track indicator | diagonal row of white lights | Signal shows proceed |
| Identification light (Kennlicht) | white light in the top left of the signal head | Signal is switched off, all other lights are dark |

Zs1/Zs7/Zs8 are purely visual: Create trains still won't pass a signal showing stop. A signal can carry both a substitute signal and a Zs2: the same redstone signal lights the substitute signal at stop and the Zs2 at proceed.

Zs2v is available on the H/V distant signal, the H/V combined signal, the Ks distant signal and the Ks multi-section signal.

All blocks are in the **Create: Railway Systems** creative tab.

### Usage

1. Place a Create signal on the track as usual.
2. With the signal in hand, **right-click the Create signal**. The signal is now linked and the Create signal is highlighted.
3. Place the signal. It may be at most 32 blocks away from the Create signal (server config `signalLinkRange`).
4. **Sneak + right-click** clears a link before the signal is placed.

A signal can't be placed without a link.

### Placement

- **Free-standing:** The signal stands on a mast. Put signal mast blocks underneath to make it as tall as you like.
- **On a wall:** Placed against a solid block behind it (e.g. a tunnel or bridge wall), the signal head moves to the back edge of the block and sits flat on the wall, without a mast or brackets.
- **On a signal mast:** Placed against any of the three signal mast blocks, the head also sits flush at the edge of its own block, without a mast of its own, and two short holder bars reach to the mast surface. Two-block-tall signals need a mast block behind both halves. This way one mast column can carry signals on several sides and at any height. Masts rotate in 16 steps of 22.5°: when placed they face the player's view direction, and each wrench click turns them one step. A signal on a mast turns with it around the mast centre, towards the nearest side of the mast; signals elsewhere keep their usual orientation. Masts from worlds made before this version reset to their default orientation.
- **Side brackets:** Placed against a solid block to the left or right, the signal keeps its centred position and gets a horizontal bracket to that block.
- If the supporting block is removed, the signal stands on its own mast again; if a mast is replaced by a solid block, it sits flat on the wall.
- **Main signals are two blocks tall:** H/V main signal, H/V main signal with distant signal on the mast, Ks main signal and Ks multi-section signal. The block above the placement position must be free. Breaking one half removes the other as well. Linking, wrench and pick-block work on both halves. Semaphore main signals are three blocks tall and need two free blocks above. Distant signals and the shunting signal are one block tall.
- **Shunting signal:** On the ground or on a solid block it stands on a small base. With a signal mast below, it sits directly on the mast without a base.
- The signal head always faces the player when placed.

### Configuring equipment

H/V main signals, H/V combined signals, Ks main signals and Ks multi-section signals have four Create value boxes on the **sides of the lower half**, two on each side, so they stay reachable when the signal sits on a wall. Aim at a box with the **wrench**, hold right-click and choose:

| | right side | left side |
|---|---|---|
| **top** | Substitute signal: none, Zs1, Zs7 or Zs8 | Zs2 letter: none or A–Z |
| **bottom** | Opposite track indicator: none or Zs6 | Operation: in service or switched off (identification light) |

Left and right are as seen from the front. Right-clicking with the wrench outside the boxes toggles Hp2 (H/V) or sets Zs3 (Ks) as before. Redstone for Zs1/Zs7/Zs8 and Zs2 can be applied to the upper or lower half, e.g. a lever, redstone block or redstone dust right next to the signal.

**Built-in wireless link:** The two-block-tall signals have two frequency slots on the left side of the **upper half** (seen from the front), just like a Create Redstone Link. Right-click a slot with an item in hand to set the frequency. A Redstone Link transmitting on the same frequency acts like redstone applied to the signal. No extra Redstone Link block is needed at the signal.

### Signal logic

- **H/V main signal:** Create signal red → Hp0, green/yellow → Hp1. Create has no concept of speeds, so the **Create wrench** toggles between Hp1 and Hp2.
- **Semaphore main signal:** Same logic as the H/V main signal. Only the two-arm version can show Hp2 (preselected with the wrench); on the one-arm version the wrench rotates the signal.
- **H/V distant signal:** Linked to the Create signal of the **announced** main signal and placed at braking distance in front of it. If that main signal imposes a speed (Hp2 or Ks Zs3), it shows Vr2.
- **H/V main signal with distant signal on the mast:** The main signal part works like the H/V main signal. The distant signal part automatically announces the signals at the end of the block section. If switches lead to several following signals, it only expects proceed when all of them show proceed, otherwise Vr0. When its own main signal shows Hp0, the distant signal is dark.
- **Shunting signal:** Create signal red → Sh0, green/yellow → Sh1.
- **Ks main signal:** Create signal red → Hp0, green/yellow → Ks1. The **wrench** sets the speed indicator **Zs3** (off, 10–90 km/h). It is lit while the signal shows proceed.
- **Ks distant signal:** Linked like the H/V distant signal to the Create signal of the announced main signal. Main signal at stop → Ks2. Main signal imposes a speed (Zs3 or H/V Hp2) → Ks1 flashes and the **Zs3v** shows it. Otherwise Ks1.
- **Ks multi-section signal:** Own Create signal red → Hp0. Otherwise, like the H/V combined signal, it automatically announces the following signals: Ks2, flashing Ks1 with Zs3v, or Ks1. Its own Zs3 can be set as well.
- **Zs2v:** Distant signals announce the letter the next main signal's Zs2 is currently showing. If several following signals show different letters, the Zs2v stays dark.
- **Cross-system:** H/V and Ks signals announce each other. An H/V Hp2 counts as 40 km/h, and a Ks Zs3 makes H/V distant signals show Vr2. With several following signals, the lowest speed is announced.

### Traffic lights

| Block / item | Description |
|---|---|
| Traffic light mast with arm | Mast with a curved bend and an arm over the road, vehicle signal head (red, yellow, green) at the end of the arm and optionally on the pole. Height and reach are configurable |
| Crosswalk light mast | Same mast with a crosswalk light over the road (sign 350 on both sides, lamp underneath, as used in Hamburg) and a flat sign 350 on the front and back of the pole. Height, reach and sign height are configurable; the light is switched by a built-in redstone link receiver |
| Pedestrian light | Red/green with pedestrian symbol. Put signal masts underneath to raise it, or right-click the pole of a traffic light or crosswalk mast to mount it there |
| Traffic light controller | Cabinet that switches the linked traffic lights according to a signal timing plan |
| Traffic light programmer | Tool for linking traffic lights to a controller |

**Placing a traffic light mast**

1. Hold the traffic light mast and **click into the air**. In the menu, set the pole height (3–12), reach (2–16), the side of the arm, the signal head on the pole and its height (in quarter blocks). A sketch shows the shape and the clearance.
2. Aim at a block: an outline shows pole, arm and signal heads (red if there is no room for the pole). **Right-click** places the mast with this shape. The signal heads face the player, the arm points to the player's left or right.
3. To change it later, use the **wrench** on the mast to open the same menu.

The vertical pole is made of blocks (collision, clickable). The bend (radius 2.5 blocks, smaller on very short arms), the arm and the signal heads are only rendered and have no collision. Breaking any part of the pole removes the whole mast.

**Crosswalk light mast:** Placed and adjusted like the traffic light mast; instead of the signal head on the pole, the menu sets the height of the sign on the pole. The foot of the mast holds a redstone link receiver with its two frequency slots on the back. While a redstone signal arrives on that frequency, the crosswalk light shines.

**Pedestrian light on the mast:** right-click a block of the pole of a traffic light or crosswalk mast with the pedestrian light. It is mounted on the side you clicked (clicking from above or below: facing you). It is a light of its own and is linked to the controller like a standalone pedestrian light, by clicking it. Sneak + wrench takes it off again; it also drops when the mast is broken.

**Stopping trains:** Like the railway signals, a traffic light can be linked to a Create signal by right-clicking it before placing, e.g. on a phantom track used for road vehicles. While the light shows red, red-yellow or yellow it holds that Create signal at stop and trains wait in front of it. Without a link the light only displays its aspect.

**Linking traffic lights**

1. Right-click the controller with the traffic light programmer.
2. Right-click the traffic lights one after another (any part of a mast works). Each light goes into the first group of its kind (vehicle or pedestrian); if there is none yet, one is created. Clicking a linked light again unlinks it.
3. Click into the air to finish.

While a controller is selected, it and all linked lights are outlined, colored by signal group.

**Signal timing plan** (right-click the controller)

- **Timing:** cycle time, yellow time, red-yellow time and intergreen time. Each signal group has a name, a kind (vehicle/pedestrian) and a green window ("green … until", in seconds). A window may wrap around the end of the cycle. The controller adds yellow after green and red-yellow before it for vehicle groups; pedestrian lights go straight from green to red. The timeline shows the sequence: left-click sets the green start, right-click the green end. Shift-click on −/+ changes by 5.
- **Conflicts:** matrix of conflicting groups that must never be green at the same time. If their green windows overlap or are closer than the intergreen time, the menu shows a warning.
- **Lights:** all linked lights with their position. Click to change the group (shift-click goes backwards), "Unlink" removes the light.

Changes apply when you click **Save**. **Redstone** on the controller switches to night mode: vehicle lights flash yellow, pedestrian lights are off, linked Create signals stay open.

**Coupling with a level crossing:** The controller contains a redstone link receiver, its two frequency slots are on the back. Set the same frequency as the level crossing controller. When the crossing switches on, vehicle groups that currently show green turn yellow for the yellow time and then red; all other groups and the pedestrian lights show red, linked Create signals hold. The cycle keeps running meanwhile. When the crossing switches off, the lights follow the plan again; a vehicle group whose green window is running shows red-yellow first. The crossing takes priority over night mode.

Example intersection, 60 s cycle: K1 (main road) green 0–25, K2 (side road) green 30–52, F1 (pedestrians parallel to K1) green 0–20. Mark K1/K2 and K2/F1 as conflicting in the matrix.

### Level crossings

| Block | Description |
|---|---|
| St. Andrew's cross | Sign 201 on a short post |
| Level crossing light (yellow/red) | German "Lichtzeichen": when switched on it shows yellow for 3 s, then steady red |
| Level crossing flashing light | Single red light that flashes while switched on |
| Level crossing barrier | Drive housing with a red-and-white boom that swings down across the road |
| Level crossing controller | Cabinet that detects approaching trains and switches the crossing |

Both lights sit in front of a black contrast plate with a white border. They are switched on while a redstone signal reaches the block or while their built-in redstone link receiver (two frequency slots on the back of the post) receives a signal. The post runs through the whole block, so a St. Andrew's cross can sit on top and signal masts can go underneath.

**On signal masts:** Like light signals, the crossing light, flashing light and St. Andrew's cross can be placed against the side of a signal mast (standard, light, lattice). They then hang flush in front of it without their own post, held by short brackets; several can be stacked on the same mast. The frequency slots of the lights then sit beside the plate. This only works on unrotated masts (mast step 0, 4, 8, 12); on masts turned at an angle the block stands freely. When the mast is removed, the block stands on its own post again.

**Barrier:** switched like the lights (redstone or the link receiver on the back of the housing). After switching on it waits 5 s (yellow and red phase of the lights), then lowers the boom within 6 s; when switched off it raises it right away. With the wrench, the value box on top sets the boom length (2–8 blocks), clicking the front of the housing moves the boom to the other side, any other face rotates the barrier. While the boom is lowering, the bell rings (can be turned off with `crossingBell` in the server config). The closed boom blocks the road: players and mobs can neither walk through nor jump over it; anyone standing under it while it closes can walk out. Solid blocks in its path are left alone. Open or moving, only the housing has collision.

**Automatic train detection:** Right-click the track at the crossing with the level crossing controller (like a Create track observer), then place the cabinet next to the track. The controller watches the track in both directions and switches on as soon as a train would reach the crossing within the warning time (default 20 s) at its current speed, or while a train is on the crossing. It switches off 2 s after the last car has passed and no other train is approaching. A train that stops in front of the crossing (e.g. at a signal) lets it open again and switches it on once it starts moving. Once switched on, the crossing stays closed at least until the barriers are down, and a train slowly approaching within 100 blocks keeps it closed.

**Direction filter:** With the wrench, the value box on top of the controller switches between *both directions* and *arrow direction only*. With the filter, the track marker shows an arrow like a Create signal; only trains travelling in that direction switch the crossing on (useful on double track with one track per direction). The arrow direction is chosen when clicking the track, just like with Create signals.

**Signals:** With the traffic light programmer, right-click the controller, then Create signals. Each click on a signal cycles: *protecting signal* → *road signal* → unbound.
- **Protecting signals** stand on the railway in front of the crossing. They are held at stop from switching on until the crossing is secured (barriers down, about 11.5 s). A train that comes too fast stops there instead of running into a closing crossing. The warning time should therefore be well above 12 s.
- **Road signals** are Create signals on a road made of phantom tracks. They stay red while the crossing is closed and until the barriers are up again, so road vehicles wait in front of the crossing.

The goggles show the state of the controller (open, closing, secured) and the bound signals.

While active, the controller sends a signal on the frequency of its built-in redstone link transmitter (two slots on the back) and emits redstone. Put the same frequency on the lights and barriers of the crossing, and on a nearby traffic light controller (see traffic lights). With several tracks, place one controller per track on the same frequency.

Only connected track is followed, never crossings with other tracks: vehicles on a road made of phantom tracks that crosses the railway are not detected. Warning time and search distance (default 600 blocks) are in the server config (`crossingWarningTime`, `crossingScanDistance`).

## Crafting

Everything can be crafted in survival at the crafting table, mostly from Create parts. The recipe book shows a recipe once you pick up one of its key ingredients (usually the first Create part); JEI/EMI show all recipes.

| Item | Main ingredients |
|---|---|
| Signal mast / light signal mast / lattice signal mast (4 each) | Iron sheets / iron bars |
| H/V main and distant signal | Create train signal, electron tube, dyes, iron sheets, signal mast |
| Ks main and distant signal | like H/V, with brass sheets |
| H/V combined, Ks multi-section signal | main signal + distant signal (shapeless) |
| Sh shunting signal | Create train signal, electron tube, white and red dye, iron sheets |
| Semaphore signal (1 arm / 2 arms) | Create train signal, andesite alloy, iron sheet, dyes, signal mast / 1-arm signal + iron sheet + dyes |
| Traffic light mast, pedestrian light | Electron tubes, red/yellow/green dye, iron sheets |
| Crosswalk light mast | Electron tube, redstone link, blue dye, iron sheets |
| Traffic light controller | Brass casing, electron tube, comparators, redstone |
| Traffic light programmer | Electron tube, brass sheet, redstone |
| St. Andrew's cross (2) | Iron sheet, red and white dye, stick |
| Level crossing light / flashing light | Electron tube(s), dyes, iron sheets, redstone link |
| Level crossing barrier | Andesite casing, cogwheel, redstone link, stick, dyes |
| Level crossing controller | Create train observer, railway casing, redstone link |

The exact patterns are in [`tools/recipes.py`](tools/recipes.py).

### Editing recipes (in the source)

All recipes are defined in **`tools/recipes.py`**. The JSON files under `src/main/resources/data/create_railway_systems/recipe/` and the recipe book unlocks under `.../advancement/recipes/` are generated from it. Don't edit them by hand, the next generator run overwrites them.

1. Change the recipe in `tools/recipes.py`.
2. Run `python tools/generate_assets.py`.
3. Rebuild (`./gradlew build`) or restart the test client. In a running world, `/reload` also loads changed recipes.

**Format:**

```python
# shaped: up to 3 rows of up to 3 characters, space = empty slot, one letter per ingredient
shaped("hv_main_signal", ["RTG", "ISI", " M "],
       R=RED, T=TUBE, G=GREEN, I=IRON_SHEET, S=TRACK_SIGNAL, M="signal_mast"),

# shapeless: list of ingredients, repeat an ingredient to need it twice
shapeless("hv_combined_signal", ["hv_main_signal", "hv_distant_signal"], unlock="hv_main_signal"),

# optional for both: count = number of items crafted (default 1),
#                    unlock = ingredient that unlocks the recipe in the recipe book
shaped("signal_mast", ["I", "I", "I"], count=4, I=IRON_SHEET),
```

**Ingredients:**

| Notation | Meaning | Example |
|---|---|---|
| `namespace:item` | an item of any mod | `"create:electron_tube"`, `"minecraft:comparator"` |
| `#namespace:tag` | any item with this tag | `"#c:dyes/red"`, `"#c:ingots/iron"` |
| `name` without namespace | an item of this mod | `"signal_mast"` |

Common ingredients are defined as constants at the top of the file (`TUBE`, `TRACK_SIGNAL`, `LINK`, `IRON_SHEET`, `BRASS_SHEET`, `RED` …). Changing a constant changes every recipe that uses it.

**Checks:** The generator aborts with a message if an item of the mod has no recipe or more than one, if a letter in a pattern has no ingredient or an ingredient is not used, or if a pattern is larger than 3×3 or has rows of different length. Example:

```
Errors in tools/recipes.py:
  signal_mast: character 'X' in the pattern has no ingredient
  crossing_controller: no recipe
```

New blocks or items therefore need a recipe in `tools/recipes.py` before the generator runs through.

### Changing recipes without rebuilding (servers, modpacks)

Recipes are normal data files, so a datapack can replace or remove them. Create a folder in `<world>/datapacks/`, e.g. `railway-recipes/`:

```
railway-recipes/
  pack.mcmeta
  data/create_railway_systems/recipe/
    hv_main_signal.json      replaces the H/V main signal recipe
    st_andrews_cross.json        removes the St. Andrew's cross recipe
```

`pack.mcmeta`:

```json
{ "pack": { "pack_format": 48, "description": "Custom railway recipes" } }
```

A replacement uses the normal Minecraft format; the generated files in the mod are good templates:

```json
{
  "type": "minecraft:crafting_shaped",
  "category": "redstone",
  "pattern": ["RTG", " S "],
  "key": {
    "R": { "tag": "c:dyes/red" },
    "G": { "tag": "c:dyes/green" },
    "T": { "item": "create:electron_tube" },
    "S": { "item": "create:track_signal" }
  },
  "result": { "id": "create_railway_systems:hv_main_signal", "count": 1 }
}
```

To remove a recipe, the file only contains a condition that is never met:

```json
{ "neoforge:conditions": [{ "type": "neoforge:false" }] }
```

Apply with `/reload`. KubeJS or CraftTweaker work as well.

## Development

Requires JDK 21 and Python 3.10+ with Pillow (`pip install pillow`).

```sh
./gradlew build                                # jar to build/libs/ (Windows: .\gradlew.bat build)
./gradlew runClient                            # start test client
./gradlew runClient -PquickPlay=<world>        # start test client directly into a singleplayer world
./gradlew runServer                            # start test server
python tools/generate_assets.py                # regenerate models, blockstates, textures, loot tables, recipes
python tools/generate_assets.py --templates     # export the built-in signals as Blockbench templates
```

Blockstates, models and placeholder textures are generated by `tools/generate_assets.py`. Geometry changes belong there (or in a Blockbench model, see below), not in the generated JSON files. The generator deletes models and blockstates it no longer produces.

### Custom models with Blockbench

A signal head can be designed in [Blockbench](https://www.blockbench.net/). The script generates all variants from it: aspects, mast or wall brackets, the lower/upper half for tall signals, and the overlay indicators at the marked positions.

1. Run `python tools/generate_assets.py --templates`. The built-in signals are written to `tools/models/templates/<block>.json` (not in Git, they contain local texture paths).
2. Open the template in the Blockbench desktop app (*File → Open Model*), project type **Java Block/Item**. On Windows the textures are loaded along with it.
3. Edit the model and save it with *File → Export → Export Block/Item Model* as `tools/models/<block>.json`, e.g. `tools/models/ks_main_signal.json`. The file name must be exactly the block name.
4. Run `python tools/generate_assets.py` and start the game.

Without a file in `tools/models/`, the built-in geometry is used.

The signal mast blocks can be replaced the same way with `tools/models/signal_mast.json`, `signal_mast_light.json` or `signal_mast_lattice.json` (no lamps or markers; every element is drawn). Signals without their own `mast` then use the standard mast too, repeated every 16 px and cut to height. Where a screen or sign intersects the mast, the mast is left out at that height. The mast sign and the overlay boxes move in front of the mast. Wall brackets keep their built-in shape.

**The names of elements (or their group) control their function:**

| Name | Meaning |
|---|---|
| `lamp_<name>` | Lamp. Its **north face** shows the matching lamp texture, on or off, depending on the aspect. The script sets up the glow. |
| `mast` | Only visible when the signal is free-standing. Without `mast`, the built-in mast is used. |
| `arm` | Marker only: height (y from–to) of the holder bars to a signal mast and of the side brackets, not rendered itself. |
| `base` | Shunting signal only: base when it is not on a signal mast. On a mast it is replaced by a mast stub up to the top of the base. |
| `ident_light`, `zs1`, `zs7` | Marker only: position of the lamps of these overlay indicators. For `zs1`/`zs7`, one element per lamp. |
| `zs2`, `zs2v`, `zs3`, `zs3v`, `zs6` | Marker only: box of the indicator. The script inserts the housing and symbol in front of it; the Zs8 uses the Zs6 box. |
| anything else | Solid signal body (screen, hoods, mast plate …) |

A trailing number is allowed (`arm2`, `lamp_red2`, `zs12`), but `mast_sign` does not count as `mast`. If a marker is missing, the indicator sits where it is in the built-in model; the script will point this out. A signal's template shows which indicators it has.

**Lamp names per block:**

| Block | Lamps |
|---|---|
| `hv_main_signal` | `lamp_red`, `lamp_green`, `lamp_yellow` |
| `hv_distant_signal` | `lamp_y_bl`, `lamp_y_tr`, `lamp_g_bl`, `lamp_g_tr` (yellow/green, bottom left/top right) |
| `hv_combined_signal` | both sets above |
| `sh_shunting_signal` | `lamp_r_l`, `lamp_r_r`, `lamp_w_bl`, `lamp_w_tr` |
| `ks_main_signal` | `lamp_red`, `lamp_green` |
| `ks_distant_signal` | `lamp_green`, `lamp_yellow` |
| `ks_multi_section_signal` | `lamp_red`, `lamp_green`, `lamp_yellow` |

**Rules:**

- The screen faces **north**. The blockstate rotates it for the other directions.
- The back of the signal head is at z = 6.5, as in the templates. On a wall or signal mast the whole head, overlays included, moves 9.5 px back to the block edge.
- Two-block-tall signals (H/V main, H/V combined, Ks main and Ks multi-section signal) are built at 0–32 px height, the others at 0–16 px. The script splits tall models at y = 16. Rotated elements are not cut but end up entirely in the half containing their center.
- All coordinates lie between −16 and 32. Rotation is only allowed around **one** axis in steps of 22.5° (−45 to 45). Otherwise the script aborts with a message.
- Textures go in `src/main/resources/assets/create_railway_systems/textures/block/` or in `tools/models/textures/`. The script copies them from the latter; this also replaces placeholders such as `lamp_red.png`. Other texture paths in the export are reduced to the file name.
- Texture variables with built-in names (`mast`, `screen`, `lamp_red` …) also apply to the generated parts. If you point `mast` to your own texture, the wall brackets get it too.
- Models from Blockbench are written with `render_type: cutout`, so transparent pixels work. Translucency does not.
- The `display` settings from Blockbench apply to the item.

### Structure

```
src/main/java/de/bausteinchen/railwaysystems/
  RailwaySystems.java, Config.java     Entry point and server config
  registry/                            Blocks, items, block entities, creative tab
  signal/                              Shared base: linking, block entity, mounting, mast, holding Create signals
  signal/hv/                           H/V and Sh signals
  signal/ks/                           Ks signals
  traffic/                             Traffic lights: mast, pedestrian light, controller, signal timing plan
  crossing/                            Level crossings: St. Andrew's cross, lights, barrier, controller, train detection
  network/                             Menu packets (client -> server)
  client/                              Overlay renderer for indicators, traffic light renderer, menus, outlines
tools/generate_assets.py               Asset generator
tools/recipes.py                       Crafting recipes (input for the generator)
tools/models/                          Custom Blockbench models and textures (optional)
```

## Releases

Versioning, changelog and CurseForge upload are automated, see [RELEASING.md](RELEASING.md).

## Planned

- Better textures

## License

MIT
