package com.brixis.app.feature.game.domain

import kotlin.random.Random

/**
 * Percentage tier weights (summing to 100) applied during dynamic batch sampling.
 */
data class TierWeights(
    val small: Int,
    val medium: Int,
    val large: Int,
) {
    init {
        require(small >= 0 && medium >= 0 && large >= 0) {
            "Tier weights must be non-negative: ($small, $medium, $large)"
        }
        require(small + medium + large == 100) {
            "Tier weights must sum to 100, was ${small + medium + large}"
        }
    }
}

/**
 * Sign-bit-safe 64-bit bitmask solver verifying whether a batch of [BlockShape]s has at least one
 * valid sequential placement ordering on a board, accounting for intermediate line clears.
 */
object BatchSolvabilityChecker {
    const val MAX_SEARCH_NODES: Int = 12_000

    fun isBatchSolvable(
        board: BoardGrid,
        shapes: List<BlockShape>,
        maxSearchNodes: Int = MAX_SEARCH_NODES,
    ): Boolean = isBatchSolvable(
        boardMask = board.toBitmask(),
        shapes = shapes,
        maxSearchNodes = maxSearchNodes,
    )

    fun isBatchSolvable(
        boardMask: Long,
        shapes: List<BlockShape>,
        maxSearchNodes: Int = MAX_SEARCH_NODES,
    ): Boolean {
        require(maxSearchNodes > 0) { "maxSearchNodes must be positive, was $maxSearchNodes" }
        if (shapes.isEmpty()) return true
        if (shapes.size == 1) return shapes[0].canFitOnMask(boardMask)

        val uniquePermutations = uniquePermutationsOf(shapes)
        val perPermutationBudget = maxOf(1, maxSearchNodes / uniquePermutations.size)
        for (ordered in uniquePermutations) {
            val budget = NodeBudget(perPermutationBudget)
            if (canPlaceSequence(boardMask, ordered, depth = 0, budget = budget)) {
                return true
            }
        }
        return false
    }

    private class NodeBudget(var remaining: Int)

    private fun canPlaceSequence(
        boardMask: Long,
        orderedShapes: List<BlockShape>,
        depth: Int,
        budget: NodeBudget,
    ): Boolean {
        val shape = orderedShapes[depth]
        if (depth == orderedShapes.lastIndex) {
            if (budget.remaining <= 0) return false
            budget.remaining -= 1
            return shape.canFitOnMask(boardMask)
        }

        var visitedNextMasks: HashSet<Long>? = null
        for (placementMask in shape.placementMasks) {
            if ((boardMask and placementMask) != 0L) continue
            if (budget.remaining <= 0) return false
            budget.remaining -= 1

            val nextMask = BoardBitmask.clearFullLines(boardMask or placementMask)
            if (depth == 0) {
                val seen = visitedNextMasks ?: HashSet<Long>(32).also { visitedNextMasks = it }
                if (!seen.add(nextMask)) continue
            }

            if (canPlaceSequence(nextMask, orderedShapes, depth + 1, budget)) {
                return true
            }
        }
        return false
    }

    private fun uniquePermutationsOf(shapes: List<BlockShape>): List<List<BlockShape>> {
        val results = mutableListOf<List<BlockShape>>()
        val seen = LinkedHashSet<List<BlockShape>>()
        val current = shapes.toMutableList()

        fun permute(start: Int) {
            if (start == current.lastIndex) {
                val snapshot = current.toList()
                if (seen.add(snapshot)) {
                    results.add(snapshot)
                }
                return
            }
            for (i in start until current.size) {
                val tmp = current[start]
                current[start] = current[i]
                current[i] = tmp
                permute(start + 1)
                current[i] = current[start]
                current[start] = tmp
            }
        }

        permute(0)
        return results
    }
}

/**
 * Deterministic generator for solvable 3-piece waves and valid [StartMode.SCATTERED] boards.
 */
