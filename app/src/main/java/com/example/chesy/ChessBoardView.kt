package com.example.chesy

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.min

class ChessBoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    // Board colors
    private val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chess_light)
    }
    private val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chess_dark)
    }

    // Selection + target highlight
    private val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x66FFD54F // selected square
        style = Paint.Style.FILL
    }
    private val targetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x6632CD32 // semi-transparent green for legal moves
        style = Paint.Style.FILL
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000000.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    // Piece paints
    private val pieceTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.BLACK
    }
    private val pieceOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000000.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 2f
        textAlign = Paint.Align.CENTER
    }
    private val whitePieceFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val whitePieceBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000000.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private var cellSize = 0f
    private val boardSize = 8

    enum class PieceType { KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN }
    data class Piece(val type: PieceType, val white: Boolean)

    private val board: Array<Array<Piece?>> = Array(boardSize) { arrayOfNulls(boardSize) }

    private var selected: Pair<Int, Int>? = null
    private var targets: List<Pair<Int, Int>> = emptyList() // legal moves for selected piece

    init {
        resetBoard()
        isClickable = true
        isFocusable = true
        contentDescription = "Chess board"
    }

    fun resetBoard() {
        for (r in 0 until boardSize) for (c in 0 until boardSize) board[r][c] = null

        // Black (top)
        for (c in 0 until boardSize) board[1][c] = Piece(PieceType.PAWN, false)
        board[0][0] = Piece(PieceType.ROOK, false);   board[0][7] = Piece(PieceType.ROOK, false)
        board[0][1] = Piece(PieceType.KNIGHT, false); board[0][6] = Piece(PieceType.KNIGHT, false)
        board[0][2] = Piece(PieceType.BISHOP, false); board[0][5] = Piece(PieceType.BISHOP, false)
        board[0][3] = Piece(PieceType.QUEEN, false)
        board[0][4] = Piece(PieceType.KING, false)

        // White (bottom)
        for (c in 0 until boardSize) board[6][c] = Piece(PieceType.PAWN, true)
        board[7][0] = Piece(PieceType.ROOK, true);    board[7][7] = Piece(PieceType.ROOK, true)
        board[7][1] = Piece(PieceType.KNIGHT, true);  board[7][6] = Piece(PieceType.KNIGHT, true)
        board[7][2] = Piece(PieceType.BISHOP, true);  board[7][5] = Piece(PieceType.BISHOP, true)
        board[7][3] = Piece(PieceType.QUEEN, true)
        board[7][4] = Piece(PieceType.KING, true)

        selected = null
        targets = emptyList()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        val size = min(w, h)
        setMeasuredDimension(size, size)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val side = min(w, h)
        cellSize = side / boardSize.toFloat()
        val ts = cellSize * 0.7f
        pieceTextPaint.textSize = ts
        pieceOutlinePaint.textSize = ts
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Squares
        for (row in 0 until boardSize) {
            for (col in 0 until boardSize) {
                val l = col * cellSize
                val t = row * cellSize
                val r = l + cellSize
                val b = t + cellSize
                val isDark = (row + col) % 2 == 1
                canvas.drawRect(l, t, r, b, if (isDark) darkPaint else lightPaint)
            }
        }

        // Selected highlight
        selected?.let { (sr, sc) ->
            val l = sc * cellSize
            val t = sr * cellSize
            canvas.drawRect(l, t, l + cellSize, t + cellSize, selPaint)
        }

        // Target highlights
        for ((tr, tc) in targets) {
            val l = tc * cellSize
            val t = tr * cellSize
            canvas.drawRect(l, t, l + cellSize, t + cellSize, targetPaint)
        }

        // Pieces (white with solid disc, black as symbol)
        val fm = pieceTextPaint.fontMetrics
        val textHeight = fm.descent - fm.ascent
        val textOffset = textHeight / 2 - fm.descent
        val pieceRadius = cellSize * 0.36f

        for (row in 0 until boardSize) {
            for (col in 0 until boardSize) {
                val p = board[row][col] ?: continue
                val symbol = pieceSymbol(p)
                val cx = col * cellSize + cellSize / 2f
                val cy = row * cellSize + cellSize / 2f + textOffset

                if (p.white) {
                    val ccx = col * cellSize + cellSize / 2f
                    val ccy = row * cellSize + cellSize / 2f
                    canvas.drawCircle(ccx, ccy, pieceRadius, whitePieceFillPaint)
                    canvas.drawCircle(ccx, ccy, pieceRadius, whitePieceBorderPaint)
                }

                canvas.drawText(symbol, cx, cy, pieceOutlinePaint)
                canvas.drawText(symbol, cx, cy, pieceTextPaint)
            }
        }

        // Border
        val side = cellSize * boardSize
        canvas.drawRect(0f, 0f, side, side, borderPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val col = (event.x / cellSize).toInt().coerceIn(0, boardSize - 1)
            val row = (event.y / cellSize).toInt().coerceIn(0, boardSize - 1)

            if (selected == null) {
                // Select only if a piece exists
                val p = board[row][col]
                if (p != null) {
                    selected = row to col
                    targets = when (p.type) {
                        PieceType.PAWN -> MoveRules.generatePawnMoves(board, row, col, p)
                        else -> emptyList() // other pieces: no moves yet
                    }
                    invalidate()
                    performClick()
                }
            } else {
                val (sr, sc) = selected!!

                // If tapped a target square -> move
                if (targets.any { it.first == row && it.second == col }) {
                    val moving = board[sr][sc]
                    board[row][col] = moving
                    board[sr][sc] = null
                    selected = null
                    targets = emptyList()
                    invalidate()
                    performClick()
                    return true
                }

                // If tapped another own square with a piece -> change selection
                val p = board[row][col]
                if (p != null) {
                    selected = row to col
                    targets = when (p.type) {
                        PieceType.PAWN -> MoveRules.generatePawnMoves(board, row, col, p)
                        else -> emptyList()
                    }
                    invalidate()
                    performClick()
                    return true
                }

                // Else: keep selection (tap on invalid empty square)
                invalidate()
                return true
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean = super.performClick()

    private fun pieceSymbol(p: Piece): String {
        return if (p.white) {
            when (p.type) {
                PieceType.KING   -> "♔"
                PieceType.QUEEN  -> "♕"
                PieceType.ROOK   -> "♖"
                PieceType.BISHOP -> "♗"
                PieceType.KNIGHT -> "♘"
                PieceType.PAWN   -> "♙"
            }
        } else {
            when (p.type) {
                PieceType.KING   -> "♚"
                PieceType.QUEEN  -> "♛"
                PieceType.ROOK   -> "♜"
                PieceType.BISHOP -> "♝"
                PieceType.KNIGHT -> "♞"
                PieceType.PAWN   -> "♟"
            }
        }
    }
}
