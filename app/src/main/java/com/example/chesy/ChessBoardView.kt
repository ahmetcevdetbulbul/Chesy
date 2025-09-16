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

    // Selection highlight
    private val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x66FFD54F  // semi-transparent yellow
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
        color = Color.BLACK   // draw symbols in black for readability
    }
    private val pieceOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000000.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 2f
        textAlign = Paint.Align.CENTER
    }
    private val whitePieceFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE   // solid white fill disk behind white pieces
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

    // board[row][col], row 0 is TOP, row 7 is BOTTOM
    private val board: Array<Array<Piece?>> = Array(boardSize) { arrayOfNulls(boardSize) }

    private var selected: Pair<Int, Int>? = null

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

        // Pieces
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
                    // Draw a white filled disc underneath to make it look solid
                    val ccx = col * cellSize + cellSize / 2f
                    val ccy = row * cellSize + cellSize / 2f
                    canvas.drawCircle(ccx, ccy, pieceRadius, whitePieceFillPaint)
                    canvas.drawCircle(ccx, ccy, pieceRadius, whitePieceBorderPaint)
                }

                // Draw symbol (black for readability)
                canvas.drawText(symbol, cx, cy, pieceOutlinePaint) // subtle outline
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
                if (board[row][col] != null) {
                    selected = row to col
                    invalidate()
                    performClick()
                }
            } else {
                val (sr, sc) = selected!!
                // Tap same square -> deselect
                if (sr == row && sc == col) {
                    selected = null
                    invalidate()
                    performClick()
                    return true
                }

                // ---- BASIC RULE: move ONLY to empty squares (no captures) ----
                if (board[row][col] == null) {
                    val moving = board[sr][sc]
                    board[row][col] = moving
                    board[sr][sc] = null
                }
                // else: destination occupied -> ignore move

                selected = null
                invalidate()
                performClick()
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
