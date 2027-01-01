package com.brixis.app.feature.game.domain

/**
 * Lifecycle state of a single Brixis run.
 */
enum class GameStatus {
    PLAYING,
    AWAITING_REVIVE,
    GAME_OVER,
}

/**
 * Non-mutating preview of placing a piece at an anchor, ready for Canvas ghost snap
 * and line-clear highlight rendering.
 */
data class PlacementPreview(
    val valid: Boolean,
    val placedPositions: List<GridPos>,
    val clearedRows: List<Int>,
    val clearedCols: List<Int>,
    val willAllClear: Boolean,
) {
    val totalLinesCleared: Int
        get() = clearedRows.size + clearedCols.size

    companion object {
        val Invalid: PlacementPreview = PlacementPreview(
            valid = false,
            placedPositions = emptyList(),
            clearedRows = emptyList(),
            clearedCols = emptyList(),
            willAllClear = false,
        )
    }
}

/**
 * Detailed immutable record of the most recent valid placement for HUD popups,
 * audio/haptic cues, and cell-shatter animations.
 */
data class MoveOutcome(
    val placedPiece: BlockPiece,
    val anchorRow: Int,
    val anchorCol: Int,
    val placedPositions: List<GridPos>,
    val clearedRows: List<Int>,
    val clearedCols: List<Int>,
    val clearedCells: List<GridPos>,
    val placementPoints: Long,
    val baseLinePoints: Long,
    val comboBonus: Long,
    val allClearBonus: Long,
    val totalPointsGained: Long,
    val comboStreak: Int,
    val isAllClear: Boolean,
    val revivesEarned: Int,
    val waveRefreshed: Boolean,
) {
    val totalLinesCleared: Int
        get() = clearedRows.size + clearedCols.size

    val reviveEarned: Boolean
        get() = revivesEarned > 0
}

/**
 * Complete immutable snapshot of an active or finished Brixis run.
 *
 * Carries all board, tray, scoring, revive, palette, and session telemetry fields
 * needed by UI rendering, DataStore auto-save snapshots, and Room match history records.
 */
data class GameState(
    val board: BoardGrid = BoardGrid.Empty,
    val tray: List<BlockPiece?> = List(GameRules.TRAY_SIZE) { null },
    val nextPieceId: Long = 1L,
    val score: Long = 0L,
    val startMode: StartMode = StartMode.CLEAN,
    val comboStreak: Int = 0,
    val movesSinceLastClear: Int = 0,
    val maxCombo: Int = 0,
    val totalLinesCleared: Int = 0,
    val allClearCount: Int = 0,
    val paletteIndex: Int = 0,
    val reviveCharges: Int = 0,
    val nextReviveThreshold: Long = GameRules.REVIVE_THRESHOLD_STEP,
    val revivesUsed: Int = 0,
    val status: GameStatus = GameStatus.PLAYING,
    val lastMoveOutcome: MoveOutcome? = null,
) {
    init {
        require(tray.size == GameRules.TRAY_SIZE) {
            "Tray must have exactly ${GameRules.TRAY_SIZE} slots, was ${tray.size}"
        }
        require(nextPieceId >= 1L) { "nextPieceId must be >= 1, was $nextPieceId" }
        require(score >= 0L) { "score must be non-negative, was $score" }
        require(comboStreak >= 0) { "comboStreak must be non-negative, was $comboStreak" }
        require(movesSinceLastClear >= 0) {
            "movesSinceLastClear must be non-negative, was $movesSinceLastClear"
        }
        require(maxCombo >= 0) { "maxCombo must be non-negative, was $maxCombo" }
        require(totalLinesCleared >= 0) {
            "totalLinesCleared must be non-negative, was $totalLinesCleared"
        }
        require(allClearCount >= 0) { "allClearCount must be non-negative, was $allClearCount" }
        require(paletteIndex >= 0) { "paletteIndex must be non-negative, was $paletteIndex" }
        require(reviveCharges in 0..GameRules.MAX_REVIVE_CHARGES) {
            "reviveCharges must be in 0..${GameRules.MAX_REVIVE_CHARGES}, was $reviveCharges"
        }
        require(nextReviveThreshold >= GameRules.REVIVE_THRESHOLD_STEP) {
            "nextReviveThreshold must be >= ${GameRules.REVIVE_THRESHOLD_STEP}, was $nextReviveThreshold"
        }
        require(revivesUsed >= 0) { "revivesUsed must be non-negative, was $revivesUsed" }
    }
}
