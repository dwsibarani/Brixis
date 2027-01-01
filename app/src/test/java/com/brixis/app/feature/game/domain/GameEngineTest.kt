package com.brixis.app.feature.game.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private fun createEngine(seed: Long = 100L): GameEngine =
        GameEngine(SmartBatchGenerator(Random(seed)))

    @Test
    fun newGame_cleanMode_initializesEmptyBoardAndSolvableTray() {
        val engine = createEngine(101L)
        val state = engine.newGame(startMode = StartMode.CLEAN, initialPaletteIndex = 2)

        assertEquals(StartMode.CLEAN, state.startMode)
        assertTrue(state.board.isEmpty())
        assertEquals(0, state.board.occupiedCount())
        assertEquals(GameRules.TRAY_SIZE, state.tray.size)
        assertTrue(state.tray.all { it != null })
        assertEquals(listOf(1L, 2L, 3L), state.tray.map { it!!.id })
        assertEquals(4L, state.nextPieceId)
        assertEquals(0L, state.score)
        assertEquals(2, state.paletteIndex)
        assertEquals(0, state.reviveCharges)
        assertEquals(GameRules.REVIVE_THRESHOLD_STEP, state.nextReviveThreshold)
        assertEquals(GameStatus.PLAYING, state.status)
        assertNull(state.lastMoveOutcome)
        assertTrue(engine.hasAnyValidPlacement(state.board, state.tray))
    }

    @Test
    fun newGame_scatteredMode_initializesValidScatteredBoardAndSolvableTray() {
        val engine = createEngine(202L)
        val state = engine.newGame(startMode = StartMode.SCATTERED)

        assertEquals(StartMode.SCATTERED, state.startMode)
        assertTrue(state.board.occupiedCount() in GameRules.SCATTERED_MIN_CELLS..GameRules.SCATTERED_MAX_CELLS)
        assertTrue(state.board.fullRows().isEmpty())
        assertTrue(state.board.fullCols().isEmpty())
        assertEquals(GameRules.TRAY_SIZE, state.tray.size)
        assertTrue(state.tray.all { it != null })
        assertEquals(4L, state.nextPieceId)
        assertEquals(GameStatus.PLAYING, state.status)
        assertTrue(engine.hasAnyValidPlacement(state.board, state.tray))
    }

    @Test
    fun canPlace_andPreviewPlacement_validateBoundsOverlapLineClearsAndAllClear() {
        val engine = createEngine(303L)
        val single = BlockPiece(id = 1L, shape = BlockShape.SINGLE_1X1, colorIndex = 0)
        val square2x2 = BlockPiece(id = 2L, shape = BlockShape.SQUARE_2X2, colorIndex = 1)

        // Row 4 filled except (4, 7) -> placing SINGLE_1X1 at (4, 7) triggers All-Clear
        val row4AlmostFull = BoardGrid.fromOccupied(
            (0..6).associate { col -> GridPos(4, col) to 3 },
        )

        assertTrue(engine.canPlace(row4AlmostFull, single, 4, 7))
        assertFalse(engine.canPlace(row4AlmostFull, single, 4, 0)) // overlap
        assertFalse(engine.canPlace(row4AlmostFull, single, 8, 0)) // out of bounds
        assertFalse(engine.canPlace(row4AlmostFull, square2x2, 7, 7)) // out of bounds

        val invalidPreview = engine.previewPlacement(row4AlmostFull, single, 4, 0)
        assertFalse(invalidPreview.valid)
        assertEquals(PlacementPreview.Invalid, invalidPreview)

        val allClearPreview = engine.previewPlacement(row4AlmostFull, single, 4, 7)
        assertTrue(allClearPreview.valid)
        assertEquals(listOf(GridPos(4, 7)), allClearPreview.placedPositions)
        assertEquals(listOf(4), allClearPreview.clearedRows)
        assertTrue(allClearPreview.clearedCols.isEmpty())
        assertTrue(allClearPreview.willAllClear)

        // Add survivor cell + col 7 almost full -> intersecting row 4 + col 7 clear, NOT all-clear
        val intersectingCells = mutableMapOf<GridPos, Int>()
        for (col in 0..6) intersectingCells[GridPos(4, col)] = 3
        for (row in 0 until GameRules.BOARD_SIZE) {
            if (row != 4) intersectingCells[GridPos(row, 7)] = 4
        }
        intersectingCells[GridPos(0, 0)] = 5
        val intersectingBoard = BoardGrid.fromOccupied(intersectingCells)

        val multiClearPreview = engine.previewPlacement(intersectingBoard, single, 4, 7)
        assertTrue(multiClearPreview.valid)
        assertEquals(listOf(4), multiClearPreview.clearedRows)
        assertEquals(listOf(7), multiClearPreview.clearedCols)
        assertEquals(2, multiClearPreview.totalLinesCleared)
        assertFalse(multiClearPreview.willAllClear)
    }

    @Test
    fun placePiece_guardsReturnSameStateForInvalidInputsAndNonPlayingStatuses() {
        val engine = createEngine(404L)
        val p0 = BlockPiece(id = 1L, shape = BlockShape.SQUARE_2X2, colorIndex = 0)
        val p2 = BlockPiece(id = 3L, shape = BlockShape.SINGLE_1X1, colorIndex = 2)
        val baseBoard = BoardGrid.fromOccupied(mapOf(GridPos(0, 0) to 1))

        val playingState = GameState(
            board = baseBoard,
            tray = listOf(p0, null, p2),
            nextPieceId = 4L,
            status = GameStatus.PLAYING,
        )

        // Out-of-bounds slotIndex
        assertSame(playingState, engine.placePiece(playingState, slotIndex = -1, anchorRow = 2, anchorCol = 2))
        assertSame(playingState, engine.placePiece(playingState, slotIndex = 3, anchorRow = 2, anchorCol = 2))
        // Empty (null) slot
        assertSame(playingState, engine.placePiece(playingState, slotIndex = 1, anchorRow = 2, anchorCol = 2))
        // Overlapping existing cell at (0,0)
        assertSame(playingState, engine.placePiece(playingState, slotIndex = 0, anchorRow = 0, anchorCol = 0))
        // Out-of-bounds board anchor
        assertSame(playingState, engine.placePiece(playingState, slotIndex = 0, anchorRow = 7, anchorCol = 7))

        // Non-PLAYING statuses must no-op even for otherwise valid placements
        val awaitingState = playingState.copy(status = GameStatus.AWAITING_REVIVE, reviveCharges = 1)
        assertSame(awaitingState, engine.placePiece(awaitingState, slotIndex = 2, anchorRow = 5, anchorCol = 5))

        val gameOverState = playingState.copy(status = GameStatus.GAME_OVER)
        assertSame(gameOverState, engine.placePiece(gameOverState, slotIndex = 2, anchorRow = 5, anchorCol = 5))
    }

    @Test
    fun placePiece_nullsPlacedSlotWithoutShiftingOthers_andRefreshesWaveAfterThirdPiece() {
        val engine = createEngine(505L)
        val p0 = BlockPiece(id = 1L, shape = BlockShape.SINGLE_1X1, colorIndex = 0)
        val p1 = BlockPiece(id = 2L, shape = BlockShape.LINE_1X2, colorIndex = 1)
        val p2 = BlockPiece(id = 3L, shape = BlockShape.SINGLE_1X1, colorIndex = 2)

        val initial = GameState(
            board = BoardGrid.Empty,
            tray = listOf(p0, p1, p2),
            nextPieceId = 4L,
            status = GameStatus.PLAYING,
        )

        // Place middle slot (index 1) first -> slots 0 and 2 keep their exact indices
        val afterFirst = engine.placePiece(initial, slotIndex = 1, anchorRow = 0, anchorCol = 0)
        assertEquals(listOf(p0, null, p2), afterFirst.tray)
        assertEquals(4L, afterFirst.nextPieceId)
        assertFalse(afterFirst.lastMoveOutcome!!.waveRefreshed)

        // Place slot 0 -> only slot 2 remains
        val afterSecond = engine.placePiece(afterFirst, slotIndex = 0, anchorRow = 2, anchorCol = 2)
        assertEquals(listOf(null, null, p2), afterSecond.tray)
        assertEquals(4L, afterSecond.nextPieceId)
        assertFalse(afterSecond.lastMoveOutcome!!.waveRefreshed)

        // Place final slot 2 -> wave refreshes with 3 new solvable pieces (IDs 4, 5, 6)
        val afterThird = engine.placePiece(afterSecond, slotIndex = 2, anchorRow = 4, anchorCol = 4)
        assertTrue(afterThird.lastMoveOutcome!!.waveRefreshed)
        assertTrue(afterThird.tray.all { it != null })
        assertEquals(listOf(4L, 5L, 6L), afterThird.tray.map { it!!.id })
        assertEquals(7L, afterThird.nextPieceId)
        assertEquals(GameStatus.PLAYING, afterThird.status)
        assertTrue(
            BatchSolvabilityChecker.isBatchSolvable(
                afterThird.board,
                afterThird.tray.map { it!!.shape },
            ),
        )
    }

    @Test
    fun placePiece_simultaneousLineClearComboAllClearAndReviveMilestone_updatesAllTelemetry() {
        val engine = createEngine(606L)
        // Row 3 and Col 3 filled except their intersection (3, 3).
        // Placing SINGLE_1X1 at (3, 3) clears row 3 + col 3 simultaneously and empties the entire board!
        val occupied = mutableMapOf<GridPos, Int>()
        for (col in 0 until GameRules.BOARD_SIZE) {
            if (col != 3) occupied[GridPos(3, col)] = 2
        }
        for (row in 0 until GameRules.BOARD_SIZE) {
            if (row != 3) occupied[GridPos(row, 3)] = 4
        }

        val piece = BlockPiece(id = 1L, shape = BlockShape.SINGLE_1X1, colorIndex = 6)
        val spare = BlockPiece(id = 2L, shape = BlockShape.SINGLE_1X1, colorIndex = 1)
        val state = GameState(
            board = BoardGrid.fromOccupied(occupied),
            tray = listOf(piece, spare, null),
            nextPieceId = 4L,
            score = 1_400L,
            comboStreak = 1,
            movesSinceLastClear = 1,
            maxCombo = 1,
            totalLinesCleared = 3,
            allClearCount = 0,
            paletteIndex = 1,
            reviveCharges = 0,
            nextReviveThreshold = 1_500L,
            status = GameStatus.PLAYING,
        )

        val next = engine.placePiece(state, slotIndex = 0, anchorRow = 3, anchorCol = 3)

        // Points: 1 placement + 30*2 (2 lines at combo 2 = 60, comboBonus 30) + 300 all-clear = 361
        // New score: 1400 + 361 = 1761 -> crosses 1500 milestone (+1 revive charge, next threshold 3000)
        assertTrue(next.board.isEmpty())
        assertEquals(1_761L, next.score)
        assertEquals(2, next.comboStreak)
        assertEquals(0, next.movesSinceLastClear)
        assertEquals(2, next.maxCombo)
        assertEquals(5, next.totalLinesCleared)
        assertEquals(1, next.allClearCount)
        assertEquals(2, next.paletteIndex)
        assertEquals(1, next.reviveCharges)
        assertEquals(3_000L, next.nextReviveThreshold)
        assertEquals(GameStatus.PLAYING, next.status)

        val outcome = next.lastMoveOutcome
        assertNotNull(outcome)
        outcome!!
        assertEquals(piece, outcome.placedPiece)
        assertEquals(3, outcome.anchorRow)
        assertEquals(3, outcome.anchorCol)
        assertEquals(listOf(GridPos(3, 3)), outcome.placedPositions)
        assertEquals(listOf(3), outcome.clearedRows)
        assertEquals(listOf(3), outcome.clearedCols)
        // 8 cells in row 3 + 8 cells in col 3 - 1 shared intersection = 15 unique cleared cells
        assertEquals(15, outcome.clearedCells.size)
        assertEquals(15, outcome.clearedCells.toSet().size)
        assertEquals(1L, outcome.placementPoints)
        assertEquals(30L, outcome.baseLinePoints)
        assertEquals(30L, outcome.comboBonus)
        assertEquals(300L, outcome.allClearBonus)
        assertEquals(361L, outcome.totalPointsGained)
        assertEquals(2, outcome.comboStreak)
        assertTrue(outcome.isAllClear)
        assertEquals(1, outcome.revivesEarned)
        assertTrue(outcome.reviveEarned)
        assertFalse(outcome.waveRefreshed)
    }

    @Test
    fun stuckTransition_entersAwaitingReviveWhenChargesPositive_andGameOverWhenZero() {
        val engine = createEngine(707L)
        // Checkerboard occupancy: no 3x3 square can fit anywhere, while (0, 1) is empty for SINGLE_1X1.
        val occupied = mutableMapOf<GridPos, Int>()
        for (row in 0 until GameRules.BOARD_SIZE) {
            for (col in 0 until GameRules.BOARD_SIZE) {
                if ((row + col) % 2 == 0) {
                    occupied[GridPos(row, col)] = 1
                }
            }
        }
        val board = BoardGrid.fromOccupied(occupied)
        val single = BlockPiece(id = 1L, shape = BlockShape.SINGLE_1X1, colorIndex = 0)
        val bigSquare = BlockPiece(id = 2L, shape = BlockShape.SQUARE_3X3, colorIndex = 3)

        val stateWithCharge = GameState(
            board = board,
            tray = listOf(single, bigSquare, null),
            nextPieceId = 4L,
            reviveCharges = 1,
            status = GameStatus.PLAYING,
        )
        val stuckWithCharge = engine.placePiece(stateWithCharge, slotIndex = 0, anchorRow = 0, anchorCol = 1)
        assertEquals(GameStatus.AWAITING_REVIVE, stuckWithCharge.status)
        assertFalse(engine.hasAnyValidPlacement(stuckWithCharge.board, stuckWithCharge.tray))

        val stateWithoutCharge = stateWithCharge.copy(reviveCharges = 0)
        val stuckWithoutCharge = engine.placePiece(stateWithoutCharge, slotIndex = 0, anchorRow = 0, anchorCol = 1)
        assertEquals(GameStatus.GAME_OVER, stuckWithoutCharge.status)
        assertFalse(engine.hasAnyValidPlacement(stuckWithoutCharge.board, stuckWithoutCharge.tray))
    }

    @Test
    fun revive_guardsNoOpWhenInvalid_andResumesProperlyWhenValid() {
        val engine = createEngine(808L)
        val fullBoard = BoardGrid(List(GameRules.TOTAL_CELLS) { idx -> idx % GameRules.COLOR_COUNT })
        val dummyOutcome = MoveOutcome(
            placedPiece = BlockPiece(1L, BlockShape.SINGLE_1X1, 0),
            anchorRow = 0,
            anchorCol = 0,
            placedPositions = listOf(GridPos(0, 0)),
            clearedRows = emptyList(),
            clearedCols = emptyList(),
            clearedCells = emptyList(),
            placementPoints = 1L,
            baseLinePoints = 0L,
            comboBonus = 0L,
            allClearBonus = 0L,
            totalPointsGained = 1L,
            comboStreak = 4,
            isAllClear = false,
            revivesEarned = 0,
            waveRefreshed = false,
        )

        // Guard: PLAYING with charges -> no-op
        val playing = GameState(board = fullBoard, reviveCharges = 2, status = GameStatus.PLAYING)
        assertSame(playing, engine.revive(playing))

        // Guard: GAME_OVER with charges -> no-op
        val gameOver = playing.copy(status = GameStatus.GAME_OVER)
        assertSame(gameOver, engine.revive(gameOver))

        // Guard: AWAITING_REVIVE with 0 charges -> no-op
        val awaitingZero = playing.copy(status = GameStatus.AWAITING_REVIVE, reviveCharges = 0)
        assertSame(awaitingZero, engine.revive(awaitingZero))

        // Valid revive from AWAITING_REVIVE with 2 charges
        val awaitingValid = GameState(
            board = fullBoard,
            tray = listOf(BlockPiece(9L, BlockShape.SQUARE_3X3, 1), null, null),
            nextPieceId = 10L,
            score = 3_400L,
            startMode = StartMode.SCATTERED,
            comboStreak = 4,
            movesSinceLastClear = 2,
            maxCombo = 4,
            totalLinesCleared = 12,
            allClearCount = 1,
            paletteIndex = 1,
            reviveCharges = 2,
            nextReviveThreshold = 4_500L,
            revivesUsed = 1,
            status = GameStatus.AWAITING_REVIVE,
            lastMoveOutcome = dummyOutcome,
        )

        val revived = engine.revive(awaitingValid)

        assertEquals(GameStatus.PLAYING, revived.status)
        assertEquals(1, revived.reviveCharges)
        assertEquals(2, revived.revivesUsed)
        assertEquals(0, revived.comboStreak)
        assertEquals(0, revived.movesSinceLastClear)
        assertEquals(4, revived.maxCombo)
        assertEquals(3_400L, revived.score)
        assertNull(revived.lastMoveOutcome)

        // Center 4x4 (2..5, 2..5) cleared while outer border preserved
        assertEquals(48, revived.board.occupiedCount())
        for (row in 0 until GameRules.BOARD_SIZE) {
            for (col in 0 until GameRules.BOARD_SIZE) {
                if (row in 2..5 && col in 2..5) {
                    assertTrue(revived.board.isCellEmpty(row, col))
                } else {
                    assertEquals(
                        BoardGrid.indexOf(row, col) % GameRules.COLOR_COUNT,
                        revived.board[row, col],
                    )
                }
            }
        }

        // Fresh 3-piece solvable tray dealt with sequential IDs 10..12
        assertEquals(GameRules.TRAY_SIZE, revived.tray.size)
        assertTrue(revived.tray.all { it != null })
        assertEquals(listOf(10L, 11L, 12L), revived.tray.map { it!!.id })
        assertEquals(13L, revived.nextPieceId)
        assertTrue(engine.hasAnyValidPlacement(revived.board, revived.tray))
        assertTrue(
            BatchSolvabilityChecker.isBatchSolvable(
                revived.board,
                revived.tray.map { it!!.shape },
            ),
        )
    }

    @Test
    fun endRun_transitionsToGameOverFromPlayingAndAwaitingRevive_preservingAllTelemetry() {
        val engine = createEngine(909L)
        val sampleBoard = BoardGrid.fromOccupied(mapOf(GridPos(1, 2) to 3, GridPos(6, 5) to 4))
        val activeState = GameState(
            board = sampleBoard,
            tray = listOf(BlockPiece(1L, BlockShape.SINGLE_1X1, 0), null, null),
            nextPieceId = 4L,
            score = 2_750L,
            startMode = StartMode.SCATTERED,
            comboStreak = 3,
            movesSinceLastClear = 1,
            maxCombo = 5,
            totalLinesCleared = 19,
            allClearCount = 2,
            paletteIndex = 2,
            reviveCharges = 1,
            nextReviveThreshold = 3_000L,
            revivesUsed = 1,
            status = GameStatus.PLAYING,
        )

        val endedFromPlaying = engine.endRun(activeState)
        assertEquals(GameStatus.GAME_OVER, endedFromPlaying.status)
        assertEquals(activeState.copy(status = GameStatus.GAME_OVER), endedFromPlaying)

        val awaitingState = activeState.copy(status = GameStatus.AWAITING_REVIVE)
        val endedFromAwaiting = engine.endRun(awaitingState)
        assertEquals(GameStatus.GAME_OVER, endedFromAwaiting.status)
        assertEquals(awaitingState.copy(status = GameStatus.GAME_OVER), endedFromAwaiting)

        // Idempotent when already GAME_OVER
        assertSame(endedFromAwaiting, engine.endRun(endedFromAwaiting))
    }
}
