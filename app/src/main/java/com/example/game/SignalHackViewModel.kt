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
    private val soundEngine = SoundEngine(initialMuted = prefs.getBoolean(KEY_MUTED, false))

    private val _uiState = MutableStateFlow(SignalHackUiState())
    val uiState: StateFlow<SignalHackUiState> = _uiState.asStateFlow()

    private var turnRng: Random = Random(1001L)
    private var nextBurstId: Long = 1L

    init {
        val summary = highScoreRepository.getSummary()
        val tutorialCompleted = prefs.getBoolean(KEY_TUTORIAL_COMPLETED, false)
        val crtEnabled = prefs.getBoolean(KEY_CRT_ENABLED, true)
        val initialSeed = generateRandomSeed()
        loadLevel(
            level = 1,
            seed = initialSeed,
            integrity = MAX_INTEGRITY,
            highScores = summary,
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
            pushStatus("EMP Freeze depleted for this sector.", StatusTone.WARNING)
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
            pushStatus("Phase Shift depleted for this sector.", StatusTone.WARNING)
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

    fun restartCurrentSeed() {
        soundEngine.playButton()
        val state = _uiState.value
        loadLevel(
            level = state.level,
            seed = state.seed,
            integrity = MAX_INTEGRITY,
            highScores = state.highScores,
            isMuted = state.isMuted,
            crtEnabled = state.crtEnabled,
        )
    }

    fun startNewSeed() {
        soundEngine.playButton()
        val state = _uiState.value
        val nextSeed = generateRandomSeed()
        val targetLevel = if (state.phase == GamePhase.DEFEAT) 1 else state.level
        loadLevel(
            level = targetLevel,
            seed = nextSeed,
            integrity = MAX_INTEGRITY,
            highScores = state.highScores,
            isMuted = state.isMuted,
            crtEnabled = state.crtEnabled,
        )
    }

    fun advanceNextSector() {
        soundEngine.playButton()
        val state = _uiState.value
        val nextLevel = state.level + 1
        val nextIntegrity = (state.integrity + if (state.restoredIntegrityOnWin) 1 else 0)
            .coerceAtMost(MAX_INTEGRITY)
        val refreshedScores = highScoreRepository.getSummary()
        loadLevel(
            level = nextLevel,
            seed = generateRandomSeed(),
            integrity = nextIntegrity,
            highScores = refreshedScores,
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
        _uiState.update {
            it.copy(
                highScores = highScoreRepository.getSummary(),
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
            val nextTelegraphedSentinels = LevelGenerator.assignAllTelegraphs(
                sentinels = movedSentinels,
                walls = state.walls,
                firewalls = allFirewalls,
                playerPos = finalPlayerPos,
                rng = turnRng,
            )

            val defeated = newIntegrity <= 0
            val won = !defeated && finalPlayerPos == CORE_POS

            val (statusMsg, statusTone, logLine) = when {
                defeated -> Triple("Integrity collapsed — signal lost.", StatusTone.DANGER, "T${state.turn}: Signal Lost")
                won -> Triple("Core breached! Sector cleared.", StatusTone.SUCCESS, "T${state.turn}: CORE BREACHED")
                hitByLaser -> Triple("Sentinel laser hit! -1 Integrity & knocked back.", StatusTone.DANGER, "T${state.turn}: Laser hit (-1 Integrity)")
                hitByCollision -> Triple("Intercepted by Sentinel! -1 Integrity & knocked back.", StatusTone.DANGER, "T${state.turn}: Sentinel collision (-1)")
                else -> Triple(state.statusMessage, state.statusTone, null)
            }

            val restoreOnWin = won && newIntegrity < MAX_INTEGRITY
            val recordResult = if (won) {
                highScoreRepository.recordSectorClear(
                    level = state.level,
                    turns = state.turn,
                    integrity = newIntegrity,
                    seedCode = state.seedCode,
                )
            } else {
                null
            }

            if (won) {
                soundEngine.playVictory(isNewRecord = recordResult?.isNewRecord ?: false)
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
                    isNewRecordOnWin = recordResult?.isNewRecord ?: false,
                    highScores = recordResult?.summary ?: it.highScores,
                    bestLevel = recordResult?.summary?.bestLevel ?: it.bestLevel,
                    damageFlashTick = if (tookSentinelHit) it.damageFlashTick + 1 else it.damageFlashTick,
                    shakeTick = if (tookSentinelHit) it.shakeTick + 1 else it.shakeTick,
                    statusMessage = if (tookSentinelHit || won || defeated) statusMsg else "Your turn — watch Sentinel telegraphs.",
                    statusTone = if (tookSentinelHit || won || defeated) statusTone else StatusTone.INFO,
                    recentLog = if (logLine != null) appendLog(it.recentLog, logLine) else it.recentLog,
                )
            }
        }
    }

    private fun loadLevel(
        level: Int,
        seed: Long,
        integrity: Int,
        highScores: HighScoresSummary,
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
