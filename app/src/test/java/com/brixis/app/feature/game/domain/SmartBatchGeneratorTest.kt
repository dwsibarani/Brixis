package com.brixis.app.feature.game.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartBatchGeneratorTest {

    @Test
    fun determinism_sameSeedProducesIdenticalScatteredBoardAndBatches() {
        val generatorA = SmartBatchGenerator(Random(20270101L))
        val generatorB = SmartBatchGenerator(Random(20270101L))

        val boardA = generatorA.generateScatteredBoard()
        val boardB = generatorB.generateScatteredBoard()
        assertEquals(boardA, boardB)

        var nextId = 1L
        repeat(5) {
            val batchA = generatorA.generateBatch(boardA, startingPieceId = nextId)
            val batchB = generatorB.generateBatch(boardB, startingPieceId = nextId)
            assertEquals(batchA, batchB)
            nextId += GameRules.TRAY_SIZE.toLong()
        }
    }

    @Test
    fun generateScatteredBoard_satisfiesAllInvariantsAcross100Seeds() {
        for (seed in 1L..100L) {
            val generator = SmartBatchGenerator(Random(seed))
            val board = generator.generateScatteredBoard()

            val occupied = board.occupiedCount()
            assertTrue(
                "Seed $seed occupiedCount $occupied not in 10..14",
                occupied in GameRules.SCATTERED_MIN_CELLS..GameRules.SCATTERED_MAX_CELLS,
            )
            assertTrue("Seed $seed must have 0 full rows", board.fullRows().isEmpty())
            assertTrue("Seed $seed must have 0 full cols", board.fullCols().isEmpty())

            for (row in 0 until GameRules.BOARD_SIZE) {
                var rowCount = 0
                for (col in 0 until GameRules.BOARD_SIZE) {
                    val value = board[row, col]
                    if (value != GameRules.EMPTY_CELL) {
                        assertTrue(
                            "Seed $seed invalid colorIndex $value",
                            value in 0 until GameRules.COLOR_COUNT,
                        )
                        rowCount++
                    }
                }
                assertTrue("Seed $seed row $row count $rowCount must be < 7", rowCount < 7)
            }

            for (col in 0 until GameRules.BOARD_SIZE) {
                var colCount = 0
                for (row in 0 until GameRules.BOARD_SIZE) {
                    if (board.isCellOccupied(row, col)) colCount++
                }
                assertTrue("Seed $seed col $col count $colCount must be < 7", colCount < 7)
            }

            val openingShapes = generator.generateBatch(board, startingPieceId = 1L).map { it.shape }
            assertTrue(
                "Seed $seed opening wave must be solvable on scattered board",
                BatchSolvabilityChecker.isBatchSolvable(board, openingShapes),
            )
        }
    }

    @Test
    fun batchSolvabilityChecker_solvesSequenceOnlyPossibleAfterIntermediateLineClears() {
        // Every cell is occupied EXCEPT the main diagonal (0,0)..(7,7):
        // - 0 pre-existing full rows or columns (every row/col has 7 occupied, 1 empty).
        // - SQUARE_2X2 cannot fit anywhere initially.
        // - Placing SINGLE_1X1 at (0,0) clears row 0 & col 0; placing SINGLE_1X1 at (1,1) clears
        //   row 1 & col 1, opening space for SQUARE_2X2.
        val occupied = mutableMapOf<GridPos, Int>()
        for (row in 0 until GameRules.BOARD_SIZE) {
            for (col in 0 until GameRules.BOARD_SIZE) {
                if (row != col) {
                    occupied[GridPos(row, col)] = (row + col) % GameRules.COLOR_COUNT
                }
            }
        }
        val board = BoardGrid.fromOccupied(occupied)
        assertTrue(board.fullRows().isEmpty())
        assertTrue(board.fullCols().isEmpty())
        assertFalse(BlockShape.SQUARE_2X2.canFitOnMask(board.toBitmask()))

        // Put SQUARE_2X2 first to also verify permutation search finds (SINGLE, SINGLE, SQUARE_2X2).
        val solvableWithClears = listOf(
            BlockShape.SQUARE_2X2,
            BlockShape.SINGLE_1X1,
            BlockShape.SINGLE_1X1,
        )
        assertTrue(BatchSolvabilityChecker.isBatchSolvable(board, solvableWithClears))

        // Three 3x3 squares cannot fit in any permutation.
        val unsolvable = listOf(
            BlockShape.SQUARE_3X3,
            BlockShape.SQUARE_3X3,
            BlockShape.SQUARE_3X3,
        )
        assertFalse(BatchSolvabilityChecker.isBatchSolvable(board, unsolvable))
    }

    @Test
    fun tierWeightsFor_shiftsAcrossLowMediumAndHighOccupancyThresholds() {
        val generator = SmartBatchGenerator(Random(7L))

        // < 35%: 0..22 cells (22 / 64 = 34.375%)
        assertEquals(SmartBatchGenerator.LOW_DENSITY_WEIGHTS, generator.tierWeightsFor(0))
        assertEquals(SmartBatchGenerator.LOW_DENSITY_WEIGHTS, generator.tierWeightsFor(22))

        // 35%..59%: 23..38 cells (23 / 64 = 35.9375%, 38 / 64 = 59.375%)
        assertEquals(SmartBatchGenerator.MEDIUM_DENSITY_WEIGHTS, generator.tierWeightsFor(23))
        assertEquals(SmartBatchGenerator.MEDIUM_DENSITY_WEIGHTS, generator.tierWeightsFor(38))

        // >= 60%: 39..64 cells (39 / 64 = 60.9375%)
        assertEquals(SmartBatchGenerator.HIGH_DENSITY_WEIGHTS, generator.tierWeightsFor(39))
        assertEquals(SmartBatchGenerator.HIGH_DENSITY_WEIGHTS, generator.tierWeightsFor(64))

        // Statistical check: high-density board yields significantly more SMALL shapes than empty board.
        val emptyGen = SmartBatchGenerator(Random(1234L))
        val denseGen = SmartBatchGenerator(Random(1234L))
        val denseBoard = buildPartialRowsBoard(occupiedRowCount = 5) // 40 cells = 62.5%

        var emptySmallCount = 0
        var denseSmallCount = 0
        repeat(200) {
            emptySmallCount += emptyGen.generateBatchShapes(BoardGrid.Empty).count { it.tier == BlockTier.SMALL }
            denseSmallCount += denseGen.generateBatchShapes(denseBoard).count { it.tier == BlockTier.SMALL }
        }
        assertTrue(
            "Expected denseSmallCount ($denseSmallCount) > emptySmallCount ($emptySmallCount)",
            denseSmallCount > emptySmallCount,
        )
    }

    @Test
    fun generateBatch_returnsSolvableWavesWithSequentialIdsAcrossBoardDensities() {
        val generator = SmartBatchGenerator(Random(99L))
        val midBoard = buildCheckerboardWithFreeCorner(emptyCountTarget = 34)
        val tightBoard = buildCheckerboardWithFreeCorner(emptyCountTarget = 16)

        val boards = listOf(BoardGrid.Empty, midBoard, tightBoard)
        var nextId = 10L

        for (board in boards) {
            repeat(15) {
                val batch = generator.generateBatch(board, startingPieceId = nextId)
                assertEquals(GameRules.TRAY_SIZE, batch.size)
                assertEquals(listOf(nextId, nextId + 1L, nextId + 2L), batch.map { it.id })
                assertTrue(batch.all { it.colorIndex in 0 until GameRules.COLOR_COUNT })
                assertTrue(
                    "Generated batch must be solvable on board with ${board.occupiedCount()} cells",
                    BatchSolvabilityChecker.isBatchSolvable(board, batch.map { it.shape }),
                )
                nextId += GameRules.TRAY_SIZE.toLong()
            }
        }
    }

    @Test
    fun constructiveFallback_generatesSolvableBatchOnUltraTightBoardIncludingBit63() {
        // Fill every cell except 3 isolated pockets: (0,0), (4,4), and (7,7) (bit 63).
        // Only SINGLE_1X1 fits on the initial board, guaranteeing constructive fallback activates.
        val emptyPockets = setOf(GridPos(0, 0), GridPos(4, 4), GridPos(7, 7))
        val occupied = mutableMapOf<GridPos, Int>()
        for (row in 0 until GameRules.BOARD_SIZE) {
            for (col in 0 until GameRules.BOARD_SIZE) {
                val pos = GridPos(row, col)
                if (pos !in emptyPockets) {
                    occupied[pos] = 0
                }
            }
        }
        val ultraTightBoard = BoardGrid.fromOccupied(occupied)
        val generator = SmartBatchGenerator(Random(55L))

        val shapes = generator.generateBatchShapes(ultraTightBoard)
        assertEquals(GameRules.TRAY_SIZE, shapes.size)
        assertTrue(BatchSolvabilityChecker.isBatchSolvable(ultraTightBoard, shapes))
    }

    @Test
    fun safeTerminalFallback_terminatesCleanlyWithSingle1x1OnFullBoard() {
        val fullBoard = BoardGrid(List(GameRules.TOTAL_CELLS) { 2 })
        assertTrue(fullBoard.isFull())
        assertEquals(-1L, fullBoard.toBitmask())

        val generator = SmartBatchGenerator(Random(77L))
        val shapes = generator.generateBatchShapes(fullBoard)

        assertEquals(
            listOf(BlockShape.SINGLE_1X1, BlockShape.SINGLE_1X1, BlockShape.SINGLE_1X1),
            shapes,
        )
        assertFalse(BatchSolvabilityChecker.isBatchSolvable(fullBoard, shapes))
    }

    private fun buildPartialRowsBoard(occupiedRowCount: Int): BoardGrid {
        // Occupies `occupiedRowCount` rows partially (7 of 8 cells each) + extra cells in remaining rows
        // without creating any full row or column, totalling occupiedRowCount * 8 cells.
        val occupied = mutableMapOf<GridPos, Int>()
        var count = 0
        val target = occupiedRowCount * GameRules.BOARD_SIZE
        for (row in 0 until GameRules.BOARD_SIZE) {
            for (col in 0 until GameRules.BOARD_SIZE) {
                if (count >= target) break
                // Leave column (row % 8) empty so no row or column becomes full
                if (col != row) {
                    occupied[GridPos(row, col)] = count % GameRules.COLOR_COUNT
                    count++
                }
            }
        }
        return BoardGrid.fromOccupied(occupied)
    }

    private fun buildCheckerboardWithFreeCorner(emptyCountTarget: Int): BoardGrid {
        val occupied = mutableMapOf<GridPos, Int>()
        val targetOccupied = GameRules.TOTAL_CELLS - emptyCountTarget
        var count = 0
        for (row in 0 until GameRules.BOARD_SIZE) {
            for (col in 0 until GameRules.BOARD_SIZE) {
                // Keep top-left 3x3 open so several shapes fit cleanly, fill elsewhere without full lines
                if (row < 3 && col < 3) continue
                if (col == row) continue
                if (count < targetOccupied) {
                    occupied[GridPos(row, col)] = count % GameRules.COLOR_COUNT
                    count++
                }
            }
        }
        return BoardGrid.fromOccupied(occupied)
    }
}
