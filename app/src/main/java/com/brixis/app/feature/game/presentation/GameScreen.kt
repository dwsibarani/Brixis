package com.brixis.app.feature.game.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.brixis.app.core.ui.theme.BrixisPalette
import com.brixis.app.core.ui.theme.BrixisTheme
import com.brixis.app.core.ui.theme.LocalBrixisPalette

private const val BOARD_SIZE = 8

private data class SampleCell(val row: Int, val col: Int, val colorIndex: Int)

private val PreviewSampleCells = listOf(
    // 2x2 cluster (top-left area)
    SampleCell(1, 1, 0),
    SampleCell(1, 2, 0),
    SampleCell(2, 1, 0),
    SampleCell(2, 2, 0),
    // L-block (center-right)
    SampleCell(2, 5, 2),
    SampleCell(3, 5, 2),
    SampleCell(4, 5, 2),
    SampleCell(4, 6, 2),
    // Horizontal bar (lower-left)
    SampleCell(5, 1, 4),
    SampleCell(5, 2, 4),
    SampleCell(5, 3, 4),
    SampleCell(5, 4, 4),
    // Accent pieces (bottom-right)
    SampleCell(6, 5, 6),
    SampleCell(6, 6, 6),
    SampleCell(5, 6, 6),
)

private val TraySampleShapes: List<Pair<Int, List<Pair<Int, Int>>>> = listOf(
    1 to listOf(0 to 0, 0 to 1, 0 to 2),
    3 to listOf(0 to 0, 1 to 0, 1 to 1),
    5 to listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    score: Int = 0,
    bestScore: Int = 0,
    reviveCount: Int = 0,
    maxRevives: Int = 3,
    modeLabel: String = "Classic Endless • Clean Board",
) {
    val palette = LocalBrixisPalette.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = palette.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.accent),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Brixis",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToHistory) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Match History",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            GameHudRow(
                score = score,
                bestScore = bestScore,
                reviveCount = reviveCount,
                maxRevives = maxRevives,
                palette = palette,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(16.dp))

            StaticBoardPreview(
                palette = palette,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BlockTrayPlaceholder(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GameHudRow(
    score: Int,
    bestScore: Int,
    reviveCount: Int,
    maxRevives: Int,
    palette: BrixisPalette,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "SCORE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Best Score",
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "BEST",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = bestScore.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.reviveAccent.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Revive",
                        tint = palette.reviveAccent,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Revive $reviveCount/$maxRevives",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun StaticBoardPreview(
    palette: BrixisPalette,
    modifier: Modifier = Modifier,
) {
    val boardShape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(boardShape)
            .background(palette.boardSurface)
            .border(1.5.dp, palette.gridLine, boardShape)
            .padding(8.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellGap = 4.dp.toPx()
            val totalGap = cellGap * (BOARD_SIZE - 1)
            val cellSize = (size.minDimension - totalGap) / BOARD_SIZE
            val cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())

            // Base 8x8 empty cells
            for (row in 0 until BOARD_SIZE) {
                for (col in 0 until BOARD_SIZE) {
                    val left = col * (cellSize + cellGap)
                    val top = row * (cellSize + cellGap)
                    drawRoundRect(
                        color = palette.emptyCell,
                        topLeft = Offset(left, top),
                        size = Size(cellSize, cellSize),
                        cornerRadius = cornerRadius,
                    )
                }
            }

            // Sample static blocks for visual composition
            val blockCount = palette.blockColors.size
            if (blockCount > 0) {
                val highlightInset = 2.dp.toPx()
                val highlightHeight = (cellSize * 0.24f).coerceAtLeast(2f)
                for (sample in PreviewSampleCells) {
                    val color = palette.blockColors[sample.colorIndex % blockCount]
                    val left = sample.col * (cellSize + cellGap)
                    val top = sample.row * (cellSize + cellGap)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(cellSize, cellSize),
                        cornerRadius = cornerRadius,
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.22f),
                        topLeft = Offset(left + highlightInset, top + highlightInset),
                        size = Size(
                            width = (cellSize - highlightInset * 2).coerceAtLeast(0f),
                            height = highlightHeight,
                        ),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockTrayPlaceholder(
    palette: BrixisPalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.gridLine.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TraySampleShapes.forEach { (colorIndex, cells) ->
                val blockColor = palette.blockColors[colorIndex % palette.blockColors.size]
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.boardSurface.copy(alpha = 0.75f)),
                    contentAlignment = Alignment.Center,
                ) {
                    MiniPieceCanvas(
                        cells = cells,
                        color = blockColor,
                        modifier = Modifier.size(56.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPieceCanvas(
    cells: List<Pair<Int, Int>>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val maxRow = (cells.maxOfOrNull { it.first } ?: 0) + 1
        val maxCol = (cells.maxOfOrNull { it.second } ?: 0) + 1
        val gap = 3.dp.toPx()
        val cellSize = minOf(
            (size.width - gap * (maxCol - 1)) / maxCol,
            (size.height - gap * (maxRow - 1)) / maxRow,
            16.dp.toPx(),
        )
        val totalWidth = maxCol * cellSize + (maxCol - 1) * gap
        val totalHeight = maxRow * cellSize + (maxRow - 1) * gap
        val startX = (size.width - totalWidth) / 2f
        val startY = (size.height - totalHeight) / 2f
        val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())

        cells.forEach { (r, c) ->
            drawRoundRect(
                color = color,
                topLeft = Offset(
                    x = startX + c * (cellSize + gap),
                    y = startY + r * (cellSize + gap),
                ),
                size = Size(cellSize, cellSize),
                cornerRadius = radius,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GameScreenPreview() {
    BrixisTheme {
        GameScreen(
            onNavigateToHistory = {},
            onNavigateToSettings = {},
        )
    }
}
