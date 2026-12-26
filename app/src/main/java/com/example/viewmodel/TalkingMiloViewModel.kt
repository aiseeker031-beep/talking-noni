package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameSfx
import com.example.audio.SoundEffectsEngine
import com.example.audio.VoicePhase
import com.example.audio.VoiceRepeatEngine
import com.example.audio.VoiceUiState
import com.example.data.GameRepository
import com.example.model.CharacterAnimState
import com.example.model.FloatingFeedback
import com.example.model.GameCatalog
import com.example.model.GameRoom
import com.example.model.GameUiState
import com.example.model.MiniGameType
import com.example.model.PersistedGameData
import com.example.model.ShopCategory
import com.example.model.SoapBubble
import com.example.model.TouchZone
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random

class TalkingMiloViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application)
    val soundEngine = SoundEffectsEngine(application)
    val voiceEngine = VoiceRepeatEngine(application)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    val voiceState: StateFlow<VoiceUiState> = voiceEngine.state

    private var animResetJob: Job? = null
    private var feedbackCounter = 0L
    private var bubbleCounter = 0L
    private var bathScrubCount = 0
    private var lastDailyClaimDay: Long = -1L

    init {
        loadSavedState()
        observeVoicePhase()
        startVitalDecayLoop()
        startNaturalIdleLoop()
    }

    private fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    private fun loadSavedState() {
        viewModelScope.launch {
            val saved = repository.loadGame()
            val now = System.currentTimeMillis()
            val elapsedMinutes = ((now - saved.lastUpdatedMillis).coerceAtLeast(0L) / 60_000f)
                .coerceAtMost(360f)

            val adjustedHunger = (saved.hunger - elapsedMinutes * 0.22f).coerceIn(18f, 100f)
            val adjustedClean = (saved.cleanliness - elapsedMinutes * 0.14f).coerceIn(20f, 100f)
            val adjustedHappy = (saved.happiness - elapsedMinutes * 0.16f).coerceIn(22f, 100f)
            val adjustedEnergy = if (saved.isSleeping) {
                (saved.energy + elapsedMinutes * 1.4f).coerceIn(10f, 100f)
            } else {
                (saved.energy - elapsedMinutes * 0.18f).coerceIn(18f, 100f)
            }

            lastDailyClaimDay = saved.lastDailyClaimEpochDay
            val canClaim = lastDailyClaimDay < currentEpochDay()

            soundEngine.soundEnabled = saved.soundEnabled
            soundEngine.musicEnabled = saved.musicEnabled
            soundEngine.vibrationEnabled = saved.vibrationEnabled
            voiceEngine.voicePitchMultiplier = saved.voicePitch

            _uiState.update {
                it.copy(
                    coins = saved.coins,
                    xp = saved.xp,
                    level = saved.level,
                    hunger = adjustedHunger,
                    happiness = adjustedHappy,
                    energy = adjustedEnergy,
                    cleanliness = adjustedClean,
                    isSleeping = saved.isSleeping && adjustedEnergy < 98f,
                    lampOn = !(saved.isSleeping && adjustedEnergy < 98f),
                    animState = if (saved.isSleeping && adjustedEnergy < 98f) {
                        CharacterAnimState.SLEEPING
                    } else {
                        CharacterAnimState.IDLE
                    },
                    ownedItemIds = saved.ownedItemIds.toSet(),
                    foodInventory = saved.foodInventory,
                    equippedHat = saved.equippedHat,
                    equippedGlasses = saved.equippedGlasses,
                    equippedClothes = saved.equippedClothes,
                    equippedAccessory = saved.equippedAccessory,
                    equippedToy = saved.equippedToy,
                    equippedFurniture = saved.equippedFurniture,
                    activeRoomTheme = saved.activeRoomTheme,
                    canClaimDaily = canClaim,
                    dailyStreak = saved.dailyStreak,
                    achievementProgress = saved.achievementProgress,
                    claimedAchievementIds = saved.claimedAchievementIds.toSet(),
                    soundEnabled = saved.soundEnabled,
                    musicEnabled = saved.musicEnabled,
                    vibrationEnabled = saved.vibrationEnabled,
                    voicePitch = saved.voicePitch
                )
            }
        }
    }

    private fun persistNow() {
        val s = _uiState.value
        viewModelScope.launch {
            repository.saveGame(
                PersistedGameData(
                    coins = s.coins,
                    xp = s.xp,
                    level = s.level,
                    hunger = s.hunger,
                    happiness = s.happiness,
                    energy = s.energy,
                    cleanliness = s.cleanliness,
                    isSleeping = s.isSleeping,
                    ownedItemIds = s.ownedItemIds.toList(),
                    foodInventory = s.foodInventory,
                    equippedHat = s.equippedHat,
                    equippedGlasses = s.equippedGlasses,
                    equippedClothes = s.equippedClothes,
                    equippedAccessory = s.equippedAccessory,
                    equippedToy = s.equippedToy,
                    equippedFurniture = s.equippedFurniture,
                    activeRoomTheme = s.activeRoomTheme,
                    lastDailyClaimEpochDay = lastDailyClaimDay,
                    dailyStreak = s.dailyStreak,
                    achievementProgress = s.achievementProgress,
                    claimedAchievementIds = s.claimedAchievementIds.toList(),
                    soundEnabled = s.soundEnabled,
                    musicEnabled = s.musicEnabled,
                    vibrationEnabled = s.vibrationEnabled,
                    voicePitch = s.voicePitch
                )
            )
        }
    }

    private fun observeVoicePhase() {
        viewModelScope.launch {
            voiceEngine.state.collect { v ->
                when (v.phase) {
                    VoicePhase.PLAYING -> {
                        if (_uiState.value.isSleeping) wakeUpInternal()
                        _uiState.update { it.copy(animState = CharacterAnimState.TALKING) }
                    }
                    VoicePhase.IDLE -> {
                        if (_uiState.value.animState == CharacterAnimState.TALKING) {
                            _uiState.update {
                                it.copy(
                                    animState = if (it.isSleeping) {
                                        CharacterAnimState.SLEEPING
                                    } else {
                                        CharacterAnimState.SMILE
                                    }
                                )
                            }
                            scheduleReturnToIdle(1200L)
                        }
                    }
                    VoicePhase.RECORDING -> {
                        if (_uiState.value.isSleeping) wakeUpInternal()
                    }
                }
            }
        }
    }

    private fun startVitalDecayLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(8_000L)
                val s = _uiState.value
                if (s.isSleeping) {
                    val nextEnergy = (s.energy + 4.5f).coerceAtMost(100f)
                    val nextHappy = (s.happiness + 0.8f).coerceAtMost(100f)
                    _uiState.update {
                        it.copy(
                            energy = nextEnergy,
                            happiness = nextHappy,
                            hunger = (it.hunger - 0.35f).coerceAtLeast(5f)
                        )
                    }
                    if (nextEnergy >= 100f) {
                        spawnFeedback("Fully Rested!", "✨")
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            hunger = (it.hunger - 0.55f).coerceAtLeast(0f),
                            energy = (it.energy - 0.40f).coerceAtLeast(0f),
                            cleanliness = (it.cleanliness - 0.35f).coerceAtLeast(0f),
                            happiness = (it.happiness - 0.42f).coerceAtLeast(0f)
                        )
                    }
                }
                persistNow()
            }
        }
    }

    private fun startNaturalIdleLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(Random.nextLong(2600L, 4800L))
                val s = _uiState.value
                if (!s.isSleeping && s.activeMiniGame == null) {
                    _uiState.update { it.copy(isBlinking = true) }
                    delay(150L)
                    _uiState.update { it.copy(isBlinking = false) }
                }

                // Occasional spontaneous idle personality animation
                if (Random.nextFloat() < 0.28f &&
                    _uiState.value.animState == CharacterAnimState.IDLE &&
                    !_uiState.value.isSleeping &&
                    _uiState.value.activeMiniGame == null
                ) {
                    val moodAnim = when {
                        _uiState.value.energy < 28f -> CharacterAnimState.SURPRISED
                        _uiState.value.happiness >= 75f -> CharacterAnimState.SMILE
                        else -> CharacterAnimState.IDLE
                    }
                    if (moodAnim != CharacterAnimState.IDLE) {
                        triggerTempAnimation(moodAnim, 1400L)
                    }
                }
            }
        }
    }

    // --- Navigation ---

    fun selectRoom(room: GameRoom) {
        soundEngine.play(GameSfx.TAP_POP)
        soundEngine.vibrate(14L, 50)
        if (room != GameRoom.HOME && _uiState.value.animState == CharacterAnimState.DANCING) {
            soundEngine.stopDanceMusic()
        }
        _uiState.update {
            it.copy(
                currentRoom = room,
                activeMiniGame = if (room == GameRoom.PLAY) it.activeMiniGame else null,
                isRinsingWater = false,
                bannerMessage = null
            )
        }
        if (room != GameRoom.SLEEP && _uiState.value.isSleeping) {
            wakeUpInternal()
        }
    }

    // --- Voice & Talking ---

    fun startVoiceRecording() {
        if (_uiState.value.isSleeping) wakeUpInternal()
        soundEngine.stopDanceMusic()
        soundEngine.vibrate(25L, 100)
        voiceEngine.startRecording { hasAudio ->
            if (hasAudio) {
                incrementAchievement("ach_talk", 1)
                grantReward(coinsDelta = 5, xpDelta = 10, happyDelta = 6f)
            }
        }
    }

    fun stopVoiceRecording() {
        voiceEngine.stopRecording()
    }

    fun replayVoice() {
        if (_uiState.value.isSleeping) wakeUpInternal()
        soundEngine.stopDanceMusic()
        voiceEngine.replayLastRecording()
    }

    fun deleteVoiceRecording() {
        soundEngine.play(GameSfx.TAP_POP)
        voiceEngine.deleteRecording()
        showBanner("Voice clip deleted")
    }

    fun dismissVoiceError() {
        voiceEngine.clearError()
    }

    // --- Character Touch Interactions ---

    fun onTapCharacter(zone: TouchZone) {
        if (_uiState.value.isSleeping) {
            wakeUpInternal()
            spawnFeedback("Good morning!", "☀️")
            return
        }
        if (_uiState.value.currentRoom == GameRoom.BATH) {
            onBathTouch(0.5f, 0.45f)
            return
        }

        soundEngine.vibrate(20L, 90)
        when (zone) {
            TouchZone.HEAD -> {
                soundEngine.play(GameSfx.PET_CHIME)
                triggerTempAnimation(CharacterAnimState.SMILE, 1500L)
                grantReward(coinsDelta = 1, xpDelta = 4, happyDelta = 5f)
                incrementAchievement("ach_giggle", 1)
                spawnFeedback("Aww, nice!", "💛")
            }
            TouchZone.FACE -> {
                soundEngine.play(GameSfx.POKE_BOING)
                triggerTempAnimation(CharacterAnimState.SURPRISED, 1400L)
                grantReward(coinsDelta = 1, xpDelta = 3, happyDelta = 3f)
                spawnFeedback("Boop!", "😮")
            }
            TouchZone.BELLY -> {
                soundEngine.play(GameSfx.GIGGLE)
                triggerTempAnimation(CharacterAnimState.LAUGH, 1800L)
                grantReward(coinsDelta = 2, xpDelta = 5, happyDelta = 7f)
                incrementAchievement("ach_giggle", 1)
                spawnFeedback("Hehehe!", "😂")
            }
            TouchZone.FEET -> {
                soundEngine.play(GameSfx.JUMP_WHOOSH)
                triggerTempAnimation(CharacterAnimState.JUMPING, 1300L)
                grantReward(coinsDelta = 2, xpDelta = 4, happyDelta = 5f, energyDelta = -1.5f)
                spawnFeedback("Boing!", "⚡")
            }
        }
    }

    fun onDoubleTapCharacter() {
        if (_uiState.value.isSleeping) wakeUpInternal()
        soundEngine.play(GameSfx.LEVEL_UP)
        soundEngine.vibrate(35L, 140)
        triggerTempAnimation(CharacterAnimState.JUMPING, 1600L)
        grantReward(coinsDelta = 3, xpDelta = 8, happyDelta = 9f, energyDelta = -2f)
        spawnFeedback("Super Flip!", "🌟")
    }

    fun onLongPressCharacter() {
        if (_uiState.value.isSleeping) wakeUpInternal()
        soundEngine.play(GameSfx.DANCE_NOTE_4)
        soundEngine.vibrate(45L, 160)
        triggerDancePartyBurst()
        spawnFeedback("Party Time!", "🎉")
    }

    fun onDragCharacter(deltaX: Float, deltaY: Float, normX: Float, normY: Float) {
        if (_uiState.value.currentRoom == GameRoom.BATH) {
            onBathTouch(normX, normY)
            return
        }
        if (_uiState.value.isSleeping) return

        val clampedTilt = (deltaX * 0.45f).coerceIn(-18f, 18f)
        val clampedNudge = (deltaX * 0.6f).coerceIn(-28f, 28f)
        _uiState.update {
            it.copy(
                characterTiltX = clampedTilt,
                characterNudgeX = clampedNudge
            )
        }

        if (abs(deltaX) > 10f || abs(deltaY) > 10f) {
            val isHeadZone = normY < 0.34f
            if (isHeadZone) {
                if (_uiState.value.animState != CharacterAnimState.SMILE) {
                    soundEngine.play(GameSfx.PET_CHIME)
                    triggerTempAnimation(CharacterAnimState.SMILE, 1200L)
                    grantReward(coinsDelta = 1, xpDelta = 3, happyDelta = 4f)
                    incrementAchievement("ach_giggle", 1)
                    spawnFeedback("Purrfect!", "💖")
                }
            } else {
                if (_uiState.value.animState != CharacterAnimState.LAUGH) {
                    soundEngine.play(GameSfx.GIGGLE)
                    triggerTempAnimation(CharacterAnimState.LAUGH, 1300L)
                    grantReward(coinsDelta = 1, xpDelta = 3, happyDelta = 5f)
                    incrementAchievement("ach_giggle", 1)
                    spawnFeedback("Ticklish!", "😆")
                }
            }
        }
    }

    fun onDragRelease() {
        _uiState.update { it.copy(characterTiltX = 0f, characterNudgeX = 0f) }
    }

    fun triggerDancePartyBurst() {
        if (_uiState.value.isSleeping) wakeUpInternal()
        if (_uiState.value.animState == CharacterAnimState.DANCING) {
            soundEngine.stopDanceMusic()
            _uiState.update { it.copy(animState = CharacterAnimState.SMILE) }
            scheduleReturnToIdle(800L)
            return
        }
        soundEngine.startDanceMusic()
        soundEngine.vibrate(25L, 100)
        triggerTempAnimation(CharacterAnimState.DANCING, 5500L) {
            soundEngine.stopDanceMusic()
        }
        grantReward(coinsDelta = 4, xpDelta = 10, happyDelta = 12f, energyDelta = -4f)
        spawnFeedback("Grooving!", "🎵")
    }

    fun triggerJumpAction() {
        if (_uiState.value.isSleeping) wakeUpInternal()
        soundEngine.play(GameSfx.JUMP_WHOOSH)
        soundEngine.vibrate(25L, 110)
        triggerTempAnimation(CharacterAnimState.JUMPING, 1300L)
        grantReward(coinsDelta = 2, xpDelta = 6, happyDelta = 7f, energyDelta = -2.5f)
        spawnFeedback("Wooo!", "🚀")
    }

    fun triggerPlayWithToy() {
        if (_uiState.value.isSleeping) wakeUpInternal()
        val toy = GameCatalog.itemById(_uiState.value.equippedToy)
        soundEngine.play(GameSfx.TOY_SQUEAK)
        soundEngine.vibrate(22L, 90)
        triggerTempAnimation(CharacterAnimState.PLAYING_TOY, 2200L)
        grantReward(coinsDelta = 4, xpDelta = 9, happyDelta = 11f, energyDelta = -3f)
        spawnFeedback(toy?.name ?: "Toy Fun!", toy?.emoji ?: "⚽")
    }

    fun onInteractFurniture() {
        val furn = GameCatalog.itemById(_uiState.value.equippedFurniture) ?: return
        soundEngine.play(GameSfx.PET_CHIME)
        soundEngine.vibrate(18L, 70)
        if (furn.id == "furn_boombox") {
            triggerDancePartyBurst()
        } else {
            triggerTempAnimation(CharacterAnimState.SMILE, 1400L)
            grantReward(coinsDelta = 2, xpDelta = 4, happyDelta = 5f)
            spawnFeedback("Love my ${furn.name}!", furn.emoji)
        }
    }

    // --- Pet Care: Feeding ---

    fun feedFood(itemId: String) {
        val item = GameCatalog.itemById(itemId) ?: return
        val currentQty = _uiState.value.foodInventory[itemId] ?: 0
        if (currentQty <= 0) {
            soundEngine.play(GameSfx.ERROR_BUZZ)
            showBanner("Out of ${item.name}! Buy more in Shop.")
            return
        }
        if (_uiState.value.isSleeping) wakeUpInternal()

        soundEngine.play(GameSfx.EAT_CRUNCH)
        soundEngine.vibrate(25L, 95)

        val updatedInv = _uiState.value.foodInventory.toMutableMap()
        updatedInv[itemId] = (currentQty - 1).coerceAtLeast(0)

        _uiState.update {
            it.copy(
                foodInventory = updatedInv,
                activeFoodEmoji = item.emoji,
                hunger = (it.hunger + item.hungerBoost).coerceAtMost(100f),
                happiness = (it.happiness + item.happyBoost).coerceAtMost(100f),
                energy = (it.energy + item.energyBoost).coerceAtMost(100f)
            )
        }

        triggerTempAnimation(CharacterAnimState.EATING, 1700L) {
            _uiState.update { it.copy(activeFoodEmoji = null) }
        }
        grantReward(coinsDelta = 4, xpDelta = 12)
        incrementAchievement("ach_feed", 1)
        spawnFeedback("Yummy! +${item.hungerBoost}", item.emoji)
    }

    // --- Pet Care: Bathing ---

    fun setBathModeSoap(soap: Boolean) {
        soundEngine.play(GameSfx.TAP_POP)
        _uiState.update { it.copy(bathModeSoap = soap, isRinsingWater = false) }
    }

    fun onBathTouch(normX: Float, normY: Float) {
        val s = _uiState.value
        if (s.bathModeSoap) {
            if (s.soapBubbles.size < 22) {
                bubbleCounter++
                val newBubble = SoapBubble(
                    id = bubbleCounter,
                    xFrac = normX.coerceIn(0.18f, 0.82f),
                    yFrac = normY.coerceIn(0.14f, 0.84f),
                    radiusDp = Random.nextFloat() * 14f + 12f
                )
                bathScrubCount++
                if (bathScrubCount % 3 == 0) {
                    soundEngine.play(GameSfx.BUBBLE_POP)
                    soundEngine.vibrate(14L, 55)
                }
                _uiState.update {
                    it.copy(
                        soapBubbles = it.soapBubbles + newBubble,
                        cleanliness = (it.cleanliness + 2.6f).coerceAtMost(100f),
                        animState = CharacterAnimState.BATHING
                    )
                }
                scheduleReturnToIdle(1100L)
            }
        } else {
            rinseShower()
        }
    }

    fun rinseShower() {
        val s = _uiState.value
        val hadBubbles = s.soapBubbles.isNotEmpty()
        soundEngine.play(GameSfx.WATER_SPLASH)
        soundEngine.vibrate(30L, 100)
        _uiState.update {
            it.copy(
                isRinsingWater = true,
                soapBubbles = emptyList(),
                cleanliness = (it.cleanliness + if (hadBubbles) 28f else 12f).coerceAtMost(100f),
                happiness = (it.happiness + 8f).coerceAtMost(100f),
                animState = CharacterAnimState.SMILE
            )
        }
        if (hadBubbles) {
            incrementAchievement("ach_bath", 1)
            grantReward(coinsDelta = 10, xpDelta = 18)
            spawnFeedback("Sparkling Clean!", "✨")
        } else {
            spawnFeedback("Refreshing!", "💧")
        }
        viewModelScope.launch {
            delay(1300L)
            _uiState.update { it.copy(isRinsingWater = false) }
            scheduleReturnToIdle(600L)
        }
    }

    // --- Pet Care: Sleep ---

    fun toggleSleep() {
        val currentlySleeping = _uiState.value.isSleeping
        if (currentlySleeping) {
            wakeUpInternal()
            soundEngine.play(GameSfx.PET_CHIME)
            spawnFeedback("Wide Awake!", "☀️")
        } else {
            soundEngine.stopDanceMusic()
            soundEngine.play(GameSfx.SLEEP_YAWN)
            soundEngine.vibrate(22L, 70)
            animResetJob?.cancel()
            _uiState.update {
                it.copy(
                    isSleeping = true,
                    lampOn = false,
                    animState = CharacterAnimState.SLEEPING
                )
            }
            spawnFeedback("Sweet Dreams…", "🌙")
            persistNow()
        }
    }

    private fun wakeUpInternal() {
        _uiState.update {
            it.copy(
                isSleeping = false,
                lampOn = true,
                animState = CharacterAnimState.SMILE
            )
        }
        scheduleReturnToIdle(1000L)
        persistNow()
    }

    // --- Mini-Games ---

    fun startMiniGame(type: MiniGameType) {
        if (_uiState.value.isSleeping) wakeUpInternal()
        soundEngine.play(GameSfx.TAP_POP)
        if (type == MiniGameType.DANCE_PARTY) {
            soundEngine.startDanceMusic()
        }
        _uiState.update { it.copy(activeMiniGame = type) }
    }

    fun exitMiniGame() {
        soundEngine.stopDanceMusic()
        _uiState.update { it.copy(activeMiniGame = null) }
    }

    fun finishMiniGame(type: MiniGameType, score: Int) {
        soundEngine.stopDanceMusic()
        val coinsEarned = (score / 4).coerceIn(10, 120)
        val xpEarned = (score / 3).coerceIn(12, 95)
        soundEngine.play(GameSfx.LEVEL_UP)
        grantReward(
            coinsDelta = coinsEarned,
            xpDelta = xpEarned,
            happyDelta = 18f,
            energyDelta = -10f
        )
        val prevBest = _uiState.value.achievementProgress["ach_arcade"] ?: 0
        if (score > prevBest) {
            setAchievementProgress("ach_arcade", score)
        }
        spawnFeedback("+$coinsEarned Coins!", "🪙")
    }

    // --- Shop & Customization ---

    fun selectShopCategory(category: ShopCategory) {
        soundEngine.play(GameSfx.TAP_POP)
        _uiState.update { it.copy(selectedShopCategory = category) }
    }

    fun buyOrEquipItem(itemId: String) {
        val item = GameCatalog.itemById(itemId) ?: return
        val s = _uiState.value

        if (item.category == ShopCategory.FOOD) {
            if (s.coins < item.price) {
                soundEngine.play(GameSfx.ERROR_BUZZ)
                showBanner("Need ${item.price - s.coins} more coins!")
                return
            }
            soundEngine.play(GameSfx.SHOP_PURCHASE)
            soundEngine.vibrate(24L, 90)
            val updatedInv = s.foodInventory.toMutableMap()
            updatedInv[item.id] = (updatedInv[item.id] ?: 0) + 1
            _uiState.update {
                it.copy(
                    coins = it.coins - item.price,
                    foodInventory = updatedInv
                )
            }
            showBanner("Bought ${item.name}! Feed Milo in Food room.")
            persistNow()
            return
        }

        val owned = item.id in s.ownedItemIds
        if (!owned) {
            if (s.level < item.unlockLevel) {
                soundEngine.play(GameSfx.ERROR_BUZZ)
                showBanner("Unlocks at Level ${item.unlockLevel}!")
                return
            }
            if (s.coins < item.price) {
                soundEngine.play(GameSfx.ERROR_BUZZ)
                showBanner("Need ${item.price - s.coins} more coins!")
                return
            }
            soundEngine.play(GameSfx.SHOP_PURCHASE)
            soundEngine.vibrate(30L, 120)
            val newOwned = s.ownedItemIds + item.id
            _uiState.update {
                it.copy(
                    coins = it.coins - item.price,
                    ownedItemIds = newOwned
                )
            }
            setAchievementProgress("ach_shop", newOwned.size)
            equipItemInternal(item.id, item.category)
            showBanner("Unlocked & equipped ${item.name}!")
        } else {
            // Toggle or equip owned item
            soundEngine.play(GameSfx.TAP_POP)
            soundEngine.vibrate(16L, 65)
            equipItemInternal(item.id, item.category, allowUnequipToggle = true)
        }
        persistNow()
    }

    private fun equipItemInternal(
        itemId: String,
        category: ShopCategory,
        allowUnequipToggle: Boolean = false
    ) {
        _uiState.update { s ->
            when (category) {
                ShopCategory.HATS -> s.copy(
                    equippedHat = if (allowUnequipToggle && s.equippedHat == itemId) null else itemId
                )
                ShopCategory.GLASSES -> s.copy(
                    equippedGlasses = if (allowUnequipToggle && s.equippedGlasses == itemId) null else itemId
                )
                ShopCategory.CLOTHES -> s.copy(equippedClothes = itemId)
                ShopCategory.ACCESSORIES -> s.copy(
                    equippedAccessory = if (allowUnequipToggle && s.equippedAccessory == itemId) null else itemId
                )
                ShopCategory.TOYS -> s.copy(equippedToy = itemId)
                ShopCategory.FURNITURE -> s.copy(equippedFurniture = itemId)
                ShopCategory.THEMES -> s.copy(activeRoomTheme = itemId)
                ShopCategory.FOOD -> s
            }
        }
    }

    // --- Dialogs, Daily Rewards, Achievements, Settings ---

    fun setShowSettings(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun setShowDaily(show: Boolean) {
        _uiState.update { it.copy(showDailyDialog = show) }
    }

    fun setShowAchievements(show: Boolean) {
        _uiState.update { it.copy(showAchievementsDialog = show) }
    }

    fun claimDailyReward() {
        val today = currentEpochDay()
        if (lastDailyClaimDay >= today) return
        val nextStreak = if (lastDailyClaimDay == today - 1L) {
            (_uiState.value.dailyStreak % GameCatalog.dailyRewards.size) + 1
        } else {
            1
        }
        val reward = GameCatalog.dailyRewards[(nextStreak - 1).coerceIn(0, GameCatalog.dailyRewards.lastIndex)]
        lastDailyClaimDay = today

        soundEngine.play(GameSfx.LEVEL_UP)
        soundEngine.vibrate(35L, 140)

        val updatedFood = _uiState.value.foodInventory.toMutableMap()
        updatedFood["food_cupcake"] = (updatedFood["food_cupcake"] ?: 0) + 1

        _uiState.update {
            it.copy(
                coins = it.coins + reward,
                dailyStreak = nextStreak,
                canClaimDaily = false,
                foodInventory = updatedFood
            )
        }
        grantReward(coinsDelta = 0, xpDelta = 25, happyDelta = 12f)
        spawnFeedback("+$reward Coins & 🧁!", "🎁")
        persistNow()
    }

    fun claimAchievement(id: String) {
        val def = GameCatalog.achievements.firstOrNull { it.id == id } ?: return
        val s = _uiState.value
        val prog = s.achievementProgress[id] ?: 0
        if (prog < def.target || id in s.claimedAchievementIds) return

        soundEngine.play(GameSfx.LEVEL_UP)
        soundEngine.vibrate(35L, 140)
        _uiState.update {
            it.copy(
                coins = it.coins + def.rewardCoins,
                claimedAchievementIds = it.claimedAchievementIds + id
            )
        }
        grantReward(coinsDelta = 0, xpDelta = 30)
        spawnFeedback("+${def.rewardCoins} Trophy!", "🏆")
        persistNow()
    }

    fun toggleSound(enabled: Boolean) {
        soundEngine.soundEnabled = enabled
        _uiState.update { it.copy(soundEnabled = enabled) }
        persistNow()
    }

    fun toggleMusic(enabled: Boolean) {
        soundEngine.musicEnabled = enabled
        _uiState.update { it.copy(musicEnabled = enabled) }
        persistNow()
    }

    fun toggleVibration(enabled: Boolean) {
        soundEngine.vibrationEnabled = enabled
        _uiState.update { it.copy(vibrationEnabled = enabled) }
        persistNow()
    }

    fun updateVoicePitch(pitch: Float) {
        val clamped = pitch.coerceIn(1.25f, 1.75f)
        voiceEngine.voicePitchMultiplier = clamped
        _uiState.update { it.copy(voicePitch = clamped) }
        persistNow()
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    // --- Internal Helpers ---

    private fun grantReward(
        coinsDelta: Int = 0,
        xpDelta: Int = 0,
        happyDelta: Float = 0f,
        energyDelta: Float = 0f
    ) {
        var leveledUp = false
        var newLevel = _uiState.value.level
        _uiState.update { s ->
            var xp = s.xp + xpDelta
            var lvl = s.level
            while (xp >= (100 + (lvl - 1) * 55)) {
                xp -= (100 + (lvl - 1) * 55)
                lvl++
                leveledUp = true
            }
            newLevel = lvl
            s.copy(
                coins = s.coins + coinsDelta + if (leveledUp) 50 else 0,
                xp = xp,
                level = lvl,
                happiness = (s.happiness + happyDelta).coerceIn(0f, 100f),
                energy = (s.energy + energyDelta).coerceIn(0f, 100f)
            )
        }
        if (leveledUp) {
            soundEngine.play(GameSfx.LEVEL_UP)
            setAchievementProgress("ach_level", newLevel)
            spawnFeedback("LEVEL $newLevel! +50🪙", "🎊")
        }
        persistNow()
    }

    private fun incrementAchievement(id: String, by: Int) {
        _uiState.update { s ->
            val current = s.achievementProgress[id] ?: 0
            s.copy(achievementProgress = s.achievementProgress + (id to (current + by)))
        }
    }

    private fun setAchievementProgress(id: String, value: Int) {
        _uiState.update { s ->
            val current = s.achievementProgress[id] ?: 0
            if (value > current) {
                s.copy(achievementProgress = s.achievementProgress + (id to value))
            } else s
        }
    }

    private fun triggerTempAnimation(
        anim: CharacterAnimState,
        durationMs: Long,
        onComplete: (() -> Unit)? = null
    ) {
        animResetJob?.cancel()
        _uiState.update { it.copy(animState = anim) }
        animResetJob = viewModelScope.launch {
            delay(durationMs)
            onComplete?.invoke()
            _uiState.update {
                if (it.animState == anim) {
                    it.copy(
                        animState = if (it.isSleeping) CharacterAnimState.SLEEPING else CharacterAnimState.IDLE
                    )
                } else it
            }
        }
    }

    private fun scheduleReturnToIdle(delayMs: Long) {
        animResetJob?.cancel()
        animResetJob = viewModelScope.launch {
            delay(delayMs)
            _uiState.update {
                it.copy(
                    animState = if (it.isSleeping) CharacterAnimState.SLEEPING else CharacterAnimState.IDLE
                )
            }
        }
    }

    private fun spawnFeedback(text: String, emoji: String = "") {
        feedbackCounter++
        val item = FloatingFeedback(
            id = feedbackCounter,
            text = text,
            emoji = emoji,
            offsetX = Random.nextFloat() * 80f - 40f,
            offsetY = Random.nextFloat() * 30f - 15f
        )
        _uiState.update { it.copy(floatingFeedbacks = (it.floatingFeedbacks + item).takeLast(4)) }
        viewModelScope.launch {
            delay(1300L)
            _uiState.update { s ->
                s.copy(floatingFeedbacks = s.floatingFeedbacks.filterNot { it.id == item.id })
            }
        }
    }

    private fun showBanner(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
        viewModelScope.launch {
            delay(2600L)
            _uiState.update { if (it.bannerMessage == message) it.copy(bannerMessage = null) else it }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
        voiceEngine.release()
    }
}
