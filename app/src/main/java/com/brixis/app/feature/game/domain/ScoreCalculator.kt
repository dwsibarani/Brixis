package com.brixis.app.feature.game.domain

/**
 * Immutable breakdown of score, combo, all-clear, and revive milestone updates for a single move.
 */
data class ScoreEvaluation(
    val placementPoints: Long,
    val baseLinePoints: Long,
    val comboBonusPoints: Long,
    val totalLinePoints: Long,
    val allClearBonusPoints: Long,
    val totalPointsGained: Long,
    val newScore: Long,
    val newComboStreak: Int,
    val newMovesSinceLastClear: Int,
    val newMaxCombo: Int,
    val isAllClear: Boolean,
    val newAllClearCount: Int,
    val newPaletteIndex: Int,
    val newReviveCharges: Int,
    val newNextReviveThreshold: Long,
    val revivesEarned: Int,
)

/**
 * Stateless, exact-integer (`Int`/`Long`) scoring and progression rules for Brixis.
 */
object ScoreCalculator {
    /**
     * Progressive triangular line clear score:
     * 1 line = 10, 2 lines = 30, 3 lines = 60, 4 lines = 100, etc.
     */
    fun baseLineClearPoints(linesCleared: Int): Long {
        require(linesCleared >= 0) { "linesCleared must be non-negative, was $linesCleared" }
        if (linesCleared == 0) return 0L
        val n = linesCleared.toLong()
        return 10L * n * (n + 1L) / 2L
    }

    /**
     * Evaluates all scoring, combo streak, all-clear, and revive charge updates for one placement.
     */
    fun evaluateMove(
        currentScore: Long,
        placedCellCount: Int,
        linesCleared: Int,
        isBoardEmptyAfterClear: Boolean,
        currentComboStreak: Int,
        currentMovesSinceLastClear: Int,
        currentMaxCombo: Int,
        currentAllClearCount: Int,
        currentPaletteIndex: Int,
        currentReviveCharges: Int,
        currentNextReviveThreshold: Long,
    ): ScoreEvaluation {
        require(currentScore >= 0L) { "currentScore must be non-negative, was $currentScore" }
        require(placedCellCount > 0) { "placedCellCount must be positive, was $placedCellCount" }
        require(linesCleared >= 0) { "linesCleared must be non-negative, was $linesCleared" }
        require(currentComboStreak >= 0) { "currentComboStreak must be non-negative, was $currentComboStreak" }
        require(currentMovesSinceLastClear >= 0) {
            "currentMovesSinceLastClear must be non-negative, was $currentMovesSinceLastClear"
        }
        require(currentMaxCombo >= 0) { "currentMaxCombo must be non-negative, was $currentMaxCombo" }
        require(currentAllClearCount >= 0) {
            "currentAllClearCount must be non-negative, was $currentAllClearCount"
        }
        require(currentPaletteIndex >= 0) {
            "currentPaletteIndex must be non-negative, was $currentPaletteIndex"
        }
        require(currentReviveCharges in 0..GameRules.MAX_REVIVE_CHARGES) {
            "currentReviveCharges must be in 0..${GameRules.MAX_REVIVE_CHARGES}, was $currentReviveCharges"
        }
        require(currentNextReviveThreshold >= GameRules.REVIVE_THRESHOLD_STEP) {
            "currentNextReviveThreshold must be >= ${GameRules.REVIVE_THRESHOLD_STEP}, was $currentNextReviveThreshold"
        }

        val placementPoints = placedCellCount.toLong()
        val baseLinePoints = baseLineClearPoints(linesCleared)

        val newComboStreak: Int
        val newMovesSinceLastClear: Int
        val totalLinePoints: Long
        val comboBonusPoints: Long

        if (linesCleared > 0) {
            newComboStreak = if (
                currentComboStreak > 0 &&
                currentMovesSinceLastClear < GameRules.COMBO_WINDOW_MOVES
            ) {
                currentComboStreak + 1
            } else {
                1
            }
            newMovesSinceLastClear = 0
            totalLinePoints = baseLinePoints * newComboStreak.toLong()
            comboBonusPoints = totalLinePoints - baseLinePoints
        } else {
            newMovesSinceLastClear = currentMovesSinceLastClear + 1
            newComboStreak = if (newMovesSinceLastClear >= GameRules.COMBO_WINDOW_MOVES) {
                0
            } else {
                currentComboStreak
            }
            totalLinePoints = 0L
            comboBonusPoints = 0L
        }

        val newMaxCombo = maxOf(currentMaxCombo, newComboStreak)

        val isAllClear = linesCleared > 0 && isBoardEmptyAfterClear
        val allClearBonusPoints = if (isAllClear) GameRules.ALL_CLEAR_BONUS else 0L
        val newAllClearCount = if (isAllClear) currentAllClearCount + 1 else currentAllClearCount
        val newPaletteIndex = if (isAllClear) currentPaletteIndex + 1 else currentPaletteIndex

        val totalPointsGained = placementPoints + totalLinePoints + allClearBonusPoints
        val newScore = currentScore + totalPointsGained

        var nextThreshold = currentNextReviveThreshold
        var reviveCharges = currentReviveCharges
        var revivesEarned = 0
        while (newScore >= nextThreshold) {
            nextThreshold += GameRules.REVIVE_THRESHOLD_STEP
            if (reviveCharges < GameRules.MAX_REVIVE_CHARGES) {
                reviveCharges += 1
                revivesEarned += 1
            }
        }

        return ScoreEvaluation(
            placementPoints = placementPoints,
            baseLinePoints = baseLinePoints,
            comboBonusPoints = comboBonusPoints,
            totalLinePoints = totalLinePoints,
            allClearBonusPoints = allClearBonusPoints,
            totalPointsGained = totalPointsGained,
            newScore = newScore,
            newComboStreak = newComboStreak,
            newMovesSinceLastClear = newMovesSinceLastClear,
            newMaxCombo = newMaxCombo,
            isAllClear = isAllClear,
            newAllClearCount = newAllClearCount,
            newPaletteIndex = newPaletteIndex,
            newReviveCharges = reviveCharges,
            newNextReviveThreshold = nextThreshold,
            revivesEarned = revivesEarned,
        )
    }
}
