package com.example.game

import androidx.compose.runtime.Immutable

const val GRID_SIZE = 6
val START_POS = GridPos(row = GRID_SIZE - 1, col = 0)
val CORE_POS = GridPos(row = 0, col = GRID_SIZE - 1)
const val MAX_INTEGRITY = 3

@Immutable
data class GridPos(val row: Int, val col: Int) {
    operator fun plus(dir: Direction): GridPos = GridPos(row + dir.dRow, col + dir.dCol)

    fun inBounds(): Boolean = row in 0 until GRID_SIZE && col in 0 until GRID_SIZE

    fun manhattanTo(other: GridPos): Int =
        kotlin.math.abs(row - other.row) + kotlin.math.abs(col - other.col)

    fun orthogonalNeighbors(): List<GridPos> =
        Direction.entries.map { this + it }.filter { it.inBounds() }
}

enum class Direction(val dRow: Int, val dCol: Int, val angleDeg: Float) {
    UP(-1, 0, -90f),
    RIGHT(0, 1, 0f),
    DOWN(1, 0, 90f),
    LEFT(0, -1, 180f),
}

@Immutable
sealed interface SentinelAction {
    data object Stunned : SentinelAction

    data class Move(val direction: Direction, val target: GridPos) : SentinelAction

    data class Laser(val direction: Direction, val beamTiles: List<GridPos>) : SentinelAction
}

@Immutable
data class Sentinel(
    val id: Int,
    val pos: GridPos,
    val stunTurns: Int = 0,
    val lastActionWasLaser: Boolean = false,
    val nextAction: SentinelAction = SentinelAction.Stunned,
)

enum class GamePhase {
    PLAYING,
    EXECUTING,
    VICTORY,
    DEFEAT,
}

enum class ActiveAbility {
    NONE,
    EMP_FREEZE,
    PHASE_SHIFT,
}

enum class StatusTone {
    INFO,
    ACCENT,
    WARNING,
    DANGER,
    SUCCESS,
}

@Immutable
data class LaserBeamFlash(
    val origin: GridPos,
    val tiles: List<GridPos>,
    val direction: Direction,
    val hitPlayer: Boolean,
)

enum class ParticleBurstKind {
    MOVE,
    PHASE,
    FIREWALL,
    EMP,
    CORE_VICTORY,
}

@Immutable
data class ParticleBurstEvent(
    val id: Long,
    val pos: GridPos,
    val kind: ParticleBurstKind,
)

@Immutable
data class LevelConfig(
    val level: Int,
    val wallCount: Int,
    val firewallCount: Int,
    val sentinelCount: Int,
) {
    companion object {
        fun forLevel(level: Int): LevelConfig {
            val safeLevel = level.coerceAtLeast(1)
            val firewalls = when {
                safeLevel == 1 -> 4
                safeLevel in 2..3 -> 5
                else -> 6
            }
            val walls = (3 + safeLevel).coerceAtMost(9)
            val sentinels = when {
                safeLevel <= 2 -> 2
                safeLevel <= 5 -> 3
                else -> 4
            }
            return LevelConfig(
                level = safeLevel,
                wallCount = walls,
                firewallCount = firewalls,
                sentinelCount = sentinels,
            )
        }
    }
}

@Immutable
data class SignalHackUiState(
    val level: Int = 1,
    val seed: Long = 1001L,
    val seedCode: String = "03E9",
    val bestLevel: Int = 1,
    val integrity: Int = MAX_INTEGRITY,
    val maxIntegrity: Int = MAX_INTEGRITY,
    val turn: Int = 0,
    val phase: GamePhase = GamePhase.PLAYING,
    val activeAbility: ActiveAbility = ActiveAbility.NONE,
    val empCharges: Int = 1,
    val phaseCharges: Int = 1,
    val playerPos: GridPos = START_POS,
    val previousPlayerPos: GridPos = START_POS,
    val walls: Set<GridPos> = emptySet(),
    val hiddenFirewalls: Set<GridPos> = emptySet(),
    val revealedFirewalls: Set<GridPos> = emptySet(),
    val revealedClues: Map<GridPos, Int> = emptyMap(),
    val visitedTiles: Set<GridPos> = setOf(START_POS),
    val sentinels: List<Sentinel> = emptyList(),
    val activeLasers: List<LaserBeamFlash> = emptyList(),
    val phaseTrail: List<GridPos> = emptyList(),
    val pendingBursts: List<ParticleBurstEvent> = emptyList(),
    val statusMessage: String = "Infiltrate the gold Core at top-right.",
    val statusTone: StatusTone = StatusTone.INFO,
    val showTutorial: Boolean = false,
    val isTutorialReplay: Boolean = false,
    val crtEnabled: Boolean = true,
    val isMuted: Boolean = false,
    val damageFlashTick: Int = 0,
    val shakeTick: Int = 0,
    val restoredIntegrityOnWin: Boolean = false,
    val isNewRecordOnWin: Boolean = false,
    val highScores: HighScoresSummary = HighScoresSummary(),
    val showHighScores: Boolean = false,
    val gameMode: GameMode = GameMode.CLASSIC,
    val dailyChallenge: DailyChallengeInfo? = null,
    val dailyStats: DailyStatsSummary = DailyStatsSummary(),
    val firewallsTotal: Int = 4,
    val sentinelCount: Int = 2,
    val wallCount: Int = 4,
    val recentLog: List<String> = emptyList(),
) {
    val validMoveTargets: Set<GridPos>
        get() {
            if (phase != GamePhase.PLAYING) return emptySet()
            val occupiedSentinels = sentinels.map { it.pos }.toSet()
            return when (activeAbility) {
                ActiveAbility.EMP_FREEZE -> emptySet()
                ActiveAbility.PHASE_SHIFT -> {
                    Direction.entries.mapNotNull { dir ->
                        val target = GridPos(playerPos.row + dir.dRow * 2, playerPos.col + dir.dCol * 2)
                        if (
                            target.inBounds() &&
                            target !in walls &&
                            target !in revealedFirewalls &&
                            target !in occupiedSentinels
                        ) {
                            target
                        } else {
                            null
                        }
                    }.toSet()
                }
                ActiveAbility.NONE -> {
                    playerPos.orthogonalNeighbors().filter { target ->
                        target !in walls &&
                            target !in revealedFirewalls &&
                            target !in occupiedSentinels
                    }.toSet()
                }
            }
        }
}
