package com.brixis.app.feature.game.domain

/**
 * Complexity tier used for dynamic occupancy-based weighting in the Smart Solvable Batch Generator.
 */
enum class BlockTier {
    SMALL,
    MEDIUM,
    LARGE,
}

/**
 * Classic 29 non-rotatable Block Blast polyomino catalog.
 *
 * Every shape's [cells] are normalized so that `minRow == 0` and `minCol == 0`.
 * All valid 8x8 placement masks are precomputed as sign-bit-safe 64-bit `Long` values.
 */
enum class BlockShape(
    val tier: BlockTier,
    val cells: List<GridPos>,
) {
    // --- SMALL (1-3 cells, 9 shapes) ---
    SINGLE_1X1(
        tier = BlockTier.SMALL,
        cells = listOf(GridPos(0, 0)),
    ),
    LINE_1X2(
        tier = BlockTier.SMALL,
        cells = listOf(GridPos(0, 0), GridPos(0, 1)),
    ),
    LINE_2X1(
        tier = BlockTier.SMALL,
        cells = listOf(GridPos(0, 0), GridPos(1, 0)),
    ),
    LINE_1X3(
        tier = BlockTier.SMALL,
        cells = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2)),
    ),
    LINE_3X1(
        tier = BlockTier.SMALL,
        cells = listOf(GridPos(0, 0), GridPos(1, 0), GridPos(2, 0)),
    ),
    CORNER_2X2_TL(
        tier = BlockTier.SMALL,
        cells = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(1, 0)),
    ),
    CORNER_2X2_TR(
        tier = BlockTier.SMALL,
        cells = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(1, 1)),
    ),
    CORNER_2X2_BL(
        tier = BlockTier.SMALL,
        cells = listOf(GridPos(0, 0), GridPos(1, 0), GridPos(1, 1)),
    ),
    CORNER_2X2_BR(
        tier = BlockTier.SMALL,
        cells = listOf(GridPos(0, 1), GridPos(1, 0), GridPos(1, 1)),
    ),

    // --- MEDIUM (4 cells, 11 shapes) ---
    LINE_1X4(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(0, 3)),
    ),
    LINE_4X1(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 0), GridPos(1, 0), GridPos(2, 0), GridPos(3, 0)),
    ),
    SQUARE_2X2(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(1, 0), GridPos(1, 1)),
    ),
    T_UP(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 1), GridPos(1, 0), GridPos(1, 1), GridPos(1, 2)),
    ),
    T_DOWN(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(1, 1)),
    ),
    T_LEFT(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 1), GridPos(1, 0), GridPos(1, 1), GridPos(2, 1)),
    ),
    T_RIGHT(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 0), GridPos(1, 0), GridPos(1, 1), GridPos(2, 0)),
    ),
    Z_HORIZONTAL(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(1, 1), GridPos(1, 2)),
    ),
    S_HORIZONTAL(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 1), GridPos(0, 2), GridPos(1, 0), GridPos(1, 1)),
    ),
    Z_VERTICAL(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 1), GridPos(1, 0), GridPos(1, 1), GridPos(2, 0)),
    ),
    S_VERTICAL(
        tier = BlockTier.MEDIUM,
        cells = listOf(GridPos(0, 0), GridPos(1, 0), GridPos(1, 1), GridPos(2, 1)),
    ),

    // --- LARGE (5-9 cells, 9 shapes) ---
    LINE_1X5(
        tier = BlockTier.LARGE,
        cells = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(0, 3), GridPos(0, 4)),
    ),
    LINE_5X1(
        tier = BlockTier.LARGE,
        cells = listOf(GridPos(0, 0), GridPos(1, 0), GridPos(2, 0), GridPos(3, 0), GridPos(4, 0)),
    ),
    L_3X3_TL(
        tier = BlockTier.LARGE,
        cells = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(1, 0), GridPos(2, 0)),
    ),
    L_3X3_TR(
        tier = BlockTier.LARGE,
        cells = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(1, 2), GridPos(2, 2)),
    ),
    L_3X3_BL(
        tier = BlockTier.LARGE,
        cells = listOf(GridPos(0, 0), GridPos(1, 0), GridPos(2, 0), GridPos(2, 1), GridPos(2, 2)),
    ),
    L_3X3_BR(
        tier = BlockTier.LARGE,
        cells = listOf(GridPos(0, 2), GridPos(1, 2), GridPos(2, 0), GridPos(2, 1), GridPos(2, 2)),
    ),
    RECT_2X3(
        tier = BlockTier.LARGE,
        cells = listOf(
            GridPos(0, 0), GridPos(0, 1), GridPos(0, 2),
            GridPos(1, 0), GridPos(1, 1), GridPos(1, 2),
        ),
    ),
    RECT_3X2(
        tier = BlockTier.LARGE,
        cells = listOf(
            GridPos(0, 0), GridPos(0, 1),
            GridPos(1, 0), GridPos(1, 1),
            GridPos(2, 0), GridPos(2, 1),
        ),
    ),
    SQUARE_3X3(
        tier = BlockTier.LARGE,
        cells = listOf(
            GridPos(0, 0), GridPos(0, 1), GridPos(0, 2),
            GridPos(1, 0), GridPos(1, 1), GridPos(1, 2),
            GridPos(2, 0), GridPos(2, 1), GridPos(2, 2),
        ),
    ),
    ;

    val cellCount: Int = cells.size

    val height: Int = cells.maxOf { it.row } + 1

    val width: Int = cells.maxOf { it.col } + 1

    val maxAnchorRow: Int = GameRules.BOARD_SIZE - height

    val maxAnchorCol: Int = GameRules.BOARD_SIZE - width

    private val anchorColSpan: Int = maxAnchorCol + 1

    /**
     * All valid 64-bit board placement masks for this shape in row-major anchor order.
     */
    val placementMasks: LongArray = LongArray((maxAnchorRow + 1) * (maxAnchorCol + 1)) { idx ->
        val anchorRow = idx / anchorColSpan
        val anchorCol = idx % anchorColSpan
        var mask = 0L
        for (offset in cells) {
            mask = mask or BoardBitmask.bitFor(anchorRow + offset.row, anchorCol + offset.col)
        }
        mask
    }

    /**
     * Returns the precomputed 64-bit mask when anchored at `(anchorRow, anchorCol)`,
     * or `null` if the anchor places any cell outside the 8x8 board.
     */
    fun placementMaskAt(anchorRow: Int, anchorCol: Int): Long? {
        if (anchorRow !in 0..maxAnchorRow || anchorCol !in 0..maxAnchorCol) return null
        return placementMasks[anchorRow * anchorColSpan + anchorCol]
    }

    /**
     * Translates this shape's relative offsets to board coordinates anchored at `(anchorRow, anchorCol)`.
     */
    fun cellsAt(anchorRow: Int, anchorCol: Int): List<GridPos> =
        cells.map { GridPos(anchorRow + it.row, anchorCol + it.col) }

    /**
     * Returns true if at least one valid anchor exists on [boardMask] without cell overlap.
     */
    fun canFitOnMask(boardMask: Long): Boolean {
        for (mask in placementMasks) {
            if ((boardMask and mask) == 0L) return true
        }
        return false
    }

    companion object {
        val smallShapes: List<BlockShape> = entries.filter { it.tier == BlockTier.SMALL }
        val mediumShapes: List<BlockShape> = entries.filter { it.tier == BlockTier.MEDIUM }
        val largeShapes: List<BlockShape> = entries.filter { it.tier == BlockTier.LARGE }

        fun byTier(tier: BlockTier): List<BlockShape> = when (tier) {
            BlockTier.SMALL -> smallShapes
            BlockTier.MEDIUM -> mediumShapes
            BlockTier.LARGE -> largeShapes
        }
    }
}

/**
 * Concrete tray piece instance with a unique session ID, polyomino [shape], and [colorIndex] (`0..6`).
 */
data class BlockPiece(
    val id: Long,
    val shape: BlockShape,
    val colorIndex: Int,
) {
    init {
        require(colorIndex in 0 until GameRules.COLOR_COUNT) {
            "colorIndex must be in 0 until ${GameRules.COLOR_COUNT}, was $colorIndex"
        }
    }
}
