package com.example.game

data class BoardPoint(val col: Float, val row: Float)

/**
 * Exact 15x15 classic Ludo grid coordinate mapping.
 * Each cell (c, r) has its center at (c + 0.5f, r + 0.5f).
 */
object LudoBoardGeometry {
    const val GRID_SIZE = 15

    /** 52 clockwise shared track squares starting at Red's start square (6, 13). */
    val sharedTrackCells: List<Pair<Int, Int>> = listOf(
        // Red arm going UP (0..4)
        6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9,
        // Green arm bottom row going LEFT (5..10)
        5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
        // Left edge turn going UP (11..12)
        0 to 7, 0 to 6,
        // Green arm top row going RIGHT (13..17)
        1 to 6, 2 to 6, 3 to 6, 4 to 6, 5 to 6,
        // Yellow arm left col going UP (18..23)
        6 to 5, 6 to 4, 6 to 3, 6 to 2, 6 to 1, 6 to 0,
        // Top edge turn going RIGHT (24..25)
        7 to 0, 8 to 0,
        // Yellow arm right col going DOWN (26..30)
        8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5,
        // Blue arm top row going RIGHT (31..36)
        9 to 6, 10 to 6, 11 to 6, 12 to 6, 13 to 6, 14 to 6,
        // Right edge turn going DOWN (37..38)
        14 to 7, 14 to 8,
        // Blue arm bottom row going LEFT (39..43)
        13 to 8, 12 to 8, 11 to 8, 10 to 8, 9 to 8,
        // Red arm right col going DOWN (44..49)
        8 to 9, 8 to 10, 8 to 11, 8 to 12, 8 to 13, 8 to 14,
        // Bottom edge turn going LEFT (50..51)
        7 to 14, 6 to 14,
    )

    val safeTrackIndices: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    val starOnlyIndices: Set<Int> = setOf(8, 21, 34, 47)
    val startSquareOwner: Map<Int, PlayerColor> = mapOf(
        0 to PlayerColor.RED,
        13 to PlayerColor.GREEN,
        26 to PlayerColor.YELLOW,
        39 to PlayerColor.BLUE,
    )

    private val homeColumns: Map<PlayerColor, List<Pair<Int, Int>>> = mapOf(
        PlayerColor.RED to listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9),
        PlayerColor.GREEN to listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7),
        PlayerColor.YELLOW to listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5),
        PlayerColor.BLUE to listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7),
    )

    private val yardSlots: Map<PlayerColor, List<BoardPoint>> = PlayerColor.entries.associateWith { color ->
        val bx = color.baseCol.toFloat()
        val by = color.baseRow.toFloat()
        listOf(
            BoardPoint(bx + 2.0f, by + 2.0f),
            BoardPoint(bx + 4.0f, by + 2.0f),
            BoardPoint(bx + 2.0f, by + 4.0f),
            BoardPoint(bx + 4.0f, by + 4.0f),
        )
    }

    private val finishSlots: Map<PlayerColor, List<BoardPoint>> = mapOf(
        PlayerColor.RED to listOf(
            BoardPoint(7.18f, 8.22f),
            BoardPoint(7.82f, 8.22f),
            BoardPoint(7.32f, 7.82f),
            BoardPoint(7.68f, 7.82f),
        ),
        PlayerColor.GREEN to listOf(
            BoardPoint(6.78f, 7.18f),
            BoardPoint(6.78f, 7.82f),
            BoardPoint(7.18f, 7.32f),
            BoardPoint(7.18f, 7.68f),
        ),
        PlayerColor.YELLOW to listOf(
            BoardPoint(7.18f, 6.78f),
            BoardPoint(7.82f, 6.78f),
            BoardPoint(7.32f, 7.18f),
            BoardPoint(7.68f, 7.18f),
        ),
        PlayerColor.BLUE to listOf(
            BoardPoint(8.22f, 7.18f),
            BoardPoint(8.22f, 7.82f),
            BoardPoint(7.82f, 7.32f),
            BoardPoint(7.82f, 7.68f),
        ),
    )

    fun homeColumnCells(color: PlayerColor): List<Pair<Int, Int>> = homeColumns.getValue(color)

    fun cellCenter(col: Int, row: Int): BoardPoint = BoardPoint(col + 0.5f, row + 0.5f)

    fun tokenBoardPoint(color: PlayerColor, tokenId: Int, step: Int): BoardPoint {
        return when {
            step == Token.HOME_YARD_STEP -> yardSlots.getValue(color)[tokenId.coerceIn(0, 3)]
            step in 0..Token.LAST_SHARED_STEP -> {
                val trackIdx = (color.startIndex + step) % Token.BOARD_TRACK_SIZE
                val (c, r) = sharedTrackCells[trackIdx]
                cellCenter(c, r)
            }
            step in Token.FIRST_HOME_COL_STEP..Token.LAST_HOME_COL_STEP -> {
                val colIdx = step - Token.FIRST_HOME_COL_STEP
                val (c, r) = homeColumns.getValue(color)[colIdx]
                cellCenter(c, r)
            }
            else -> finishSlots.getValue(color)[tokenId.coerceIn(0, 3)]
        }
    }

    /** Returns the path of board points traversed from [fromStep] to [toStep] (exclusive of from, inclusive of to). */
    fun buildHopPath(color: PlayerColor, tokenId: Int, fromStep: Int, toStep: Int): List<BoardPoint> {
        if (fromStep == Token.HOME_YARD_STEP && toStep == 0) {
            return listOf(tokenBoardPoint(color, tokenId, 0))
        }
        if (toStep < fromStep) {
            // Captured returning to yard: direct flight arc
            return listOf(tokenBoardPoint(color, tokenId, toStep))
        }
        val points = mutableListOf<BoardPoint>()
        for (s in (fromStep + 1)..toStep) {
            points += tokenBoardPoint(color, tokenId, s)
        }
        return points
    }

    fun isSafeTrackIndex(trackIndex: Int): Boolean = trackIndex in safeTrackIndices
}
