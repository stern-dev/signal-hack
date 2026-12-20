package com.example.game

import kotlin.random.Random

data class GeneratedLevel(
    val seed: Long,
    val config: LevelConfig,
    val walls: Set<GridPos>,
    val firewalls: Set<GridPos>,
    val sentinels: List<Sentinel>,
    val initialClues: Map<GridPos, Int>,
)

object LevelGenerator {

    fun formatSeedCode(seed: Long): String {
        val code = (seed and 0xFFFFL).toString(16).uppercase().padStart(4, '0')
        return code
    }

    fun generate(
        level: Int,
        seed: Long,
        configOverride: LevelConfig? = null,
        laserBias: Float = 0.35f,
    ): GeneratedLevel {
        val config = configOverride ?: LevelConfig.forLevel(level)
        val rng = Random(seed xor (level.toLong() * 0x9E3779B9L))

        val candidates = buildList {
            for (r in 0 until GRID_SIZE) {
                for (c in 0 until GRID_SIZE) {
                    val pos = GridPos(r, c)
                    if (pos != START_POS && pos != CORE_POS) {
                        add(pos)
                    }
                }
            }
        }

        // Try multiple layouts until we satisfy guaranteed safe path + fair start + Sentinel placement
        repeat(240) {
            val shuffled = candidates.shuffled(rng)
            val walls = mutableSetOf<GridPos>()
            val firewalls = mutableSetOf<GridPos>()

            for (pos in shuffled) {
                if (walls.size >= config.wallCount) break
                // Avoid completely boxing in start or core directly on the first pass
                walls.add(pos)
                if (!hasPath(blocked = walls)) {
                    walls.remove(pos)
                }
            }

            if (walls.size < config.wallCount) return@repeat

            val fwCandidates = candidates.filter { it !in walls }.shuffled(rng)
            for (pos in fwCandidates) {
                if (firewalls.size >= config.firewallCount) break
                // Keep at least one orthogonal neighbor of START safe for turn 1 fairness
                firewalls.add(pos)
                val startSafeNeighbors = START_POS.orthogonalNeighbors().count { it !in walls && it !in firewalls }
                val coreSafeNeighbors = CORE_POS.orthogonalNeighbors().count { it !in walls && it !in firewalls }
                if (startSafeNeighbors == 0 || coreSafeNeighbors == 0 || !hasPath(blocked = walls + firewalls)) {
                    firewalls.remove(pos)
                }
            }

            if (firewalls.size < config.firewallCount) return@repeat

            val sentinelPool = candidates
                .filter { pos ->
                    pos !in walls &&
                        pos !in firewalls &&
                        pos.manhattanTo(START_POS) >= 2 &&
                        pos.manhattanTo(CORE_POS) >= 1
                }
                .shuffled(rng)

            if (sentinelPool.size < config.sentinelCount) return@repeat

            val rawSentinels = sentinelPool.take(config.sentinelCount).mapIndexed { index, pos ->
                Sentinel(
                    id = index + 1,
                    pos = pos,
                    stunTurns = 0,
                    lastActionWasLaser = index % 2 == 1,
                )
            }

            val telegraphedSentinels = assignAllTelegraphs(
                sentinels = rawSentinels,
                walls = walls,
                firewalls = firewalls,
                playerPos = START_POS,
                rng = rng,
                laserBias = laserBias,
            )

            // Guarantee no Sentinel is already aiming a laser at START on turn 0
            val turn0Safe = telegraphedSentinels.none { sentinel ->
                val action = sentinel.nextAction
                action is SentinelAction.Laser && START_POS in action.beamTiles
            }
            if (!turn0Safe) return@repeat

            val initialClues = revealCluesAround(
                origin = START_POS,
                walls = walls,
                firewalls = firewalls,
                existing = emptyMap(),
            )

            return GeneratedLevel(
                seed = seed,
                config = config,
                walls = walls,
                firewalls = firewalls,
                sentinels = telegraphedSentinels,
                initialClues = initialClues,
            )
        }

        // Deterministic guaranteed-solvable fallback layout
        return buildFallbackLevel(config, seed, rng)
    }

    fun countAdjacentFirewalls(pos: GridPos, firewalls: Set<GridPos>): Int =
        pos.orthogonalNeighbors().count { it in firewalls }

    fun revealCluesAround(
        origin: GridPos,
        walls: Set<GridPos>,
        firewalls: Set<GridPos>,
        existing: Map<GridPos, Int>,
    ): Map<GridPos, Int> {
        val updated = existing.toMutableMap()
        if (origin !in walls && origin !in firewalls) {
            updated[origin] = countAdjacentFirewalls(origin, firewalls)
        }
        for (neighbor in origin.orthogonalNeighbors()) {
            if (neighbor !in walls && neighbor !in firewalls) {
                updated[neighbor] = countAdjacentFirewalls(neighbor, firewalls)
            }
        }
        return updated
    }

    fun assignAllTelegraphs(
        sentinels: List<Sentinel>,
        walls: Set<GridPos>,
        firewalls: Set<GridPos>,
        playerPos: GridPos,
        rng: Random,
        laserBias: Float = 0.35f,
    ): List<Sentinel> {
        val reservedDestinations = mutableSetOf<GridPos>()
        val currentPositions = sentinels.map { it.pos }.toSet()

        return sentinels.map { sentinel ->
            if (sentinel.stunTurns > 0) {
                sentinel.copy(nextAction = SentinelAction.Stunned)
            } else {
                val otherOccupied = (currentPositions - sentinel.pos) + reservedDestinations
                val action = computeNextAction(
                    sentinel = sentinel,
                    walls = walls,
                    firewalls = firewalls,
                    blockedPositions = otherOccupied,
                    playerPos = playerPos,
                    rng = rng,
                    laserBias = laserBias,
                )
                if (action is SentinelAction.Move) {
                    reservedDestinations.add(action.target)
                }
                sentinel.copy(nextAction = action)
            }
        }
    }

