package com.example.model

object GameCatalog {

    val allShopItems: List<ShopItem> = listOf(
        // HATS
        ShopItem("hat_cap", "Sport Cap", ShopCategory.HATS, 60, "🧢", "Cool sky-blue baseball cap", 0xFF2FA8FF),
        ShopItem("hat_crown", "Gold Crown", ShopCategory.HATS, 140, "👑", "Royal golden buddy crown", 0xFFFFB703, unlockLevel = 2),
        ShopItem("hat_beanie", "Cozy Beanie", ShopCategory.HATS, 75, "🧶", "Warm crimson knit beanie", 0xFFE63946),
        ShopItem("hat_party", "Party Hat", ShopCategory.HATS, 50, "🎉", "Festive polka-dot party cone", 0xFFFF4D8D),
        ShopItem("hat_wizard", "Star Wizard", ShopCategory.HATS, 160, "🧙", "Magical starry wizard hat", 0xFF7B61FF, unlockLevel = 3),
        ShopItem("hat_bunny", "Bunny Ears", ShopCategory.HATS, 90, "🐰", "Fluffy pastel bunny headband", 0xFFFF85A1),

        // GLASSES
        ShopItem("glass_shades", "Cool Shades", ShopCategory.GLASSES, 65, "🕶️", "Classic dark aviator sunglasses", 0xFF251E2E),
        ShopItem("glass_stars", "Star Specs", ShopCategory.GLASSES, 110, "⭐", "Superstar golden star frames", 0xFFFFB703),
        ShopItem("glass_round", "Smart Specs", ShopCategory.GLASSES, 55, "👓", "Playful round scholarly glasses", 0xFF3A86FF),
        ShopItem("glass_hearts", "Heart Shades", ShopCategory.GLASSES, 95, "💖", "Rosy berry heart sunglasses", 0xFFFF4D8D),

        // CLOTHES / OUTFIT STYLES
        ShopItem("clothes_classic", "Original Orange", ShopCategory.CLOTHES, 0, "🧡", "Milo's signature orange sweater", 0xFFFF6B35),
        ShopItem("clothes_hero", "Hero Cape", ShopCategory.CLOTHES, 130, "🦸", "Flowing crimson cape & star crest", 0xFFE63946),
        ShopItem("clothes_rainbow", "Rainbow Patch", ShopCategory.CLOTHES, 85, "🌈", "Cheerful rainbow emblem & sparkle", 0xFF2FA8FF),
        ShopItem("clothes_space", "Space Suit Badge", ShopCategory.CLOTHES, 150, "🚀", "Galaxy explorer chest badge & glow", 0xFF7B61FF, unlockLevel = 2),
        ShopItem("clothes_varsity", "Champion Medal", ShopCategory.CLOTHES, 120, "🏅", "Golden varsity ribbon & crest", 0xFFFFB703),

        // ACCESSORIES
        ShopItem("acc_bowtie", "Red Bow Tie", ShopCategory.ACCESSORIES, 50, "🎀", "Dapper crimson silk bow tie", 0xFFE63946),
        ShopItem("acc_chain", "Star Pendant", ShopCategory.ACCESSORIES, 95, "✨", "Shiny golden star necklace", 0xFFFFB703),
        ShopItem("acc_scarf", "Cozy Scarf", ShopCategory.ACCESSORIES, 70, "🧣", "Soft mint-striped winter scarf", 0xFF1EC99B),
        ShopItem("acc_wings", "Sparkle Wings", ShopCategory.ACCESSORIES, 180, "🪽", "Shimmering pastel buddy wings", 0xFF9B5DE5, unlockLevel = 3),

        // TOYS
        ShopItem("toy_soccer", "Soccer Ball", ShopCategory.TOYS, 0, "⚽", "Bouncy classic football", 0xFF251E2E),
        ShopItem("toy_duck", "Squeaky Duck", ShopCategory.TOYS, 45, "🦆", "Cheerful yellow rubber ducky", 0xFFFFB703),
        ShopItem("toy_rocket", "Mini Rocket", ShopCategory.TOYS, 90, "🚀", "Zooming toy spaceship", 0xFFFF6B35),
        ShopItem("toy_guitar", "Pop Guitar", ShopCategory.TOYS, 120, "🎸", "Playful musical jam guitar", 0xFFFF4D8D),
        ShopItem("toy_yoyo", "Rainbow Yo-Yo", ShopCategory.TOYS, 60, "🪀", "Spinning neon yo-yo trick toy", 0xFF1EC99B),

        // FURNITURE / ROOM DECOR
        ShopItem("furn_beanbag", "Cozy Beanbag", ShopCategory.FURNITURE, 0, "🛋️", "Plush coral lounge cushion", 0xFFFF6B35),
        ShopItem("furn_plant", "Happy Plant", ShopCategory.FURNITURE, 70, "🪴", "Lush potted monstera leaf", 0xFF1EC99B),
        ShopItem("furn_lamp", "Lava Lamp", ShopCategory.FURNITURE, 110, "🫧", "Glowing bubbling retro lamp", 0xFFFF4D8D),
        ShopItem("furn_boombox", "Retro Boombox", ShopCategory.FURNITURE, 130, "📻", "Musical stereo speaker box", 0xFF2FA8FF),
        ShopItem("furn_trophy", "Trophy Stand", ShopCategory.FURNITURE, 160, "🏆", "Golden champion display pedestal", 0xFFFFB703),

        // ROOM THEMES
        ShopItem("theme_sunny", "Sunny Toybox", ShopCategory.THEMES, 0, "☀️", "Warm sunlit cream & sky room", 0xFFFFB703),
        ShopItem("theme_galaxy", "Starry Galaxy", ShopCategory.THEMES, 150, "🌌", "Dreamy cosmic planetarium room", 0xFF5A4FCF),
        ShopItem("theme_beach", "Tropical Beach", ShopCategory.THEMES, 140, "🏝️", "Breezy ocean cove & palm glow", 0xFF00B4D8),
        ShopItem("theme_treehouse", "Cozy Treehouse", ShopCategory.THEMES, 160, "🌳", "Warm woodland cabin & leaves", 0xFF2D936C),
        ShopItem("theme_arcade", "Neon Arcade", ShopCategory.THEMES, 190, "🕹️", "Vibrant synthwave game loft", 0xFFFF2E93, unlockLevel = 2),

        // FOOD SNACKS
        ShopItem("food_apple", "Crispy Apple", ShopCategory.FOOD, 12, "🍎", "+18 Hunger, +6 Energy", 0xFFE63946, hungerBoost = 18, happyBoost = 5, energyBoost = 6),
        ShopItem("food_pizza", "Cheesy Pizza", ShopCategory.FOOD, 24, "🍕", "+30 Hunger, +12 Happy", 0xFFFF7A2F, hungerBoost = 30, happyBoost = 12, energyBoost = 4),
        ShopItem("food_cupcake", "Berry Cupcake", ShopCategory.FOOD, 20, "🧁", "+16 Hunger, +20 Happy", 0xFFFF4D8D, hungerBoost = 16, happyBoost = 20, energyBoost = 6),
        ShopItem("food_icecream", "Rainbow Cone", ShopCategory.FOOD, 22, "🍦", "+14 Hunger, +24 Happy", 0xFF2FA8FF, hungerBoost = 14, happyBoost = 24, energyBoost = 5),
        ShopItem("food_avocado", "Power Toast", ShopCategory.FOOD, 28, "🥑", "+26 Hunger, +16 Energy", 0xFF1EC99B, hungerBoost = 26, happyBoost = 8, energyBoost = 16),
        ShopItem("food_smoothie", "Super Smoothie", ShopCategory.FOOD, 35, "🥤", "+28 Hunger, +24 Energy, +15 Happy", 0xFF9B5DE5, hungerBoost = 28, happyBoost = 15, energyBoost = 24)
    )

    val foodItems: List<ShopItem> = allShopItems.filter { it.category == ShopCategory.FOOD }

    fun itemById(id: String?): ShopItem? = allShopItems.firstOrNull { it.id == id }

    fun itemsByCategory(category: ShopCategory): List<ShopItem> =
        allShopItems.filter { it.category == category }

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("ach_talk", "First Words", "Talk with Milo using the microphone", "🎙️", 1, 50),
        AchievementDef("ach_giggle", "Giggle Master", "Pet or tickle Milo 10 times", "😄", 10, 65),
        AchievementDef("ach_feed", "Snack Chef", "Feed Milo 5 tasty treats", "🍕", 5, 60),
        AchievementDef("ach_bath", "Bubble Pro", "Give Milo 3 sparkling baths", "🫧", 3, 70),
        AchievementDef("ach_arcade", "Arcade Star", "Score 100+ points in any mini-game", "🎮", 100, 90),
        AchievementDef("ach_shop", "Style Icon", "Unlock 6 items in the boutique", "👑", 6, 100),
        AchievementDef("ach_level", "Best Pals", "Reach Player Level 3", "⭐", 3, 120)
    )

    val dailyRewards: List<Int> = listOf(40, 60, 85, 110, 140, 175, 250)
}
