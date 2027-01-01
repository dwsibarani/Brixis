package com.brixis.app.feature.game.domain

/**
 * Immutable zero-based grid coordinate used for board positions and relative piece cell offsets.
 */
data class GridPos(
    val row: Int,
    val col: Int,
) {
    fun isInBounds(): Boolean =
        row in 0 until GameRules.BOARD_SIZE && col in 0 until GameRules.BOARD_SIZE
}

/**
 * Initial board configuration selected when starting a new run.
 */
enum class StartMode {
    CLEAN,
    SCATTERED,
}

/**
 * Core numeric constants shared across the pure Kotlin game engine.
 */
object GameRules {
    const val BOARD_SIZE: Int = 8
    const val TOTAL_CELLS: Int = BOARD_SIZE * BOARD_SIZE
    const val EMPTY_CELL: Int = -1
    const val COLOR_COUNT: Int = 7
    const val TRAY_SIZE: Int = 3
    const val REVIVE_THRESHOLD_STEP: Long = 1_500L
    const val MAX_REVIVE_CHARGES: Int = 3
    const val COMBO_WINDOW_MOVES: Int = 3
    const val ALL_CLEAR_BONUS: Long = 300L
    const val SCATTERED_MIN_CELLS: Int = 10
    const val SCATTERED_MAX_CELLS: Int = 14
    val REVIVE_CLEAR_RANGE: IntRange = 2..5
}

/**
 * Sign-bit-safe 64-bit bitmask helpers for an 8x8 board.
 *
 * Cell `(row, col)` maps to bit `row * 8 + col` (`0..63`). Because cell `(7, 7)` occupies bit 63
 * (the signed `Long` sign bit), all operations strictly use bitwise primitives (`and`, `or`, `inv`,
 * `ushr`, `== 0L`, `!= 0L`) and never signed `< 0L` / `> 0L` comparisons.
 */
object BoardBitmask {
    val ROW_MASKS: LongArray = LongArray(GameRules.BOARD_SIZE) { row ->
        0xFFL shl (row * GameRules.BOARD_SIZE)
    }

    val COL_MASKS: LongArray = LongArray(GameRules.BOARD_SIZE) { col ->
        0x0101010101010101L shl col
    }

    val CENTER_4X4_MASK: Long = run {
        var mask = 0L
        for (row in GameRules.REVIVE_CLEAR_RANGE) {
            for (col in GameRules.REVIVE_CLEAR_RANGE) {
                mask = mask or bitFor(row, col)
            }
        }
        mask
    }

    fun bitFor(row: Int, col: Int): Long = 1L shl (row * GameRules.BOARD_SIZE + col)

    fun isCellOccupied(boardMask: Long, row: Int, col: Int): Boolean =
        (boardMask and bitFor(row, col)) != 0L

    fun countOccupied(boardMask: Long): Int = boardMask.countOneBits()

    fun isRowFull(boardMask: Long, row: Int): Boolean {
        val rowMask = ROW_MASKS[row]
        return (boardMask and rowMask) == rowMask
    }

    fun isColFull(boardMask: Long, col: Int): Boolean {
        val colMask = COL_MASKS[col]
        return (boardMask and colMask) == colMask
    }

    /**
     * Computes a mask containing all full rows and columns simultaneously, then clears them.
     */
    fun clearFullLines(boardMask: Long): Long {
        var clearMask = 0L
        for (row in 0 until GameRules.BOARD_SIZE) {
            val rowMask = ROW_MASKS[row]
            if ((boardMask and rowMask) == rowMask) {
                clearMask = clearMask or rowMask
            }
        }
        for (col in 0 until GameRules.BOARD_SIZE) {
            val colMask = COL_MASKS[col]
            if ((boardMask and colMask) == colMask) {
                clearMask = clearMask or colMask
            }
        }
        return boardMask and clearMask.inv()
    }

    fun clearCenter4x4(boardMask: Long): Long = boardMask and CENTER_4X4_MASK.inv()
}

/**
 * Result of evaluating and clearing completed rows and columns simultaneously.
 */
data class LineClearResult(
    val board: BoardGrid,
    val clearedRows: List<Int>,
    val clearedCols: List<Int>,
) {
    val totalLinesCleared: Int
        get() = clearedRows.size + clearedCols.size

    val hasClearedLines: Boolean
        get() = clearedRows.isNotEmpty() || clearedCols.isNotEmpty()
}

/**
 * Immutable 8x8 game board.
 *
 * Cells are stored in row-major order (`index = row * 8 + col`). Each value is either
 * [GameRules.EMPTY_CELL] (`-1`) or a color index in `0 until GameRules.COLOR_COUNT` (`0..6`).
 */
