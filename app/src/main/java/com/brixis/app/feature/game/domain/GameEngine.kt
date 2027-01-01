package com.brixis.app.feature.game.domain

/**
 * Pure Kotlin state-transition orchestrator for Brixis gameplay.
 *
 * Accepts an injectable [SmartBatchGenerator] so runs are 100% deterministic under a seeded `Random`.
 */
class GameEngine(
    private val batchGenerator: SmartBatchGenerator = SmartBatchGenerator(),
) {
    /**
     * Initializes a new session in [startMode] with a guaranteed solvable opening 3-piece wave.
     */
    fun newGame(
        startMode: StartMode = StartMode.CLEAN,
        initialPaletteIndex: Int = 0,
    ): GameState {
        require(initialPaletteIndex >= 0) {
            "initialPaletteIndex must be non-negative, was $initialPaletteIndex"
        }

        val initialBoard = when (startMode) {
            StartMode.CLEAN -> BoardGrid.Empty
            StartMode.SCATTERED -> batchGenerator.generateScatteredBoard()
        }
        val initialTray: List<BlockPiece?> = batchGenerator.generateBatch(
            board = initialBoard,
            startingPieceId = INITIAL_PIECE_ID,
        )
        val initialStatus = if (hasAnyValidPlacement(initialBoard, initialTray)) {
            GameStatus.PLAYING
        } else {
            GameStatus.GAME_OVER
        }

        return GameState(
            board = initialBoard,
            tray = initialTray,
            nextPieceId = INITIAL_PIECE_ID + GameRules.TRAY_SIZE.toLong(),
            startMode = startMode,
            paletteIndex = initialPaletteIndex,
            status = initialStatus,
        )
    }

    /**
     * Checks whether [shape] fits on [board] at `(anchorRow, anchorCol)` using sign-bit-safe bitmasks.
     */
    fun canPlace(
        board: BoardGrid,
        shape: BlockShape,
        anchorRow: Int,
        anchorCol: Int,
    ): Boolean {
        val placementMask = shape.placementMaskAt(anchorRow, anchorCol) ?: return false
        return (board.toBitmask() and placementMask) == 0L
    }

    /**
     * Checks whether [piece] fits on [board] at `(anchorRow, anchorCol)`.
     */
    fun canPlace(
        board: BoardGrid,
        piece: BlockPiece,
        anchorRow: Int,
        anchorCol: Int,
    ): Boolean = canPlace(board, piece.shape, anchorRow, anchorCol)

    /**
     * Simulates placing [piece] at `(anchorRow, anchorCol)` without mutating state,
     * returning target cell coordinates, rows/columns that will clear, and whether it triggers All-Clear.
     */
    fun previewPlacement(
        board: BoardGrid,
        piece: BlockPiece,
        anchorRow: Int,
        anchorCol: Int,
    ): PlacementPreview {
        if (!canPlace(board, piece, anchorRow, anchorCol)) {
            return PlacementPreview.Invalid
        }

        val placedPositions = piece.shape.cellsAt(anchorRow, anchorCol)
        val placedBoard = board.placeCells(placedPositions, piece.colorIndex)
        val clearResult = placedBoard.clearCompletedLines()
        val willAllClear = clearResult.hasClearedLines && clearResult.board.isEmpty()

        return PlacementPreview(
            valid = true,
            placedPositions = placedPositions,
            clearedRows = clearResult.clearedRows,
            clearedCols = clearResult.clearedCols,
            willAllClear = willAllClear,
        )
    }

    /**
     * Returns true if at least one non-null piece in [tray] can be placed anywhere on [board].
     */
    fun hasAnyValidPlacement(
        board: BoardGrid,
        tray: List<BlockPiece?>,
    ): Boolean {
        val boardMask = board.toBitmask()
        for (piece in tray) {
            if (piece != null && piece.shape.canFitOnMask(boardMask)) {
                return true
            }
        }
        return false
    }

    /**
     * Attempts to place the piece at [slotIndex] anchored at `(anchorRow, anchorCol)`.
     *
     * Returns [state] unchanged if the game is not [GameStatus.PLAYING], [slotIndex] is out of bounds
     * or empty, or the placement is invalid.
     */
    fun placePiece(
        state: GameState,
        slotIndex: Int,
        anchorRow: Int,
        anchorCol: Int,
    ): GameState {
        if (state.status != GameStatus.PLAYING) return state
        if (slotIndex !in state.tray.indices) return state
        val piece = state.tray[slotIndex] ?: return state
        if (!canPlace(state.board, piece, anchorRow, anchorCol)) return state

        val placedPositions = piece.shape.cellsAt(anchorRow, anchorCol)
        val boardAfterPlacement = state.board.placeCells(placedPositions, piece.colorIndex)
        val clearResult = boardAfterPlacement.clearCompletedLines()
        val newBoard = clearResult.board
        val clearedCells = collectClearedCells(clearResult.clearedRows, clearResult.clearedCols)

        val scoreEval = ScoreCalculator.evaluateMove(
            currentScore = state.score,
            placedCellCount = piece.shape.cellCount,
            linesCleared = clearResult.totalLinesCleared,
            isBoardEmptyAfterClear = newBoard.isEmpty(),
            currentComboStreak = state.comboStreak,
            currentMovesSinceLastClear = state.movesSinceLastClear,
            currentMaxCombo = state.maxCombo,
            currentAllClearCount = state.allClearCount,
            currentPaletteIndex = state.paletteIndex,
            currentReviveCharges = state.reviveCharges,
            currentNextReviveThreshold = state.nextReviveThreshold,
        )

        val trayAfterRemoval = state.tray.mapIndexed { index, item ->
            if (index == slotIndex) null else item
        }
        val waveRefreshed = trayAfterRemoval.all { it == null }
        val newTray: List<BlockPiece?>
        val newNextPieceId: Long

        if (waveRefreshed) {
            newTray = batchGenerator.generateBatch(
                board = newBoard,
                startingPieceId = state.nextPieceId,
            )
            newNextPieceId = state.nextPieceId + GameRules.TRAY_SIZE.toLong()
        } else {
            newTray = trayAfterRemoval
            newNextPieceId = state.nextPieceId
        }

        val nextStatus = when {
            hasAnyValidPlacement(newBoard, newTray) -> GameStatus.PLAYING
            scoreEval.newReviveCharges > 0 -> GameStatus.AWAITING_REVIVE
            else -> GameStatus.GAME_OVER
        }

        val outcome = MoveOutcome(
            placedPiece = piece,
            anchorRow = anchorRow,
            anchorCol = anchorCol,
            placedPositions = placedPositions,
            clearedRows = clearResult.clearedRows,
            clearedCols = clearResult.clearedCols,
            clearedCells = clearedCells,
            placementPoints = scoreEval.placementPoints,
            baseLinePoints = scoreEval.baseLinePoints,
            comboBonus = scoreEval.comboBonusPoints,
            allClearBonus = scoreEval.allClearBonusPoints,
            totalPointsGained = scoreEval.totalPointsGained,
            comboStreak = scoreEval.newComboStreak,
            isAllClear = scoreEval.isAllClear,
            revivesEarned = scoreEval.revivesEarned,
            waveRefreshed = waveRefreshed,
        )

        return state.copy(
            board = newBoard,
            tray = newTray,
            nextPieceId = newNextPieceId,
            score = scoreEval.newScore,
            comboStreak = scoreEval.newComboStreak,
            movesSinceLastClear = scoreEval.newMovesSinceLastClear,
            maxCombo = scoreEval.newMaxCombo,
            totalLinesCleared = state.totalLinesCleared + clearResult.totalLinesCleared,
            allClearCount = scoreEval.newAllClearCount,
            paletteIndex = scoreEval.newPaletteIndex,
            reviveCharges = scoreEval.newReviveCharges,
            nextReviveThreshold = scoreEval.newNextReviveThreshold,
            status = nextStatus,
            lastMoveOutcome = outcome,
        )
    }

    /**
     * Spends 1 revive charge to clear the center 4x4 zone (`row 2..5`, `col 2..5`), reset combo
     * streak state, deal a fresh solvable 3-piece wave, and resume [GameStatus.PLAYING].
     *
     * Returns [state] unchanged unless [GameState.status] is [GameStatus.AWAITING_REVIVE] and
     * [GameState.reviveCharges] is greater than 0.
     */
    fun revive(state: GameState): GameState {
        if (state.status != GameStatus.AWAITING_REVIVE || state.reviveCharges <= 0) {
            return state
        }

        val revivedBoard = state.board.clearCenter4x4()
        val freshTray: List<BlockPiece?> = batchGenerator.generateBatch(
            board = revivedBoard,
            startingPieceId = state.nextPieceId,
        )

        return state.copy(
            board = revivedBoard,
            tray = freshTray,
            nextPieceId = state.nextPieceId + GameRules.TRAY_SIZE.toLong(),
            comboStreak = 0,
            movesSinceLastClear = 0,
            reviveCharges = state.reviveCharges - 1,
            revivesUsed = state.revivesUsed + 1,
            status = GameStatus.PLAYING,
            lastMoveOutcome = null,
        )
    }

    /**
     * Transitions the current run to [GameStatus.GAME_OVER] while preserving all session telemetry.
     */
    fun endRun(state: GameState): GameState {
        if (state.status == GameStatus.GAME_OVER) return state
        return state.copy(status = GameStatus.GAME_OVER)
    }

    private fun collectClearedCells(
        clearedRows: List<Int>,
        clearedCols: List<Int>,
    ): List<GridPos> {
        if (clearedRows.isEmpty() && clearedCols.isEmpty()) return emptyList()

        val rowFlags = BooleanArray(GameRules.BOARD_SIZE)
        for (row in clearedRows) rowFlags[row] = true
        val colFlags = BooleanArray(GameRules.BOARD_SIZE)
        for (col in clearedCols) colFlags[col] = true

        val cells = mutableListOf<GridPos>()
        for (row in 0 until GameRules.BOARD_SIZE) {
            for (col in 0 until GameRules.BOARD_SIZE) {
                if (rowFlags[row] || colFlags[col]) {
                    cells.add(GridPos(row, col))
                }
            }
        }
        return cells
    }

    companion object {
        const val INITIAL_PIECE_ID: Long = 1L
    }
}
