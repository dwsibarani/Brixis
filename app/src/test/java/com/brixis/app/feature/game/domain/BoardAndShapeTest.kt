package com.brixis.app.feature.game.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardAndShapeTest {

    @Test
    fun emptyBoard_hasZeroOccupiedCellsAndZeroBitmask() {
        val board = BoardGrid.Empty

        assertTrue(board.isEmpty())
        assertFalse(board.isFull())
        assertEquals(0, board.occupiedCount())
        assertEquals(0L, board.toBitmask())
        assertEquals(GameRules.EMPTY_CELL, board[0, 0])
        assertEquals(GameRules.EMPTY_CELL, board[7, 7])
        assertNull(board.colorAt(0, 0))
        assertNull(board.colorAt(7, 7))
        assertTrue(board.fullRows().isEmpty())
        assertTrue(board.fullCols().isEmpty())
    }

    @Test
    fun placeCells_isImmutableAndPreservesOriginalBoard() {
        val original = BoardGrid.Empty
        val positions = listOf(GridPos(0, 0), GridPos(3, 4), GridPos(7, 7))

        val updated = original.placeCells(positions, colorIndex = 5)

        assertTrue(original.isEmpty())
        assertEquals(0, original.occupiedCount())

        assertFalse(updated.isEmpty())
        assertEquals(3, updated.occupiedCount())
        assertEquals(5, updated[0, 0])
        assertEquals(5, updated[3, 4])
        assertEquals(5, updated[7, 7])
        assertEquals(5, updated.colorAt(7, 7))
        assertEquals(GameRules.EMPTY_CELL, updated[0, 1])
    }

    @Test
    fun boundsValidation_rejectsOutOfBoundsAndOverlappingPlacements() {
        val board = BoardGrid.fromOccupied(mapOf(GridPos(2, 2) to 1))

        assertTrue(board.isInBounds(0, 0))
        assertTrue(board.isInBounds(7, 7))
        assertFalse(board.isInBounds(-1, 0))
        assertFalse(board.isInBounds(0, -1))
        assertFalse(board.isInBounds(8, 0))
        assertFalse(board.isInBounds(0, 8))

        assertNull(board.colorAt(-1, 0))
        assertNull(board.colorAt(8, 8))
        assertFalse(board.isCellOccupied(-1, 0))
        assertFalse(board.isCellEmpty(8, 0))

        assertFalse(board.canPlaceCells(emptyList()))
        assertFalse(board.canPlaceCells(listOf(GridPos(2, 2))))
        assertFalse(board.canPlaceCells(listOf(GridPos(0, 0), GridPos(2, 2))))
        assertFalse(board.canPlaceCells(listOf(GridPos(7, 7), GridPos(7, 8))))
        assertTrue(board.canPlaceCells(listOf(GridPos(0, 0), GridPos(7, 7))))

        var threwOnGet = false
        try {
            board[8, 0]
        } catch (_: IllegalArgumentException) {
            threwOnGet = true
        }
        assertTrue(threwOnGet)

        var threwOnOverlap = false
        try {
            board.placeCells(listOf(GridPos(2, 2)), colorIndex = 0)
        } catch (_: IllegalArgumentException) {
            threwOnOverlap = true
        }
        assertTrue(threwOnOverlap)
    }

    @Test
    fun clearCompletedLines_clearsIntersectingRowAndColSimultaneously() {
        val occupied = mutableMapOf<GridPos, Int>()
        // Full row 3
        for (col in 0 until GameRules.BOARD_SIZE) {
            occupied[GridPos(3, col)] = 1
        }
        // Full col 5 (intersects row 3 at (3, 5))
        for (row in 0 until GameRules.BOARD_SIZE) {
            occupied[GridPos(row, 5)] = 2
        }
        // Unrelated survivor cells outside row 3 and col 5
        val survivors = mapOf(
            GridPos(0, 0) to 4,
            GridPos(2, 4) to 5,
            GridPos(7, 7) to 6,
        )
        occupied.putAll(survivors)

        val board = BoardGrid.fromOccupied(occupied)
        val result = board.clearCompletedLines()

        assertTrue(result.hasClearedLines)
        assertEquals(listOf(3), result.clearedRows)
        assertEquals(listOf(5), result.clearedCols)
        assertEquals(2, result.totalLinesCleared)
        assertEquals(survivors.size, result.board.occupiedCount())

        // Intersection and entire row 3 / col 5 must be empty
        assertTrue(result.board.isCellEmpty(3, 5))
        for (col in 0 until GameRules.BOARD_SIZE) {
            assertTrue(result.board.isCellEmpty(3, col))
        }
        for (row in 0 until GameRules.BOARD_SIZE) {
            assertTrue(result.board.isCellEmpty(row, 5))
        }

        // Survivors must retain exact colors
        for ((pos, color) in survivors) {
            assertEquals(color, result.board[pos.row, pos.col])
        }
    }

    @Test
    fun clearCenter4x4_clearsExactInnerZoneAndPreservesOuterBorder() {
        val fullBoard = BoardGrid(List(GameRules.TOTAL_CELLS) { index -> index % GameRules.COLOR_COUNT })
        assertTrue(fullBoard.isFull())
        assertEquals(64, fullBoard.occupiedCount())

        val cleared = fullBoard.clearCenter4x4()

        assertEquals(48, cleared.occupiedCount())
        for (row in 0 until GameRules.BOARD_SIZE) {
            for (col in 0 until GameRules.BOARD_SIZE) {
                val expectedColor = BoardGrid.indexOf(row, col) % GameRules.COLOR_COUNT
                if (row in 2..5 && col in 2..5) {
                    assertTrue("Expected ($row, $col) to be empty", cleared.isCellEmpty(row, col))
                } else {
                    assertEquals(
                        "Expected outer cell ($row, $col) to be preserved",
                        expectedColor,
                        cleared[row, col],
                    )
                }
            }
        }
    }

    @Test
    fun bitmask_signBitSafetyOnCorner7x7_andLineClears() {
        val cornerBit = BoardBitmask.bitFor(7, 7)
        assertEquals(1L shl 63, cornerBit)
        assertEquals(Long.MIN_VALUE, cornerBit)

        // Single corner cell at (7, 7)
        val cornerBoard = BoardGrid.Empty.placeCells(listOf(GridPos(7, 7)), colorIndex = 0)
        val cornerMask = cornerBoard.toBitmask()
        assertEquals(cornerBit, cornerMask)
        assertTrue(BoardBitmask.isCellOccupied(cornerMask, 7, 7))
        assertFalse(BoardBitmask.isCellOccupied(cornerMask, 0, 0))
        assertEquals(1, BoardBitmask.countOccupied(cornerMask))

        // Full row 7 and full col 7 (both include bit 63) plus survivor at (1, 1)
        val occupied = mutableMapOf<GridPos, Int>()
        for (col in 0 until GameRules.BOARD_SIZE) occupied[GridPos(7, col)] = 3
        for (row in 0 until GameRules.BOARD_SIZE) occupied[GridPos(row, 7)] = 4
        occupied[GridPos(1, 1)] = 2

        val board = BoardGrid.fromOccupied(occupied)
        val mask = board.toBitmask()

        assertTrue(BoardBitmask.isRowFull(mask, 7))
        assertTrue(BoardBitmask.isColFull(mask, 7))
        assertFalse(BoardBitmask.isRowFull(mask, 0))
        assertFalse(BoardBitmask.isColFull(mask, 0))

        val clearedBoard = board.clearCompletedLines()
        val clearedMask = BoardBitmask.clearFullLines(mask)

        assertEquals(listOf(7), clearedBoard.clearedRows)
        assertEquals(listOf(7), clearedBoard.clearedCols)
        assertEquals(clearedBoard.board.toBitmask(), clearedMask)
        assertEquals(BoardBitmask.bitFor(1, 1), clearedMask)
        assertEquals(1, BoardBitmask.countOccupied(clearedMask))

        // Center 4x4 bitmask parity with BoardGrid.clearCenter4x4
        val fullBoard = BoardGrid(List(GameRules.TOTAL_CELLS) { 0 })
        assertEquals(
            fullBoard.clearCenter4x4().toBitmask(),
            BoardBitmask.clearCenter4x4(fullBoard.toBitmask()),
        )
    }

    @Test
    fun catalog_containsExact29DistinctShapesWithExpectedTierCounts() {
        assertEquals(29, BlockShape.entries.size)
        assertEquals(9, BlockShape.smallShapes.size)
        assertEquals(11, BlockShape.mediumShapes.size)
        assertEquals(9, BlockShape.largeShapes.size)

        assertEquals(BlockShape.smallShapes, BlockShape.byTier(BlockTier.SMALL))
        assertEquals(BlockShape.mediumShapes, BlockShape.byTier(BlockTier.MEDIUM))
        assertEquals(BlockShape.largeShapes, BlockShape.byTier(BlockTier.LARGE))

        val distinctCellSets = BlockShape.entries.map { it.cells.toSet() }.toSet()
        assertEquals(29, distinctCellSets.size)
    }

    @Test
    fun allShapes_areNormalizedWithoutDuplicatesAndHaveAccurateDimensions() {
        for (shape in BlockShape.entries) {
            assertTrue("${shape.name} must have cells", shape.cells.isNotEmpty())
            assertEquals("${shape.name} minRow must be 0", 0, shape.cells.minOf { it.row })
            assertEquals("${shape.name} minCol must be 0", 0, shape.cells.minOf { it.col })
            assertEquals(
                "${shape.name} must not contain duplicate cells",
                shape.cells.size,
                shape.cells.toSet().size,
            )
            assertEquals(shape.cells.size, shape.cellCount)
            assertEquals(shape.cells.maxOf { it.row } + 1, shape.height)
            assertEquals(shape.cells.maxOf { it.col } + 1, shape.width)
        }
    }

    @Test
    fun allShapes_precomputedPlacementMasksMatchExactBoardCoordinates() {
        for (shape in BlockShape.entries) {
            val expectedAnchorRows = GameRules.BOARD_SIZE - shape.height + 1
            val expectedAnchorCols = GameRules.BOARD_SIZE - shape.width + 1
            val expectedMaskCount = expectedAnchorRows * expectedAnchorCols

            assertEquals(
                "${shape.name} placementMasks count mismatch",
                expectedMaskCount,
                shape.placementMasks.size,
            )

            for (anchorRow in 0..shape.maxAnchorRow) {
                for (anchorCol in 0..shape.maxAnchorCol) {
                    val mask = shape.placementMaskAt(anchorRow, anchorCol)
                    assertNotNull("${shape.name} expected valid mask at ($anchorRow, $anchorCol)", mask)
                    val nonNullMask = mask!!
                    assertEquals(
                        "${shape.name} bit count mismatch at ($anchorRow, $anchorCol)",
                        shape.cellCount,
                        nonNullMask.countOneBits(),
                    )

                    val expectedPositions = shape.cellsAt(anchorRow, anchorCol)
                    var rebuiltMask = 0L
                    for (pos in expectedPositions) {
                        assertTrue("${shape.name} cell $pos out of bounds", pos.isInBounds())
                        rebuiltMask = rebuiltMask or BoardBitmask.bitFor(pos.row, pos.col)
                    }
                    assertEquals(
                        "${shape.name} mask mismatch at ($anchorRow, $anchorCol)",
                        rebuiltMask,
                        nonNullMask,
                    )
                }
            }

            // Out-of-bounds anchor checks
            assertNull(shape.placementMaskAt(-1, 0))
            assertNull(shape.placementMaskAt(0, -1))
            assertNull(shape.placementMaskAt(shape.maxAnchorRow + 1, 0))
            assertNull(shape.placementMaskAt(0, shape.maxAnchorCol + 1))

            // Every shape fits on an empty board and none fit on a completely full board (-1L)
            assertTrue("${shape.name} must fit on empty board", shape.canFitOnMask(0L))
            assertFalse("${shape.name} must not fit on full board", shape.canFitOnMask(-1L))
        }
    }

    @Test
    fun blockPiece_validatesColorIndexRange() {
        for (colorIndex in 0 until GameRules.COLOR_COUNT) {
            val piece = BlockPiece(id = colorIndex.toLong() + 1L, shape = BlockShape.SINGLE_1X1, colorIndex = colorIndex)
            assertEquals(colorIndex, piece.colorIndex)
        }

        var threwNegative = false
        try {
            BlockPiece(id = 1L, shape = BlockShape.SINGLE_1X1, colorIndex = -1)
        } catch (_: IllegalArgumentException) {
            threwNegative = true
        }
        assertTrue(threwNegative)

        var threwTooHigh = false
        try {
            BlockPiece(id = 1L, shape = BlockShape.SINGLE_1X1, colorIndex = GameRules.COLOR_COUNT)
        } catch (_: IllegalArgumentException) {
            threwTooHigh = true
        }
        assertTrue(threwTooHigh)
    }
}
