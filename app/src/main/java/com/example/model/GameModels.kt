package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class GameRoom {
    HOME,
    FOOD,
    BATH,
    SLEEP,
    PLAY,
    SHOP
}

enum class CharacterAnimState {
    IDLE,
    BLINK,
    SMILE,
    LAUGH,
    TALKING,
    SLEEPING,
    EATING,
    JUMPING,
    DANCING,
    SURPRISED,
    PLAYING_TOY,
    BATHING
}

enum class PetMood(val label: String, val emoji: String) {
    ECSTATIC("Super Happy!", "🤩"),
    HAPPY("Feeling Great", "😊"),
    CHILL("Cozy & Chill", "🙂"),
    HUNGRY("Tummy Rumbling", "😋"),
    SLEEPY("Feeling Sleepy", "😴"),
    MESSY("Needs a Bath", "🫧"),
    SAD("Wants Attention", "🥺")
}

enum class GrowthStage(val title: String, val minLevel: Int) {
    LITTLE_BUDDY("Little Buddy", 1),
    PLAYFUL_PAL("Playful Pal", 3),
    COOL_EXPLORER("Cool Explorer", 6),
    SUPER_STAR("Super Star", 10);

    companion object {
        fun forLevel(level: Int): GrowthStage =
            entries.lastOrNull { level >= it.minLevel } ?: LITTLE_BUDDY
    }
}

enum class ShopCategory {
    HATS,
    GLASSES,
    CLOTHES,
    ACCESSORIES,
    TOYS,
    FURNITURE,
    THEMES,
    FOOD
}

enum class TouchZone {
    HEAD,
    FACE,
    BELLY,
    FEET
}

enum class MiniGameType {
    SNACK_CATCH,
    BUBBLE_POP,
    DANCE_PARTY
}

data class AnchorPoint(val x: Float, val y: Float)

/**
 * Modular character configuration.
 * Swap [drawableResId] and normalized facial/body anchors to drop in a brand-new
 * custom character image or sprite sheet without rebuilding any game systems.
 */
data class CharacterConfig(
    val id: String = "milo_custom",
    val displayName: String = "Milo",
    @DrawableRes val drawableResId: Int = R.drawable.character_milo,
    val aspectRatio: Float = 295f / 960f,
    val hatAnchor: AnchorPoint = AnchorPoint(0.47f, 0.045f),
    val eyeLeftAnchor: AnchorPoint = AnchorPoint(0.26f, 0.123f),
    val eyeRightAnchor: AnchorPoint = AnchorPoint(0.43f, 0.124f),
    val glassesAnchor: AnchorPoint = AnchorPoint(0.34f, 0.124f),
    val mouthAnchor: AnchorPoint = AnchorPoint(0.31f, 0.175f),
    val cheekLeftAnchor: AnchorPoint = AnchorPoint(0.22f, 0.155f),
    val cheekRightAnchor: AnchorPoint = AnchorPoint(0.45f, 0.158f),
    val collarAnchor: AnchorPoint = AnchorPoint(0.47f, 0.258f),
    val chestAnchor: AnchorPoint = AnchorPoint(0.48f, 0.39f)
)

data class ShopItem(
    val id: String,
    val name: String,
    val category: ShopCategory,
    val price: Int,
    val emoji: String,
    val description: String,
    val accentHex: Long = 0xFFFF6B35,
    val hungerBoost: Int = 0,
    val happyBoost: Int = 0,
    val energyBoost: Int = 0,
    val unlockLevel: Int = 1
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val target: Int,
    val rewardCoins: Int
)

