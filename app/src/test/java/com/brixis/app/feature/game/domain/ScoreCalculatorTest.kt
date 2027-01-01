package com.brixis.app.feature.game.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoreCalculatorTest {

    @Test
    fun placementPoints_withZeroLinesCleared_awardsOnePointPerCell() {
        for (cellCount in listOf(1, 3, 4, 6, 9)) {
            val eval = ScoreCalculator.evaluateMove(
                currentScore = 100L,
                placedCellCount = cellCount,
                linesCleared = 0,
                isBoardEmptyAfterClear = false,
                currentComboStreak = 0,
                currentMovesSinceLastClear = 0,
                currentMaxCombo = 0,
                currentAllClearCount = 0,
                currentPaletteIndex = 0,
                currentReviveCharges = 0,
                currentNextReviveThreshold = GameRules.REVIVE_THRESHOLD_STEP,
            )

            assertEquals(cellCount.toLong(), eval.placementPoints)
            assertEquals(0L, eval.baseLinePoints)
            assertEquals(0L, eval.comboBonusPoints)
            assertEquals(0L, eval.totalLinePoints)
            assertEquals(0L, eval.allClearBonusPoints)
            assertEquals(cellCount.toLong(), eval.totalPointsGained)
            assertEquals(100L + cellCount.toLong(), eval.newScore)
            assertFalse(eval.isAllClear)
            assertEquals(0, eval.revivesEarned)
        }
    }

    @Test
    fun baseLineClearPoints_matchesProgressiveTriangularSequence() {
        assertEquals(0L, ScoreCalculator.baseLineClearPoints(0))
        assertEquals(10L, ScoreCalculator.baseLineClearPoints(1))
        assertEquals(30L, ScoreCalculator.baseLineClearPoints(2))
        assertEquals(60L, ScoreCalculator.baseLineClearPoints(3))
        assertEquals(100L, ScoreCalculator.baseLineClearPoints(4))
        assertEquals(150L, ScoreCalculator.baseLineClearPoints(5))
        assertEquals(210L, ScoreCalculator.baseLineClearPoints(6))
    }

    @Test
    fun comboWindow_firstClearStartsAtOneWithZeroBonus() {
        val eval = ScoreCalculator.evaluateMove(
            currentScore = 0L,
            placedCellCount = 4,
            linesCleared = 1,
            isBoardEmptyAfterClear = false,
            currentComboStreak = 0,
            currentMovesSinceLastClear = 0,
            currentMaxCombo = 0,
            currentAllClearCount = 0,
            currentPaletteIndex = 0,
            currentReviveCharges = 0,
            currentNextReviveThreshold = GameRules.REVIVE_THRESHOLD_STEP,
        )

        assertEquals(1, eval.newComboStreak)
        assertEquals(0, eval.newMovesSinceLastClear)
        assertEquals(1, eval.newMaxCombo)
        assertEquals(10L, eval.baseLinePoints)
        assertEquals(0L, eval.comboBonusPoints)
        assertEquals(10L, eval.totalLinePoints)
        assertEquals(14L, eval.totalPointsGained)
    }

    @Test
    fun comboWindow_clearsWithinThreePlacements_incrementStreakWithExactLinearMultiplier() {
        // Move 1: Clear 1 line -> combo = 1 (1x = 10)
        val m1 = ScoreCalculator.evaluateMove(
            currentScore = 0L,
            placedCellCount = 3,
            linesCleared = 1,
            isBoardEmptyAfterClear = false,
            currentComboStreak = 0,
            currentMovesSinceLastClear = 0,
            currentMaxCombo = 0,
            currentAllClearCount = 0,
            currentPaletteIndex = 0,
            currentReviveCharges = 0,
            currentNextReviveThreshold = GameRules.REVIVE_THRESHOLD_STEP,
        )
        assertEquals(1, m1.newComboStreak)
        assertEquals(0, m1.newMovesSinceLastClear)
        assertEquals(10L, m1.totalLinePoints)
        assertEquals(0L, m1.comboBonusPoints)

        // Move 2: 1 placement without clear -> movesSince = 1, combo preserved at 1
        val m2 = ScoreCalculator.evaluateMove(
            currentScore = m1.newScore,
            placedCellCount = 2,
            linesCleared = 0,
            isBoardEmptyAfterClear = false,
            currentComboStreak = m1.newComboStreak,
            currentMovesSinceLastClear = m1.newMovesSinceLastClear,
            currentMaxCombo = m1.newMaxCombo,
            currentAllClearCount = m1.newAllClearCount,
            currentPaletteIndex = m1.newPaletteIndex,
            currentReviveCharges = m1.newReviveCharges,
            currentNextReviveThreshold = m1.newNextReviveThreshold,
        )
        assertEquals(1, m2.newComboStreak)
        assertEquals(1, m2.newMovesSinceLastClear)

        // Move 3: Clear 2 lines (after 1 non-clear) -> combo = 2 (2x: base 30, total 60, bonus 30)
        val m3 = ScoreCalculator.evaluateMove(
            currentScore = m2.newScore,
            placedCellCount = 4,
            linesCleared = 2,
            isBoardEmptyAfterClear = false,
            currentComboStreak = m2.newComboStreak,
            currentMovesSinceLastClear = m2.newMovesSinceLastClear,
            currentMaxCombo = m2.newMaxCombo,
            currentAllClearCount = m2.newAllClearCount,
            currentPaletteIndex = m2.newPaletteIndex,
            currentReviveCharges = m2.newReviveCharges,
            currentNextReviveThreshold = m2.newNextReviveThreshold,
        )
        assertEquals(2, m3.newComboStreak)
        assertEquals(0, m3.newMovesSinceLastClear)
        assertEquals(2, m3.newMaxCombo)
        assertEquals(30L, m3.baseLinePoints)
        assertEquals(60L, m3.totalLinePoints)
        assertEquals(30L, m3.comboBonusPoints)
        assertEquals(64L, m3.totalPointsGained)

        // Move 4 & 5: 2 consecutive placements without clear -> movesSince = 2, combo preserved at 2
        val m4 = ScoreCalculator.evaluateMove(
            currentScore = m3.newScore,
            placedCellCount = 1,
            linesCleared = 0,
            isBoardEmptyAfterClear = false,
            currentComboStreak = m3.newComboStreak,
            currentMovesSinceLastClear = m3.newMovesSinceLastClear,
            currentMaxCombo = m3.newMaxCombo,
            currentAllClearCount = m3.newAllClearCount,
            currentPaletteIndex = m3.newPaletteIndex,
            currentReviveCharges = m3.newReviveCharges,
            currentNextReviveThreshold = m3.newNextReviveThreshold,
        )
        assertEquals(2, m4.newComboStreak)
        assertEquals(1, m4.newMovesSinceLastClear)

        val m5 = ScoreCalculator.evaluateMove(
            currentScore = m4.newScore,
            placedCellCount = 1,
            linesCleared = 0,
            isBoardEmptyAfterClear = false,
            currentComboStreak = m4.newComboStreak,
            currentMovesSinceLastClear = m4.newMovesSinceLastClear,
            currentMaxCombo = m4.newMaxCombo,
            currentAllClearCount = m4.newAllClearCount,
            currentPaletteIndex = m4.newPaletteIndex,
            currentReviveCharges = m4.newReviveCharges,
            currentNextReviveThreshold = m4.newNextReviveThreshold,
        )
        assertEquals(2, m5.newComboStreak)
        assertEquals(2, m5.newMovesSinceLastClear)

        // Move 6: 3rd placement clears 2 lines (boundary of 3-move window) -> combo = 3 (3x: base 30, total 90, bonus 60)
        val m6 = ScoreCalculator.evaluateMove(
            currentScore = m5.newScore,
            placedCellCount = 5,
            linesCleared = 2,
            isBoardEmptyAfterClear = false,
            currentComboStreak = m5.newComboStreak,
            currentMovesSinceLastClear = m5.newMovesSinceLastClear,
            currentMaxCombo = m5.newMaxCombo,
            currentAllClearCount = m5.newAllClearCount,
            currentPaletteIndex = m5.newPaletteIndex,
            currentReviveCharges = m5.newReviveCharges,
            currentNextReviveThreshold = m5.newNextReviveThreshold,
        )
        assertEquals(3, m6.newComboStreak)
        assertEquals(0, m6.newMovesSinceLastClear)
        assertEquals(3, m6.newMaxCombo)
        assertEquals(30L, m6.baseLinePoints)
        assertEquals(90L, m6.totalLinePoints)
        assertEquals(60L, m6.comboBonusPoints)
        assertEquals(95L, m6.totalPointsGained)
    }

    @Test
    fun comboWindow_threeConsecutiveNonClearingPlacements_resetsStreakAndPreservesMaxCombo() {
        val m1 = ScoreCalculator.evaluateMove(
            currentScore = 200L,
            placedCellCount = 2,
            linesCleared = 0,
            isBoardEmptyAfterClear = false,
            currentComboStreak = 3,
            currentMovesSinceLastClear = 0,
            currentMaxCombo = 4,
            currentAllClearCount = 0,
            currentPaletteIndex = 0,
            currentReviveCharges = 0,
            currentNextReviveThreshold = GameRules.REVIVE_THRESHOLD_STEP,
        )
        assertEquals(3, m1.newComboStreak)
        assertEquals(1, m1.newMovesSinceLastClear)

        val m2 = ScoreCalculator.evaluateMove(
            currentScore = m1.newScore,
            placedCellCount = 2,
            linesCleared = 0,
            isBoardEmptyAfterClear = false,
            currentComboStreak = m1.newComboStreak,
            currentMovesSinceLastClear = m1.newMovesSinceLastClear,
            currentMaxCombo = m1.newMaxCombo,
            currentAllClearCount = 0,
            currentPaletteIndex = 0,
            currentReviveCharges = 0,
            currentNextReviveThreshold = GameRules.REVIVE_THRESHOLD_STEP,
        )
        assertEquals(3, m2.newComboStreak)
        assertEquals(2, m2.newMovesSinceLastClear)

        // 3rd placement without clear -> combo resets to 0
        val m3 = ScoreCalculator.evaluateMove(
            currentScore = m2.newScore,
            placedCellCount = 2,
            linesCleared = 0,
            isBoardEmptyAfterClear = false,
            currentComboStreak = m2.newComboStreak,
            currentMovesSinceLastClear = m2.newMovesSinceLastClear,
            currentMaxCombo = m2.newMaxCombo,
            currentAllClearCount = 0,
            currentPaletteIndex = 0,
            currentReviveCharges = 0,
            currentNextReviveThreshold = GameRules.REVIVE_THRESHOLD_STEP,
        )
        assertEquals(0, m3.newComboStreak)
        assertEquals(3, m3.newMovesSinceLastClear)
        assertEquals(4, m3.newMaxCombo)

        // Next clear restarts combo at 1 (1x) while keeping maxCombo = 4
        val m4 = ScoreCalculator.evaluateMove(
            currentScore = m3.newScore,
            placedCellCount = 3,
            linesCleared = 1,
            isBoardEmptyAfterClear = false,
            currentComboStreak = m3.newComboStreak,
            currentMovesSinceLastClear = m3.newMovesSinceLastClear,
            currentMaxCombo = m3.newMaxCombo,
            currentAllClearCount = 0,
            currentPaletteIndex = 0,
            currentReviveCharges = 0,
            currentNextReviveThreshold = GameRules.REVIVE_THRESHOLD_STEP,
        )
        assertEquals(1, m4.newComboStreak)
        assertEquals(0, m4.newMovesSinceLastClear)
        assertEquals(4, m4.newMaxCombo)
        assertEquals(10L, m4.totalLinePoints)
        assertEquals(0L, m4.comboBonusPoints)
    }

    @Test
    fun allClear_awards300AndIncrementsCountAndPaletteOnlyWhenClearedToEmpty() {
        val triggered = ScoreCalculator.evaluateMove(
            currentScore = 500L,
            placedCellCount = 4,
            linesCleared = 1,
            isBoardEmptyAfterClear = true,
            currentComboStreak = 0,
            currentMovesSinceLastClear = 0,
            currentMaxCombo = 0,
            currentAllClearCount = 1,
            currentPaletteIndex = 2,
            currentReviveCharges = 0,
            currentNextReviveThreshold = GameRules.REVIVE_THRESHOLD_STEP,
        )

        assertTrue(triggered.isAllClear)
        assertEquals(GameRules.ALL_CLEAR_BONUS, triggered.allClearBonusPoints)
        assertEquals(2, triggered.newAllClearCount)
        assertEquals(3, triggered.newPaletteIndex)
        assertEquals(4L + 10L + 300L, triggered.totalPointsGained)

        val notEmpty = ScoreCalculator.evaluateMove(
            currentScore = 500L,
            placedCellCount = 4,
            linesCleared = 1,
            isBoardEmptyAfterClear = false,
            currentComboStreak = 0,
            currentMovesSinceLastClear = 0,
            currentMaxCombo = 0,
            currentAllClearCount = 1,
            currentPaletteIndex = 2,
            currentReviveCharges = 0,
            currentNextReviveThreshold = GameRules.REVIVE_THRESHOLD_STEP,
        )
        assertFalse(notEmpty.isAllClear)
        assertEquals(0L, notEmpty.allClearBonusPoints)
        assertEquals(1, notEmpty.newAllClearCount)
        assertEquals(2, notEmpty.newPaletteIndex)

        val zeroLines = ScoreCalculator.evaluateMove(
            currentScore = 500L,
            placedCellCount = 4,
            linesCleared = 0,
            isBoardEmptyAfterClear = true,
            currentComboStreak = 0,
            currentMovesSinceLastClear = 0,
            currentMaxCombo = 0,
            currentAllClearCount = 1,
            currentPaletteIndex = 2,
            currentReviveCharges = 0,
            currentNextReviveThreshold = GameRules.REVIVE_THRESHOLD_STEP,
        )
        assertFalse(zeroLines.isAllClear)
        assertEquals(0L, zeroLines.allClearBonusPoints)
        assertEquals(1, zeroLines.newAllClearCount)
        assertEquals(2, zeroLines.newPaletteIndex)
    }

    @Test
    fun reviveMilestones_singleCross_awardsOneChargeAndAdvancesThreshold() {
        val eval = ScoreCalculator.evaluateMove(
            currentScore = 1_495L,
            placedCellCount = 5,
            linesCleared = 0,
            isBoardEmptyAfterClear = false,
            currentComboStreak = 0,
            currentMovesSinceLastClear = 0,
            currentMaxCombo = 0,
            currentAllClearCount = 0,
            currentPaletteIndex = 0,
            currentReviveCharges = 0,
            currentNextReviveThreshold = 1_500L,
        )

        assertEquals(1_500L, eval.newScore)
        assertEquals(1, eval.newReviveCharges)
        assertEquals(1, eval.revivesEarned)
        assertEquals(3_000L, eval.newNextReviveThreshold)
    }

    @Test
    fun reviveMilestones_multiMilestoneJumpInSingleMove_accumulatesCharges() {
        // 4 lines (base 100) at combo 15 (1500) + 9 cells + 300 all-clear = +1809 -> 1400 + 1809 = 3209
        // Crosses both 1_500L and 3_000L in a single move.
        val eval = ScoreCalculator.evaluateMove(
            currentScore = 1_400L,
            placedCellCount = 9,
            linesCleared = 4,
            isBoardEmptyAfterClear = true,
            currentComboStreak = 14,
            currentMovesSinceLastClear = 0,
            currentMaxCombo = 14,
            currentAllClearCount = 0,
            currentPaletteIndex = 0,
            currentReviveCharges = 0,
            currentNextReviveThreshold = 1_500L,
        )

        assertEquals(3_209L, eval.newScore)
        assertEquals(2, eval.newReviveCharges)
        assertEquals(2, eval.revivesEarned)
        assertEquals(4_500L, eval.newNextReviveThreshold)
    }

    @Test
    fun reviveMilestones_atMaxCap3_advancesThresholdWithoutAddingChargesOrRevivesEarned() {
        val eval = ScoreCalculator.evaluateMove(
            currentScore = 4_495L,
            placedCellCount = 5,
            linesCleared = 0,
            isBoardEmptyAfterClear = false,
            currentComboStreak = 0,
            currentMovesSinceLastClear = 0,
            currentMaxCombo = 0,
            currentAllClearCount = 0,
            currentPaletteIndex = 0,
            currentReviveCharges = 3,
            currentNextReviveThreshold = 4_500L,
        )

        assertEquals(4_500L, eval.newScore)
        assertEquals(3, eval.newReviveCharges)
        assertEquals(0, eval.revivesEarned)
        assertEquals(6_000L, eval.newNextReviveThreshold)
    }

    @Test
    fun reviveMilestones_at2ChargesJumpingTwoThresholds_capsAt3AndReportsOnlyOneEarned() {
        // 4 lines (base 100) at combo 15 (1500) + 9 cells + 300 all-clear = +1809 -> 2900 + 1809 = 4709
        // Crosses 3_000L and 4_500L, advancing threshold by +3_000L to 6_000L,
        // while charges cap at 3 and revivesEarned reports only the 1 charge actually added.
        val eval = ScoreCalculator.evaluateMove(
            currentScore = 2_900L,
            placedCellCount = 9,
            linesCleared = 4,
            isBoardEmptyAfterClear = true,
            currentComboStreak = 14,
            currentMovesSinceLastClear = 0,
            currentMaxCombo = 14,
            currentAllClearCount = 0,
            currentPaletteIndex = 0,
            currentReviveCharges = 2,
            currentNextReviveThreshold = 3_000L,
        )

        assertEquals(4_709L, eval.newScore)
        assertEquals(3, eval.newReviveCharges)
        assertEquals(1, eval.revivesEarned)
        assertEquals(6_000L, eval.newNextReviveThreshold)
    }
}
