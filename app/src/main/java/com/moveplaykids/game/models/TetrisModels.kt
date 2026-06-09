package com.moveplaykids.game.models

import androidx.compose.ui.graphics.Color
import com.moveplaykids.ui.theme.*

// ── Tetrimino Tipleri ────────────────────────────────────────────────────────

enum class TetrominoType(val color: Color) {
    I(TetrisCyan),
    O(TetrisYellow),
    T(TetrisPurple),
    S(TetrisGreen),
    Z(TetrisRed),
    J(TetrisBlue),
    L(TetrisOrange),
}

/**
 * Her tetrimino tipinin 4 rotasyon durumu.
 * Matris: true = dolu hücre, false = boş.
 * Koordinat sistemi: [satır][sütun], sol-üst = (0,0).
 */
object TetrominoShapes {
    private val I_SHAPES = arrayOf(
        arrayOf(
            booleanArrayOf(false, false, false, false),
            booleanArrayOf(true,  true,  true,  true),
            booleanArrayOf(false, false, false, false),
            booleanArrayOf(false, false, false, false),
        ),
        arrayOf(
            booleanArrayOf(false, false, true, false),
            booleanArrayOf(false, false, true, false),
            booleanArrayOf(false, false, true, false),
            booleanArrayOf(false, false, true, false),
        ),
        arrayOf(
            booleanArrayOf(false, false, false, false),
            booleanArrayOf(false, false, false, false),
            booleanArrayOf(true,  true,  true,  true),
            booleanArrayOf(false, false, false, false),
        ),
        arrayOf(
            booleanArrayOf(false, true, false, false),
            booleanArrayOf(false, true, false, false),
            booleanArrayOf(false, true, false, false),
            booleanArrayOf(false, true, false, false),
        ),
    )

    private val O_SHAPES = arrayOf(
        arrayOf(
            booleanArrayOf(true, true),
            booleanArrayOf(true, true),
        ),
        arrayOf(
            booleanArrayOf(true, true),
            booleanArrayOf(true, true),
        ),
        arrayOf(
            booleanArrayOf(true, true),
            booleanArrayOf(true, true),
        ),
        arrayOf(
            booleanArrayOf(true, true),
            booleanArrayOf(true, true),
        ),
    )

    private val T_SHAPES = arrayOf(
        arrayOf(
            booleanArrayOf(false, true, false),
            booleanArrayOf(true,  true, true),
            booleanArrayOf(false, false, false),
        ),
        arrayOf(
            booleanArrayOf(false, true, false),
            booleanArrayOf(false, true, true),
            booleanArrayOf(false, true, false),
        ),
        arrayOf(
            booleanArrayOf(false, false, false),
            booleanArrayOf(true,  true,  true),
            booleanArrayOf(false, true, false),
        ),
        arrayOf(
            booleanArrayOf(false, true, false),
            booleanArrayOf(true,  true, false),
            booleanArrayOf(false, true, false),
        ),
    )

    private val S_SHAPES = arrayOf(
        arrayOf(
            booleanArrayOf(false, true, true),
            booleanArrayOf(true,  true, false),
            booleanArrayOf(false, false, false),
        ),
        arrayOf(
            booleanArrayOf(false, true, false),
            booleanArrayOf(false, true, true),
            booleanArrayOf(false, false, true),
        ),
        arrayOf(
            booleanArrayOf(false, false, false),
            booleanArrayOf(false, true, true),
            booleanArrayOf(true,  true, false),
        ),
        arrayOf(
            booleanArrayOf(true, false, false),
            booleanArrayOf(true, true, false),
            booleanArrayOf(false, true, false),
        ),
    )

    private val Z_SHAPES = arrayOf(
        arrayOf(
            booleanArrayOf(true,  true, false),
            booleanArrayOf(false, true, true),
            booleanArrayOf(false, false, false),
        ),
        arrayOf(
            booleanArrayOf(false, false, true),
            booleanArrayOf(false, true, true),
            booleanArrayOf(false, true, false),
        ),
        arrayOf(
            booleanArrayOf(false, false, false),
            booleanArrayOf(true,  true, false),
            booleanArrayOf(false, true, true),
        ),
        arrayOf(
            booleanArrayOf(false, true, false),
            booleanArrayOf(true,  true, false),
            booleanArrayOf(true, false, false),
        ),
    )

    private val J_SHAPES = arrayOf(
        arrayOf(
            booleanArrayOf(true, false, false),
            booleanArrayOf(true, true,  true),
            booleanArrayOf(false, false, false),
        ),
        arrayOf(
            booleanArrayOf(false, true, true),
            booleanArrayOf(false, true, false),
            booleanArrayOf(false, true, false),
        ),
        arrayOf(
            booleanArrayOf(false, false, false),
            booleanArrayOf(true,  true, true),
            booleanArrayOf(false, false, true),
        ),
        arrayOf(
            booleanArrayOf(false, true, false),
            booleanArrayOf(false, true, false),
            booleanArrayOf(true,  true, false),
        ),
    )

    private val L_SHAPES = arrayOf(
        arrayOf(
            booleanArrayOf(false, false, true),
            booleanArrayOf(true,  true,  true),
            booleanArrayOf(false, false, false),
        ),
        arrayOf(
            booleanArrayOf(false, true, false),
            booleanArrayOf(false, true, false),
            booleanArrayOf(false, true, true),
        ),
        arrayOf(
            booleanArrayOf(false, false, false),
            booleanArrayOf(true,  true, true),
            booleanArrayOf(true,  false, false),
        ),
        arrayOf(
            booleanArrayOf(true,  true, false),
            booleanArrayOf(false, true, false),
            booleanArrayOf(false, true, false),
        ),
    )