    private fun computeNextAction(
        sentinel: Sentinel,
        walls: Set<GridPos>,
        firewalls: Set<GridPos>,
        blockedPositions: Set<GridPos>,
        playerPos: GridPos,
        rng: Random,
        laserBias: Float,
    ): SentinelAction {
        val validLaserDirs = Direction.entries.mapNotNull { dir ->
            val tiles = computeLaserTiles(sentinel.pos, dir, walls)
            if (tiles.isNotEmpty()) dir to tiles else null
        }

        val validMoveDirs = Direction.entries.mapNotNull { dir ->
            val target = sentinel.pos + dir
            if (
                target.inBounds() &&
                target !in walls &&
                target !in firewalls &&
                target != CORE_POS &&
                target != START_POS &&
                target !in blockedPositions
            ) {
                dir to target
            } else {
                null
            }
        }

        // If player is within a direct 2-tile laser corridor, high tactical chance to telegraph a scan toward them
        val laserTowardPlayer = validLaserDirs.firstOrNull { (_, tiles) -> playerPos in tiles }
        val shouldPreferLaser = when {
            laserTowardPlayer != null && !sentinel.lastActionWasLaser -> true
            validMoveDirs.isEmpty() -> true
            validLaserDirs.isEmpty() -> false
            else -> !sentinel.lastActionWasLaser || rng.nextFloat() < laserBias
        }

        return if (shouldPreferLaser && validLaserDirs.isNotEmpty()) {
            val chosen = if (laserTowardPlayer != null && rng.nextFloat() < 0.72f) {
                laserTowardPlayer
            } else {
                // Avoid camping-lasering Core endlessly
                val nonCoreLasers = validLaserDirs.filter { (_, tiles) -> CORE_POS !in tiles }
                val pool = if (nonCoreLasers.isNotEmpty() && rng.nextFloat() < 0.8f) nonCoreLasers else validLaserDirs
                pool.random(rng)
            }
            SentinelAction.Laser(direction = chosen.first, beamTiles = chosen.second)
        } else if (validMoveDirs.isNotEmpty()) {
            // Bias slightly toward patrolling closer to the player so encounters stay dynamic
            val closerMoves = validMoveDirs.filter { (_, target) ->
                target.manhattanTo(playerPos) < sentinel.pos.manhattanTo(playerPos)
            }
            val chosen = if (closerMoves.isNotEmpty() && rng.nextFloat() < 0.5f) {
                closerMoves.random(rng)
            } else {
                validMoveDirs.random(rng)
            }
            SentinelAction.Move(direction = chosen.first, target = chosen.second)
        } else if (validLaserDirs.isNotEmpty()) {
            val chosen = validLaserDirs.random(rng)
            SentinelAction.Laser(direction = chosen.first, beamTiles = chosen.second)
        } else {
            SentinelAction.Stunned
        }
    }

    fun computeLaserTiles(origin: GridPos, direction: Direction, walls: Set<GridPos>): List<GridPos> {
        val tiles = mutableListOf<GridPos>()
        var cursor = origin
        repeat(2) {
            cursor += direction
            if (!cursor.inBounds() || cursor in walls) return tiles
            tiles.add(cursor)
        }
        return tiles
    }

    fun hasPath(blocked: Set<GridPos>): Boolean {
        if (START_POS in blocked || CORE_POS in blocked) return false
        val visited = mutableSetOf(START_POS)
        val queue = ArrayDeque<GridPos>()
        queue.add(START_POS)
        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            if (curr == CORE_POS) return true
            for (next in curr.orthogonalNeighbors()) {
                if (next !in blocked && visited.add(next)) {
                    queue.add(next)
                }
            }
        }
        return false
    }

    private fun buildFallbackLevel(config: LevelConfig, seed: Long, rng: Random): GeneratedLevel {
        val walls = setOf(
            GridPos(1, 2),
            GridPos(2, 2),
            GridPos(3, 3),
            GridPos(4, 3),
        ).take(config.wallCount).toSet()
        val firewalls = setOf(
            GridPos(1, 1),
            GridPos(3, 1),
            GridPos(2, 4),
            GridPos(4, 4),
            GridPos(0, 2),
            GridPos(5, 2),
        ).take(config.firewallCount).toSet()
        val sentinels = listOf(
            GridPos(1, 4),
            GridPos(3, 5),
            GridPos(2, 0),
            GridPos(4, 1),
        ).take(config.sentinelCount).mapIndexed { index, pos ->
            Sentinel(id = index + 1, pos = pos, lastActionWasLaser = index % 2 == 1)
        }
        val telegraphed = assignAllTelegraphs(sentinels, walls, firewalls, START_POS, rng)
        return GeneratedLevel(
            seed = seed,
            config = config,
            walls = walls,
            firewalls = firewalls,
            sentinels = telegraphed,
            initialClues = revealCluesAround(START_POS, walls, firewalls, emptyMap()),
        )
    }
}
