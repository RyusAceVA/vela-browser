/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.theme

import androidx.compose.ui.graphics.Color

/**
 * Curated, brand-neutral Material 3 Expressive palettes generated via [TonalPaletteGenerator].
 * Applications can use these out-of-the-box or create custom palettes from their own seed colors.
 */
object ExpressivePalettes {

    val Cobalt: ExpressivePalette by lazy {
        TonalPaletteGenerator.fromSeed(
            id = "cobalt",
            name = "Cobalt",
            seed = Color(0xFF4F52D6),
            tertiarySeed = Color(0xFF6B9E1B),
            style = PaletteStyle.VIBRANT,
        )
    }

    val Ocean: ExpressivePalette by lazy {
        TonalPaletteGenerator.fromSeed(
            id = "ocean",
            name = "Ocean",
            seed = Color(0xFF006E9C),
            tertiarySeed = Color(0xFFB54A5B),
        )
    }

    val Forest: ExpressivePalette by lazy {
        TonalPaletteGenerator.fromSeed(
            id = "forest",
            name = "Forest",
            seed = Color(0xFF1F7A3E),
            tertiarySeed = Color(0xFF9C6200),
        )
    }

    val Terracotta: ExpressivePalette by lazy {
        TonalPaletteGenerator.fromSeed(
            id = "terracotta",
            name = "Terracotta",
            seed = Color(0xFFB84C19),
            tertiarySeed = Color(0xFF6B53A6),
        )
    }

    val Orchid: ExpressivePalette by lazy {
        TonalPaletteGenerator.fromSeed(
            id = "orchid",
            name = "Orchid",
            seed = Color(0xFF9A3E82),
            tertiarySeed = Color(0xFF2B7A78),
        )
    }

    val Slate: ExpressivePalette by lazy {
        TonalPaletteGenerator.fromSeed(
            id = "slate",
            name = "Slate",
            seed = Color(0xFF566171),
            style = PaletteStyle.SOFT,
        )
    }

    val All: List<ExpressivePalette> by lazy {
        listOf(Cobalt, Ocean, Forest, Terracotta, Orchid, Slate)
    }
}