data class BoardGrid(
    val cells: List<Int>,
) {
    init {
        require(cells.size == GameRules.TOTAL_CELLS) {
            "BoardGrid requires exactly ${GameRules.TOTAL_CELLS} cells, was ${cells.size}"
        }
        for (index in cells.indices) {
            val value = cells[index]
            require(value == GameRules.EMPTY_CELL || value in 0 until GameRules.COLOR_COUNT) {
                "Invalid cell value $value at index $index"
            }
        }
    }

    fun isInBounds(row: Int, col: Int): Boolean =
        row in 0 until GameRules.BOARD_SIZE && col in 0 until GameRules.BOARD_SIZE

    operator fun get(row: Int, col: Int): Int {
        require(isInBounds(row, col)) {
            "Coordinates ($row, $col) out of bounds for ${GameRules.BOARD_SIZE}x${GameRules.BOARD_SIZE} board"
        }
        return cells[indexOf(row, col)]
    }

    fun colorAt(row: Int, col: Int): Int? {
        if (!isInBounds(row, col)) return null
        val value = cells[indexOf(row, col)]
        return if (value == GameRules.EMPTY_CELL) null else value
    }

    fun isCellOccupied(row: Int, col: Int): Boolean =
        isInBounds(row, col) && cells[indexOf(row, col)] != GameRules.EMPTY_CELL

    fun isCellEmpty(row: Int, col: Int): Boolean =
        isInBounds(row, col) && cells[indexOf(row, col)] == GameRules.EMPTY_CELL

    fun occupiedCount(): Int = cells.count { it != GameRules.EMPTY_CELL }

    fun isEmpty(): Boolean = cells.all { it == GameRules.EMPTY_CELL }

    fun isFull(): Boolean = cells.all { it != GameRules.EMPTY_CELL }

    fun fullRows(): List<Int> {
        val result = mutableListOf<Int>()
        for (row in 0 until GameRules.BOARD_SIZE) {
            var full = true
            val rowOffset = row * GameRules.BOARD_SIZE
            for (col in 0 until GameRules.BOARD_SIZE) {
                if (cells[rowOffset + col] == GameRules.EMPTY_CELL) {
                    full = false
                    break
                }
            }
            if (full) result.add(row)
        }
        return result
    }

    fun fullCols(): List<Int> {
        val result = mutableListOf<Int>()
        for (col in 0 until GameRules.BOARD_SIZE) {
            var full = true
            for (row in 0 until GameRules.BOARD_SIZE) {
                if (cells[row * GameRules.BOARD_SIZE + col] == GameRules.EMPTY_CELL) {
                    full = false
                    break
                }
            }
            if (full) result.add(col)
        }
        return result
    }

    fun toBitmask(): Long {
        var mask = 0L
        for (index in cells.indices) {
            if (cells[index] != GameRules.EMPTY_CELL) {
                mask = mask or (1L shl index)
            }
        }
        return mask
    }

    fun canPlaceCells(positions: List<GridPos>): Boolean {
        if (positions.isEmpty()) return false
        for (pos in positions) {
            if (!isCellEmpty(pos.row, pos.col)) return false
        }
        return true
    }

    fun placeCells(positions: List<GridPos>, colorIndex: Int): BoardGrid {
        require(colorIndex in 0 until GameRules.COLOR_COUNT) {
            "colorIndex must be in 0 until ${GameRules.COLOR_COUNT}, was $colorIndex"
        }
        require(canPlaceCells(positions)) {
            "Cannot place cells at $positions on current board"
        }
        val next = cells.toMutableList()
        for (pos in positions) {
            next[indexOf(pos.row, pos.col)] = colorIndex
        }
        return BoardGrid(next)
    }

    /**
     * Detects all completed rows and columns simultaneously and clears them in a single pass.
     */
    fun clearCompletedLines(): LineClearResult {
        val rows = fullRows()
        val cols = fullCols()
        if (rows.isEmpty() && cols.isEmpty()) {
            return LineClearResult(
                board = this,
                clearedRows = emptyList(),
                clearedCols = emptyList(),
            )
        }

        val rowFlags = BooleanArray(GameRules.BOARD_SIZE)
        for (row in rows) rowFlags[row] = true
        val colFlags = BooleanArray(GameRules.BOARD_SIZE)
        for (col in cols) colFlags[col] = true

        val next = List(GameRules.TOTAL_CELLS) { index ->
            val row = index / GameRules.BOARD_SIZE
            val col = index % GameRules.BOARD_SIZE
            if (rowFlags[row] || colFlags[col]) GameRules.EMPTY_CELL else cells[index]
        }
        return LineClearResult(
            board = BoardGrid(next),
            clearedRows = rows,
            clearedCols = cols,
        )
    }

    /**
     * Clears the central 4x4 revive zone (`row in 2..5`, `col in 2..5`), preserving outer cells.
     */
    fun clearCenter4x4(): BoardGrid {
        val next = List(GameRules.TOTAL_CELLS) { index ->
            val row = index / GameRules.BOARD_SIZE
            val col = index % GameRules.BOARD_SIZE
            if (row in GameRules.REVIVE_CLEAR_RANGE && col in GameRules.REVIVE_CLEAR_RANGE) {
                GameRules.EMPTY_CELL
            } else {
                cells[index]
            }
        }
        return BoardGrid(next)
    }

    companion object {
        val Empty: BoardGrid = BoardGrid(List(GameRules.TOTAL_CELLS) { GameRules.EMPTY_CELL })

        fun indexOf(row: Int, col: Int): Int = row * GameRules.BOARD_SIZE + col

        fun fromCells(cells: List<Int>): BoardGrid = BoardGrid(cells.toList())

        fun fromOccupied(occupied: Map<GridPos, Int>): BoardGrid {
            val buffer = MutableList(GameRules.TOTAL_CELLS) { GameRules.EMPTY_CELL }
            for ((pos, colorIndex) in occupied) {
                require(pos.isInBounds()) { "Position $pos out of board bounds" }
                require(colorIndex in 0 until GameRules.COLOR_COUNT) {
                    "colorIndex must be in 0 until ${GameRules.COLOR_COUNT}, was $colorIndex"
                }
                buffer[indexOf(pos.row, pos.col)] = colorIndex
            }
            return BoardGrid(buffer)
        }
    }
}