class SmartBatchGenerator(
    private val random: Random = Random.Default,
) {
    /**
     * Returns occupancy-based dynamic tier weights:
     * - `< 35%` full: 35% Small, 40% Medium, 25% Large
     * - `35%..59%` full: 50% Small, 38% Medium, 12% Large
     * - `>= 60%` full: 70% Small, 25% Medium, 5% Large
     */
    fun tierWeightsFor(occupiedCount: Int): TierWeights {
        require(occupiedCount in 0..GameRules.TOTAL_CELLS) {
            "occupiedCount must be in 0..${GameRules.TOTAL_CELLS}, was $occupiedCount"
        }
        val scaledOccupancy = occupiedCount * 100
        return when {
            scaledOccupancy < LOW_DENSITY_THRESHOLD_PERCENT * GameRules.TOTAL_CELLS -> LOW_DENSITY_WEIGHTS
            scaledOccupancy < HIGH_DENSITY_THRESHOLD_PERCENT * GameRules.TOTAL_CELLS -> MEDIUM_DENSITY_WEIGHTS
            else -> HIGH_DENSITY_WEIGHTS
        }
    }

    /**
     * Generates a wave of [GameRules.TRAY_SIZE] pieces with deterministic sequential IDs
     * starting at [startingPieceId] and random color indices in `0 until GameRules.COLOR_COUNT`.
     */
    fun generateBatch(
        board: BoardGrid,
        startingPieceId: Long,
    ): List<BlockPiece> {
        val shapes = generateBatchShapes(board)
        return shapes.mapIndexed { offset, shape ->
            BlockPiece(
                id = startingPieceId + offset.toLong(),
                shape = shape,
                colorIndex = random.nextInt(GameRules.COLOR_COUNT),
            )
        }
    }

    /**
     * Generates [GameRules.TRAY_SIZE] shapes guaranteed solvable whenever any 3-step placement
     * sequence exists on [board], with a two-layer fallback that never hangs.
     */
    fun generateBatchShapes(board: BoardGrid): List<BlockShape> {
        val boardMask = board.toBitmask()
        val weights = tierWeightsFor(BoardBitmask.countOccupied(boardMask))

        // Layer 1: Dynamic weighted random sampling verified by BatchSolvabilityChecker.
        repeat(MAX_RANDOM_ATTEMPTS) {
            val candidate = List(GameRules.TRAY_SIZE) { sampleShape(weights) }
            if (BatchSolvabilityChecker.isBatchSolvable(boardMask, candidate)) {
                return candidate
            }
        }

        // Layer 2: Constructive solvable sequence + safe terminal fallback.
        return buildConstructiveOrSafeFallback(boardMask)
    }

    /**
     * Generates an initial [StartMode.SCATTERED] board containing `10..14` occupied cells,
     * guaranteed to have 0 full rows and 0 full columns (`< 7` cells per row and per column).
     */
    fun generateScatteredBoard(): BoardGrid {
        val targetCount = random.nextInt(
            GameRules.SCATTERED_MIN_CELLS,
            GameRules.SCATTERED_MAX_CELLS + 1,
        )
        val shuffledIndices = MutableList(GameRules.TOTAL_CELLS) { it }
        shuffledIndices.shuffle(random)

        val cells = MutableList(GameRules.TOTAL_CELLS) { GameRules.EMPTY_CELL }
        val rowCounts = IntArray(GameRules.BOARD_SIZE)
        val colCounts = IntArray(GameRules.BOARD_SIZE)
        var placed = 0

        for (cellIndex in shuffledIndices) {
            if (placed >= targetCount) break
            val row = cellIndex / GameRules.BOARD_SIZE
            val col = cellIndex % GameRules.BOARD_SIZE
            if (
                rowCounts[row] < MAX_SCATTERED_CELLS_PER_LINE &&
                colCounts[col] < MAX_SCATTERED_CELLS_PER_LINE
            ) {
                cells[cellIndex] = random.nextInt(GameRules.COLOR_COUNT)
                rowCounts[row] += 1
                colCounts[col] += 1
                placed += 1
            }
        }

        return BoardGrid(cells)
    }

    private fun sampleShape(weights: TierWeights): BlockShape {
        val roll = random.nextInt(100)
        val tier = when {
            roll < weights.small -> BlockTier.SMALL
            roll < weights.small + weights.medium -> BlockTier.MEDIUM
            else -> BlockTier.LARGE
        }
        val pool = BlockShape.byTier(tier)
        return pool[random.nextInt(pool.size)]
    }

    private fun buildConstructiveOrSafeFallback(initialBoardMask: Long): List<BlockShape> {
        var currentMask = initialBoardMask
        val chosen = mutableListOf<BlockShape>()

        for (step in 0 until GameRules.TRAY_SIZE) {
            val weights = tierWeightsFor(BoardBitmask.countOccupied(currentMask))
            val pickedShape = pickFittingShapeWeighted(currentMask, weights) ?: break
            chosen.add(pickedShape)

            if (step < GameRules.TRAY_SIZE - 1) {
                currentMask = simulatePlacementStep(currentMask, pickedShape)
            }
        }

        // Layer 3: Safe terminal fallback if constructive sequence cannot complete 3 placements.
        if (chosen.size < GameRules.TRAY_SIZE) {
            return List(GameRules.TRAY_SIZE) { BlockShape.SINGLE_1X1 }
        }

        chosen.shuffle(random)
        return chosen
    }

    private fun pickFittingShapeWeighted(
        boardMask: Long,
        weights: TierWeights,
    ): BlockShape? {
        val smallFit = BlockShape.smallShapes.filter { it.canFitOnMask(boardMask) }
        val mediumFit = BlockShape.mediumShapes.filter { it.canFitOnMask(boardMask) }
        val largeFit = BlockShape.largeShapes.filter { it.canFitOnMask(boardMask) }

        val effectiveSmall = if (smallFit.isNotEmpty()) weights.small else 0
        val effectiveMedium = if (mediumFit.isNotEmpty()) weights.medium else 0
        val effectiveLarge = if (largeFit.isNotEmpty()) weights.large else 0
        val totalWeight = effectiveSmall + effectiveMedium + effectiveLarge

        if (totalWeight == 0) return null

        val roll = random.nextInt(totalWeight)
        val pool = when {
            roll < effectiveSmall -> smallFit
            roll < effectiveSmall + effectiveMedium -> mediumFit
            else -> largeFit
        }
        return pool[random.nextInt(pool.size)]
    }

    private fun simulatePlacementStep(
        boardMask: Long,
        shape: BlockShape,
    ): Long {
        val clearingMasks = mutableListOf<Long>()
        val allNextMasks = mutableListOf<Long>()

        for (placementMask in shape.placementMasks) {
            if ((boardMask and placementMask) != 0L) continue
            val placedMask = boardMask or placementMask
            val clearedMask = BoardBitmask.clearFullLines(placedMask)
            allNextMasks.add(clearedMask)
            if (clearedMask != placedMask) {
                clearingMasks.add(clearedMask)
            }
        }

        val candidates = if (clearingMasks.isNotEmpty()) clearingMasks else allNextMasks
        return if (candidates.isNotEmpty()) {
            candidates[random.nextInt(candidates.size)]
        } else {
            boardMask
        }
    }

    companion object {
        const val MAX_RANDOM_ATTEMPTS: Int = 60
        const val MAX_SCATTERED_CELLS_PER_LINE: Int = GameRules.BOARD_SIZE - 2

        private const val LOW_DENSITY_THRESHOLD_PERCENT: Int = 35
        private const val HIGH_DENSITY_THRESHOLD_PERCENT: Int = 60

        val LOW_DENSITY_WEIGHTS: TierWeights = TierWeights(small = 35, medium = 40, large = 25)
        val MEDIUM_DENSITY_WEIGHTS: TierWeights = TierWeights(small = 50, medium = 38, large = 12)
        val HIGH_DENSITY_WEIGHTS: TierWeights = TierWeights(small = 70, medium = 25, large = 5)
    }
}