data class FloatingFeedback(
    val id: Long,
    val text: String,
    val emoji: String = "",
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

data class SoapBubble(
    val id: Long,
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float
)

data class PersistedGameData(
    val coins: Int = 180,
    val xp: Int = 0,
    val level: Int = 1,
    val hunger: Float = 82f,
    val happiness: Float = 86f,
    val energy: Float = 88f,
    val cleanliness: Float = 84f,
    val isSleeping: Boolean = false,
    val ownedItemIds: List<String> = listOf(
        "clothes_classic",
        "toy_soccer",
        "furn_beanbag",
        "theme_sunny"
    ),
    val foodInventory: Map<String, Int> = mapOf(
        "food_apple" to 4,
        "food_pizza" to 2,
        "food_cupcake" to 2,
        "food_smoothie" to 1
    ),
    val equippedHat: String? = null,
    val equippedGlasses: String? = null,
    val equippedClothes: String = "clothes_classic",
    val equippedAccessory: String? = null,
    val equippedToy: String = "toy_soccer",
    val equippedFurniture: String = "furn_beanbag",
    val activeRoomTheme: String = "theme_sunny",
    val lastDailyClaimEpochDay: Long = -1L,
    val dailyStreak: Int = 0,
    val achievementProgress: Map<String, Int> = emptyMap(),
    val claimedAchievementIds: List<String> = emptyList(),
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val voicePitch: Float = 1.48f,
    val lastUpdatedMillis: Long = System.currentTimeMillis()
)

data class GameUiState(
    val characterConfig: CharacterConfig = CharacterConfig(),
    val currentRoom: GameRoom = GameRoom.HOME,
    val animState: CharacterAnimState = CharacterAnimState.IDLE,
    val coins: Int = 180,
    val xp: Int = 0,
    val level: Int = 1,
    val hunger: Float = 82f,
    val happiness: Float = 86f,
    val energy: Float = 88f,
    val cleanliness: Float = 84f,
    val isSleeping: Boolean = false,
    val lampOn: Boolean = true,
    val ownedItemIds: Set<String> = setOf("clothes_classic", "toy_soccer", "furn_beanbag", "theme_sunny"),
    val foodInventory: Map<String, Int> = mapOf(
        "food_apple" to 4,
        "food_pizza" to 2,
        "food_cupcake" to 2,
        "food_smoothie" to 1
    ),
    val equippedHat: String? = null,
    val equippedGlasses: String? = null,
    val equippedClothes: String = "clothes_classic",
    val equippedAccessory: String? = null,
    val equippedToy: String = "toy_soccer",
    val equippedFurniture: String = "furn_beanbag",
    val activeRoomTheme: String = "theme_sunny",
    val bathModeSoap: Boolean = true,
    val soapBubbles: List<SoapBubble> = emptyList(),
    val isRinsingWater: Boolean = false,
    val activeMiniGame: MiniGameType? = null,
    val activeFoodEmoji: String? = null,
    val characterTiltX: Float = 0f,
    val characterNudgeX: Float = 0f,
    val isBlinking: Boolean = false,
    val floatingFeedbacks: List<FloatingFeedback> = emptyList(),
    val bannerMessage: String? = null,
    val showSettingsDialog: Boolean = false,
    val showDailyDialog: Boolean = false,
    val showAchievementsDialog: Boolean = false,
    val canClaimDaily: Boolean = true,
    val dailyStreak: Int = 0,
    val achievementProgress: Map<String, Int> = emptyMap(),
    val claimedAchievementIds: Set<String> = emptySet(),
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val voicePitch: Float = 1.48f,
    val selectedShopCategory: ShopCategory = ShopCategory.HATS
) {
    val xpForNextLevel: Int get() = 100 + (level - 1) * 55
    val xpProgress: Float get() = (xp.toFloat() / xpForNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f)
    val growthStage: GrowthStage get() = GrowthStage.forLevel(level)

    val healthScore: Float
        get() = ((hunger + happiness + energy + cleanliness) / 4f).coerceIn(0f, 100f)

    val mood: PetMood
        get() = when {
            isSleeping -> PetMood.SLEEPY
            hunger < 30f -> PetMood.HUNGRY
            cleanliness < 30f -> PetMood.MESSY
            energy < 25f -> PetMood.SLEEPY
            happiness < 35f -> PetMood.SAD
            healthScore >= 82f && happiness >= 80f -> PetMood.ECSTATIC
            healthScore >= 60f -> PetMood.HAPPY
            else -> PetMood.CHILL
        }

    val unclaimedAchievementsCount: Int
        get() = GameCatalog.achievements.count { def ->
            val prog = achievementProgress[def.id] ?: 0
            prog >= def.target && def.id !in claimedAchievementIds
        }
}
