"""
Crafting recipes for all blocks and items of the mod.

To adjust them, change the ingredients here and then run `python3 tools/generate_assets.py`; the
generator writes the recipes to src/main/resources/data/create_railway_systems/recipe/ and the
recipe book unlocks to .../advancement/recipes/. Deleting a recipe here also removes its
files, but the generator requires exactly one recipe for every item of the mod.

Format
------
shaped(result, pattern, **ingredients)
    pattern: up to 3 rows with up to 3 characters, space = empty slot
    ingredients: one letter per ingredient, e.g. T=TUBE

shapeless(result, [ingredient, ingredient, ...])
    shapeless, each ingredient once (a double ingredient = list it twice)

Optional arguments for both:
    count=4          number of items produced (default 1)
    unlock="..."     ingredient whose possession unlocks the recipe in the recipe book
                     (default: first Create ingredient, otherwise first ingredient)

Ingredients
-----------
    "create:electron_tube"   item with namespace (Create, Minecraft, ...)
    "#c:dyes/red"            tag: any item with this tag fits (# in front)
    "signal_mast"            item of this mod (without namespace)
"""

# --- common ingredients ---
TUBE = "create:electron_tube"
TRACK_SIGNAL = "create:track_signal"
TRACK_OBSERVER = "create:track_observer"
LINK = "create:redstone_link"
IRON_SHEET = "create:iron_sheet"
BRASS_SHEET = "create:brass_sheet"
ANDESITE_ALLOY = "create:andesite_alloy"
COGWHEEL = "create:cogwheel"
RAILWAY_CASING = "create:railway_casing"
BRASS_CASING = "create:brass_casing"
ANDESITE_CASING = "create:andesite_casing"
IRON_BARS = "minecraft:iron_bars"
STICK = "#c:rods/wooden"
REDSTONE = "#c:dusts/redstone"
COMPARATOR = "minecraft:comparator"
RED = "#c:dyes/red"
YELLOW = "#c:dyes/yellow"
GREEN = "#c:dyes/green"
WHITE = "#c:dyes/white"
BLUE = "#c:dyes/blue"


def shaped(result, pattern, count=1, unlock=None, **key):
    return {"kind": "shaped", "result": result, "pattern": pattern, "key": key, "count": count, "unlock": unlock}


def shapeless(result, ingredients, count=1, unlock=None):
    return {"kind": "shapeless", "result": result, "ingredients": ingredients, "count": count, "unlock": unlock}


RECIPES = [
    # --- Masts ---
    shaped("signal_mast", ["I", "I", "I"], count=4, I=IRON_SHEET),
    shaped("signal_mast_light", ["N", "I", "N"], count=4, N=IRON_BARS, I=IRON_SHEET),
    shaped("signal_mast_lattice", ["N", "N", "N"], count=4, N=IRON_BARS),

    # --- H/V and Sh (iron sheet) ---
    shaped("hv_main_signal", ["RTG", "ISI", " M "],
           R=RED, T=TUBE, G=GREEN, I=IRON_SHEET, S=TRACK_SIGNAL, M="signal_mast"),
    shaped("hv_distant_signal", ["YTG", "ISI", " M "],
           Y=YELLOW, T=TUBE, G=GREEN, I=IRON_SHEET, S=TRACK_SIGNAL, M="signal_mast"),
    shapeless("hv_combined_signal", ["hv_main_signal", "hv_distant_signal"], unlock="hv_main_signal"),
    shaped("sh_shunting_signal", ["WTR", "ISI"],
           W=WHITE, T=TUBE, R=RED, I=IRON_SHEET, S=TRACK_SIGNAL),

    # --- Ks (brass sheet) ---
    shaped("ks_main_signal", ["RTG", "BSB", " M "],
           R=RED, T=TUBE, G=GREEN, B=BRASS_SHEET, S=TRACK_SIGNAL, M="signal_mast"),
    shaped("ks_distant_signal", ["YTG", "BSB", " M "],
           Y=YELLOW, T=TUBE, G=GREEN, B=BRASS_SHEET, S=TRACK_SIGNAL, M="signal_mast"),
    shapeless("ks_multi_section_signal", ["ks_main_signal", "ks_distant_signal"], unlock="ks_main_signal"),

    # --- Semaphore signals ---
    shaped("semaphore_signal_1", ["RIW", " S ", "AMA"],
           R=RED, I=IRON_SHEET, W=WHITE, S=TRACK_SIGNAL, A=ANDESITE_ALLOY, M="signal_mast"),
    shapeless("semaphore_signal_2", ["semaphore_signal_1", IRON_SHEET, RED, WHITE], unlock="semaphore_signal_1"),

    # --- Traffic lights ---
    shaped("traffic_mast", ["RTI", "YTI", "GTI"],
           R=RED, Y=YELLOW, G=GREEN, T=TUBE, I=IRON_SHEET),
    shaped("pedestrian_light", ["RTI", "GTI"],
           R=RED, G=GREEN, T=TUBE, I=IRON_SHEET),
    shaped("crosswalk_mast", ["CTC", "ILI", " I "],
           C=BLUE, T=TUBE, I=IRON_SHEET, L=LINK),
    shaped("traffic_controller", ["RTR", "KXK"],
           R=REDSTONE, T=TUBE, K=COMPARATOR, X=BRASS_CASING),
    shaped("traffic_linker", ["T", "B", "R"],
           T=TUBE, B=BRASS_SHEET, R=REDSTONE),

    # --- Level crossings ---
    shaped("st_andrews_cross", ["R W", " I ", "WKR"], count=2,
           R=RED, W=WHITE, I=IRON_SHEET, K=STICK),
    shaped("crossing_light", ["ITY", "ITR", "ILI"],
           I=IRON_SHEET, T=TUBE, Y=YELLOW, R=RED, L=LINK),
    shaped("crossing_flasher", [" T ", "IRI", " L "],
           T=TUBE, I=IRON_SHEET, R=RED, L=LINK),
    shaped("crossing_barrier", ["RKW", "CXL"],
           R=RED, K=STICK, W=WHITE, C=COGWHEEL, X=ANDESITE_CASING, L=LINK),
    shaped("crossing_controller", ["O", "X", "L"],
           O=TRACK_OBSERVER, X=RAILWAY_CASING, L=LINK),
]
