package com.example.game

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class SignalHackViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val highScoreRepository = HighScoreRepository(prefs)
    private val dailyStatsRepository = DailyStatsRepository(prefs)
    private val soundEngine = SoundEngine(initialMuted = prefs.getBoolean(KEY_MUTED, false))

    private val _uiState = MutableStateFlow(SignalHackUiState())
    val uiState: StateFlow<SignalHackUiState> = _uiState.asStateFlow()

    private var turnRng: Random = Random(1001L)
    private var nextBurstId: Long = 1L
    private var savedClassicState: SignalHackUiState? = null

    init {
        val summary = highScoreRepository.getSummary()
        val tutorialCompleted = prefs.getBoolean(KEY_TUTORIAL_COMPLETED, false)
        val crtEnabled = prefs.getBoolean(KEY_CRT_ENABLED, true)
        val today = DailyChallengeProvider.currentUtcEpochDay()
        val dailyInfo = DailyChallengeProvider.forEpochDay(today)
        val dailyStats = dailyStatsRepository.getSummary(today)
        val initialSeed = generateRandomSeed()
        loadLevel(
            level = 1,
            seed = initialSeed,
            integrity = MAX_INTEGRITY,
            highScores = summary,
            dailyChallenge = dailyInfo,
            dailyStats = dailyStats,
            isMuted = soundEngine.isMuted,
            crtEnabled = crtEnabled,
            showTutorial = !tutorialCompleted,
            isTutorialReplay = false,
        )
    }

    fun onTileTapped(pos: GridPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.showTutorial || state.showHighScores) return

        if (state.activeAbility == ActiveAbility.EMP_FREEZE) {
            handleEmpTarget(pos)
            return
        }

        if (pos == state.playerPos) {
            if (state.activeAbility == ActiveAbility.PHASE_SHIFT) {
                togglePhaseShift()
            }
            return
        }

        val dr = pos.row - state.playerPos.row
        val dc = pos.col - state.playerPos.col
        val isPhaseStep = state.activeAbility == ActiveAbility.PHASE_SHIFT &&
            ((kotlin.math.abs(dr) == 2 && dc == 0) || (kotlin.math.abs(dc) == 2 && dr == 0))
        val isNormalStep = state.activeAbility == ActiveAbility.NONE &&
            kotlin.math.abs(dr) + kotlin.math.abs(dc) == 1

        if (isPhaseStep || isNormalStep) {
            attemptMove(pos, usedPhaseShift = isPhaseStep)
        } else {
            soundEngine.playInvalid()
            if (state.activeAbility == ActiveAbility.PHASE_SHIFT) {
                pushStatus("Select a glowing tile 2 spaces orthogonally.", StatusTone.ACCENT)
            }
        }
    }

    fun onDirectionInput(direction: Direction) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.showTutorial || state.showHighScores) return
        if (state.activeAbility == ActiveAbility.EMP_FREEZE) {
            soundEngine.playInvalid()
            pushStatus("Tap a Sentinel directly to fire EMP Freeze.", StatusTone.WARNING)
            return
        }
        val usedPhase = state.activeAbility == ActiveAbility.PHASE_SHIFT
        val step = if (usedPhase) 2 else 1
        val target = GridPos(
            row = state.playerPos.row + direction.dRow * step,
            col = state.playerPos.col + direction.dCol * step,
        )
        attemptMove(target, usedPhaseShift = usedPhase)
    }

    fun toggleEmpFreeze() {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING) return
        if (state.activeAbility == ActiveAbility.EMP_FREEZE) {
            soundEngine.playButton()
            _uiState.update {
                it.copy(
                    activeAbility = ActiveAbility.NONE,
                    statusMessage = "EMP Freeze disarmed.",
                    statusTone = StatusTone.INFO,
                )
            }
            return
        }
        if (state.empCharges <= 0) {
            soundEngine.playInvalid()
            val modName = state.dailyChallenge?.modifier?.title
            val message = if (state.gameMode == GameMode.DAILY && modName != null) {
                "EMP Freeze offline under $modName."
            } else {
                "EMP Freeze depleted for this sector."
            }
            pushStatus(message, StatusTone.WARNING)
            return
        }
        if (state.sentinels.none { it.stunTurns == 0 }) {
            soundEngine.playInvalid()
            pushStatus("All Sentinels are already jammed.", StatusTone.INFO)
            return
        }
        soundEngine.playEmpArm()
        _uiState.update {
            it.copy(
                activeAbility = ActiveAbility.EMP_FREEZE,
                statusMessage = "EMP armed — tap any Sentinel to stun it.",
                statusTone = StatusTone.ACCENT,
            )
        }
    }

    fun togglePhaseShift() {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING) return
        if (state.activeAbility == ActiveAbility.PHASE_SHIFT) {
            soundEngine.playButton()
            _uiState.update {
                it.copy(
                    activeAbility = ActiveAbility.NONE,
                    statusMessage = "Phase Shift disarmed.",
                    statusTone = StatusTone.INFO,
                )
            }
            return
        }
        if (state.phaseCharges <= 0) {
            soundEngine.playInvalid()
            val modName = state.dailyChallenge?.modifier?.title
            val message = if (state.gameMode == GameMode.DAILY && modName != null) {
                "Phase Shift offline under $modName."
            } else {
                "Phase Shift depleted for this sector."
            }
            pushStatus(message, StatusTone.WARNING)
            return
        }
        soundEngine.playButton()
        _uiState.update {
            it.copy(
                activeAbility = ActiveAbility.PHASE_SHIFT,
                statusMessage = "Phase Shift armed — jump 2 orthogonal tiles.",
                statusTone = StatusTone.ACCENT,
            )
        }
    }

    fun switchGameMode(targetMode: GameMode) {
        val current = _uiState.value
        if (current.gameMode == targetMode) return
        soundEngine.playButton()
        val today = DailyChallengeProvider.currentUtcEpochDay()
        val dailyInfo = DailyChallengeProvider.forEpochDay(today)
        val dailyStats = dailyStatsRepository.getSummary(today)
        val refreshedScores = highScoreRepository.getSummary()

        if (targetMode == GameMode.DAILY) {
            savedClassicState = current
            loadDaily(
                info = dailyInfo,
                highScores = refreshedScores,
                dailyStats = dailyStats,
                isMuted = current.isMuted,
                crtEnabled = current.crtEnabled,
            )
        } else {
            val restored = savedClassicState
            savedClassicState = null
            if (restored != null) {
                turnRng = Random(restored.seed xor (restored.level.toLong() * 0x517CC1B7L))
                _uiState.value = restored.copy(
                    highScores = refreshedScores,
                    bestLevel = refreshedScores.bestLevel,
                    dailyChallenge = dailyInfo,
                    dailyStats = dailyStats,
                    isMuted = current.isMuted,
                    crtEnabled = current.crtEnabled,
                    showTutorial = false,
                    showHighScores = false,
                )
            } else {
                loadLevel(
                    level = 1,
                    seed = generateRandomSeed(),
                    integrity = MAX_INTEGRITY,
                    highScores = refreshedScores,
                    dailyChallenge = dailyInfo,
                    dailyStats = dailyStats,
                    isMuted = current.isMuted,
                    crtEnabled = current.crtEnabled,
                )
            }
        }
    }

    fun buildDailyShareText(): String {
        val state = _uiState.value
        val today = DailyChallengeProvider.currentUtcEpochDay()
        val info = state.dailyChallenge ?: DailyChallengeProvider.forEpochDay(today)
        val stats = state.dailyStats
        val (turns, integrity) = when {
            state.gameMode == GameMode.DAILY && state.phase == GamePhase.VICTORY ->
                state.turn to state.integrity
            stats.todayCleared ->
                stats.todayBestTurns to stats.todayBestIntegrity
            else -> null to null
        }
        return DailyChallengeProvider.buildShareText(
            info = info,
            turns = turns,
            integrity = integrity,
            maxIntegrity = info.modifier.maxIntegrity,
            streak = stats.currentStreak,
        )
    }

    fun restartCurrentSeed() {
        soundEngine.playButton()
        val state = _uiState.value
        if (state.gameMode == GameMode.DAILY) {
            val today = DailyChallengeProvider.currentUtcEpochDay()
            val info = DailyChallengeProvider.forEpochDay(today)
            val stats = dailyStatsRepository.getSummary(today)
            loadDaily(
                info = info,
                highScores = state.highScores,
                dailyStats = stats,
                isMuted = state.isMuted,
                crtEnabled = state.crtEnabled,
            )
            return
        }
        loadLevel(
            level = state.level,
            seed = state.seed,
            integrity = MAX_INTEGRITY,
            highScores = state.highScores,
            dailyChallenge = state.dailyChallenge,
            dailyStats = state.dailyStats,
            isMuted = state.isMuted,
            crtEnabled = state.crtEnabled,
        )
    }

    fun startNewSeed() {
        soundEngine.playButton()
        val state = _uiState.value
        if (state.gameMode == GameMode.DAILY) {
            val today = DailyChallengeProvider.currentUtcEpochDay()
            loadDaily(
                info = DailyChallengeProvider.forEpochDay(today),
                highScores = state.highScores,
                dailyStats = dailyStatsRepository.getSummary(today),
                isMuted = state.isMuted,
                crtEnabled = state.crtEnabled,
            )
            return
        }
        val nextSeed = generateRandomSeed()
        val targetLevel = if (state.phase == GamePhase.DEFEAT) 1 else state.level
        loadLevel(
            level = targetLevel,
            seed = nextSeed,
            integrity = MAX_INTEGRITY,
            highScores = state.highScores,
            dailyChallenge = state.dailyChallenge,
            dailyStats = state.dailyStats,
            isMuted = state.isMuted,
            crtEnabled = state.crtEnabled,
        )
    }

    fun advanceNextSector() {
        val state = _uiState.value
        if (state.gameMode == GameMode.DAILY) {
            switchGameMode(GameMode.CLASSIC)
            return
        }
        soundEngine.playButton()
        val nextLevel = state.level + 1
        val nextIntegrity = (state.integrity + if (state.restoredIntegrityOnWin) 1 else 0)
            .coerceAtMost(MAX_INTEGRITY)
        val refreshedScores = highScoreRepository.getSummary()
        loadLevel(
            level = nextLevel,
            seed = generateRandomSeed(),
            integrity = nextIntegrity,
            highScores = refreshedScores,
            dailyChallenge = state.dailyChallenge,
            dailyStats = state.dailyStats,
            isMuted = state.isMuted,
            crtEnabled = state.crtEnabled,
        )
    }

    fun openTutorialReplay() {
        soundEngine.playButton()
        _uiState.update {
            it.copy(
                showTutorial = true,
                isTutorialReplay = true,
                showHighScores = false,
            )
        }
    }

    fun completeTutorial() {
        soundEngine.playButton()
        prefs.edit().putBoolean(KEY_TUTORIAL_COMPLETED, true).apply()
        _uiState.update {
            it.copy(
                showTutorial = false,
                isTutorialReplay = false,
            )
        }
    }

    fun skipTutorial() {
        completeTutorial()
    }

    fun openHighScores() {
        soundEngine.playButton()
        val today = DailyChallengeProvider.currentUtcEpochDay()
        _uiState.update {
            it.copy(
                highScores = highScoreRepository.getSummary(),
                dailyStats = dailyStatsRepository.getSummary(today),
                showHighScores = true,
            )
        }
    }

    fun closeHighScores() {
        soundEngine.playButton()
        _uiState.update { it.copy(showHighScores = false) }
    }

    fun clearHighScores() {
        soundEngine.playButton()
        val cleared = highScoreRepository.clearAllScores()
        _uiState.update {
            it.copy(
                highScores = cleared,
                bestLevel = cleared.bestLevel,
                isNewRecordOnWin = false,
            )
        }
    }

    fun toggleCrtOverlay() {
        val nextEnabled = !_uiState.value.crtEnabled
        soundEngine.playButton()
        prefs.edit().putBoolean(KEY_CRT_ENABLED, nextEnabled).apply()
        _uiState.update { it.copy(crtEnabled = nextEnabled) }
    }

    fun toggleMute() {
        val nextMuted = !soundEngine.isMuted
        soundEngine.isMuted = nextMuted
        prefs.edit().putBoolean(KEY_MUTED, nextMuted).apply()
        if (!nextMuted) {
            soundEngine.playButton()
        }
        _uiState.update { it.copy(isMuted = nextMuted) }
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }

    private fun handleEmpTarget(pos: GridPos) {
        val state = _uiState.value
        val target = state.sentinels.firstOrNull { it.pos == pos }
        if (target == null) {
            soundEngine.playInvalid()
            pushStatus("Tap directly on a red Sentinel node.", StatusTone.WARNING)
            return
        }
        if (target.stunTurns > 0) {
            soundEngine.playInvalid()
            pushStatus("Sentinel #${target.id} is already stunned.", StatusTone.INFO)
            return
        }

        soundEngine.playEmpFreeze()
        val updatedSentinels = state.sentinels.map { sentinel ->
            if (sentinel.id == target.id) {
                sentinel.copy(stunTurns = 1, nextAction = SentinelAction.Stunned)
            } else {
                sentinel
            }
        }
        _uiState.update {
            it.copy(
                sentinels = updatedSentinels,
                empCharges = (it.empCharges - 1).coerceAtLeast(0),
                activeAbility = ActiveAbility.NONE,
                pendingBursts = appendBurst(it.pendingBursts, target.pos, ParticleBurstKind.EMP),
                statusMessage = "Sentinel #${target.id} frozen for 1 turn.",
                statusTone = StatusTone.ACCENT,
                recentLog = appendLog(it.recentLog, "T${it.turn}: EMP froze Sentinel #${target.id}"),
            )
        }
    }

    private fun attemptMove(target: GridPos, usedPhaseShift: Boolean) {
        val state = _uiState.value
        if (!target.inBounds()) {
            soundEngine.playInvalid()
            pushStatus("Edge of network boundary.", StatusTone.WARNING)
            return
        }
        if (target in state.walls) {
            soundEngine.playInvalid()
            pushStatus("Blocked by hardened wall.", StatusTone.WARNING)
            return
        }
        if (target in state.revealedFirewalls) {
            soundEngine.playInvalid()
            pushStatus("Known Firewall — bypass with Phase Shift.", StatusTone.WARNING)
            return
        }
        if (state.sentinels.any { it.pos == target }) {
            soundEngine.playInvalid()
            pushStatus("Sentinel occupies that node.", StatusTone.WARNING)
            return
        }

        val previousPos = state.playerPos
        val nextTurn = state.turn + 1
        val nextPhaseCharges = if (usedPhaseShift) (state.phaseCharges - 1).coerceAtLeast(0) else state.phaseCharges
        val phaseTrail = if (usedPhaseShift) {
            val mid = GridPos((previousPos.row + target.row) / 2, (previousPos.col + target.col) / 2)
            listOf(previousPos, mid, target)
        } else {
            emptyList()
        }

        // Case 1: Stepping on an unrevealed Firewall
        if (target in state.hiddenFirewalls) {
            soundEngine.playFirewallHit()
            val newIntegrity = (state.integrity - 1).coerceAtLeast(0)
            val newHidden = state.hiddenFirewalls - target
            val newRevealed = state.revealedFirewalls + target
            // Keep player visually safe on previous tile so the newly exposed firewall renders clearly
            val newClues = state.revealedClues.toMutableMap().apply { remove(target) }
            val defeated = newIntegrity <= 0
            val logEntry = "T$nextTurn: Firewall tripped (-1 Integrity)"

            _uiState.update {
                it.copy(
                    turn = nextTurn,
                    integrity = newIntegrity,
                    hiddenFirewalls = newHidden,
                    revealedFirewalls = newRevealed,
                    revealedClues = newClues,
                    activeAbility = ActiveAbility.NONE,
                    phaseCharges = nextPhaseCharges,
                    phaseTrail = phaseTrail,
                    pendingBursts = appendBurst(it.pendingBursts, target, ParticleBurstKind.FIREWALL),
                    phase = if (defeated) GamePhase.DEFEAT else GamePhase.EXECUTING,
                    damageFlashTick = it.damageFlashTick + 1,
                    shakeTick = it.shakeTick + 1,
                    statusMessage = if (defeated) "Firewall overload — Integrity collapsed." else "Firewall breached! -1 Integrity.",
                    statusTone = StatusTone.DANGER,
                    recentLog = appendLog(it.recentLog, logEntry),
                )
            }

            if (defeated) {
                soundEngine.playGameOver()
                return
            }

            // Sentinels still execute their telegraphed turn after firewall trip
            runSentinelExecution(playerPosNow = previousPos, knockbackPos = previousPos)
            return
        }

        // Case 2: Safe tile move (may still be hit by Sentinel laser/move in execution phase)
        if (usedPhaseShift) {
            soundEngine.playPhaseShift()
        } else {
            soundEngine.playMove()
        }

        val updatedClues = LevelGenerator.revealCluesAround(
            origin = target,
            walls = state.walls,
            firewalls = state.hiddenFirewalls + state.revealedFirewalls,
            existing = state.revealedClues,
        )
        val clueJustDiscovered = updatedClues.size > state.revealedClues.size
        if (clueJustDiscovered && !usedPhaseShift && target != CORE_POS) {
            soundEngine.playCluePing()
        }

        val moveLog = if (usedPhaseShift) {
            "T$nextTurn: Phase Shift to (${target.row},${target.col})"
        } else {
            "T$nextTurn: Moved to (${target.row},${target.col})"
        }

        _uiState.update {
            val updatedBursts = if (usedPhaseShift) {
                val withOrigin = appendBurst(it.pendingBursts, previousPos, ParticleBurstKind.PHASE)
                appendBurst(withOrigin, target, ParticleBurstKind.PHASE)
            } else {
                appendBurst(it.pendingBursts, target, ParticleBurstKind.MOVE)
            }
            it.copy(
                turn = nextTurn,
                playerPos = target,
                previousPlayerPos = previousPos,
                revealedClues = updatedClues,
                visitedTiles = it.visitedTiles + target,
                activeAbility = ActiveAbility.NONE,
                phaseCharges = nextPhaseCharges,
                phaseTrail = phaseTrail,
                pendingBursts = updatedBursts,
                phase = GamePhase.EXECUTING,
                statusMessage = if (usedPhaseShift) "Phase Shift executed!" else "Scanning sector...",
                statusTone = if (usedPhaseShift) StatusTone.ACCENT else StatusTone.INFO,
                recentLog = appendLog(it.recentLog, moveLog),
            )
        }

        runSentinelExecution(playerPosNow = target, knockbackPos = previousPos)
    }

    private fun runSentinelExecution(playerPosNow: GridPos, knockbackPos: GridPos) {
        viewModelScope.launch {
            val state = _uiState.value
            val laserFlashes = mutableListOf<LaserBeamFlash>()
            val reservedMoveTargets = mutableSetOf<GridPos>()
            var hitByLaser = false
            var hitByCollision = false

            // Brief beat so player glide animation reads cleanly before Sentinels fire
            delay(110)

            val movedSentinels = state.sentinels.map { sentinel ->
                if (sentinel.stunTurns > 0) {
                    sentinel.copy(
                        stunTurns = (sentinel.stunTurns - 1).coerceAtLeast(0),
                        lastActionWasLaser = false,
                    )
                } else {
                    when (val action = sentinel.nextAction) {
                        is SentinelAction.Laser -> {
                            val playerHit = playerPosNow in action.beamTiles
                            if (playerHit) hitByLaser = true
                            laserFlashes.add(
                                LaserBeamFlash(
                                    origin = sentinel.pos,
                                    tiles = action.beamTiles,
                                    direction = action.direction,
                                    hitPlayer = playerHit,
                                )
                            )
                            sentinel.copy(lastActionWasLaser = true)
                        }
                        is SentinelAction.Move -> {
                            val occupiedByOther = state.sentinels.any { it.id != sentinel.id && it.pos == action.target }
                            val validMove = action.target.inBounds() &&
                                action.target !in state.walls &&
                                action.target !in (state.hiddenFirewalls + state.revealedFirewalls) &&
                                action.target != CORE_POS &&
                                !occupiedByOther &&
                                action.target !in reservedMoveTargets

                            if (validMove) {
                                reservedMoveTargets.add(action.target)
                                if (action.target == playerPosNow) {
                                    hitByCollision = true
                                    // Don't leave Sentinel overlapping knockback if possible, stay or swap cleanly
                                    sentinel.copy(pos = action.target, lastActionWasLaser = false)
                                } else {
                                    sentinel.copy(pos = action.target, lastActionWasLaser = false)
                                }
                            } else {
                                sentinel.copy(lastActionWasLaser = false)
                            }
                        }
                        SentinelAction.Stunned -> sentinel.copy(lastActionWasLaser = false)
                    }
                }
            }

            // If Sentinel flashed lasers, display beams briefly before resolving knockback & next telegraph
            if (laserFlashes.isNotEmpty()) {
                _uiState.update { it.copy(activeLasers = laserFlashes) }
                if (hitByLaser) soundEngine.playLaserHit()
                delay(280)
            } else if (hitByCollision) {
                soundEngine.playLaserHit()
                delay(180)
            }

            val tookSentinelHit = hitByLaser || hitByCollision
            val newIntegrity = if (tookSentinelHit) (state.integrity - 1).coerceAtLeast(0) else state.integrity

            // Resolve knockback safely (ensure player isn't knocked onto a Sentinel)
            val finalPlayerPos = if (tookSentinelHit) {
                if (movedSentinels.none { it.pos == knockbackPos }) {
                    knockbackPos
                } else {
                    playerPosNow
                }
            } else {
                playerPosNow
            }

            // Recompute fresh telegraphs for the next turn
            val allFirewalls = state.hiddenFirewalls + state.revealedFirewalls
            val isDaily = state.gameMode == GameMode.DAILY
            val laserBias = if (isDaily) {
                state.dailyChallenge?.modifier?.laserBias ?: 0.35f
            } else {
                0.35f
            }
            val nextTelegraphedSentinels = LevelGenerator.assignAllTelegraphs(
                sentinels = movedSentinels,
                walls = state.walls,
                firewalls = allFirewalls,
                playerPos = finalPlayerPos,
                rng = turnRng,
                laserBias = laserBias,
            )

            val defeated = newIntegrity <= 0
            val won = !defeated && finalPlayerPos == CORE_POS

            val (statusMsg, statusTone, logLine) = when {
                defeated -> Triple("Integrity collapsed — signal lost.", StatusTone.DANGER, "T${state.turn}: Signal Lost")
                won && isDaily -> Triple("Daily Core breached! Streak updated.", StatusTone.SUCCESS, "T${state.turn}: DAILY BREACHED")
                won -> Triple("Core breached! Sector cleared.", StatusTone.SUCCESS, "T${state.turn}: CORE BREACHED")
                hitByLaser -> Triple("Sentinel laser hit! -1 Integrity & knocked back.", StatusTone.DANGER, "T${state.turn}: Laser hit (-1 Integrity)")
                hitByCollision -> Triple("Intercepted by Sentinel! -1 Integrity & knocked back.", StatusTone.DANGER, "T${state.turn}: Sentinel collision (-1)")
                else -> Triple(state.statusMessage, state.statusTone, null)
            }

            val restoreOnWin = !isDaily && won && newIntegrity < state.maxIntegrity
            val classicRecordResult = if (won && !isDaily) {
                highScoreRepository.recordSectorClear(
                    level = state.level,
                    turns = state.turn,
                    integrity = newIntegrity,
                    seedCode = state.seedCode,
                )
            } else {
                null
            }
            val dailyRecordResult = if (won && isDaily) {
                val epochDay = state.dailyChallenge?.epochDay
                    ?: DailyChallengeProvider.currentUtcEpochDay()
                dailyStatsRepository.recordDailyClear(
                    todayEpochDay = epochDay,
                    turns = state.turn,
                    integrity = newIntegrity,
                )
            } else {
                null
            }
            val isNewRecord = classicRecordResult?.isNewRecord
                ?: dailyRecordResult?.isNewBest
                ?: false

            if (won) {
                soundEngine.playVictory(isNewRecord = isNewRecord)
            } else if (defeated) {
                soundEngine.playGameOver()
            }

            _uiState.update {
                var bursts = it.pendingBursts
                if (tookSentinelHit) {
                    bursts = appendBurst(bursts, playerPosNow, ParticleBurstKind.FIREWALL)
                }
                if (won) {
                    bursts = appendBurst(bursts, CORE_POS, ParticleBurstKind.CORE_VICTORY)
                }
                it.copy(
                    integrity = newIntegrity,
                    playerPos = finalPlayerPos,
                    sentinels = nextTelegraphedSentinels,
                    activeLasers = emptyList(),
                    phaseTrail = emptyList(),
                    pendingBursts = bursts,
                    phase = when {
                        defeated -> GamePhase.DEFEAT
                        won -> GamePhase.VICTORY
                        else -> GamePhase.PLAYING
                    },
                    restoredIntegrityOnWin = restoreOnWin,
                    isNewRecordOnWin = isNewRecord,
                    highScores = classicRecordResult?.summary ?: it.highScores,
                    bestLevel = classicRecordResult?.summary?.bestLevel ?: it.bestLevel,
                    dailyStats = dailyRecordResult?.summary ?: it.dailyStats,
                    damageFlashTick = if (tookSentinelHit) it.damageFlashTick + 1 else it.damageFlashTick,
                    shakeTick = if (tookSentinelHit) it.shakeTick + 1 else it.shakeTick,
                    statusMessage = if (tookSentinelHit || won || defeated) statusMsg else "Your turn — watch Sentinel telegraphs.",
                    statusTone = if (tookSentinelHit || won || defeated) statusTone else StatusTone.INFO,
                    recentLog = if (logLine != null) appendLog(it.recentLog, logLine) else it.recentLog,
                )
            }
        }
    }

    private fun loadDaily(
        info: DailyChallengeInfo,
        highScores: HighScoresSummary,
        dailyStats: DailyStatsSummary,
        isMuted: Boolean,
        crtEnabled: Boolean,
    ) {
        val mod = info.modifier
        turnRng = Random(info.seed xor 0xDA117C0DL)
        val generated = LevelGenerator.generate(
            level = 0,
            seed = info.seed,
            configOverride = info.toLevelConfig(),
            laserBias = mod.laserBias,
        )
        _uiState.value = SignalHackUiState(
            level = 1,
            seed = info.seed,
            seedCode = info.seedCode,
            bestLevel = highScores.bestLevel,
            integrity = mod.maxIntegrity,
            maxIntegrity = mod.maxIntegrity,
            turn = 0,
            phase = GamePhase.PLAYING,
            activeAbility = ActiveAbility.NONE,
            empCharges = mod.empCharges,
            phaseCharges = mod.phaseCharges,
            playerPos = START_POS,
            previousPlayerPos = START_POS,
            walls = generated.walls,
            hiddenFirewalls = generated.firewalls,
            revealedFirewalls = emptySet(),
            revealedClues = generated.initialClues,
            visitedTiles = setOf(START_POS),
            sentinels = generated.sentinels,
            activeLasers = emptyList(),
            phaseTrail = emptyList(),
            pendingBursts = emptyList(),
            statusMessage = "Daily ${info.shortDateLabel}: ${mod.title}",
            statusTone = StatusTone.ACCENT,
            showTutorial = false,
            isTutorialReplay = false,
            crtEnabled = crtEnabled,
            isMuted = isMuted,
            restoredIntegrityOnWin = false,
            isNewRecordOnWin = false,
            highScores = highScores,
            showHighScores = false,
            gameMode = GameMode.DAILY,
            dailyChallenge = info,
            dailyStats = dailyStats,
            firewallsTotal = generated.config.firewallCount,
            sentinelCount = generated.config.sentinelCount,
            wallCount = generated.config.wallCount,
            recentLog = listOf("DAILY ${info.isoDate} [${mod.title}] #${info.seedCode}"),
        )
    }

    private fun loadLevel(
        level: Int,
        seed: Long,
        integrity: Int,
        highScores: HighScoresSummary,
        dailyChallenge: DailyChallengeInfo?,
        dailyStats: DailyStatsSummary,
        isMuted: Boolean,
        crtEnabled: Boolean,
        showTutorial: Boolean = false,
        isTutorialReplay: Boolean = false,
    ) {
        turnRng = Random(seed xor (level.toLong() * 0x517CC1B7L))
        val generated = LevelGenerator.generate(level = level, seed = seed)
        val seedCode = LevelGenerator.formatSeedCode(seed)
        _uiState.value = SignalHackUiState(
            level = level,
            seed = seed,
            seedCode = seedCode,
            bestLevel = highScores.bestLevel,
            integrity = integrity,
            maxIntegrity = MAX_INTEGRITY,
            turn = 0,
            phase = GamePhase.PLAYING,
            activeAbility = ActiveAbility.NONE,
            empCharges = 1,
            phaseCharges = 1,
            playerPos = START_POS,
            previousPlayerPos = START_POS,
            walls = generated.walls,
            hiddenFirewalls = generated.firewalls,
            revealedFirewalls = emptySet(),
            revealedClues = generated.initialClues,
            visitedTiles = setOf(START_POS),
            sentinels = generated.sentinels,
            activeLasers = emptyList(),
            phaseTrail = emptyList(),
            pendingBursts = emptyList(),
            statusMessage = "Infiltrate the gold Core at top-right.",
            statusTone = StatusTone.INFO,
            showTutorial = showTutorial,
            isTutorialReplay = isTutorialReplay,
            crtEnabled = crtEnabled,
            isMuted = isMuted,
            restoredIntegrityOnWin = false,
            isNewRecordOnWin = false,
            highScores = highScores,
            showHighScores = false,
            gameMode = GameMode.CLASSIC,
            dailyChallenge = dailyChallenge,
            dailyStats = dailyStats,
            firewallsTotal = generated.config.firewallCount,
            sentinelCount = generated.config.sentinelCount,
            wallCount = generated.config.wallCount,
            recentLog = listOf("Sector ${level.toString().padStart(2, '0')} initialized [#$seedCode]"),
        )
    }

    private fun pushStatus(message: String, tone: StatusTone) {
        _uiState.update { it.copy(statusMessage = message, statusTone = tone) }
    }

    private fun appendBurst(
        existing: List<ParticleBurstEvent>,
        pos: GridPos,
        kind: ParticleBurstKind,
    ): List<ParticleBurstEvent> {
        val event = ParticleBurstEvent(id = nextBurstId++, pos = pos, kind = kind)
        return (existing + event).takeLast(12)
    }

    private fun appendLog(log: List<String>, entry: String): List<String> =
        (listOf(entry) + log).take(4)

    private fun generateRandomSeed(): Long = Random.nextLong(0x1000L, 0xFFFFL)

    companion object {
        private const val PREFS_NAME = "signal_hack_prefs"
        private const val KEY_MUTED = "audio_muted"
        const val KEY_TUTORIAL_COMPLETED = "tutorial_completed"
        const val KEY_CRT_ENABLED = "crt_scanlines_enabled"
    }
}
