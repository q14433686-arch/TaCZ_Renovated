"""Project-owned LR samples removed from the bundled distribution.

This list is for source/release checks only.  It must not be used to filter
indexes loaded from players' data packs or other namespaces at runtime.
"""

RETIRED_LR_SAMPLES = {
    "throwable": (
        "test_grenade", "test_sticky_grenade", "test_smoke_grenade", "test_gas_grenade",
        "test_splash_grenade", "test_flashbang", "test_c4",
    ),
    "consumable": ("test_medkit",),
    "melee": ("test_knife",),
}

RETIRED_LR_IDS = frozenset(
    f"lrtactical:{name}" for names in RETIRED_LR_SAMPLES.values() for name in names
)

RETIRED_LR_RESOURCE_PATHS = frozenset(
    f"data/lrtactical/{kind}/{category}/{name}.json"
    for kind in ("index", "recipe")
    for category, names in RETIRED_LR_SAMPLES.items()
    for name in names
)