    fun getShape(type: TetrominoType, rotation: Int): Array<BooleanArray> {
        val shapes = when (type) {
            TetrominoType.I -> I_SHAPES
            TetrominoType.O -> O_SHAPES
            TetrominoType.T -> T_SHAPES
            TetrominoType.S -> S_SHAPES
            TetrominoType.Z -> Z_SHAPES
            TetrominoType.J -> J_SHAPES
            TetrominoType.L -> L_SHAPES
        }
        return shapes[rotation % 4]
    }
}

// ── Tetrimino ────────────────────────────────────────────────────────────────

data class Tetromino(
    val type: TetrominoType,
    val col: Int,            // Sol-üst köşenin sütunu (grid koordinat)
    val row: Int,            // Sol-üst köşenin satırı (grid koordinat)
    val rotation: Int = 0,   // 0..3
) {
    val shape: Array<BooleanArray> get() = TetrominoShapes.getShape(type, rotation)
    val color: Color get() = type.color

    /** Parçanın kapladığı mutlak hücre koordinatları */
    fun occupiedCells(): List<Pair<Int, Int>> {
        val s = shape
        val cells = mutableListOf<Pair<Int, Int>>()
        for (r in s.indices) {
            for (c in s[r].indices) {
                if (s[r][c]) cells.add(Pair(row + r, col + c))
            }
        }
        return cells
    }
}

// ── Oyun Tahtası ─────────────────────────────────────────────────────────────

data class TetrisCell(
    val color: Color,
)

/**
 * 10 sütun × 20 satır grid.
 * grid[row][col] → null ise boş, TetrisCell ise dolu.
 */
data class TetrisBoard(
    val cols: Int = BOARD_COLS,
    val rows: Int = BOARD_ROWS,
    val grid: Array<Array<TetrisCell?>> = Array(rows) { arrayOfNulls(cols) },
) {
    fun isOccupied(row: Int, col: Int): Boolean {
        if (row < 0 || row >= rows || col < 0 || col >= cols) return true
        return grid[row][col] != null
    }

    /** Parçanın bu pozisyonda olması geçerli mi? */
    fun isValidPosition(piece: Tetromino): Boolean {
        return piece.occupiedCells().all { (r, c) ->
            r in 0 until rows && c in 0 until cols && grid[r][c] == null
        }
    }

    /** Parçayı tahtaya yerleştir — yeni board döndürür */
    fun lockPiece(piece: Tetromino): TetrisBoard {
        val newGrid = grid.map { it.clone() }.toTypedArray()
        piece.occupiedCells().forEach { (r, c) ->
            if (r in 0 until rows && c in 0 until cols) {
                newGrid[r][c] = TetrisCell(piece.color)
            }
        }
        return copy(grid = newGrid)
    }

    /** Dolu satırları bul, sil ve üsttekileri aşağı kaydır */
    fun clearFullLines(): Pair<TetrisBoard, Int> {
        val fullRows = (0 until rows).filter { row ->
            grid[row].all { it != null }
        }
        if (fullRows.isEmpty()) return this to 0

        val newGrid = Array(rows) { arrayOfNulls<TetrisCell>(cols) }
        var destRow = rows - 1
        for (srcRow in (rows - 1) downTo 0) {
            if (srcRow in fullRows) continue
            newGrid[destRow] = grid[srcRow].clone()
            destRow--
        }
        return copy(grid = newGrid) to fullRows.size
    }

    /** Ghost piece: parçayı olabilecek en alt pozisyona düşür */
    fun dropPosition(piece: Tetromino): Int {
        var testRow = piece.row
        while (true) {
            val test = piece.copy(row = testRow + 1)
            if (!isValidPosition(test)) break
            testRow++
        }
        return testRow
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TetrisBoard) return false
        return cols == other.cols && rows == other.rows && grid.contentDeepEquals(other.grid)
    }

    override fun hashCode(): Int {
        var result = cols
        result = 31 * result + rows
        result = 31 * result + grid.contentDeepHashCode()
        return result
    }
}

// ── Oyun State ───────────────────────────────────────────────────────────────

data class TetrisGameState(
    val board: TetrisBoard = TetrisBoard(),
    val activePiece: Tetromino? = null,
    val nextPiece: TetrominoType = TetrominoType.T,
    val score: Int = 0,
    val level: Int = 1,
    val linesCleared: Int = 0,
    val isRunning: Boolean = false,
    val isGameOver: Boolean = false,
    val elapsedMs: Long = 0L,
    // El pozisyonları (normalize [0..1]) — parmak imleci göstermek için
    val leftHandPos: androidx.compose.ui.geometry.Offset? = null,
    val rightHandPos: androidx.compose.ui.geometry.Offset? = null,
    // Satır silme animasyonu
    val clearingRows: List<Int> = emptyList(),
    val clearAnimProgress: Float = 0f,
    // Kontrol yardımı — ilk birkaç saniye göster
    val showControlHint: Boolean = true,
)

// ── Sabitler ─────────────────────────────────────────────────────────────────

const val BOARD_COLS = 10
const val BOARD_ROWS = 20
