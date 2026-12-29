package com.kichikan.chessboss.chess

enum class AiDifficulty(val searchDepth: Int) {
    EASY(1),
    MEDIUM(2),
    HARD(3)
}

/**
 * Small, fully offline chess opponent using material/position evaluation
 * and alpha-beta minimax. Search mutates only through play()/undo(), so
 * the supplied game is restored before chooseMove returns.
 */
class ChessAi {
    private companion object {
        const val MATE_SCORE = 100_000
        val VALUES = mapOf('P' to 100, 'N' to 320, 'B' to 335, 'R' to 500, 'Q' to 900, 'K' to 20_000)
    }

    fun chooseMove(game: ChessGame, difficulty: AiDifficulty): Move? {
        val position = game.searchCopy()
        if (position.status() in setOf(GameStatus.CHECKMATE, GameStatus.STALEMATE, GameStatus.RESIGNED_WHITE, GameStatus.RESIGNED_BLACK, GameStatus.TIMEOUT_WHITE, GameStatus.TIMEOUT_BLACK, GameStatus.DRAW_TIMEOUT, GameStatus.DRAW_AGREED, GameStatus.DRAW_CLAIMED, GameStatus.DRAW_FIVEFOLD_REPETITION, GameStatus.DRAW_SEVENTY_FIVE_MOVE, GameStatus.DRAW_INSUFFICIENT_MATERIAL)) return null
        val aiSide = position.turn
        val moves = orderedMoves(position)
        if (moves.isEmpty()) return null

        var bestMove: Move? = null
        var bestScore = Int.MIN_VALUE
        var alpha = Int.MIN_VALUE + 1
        val beta = Int.MAX_VALUE
        for (move in moves) {
            if (!position.play(move)) continue
            val score = search(position, difficulty.searchDepth - 1, alpha, beta, aiSide, 1)
            position.undo()
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
            alpha = maxOf(alpha, bestScore)
        }
        return bestMove
    }

    private fun search(
        game: ChessGame,
        depth: Int,
        alphaStart: Int,
        betaStart: Int,
        aiSide: Side,
        ply: Int
    ): Int {
        val status = game.status()
        if (status == GameStatus.CHECKMATE) {
            return if (game.turn == aiSide) -MATE_SCORE + ply else MATE_SCORE - ply
        }
        if (status == GameStatus.STALEMATE || status == GameStatus.RESIGNED_WHITE || status == GameStatus.RESIGNED_BLACK || status == GameStatus.TIMEOUT_WHITE || status == GameStatus.TIMEOUT_BLACK || status == GameStatus.DRAW_TIMEOUT || status == GameStatus.DRAW_AGREED || status == GameStatus.DRAW_CLAIMED || status == GameStatus.DRAW_FIVEFOLD_REPETITION || status == GameStatus.DRAW_SEVENTY_FIVE_MOVE || status == GameStatus.DRAW_INSUFFICIENT_MATERIAL) return 0
        if (depth <= 0) return evaluate(game, aiSide)

        val maximizing = game.turn == aiSide
        var alpha = alphaStart
        var beta = betaStart
        var best = if (maximizing) Int.MIN_VALUE + 1 else Int.MAX_VALUE
        for (move in orderedMoves(game)) {
            if (!game.play(move)) continue
            val score = search(game, depth - 1, alpha, beta, aiSide, ply + 1)
            game.undo()
            if (maximizing) {
                best = maxOf(best, score)
                alpha = maxOf(alpha, best)
            } else {
                best = minOf(best, score)
                beta = minOf(beta, best)
            }
            if (beta <= alpha) break
        }
        return best
    }

    private fun orderedMoves(game: ChessGame): List<Move> =
        game.legalMoves().sortedByDescending { move ->
            val captured = game.pieceAt(move.to)?.uppercaseChar()?.let { VALUES[it] } ?: 0
            val attacker = game.pieceAt(move.from)?.uppercaseChar()?.let { VALUES[it] } ?: 0
            (if (move.enPassant) 100 else captured) * 10 - attacker +
                (move.promotion?.uppercaseChar()?.let { VALUES[it] } ?: 0)
        }

    private fun evaluate(game: ChessGame, perspective: Side): Int {
        var score = 0
        for (row in 0..7) {
            for (col in 0..7) {
                val piece = game.pieceAt(Square(row, col)) ?: continue
                val side = if (piece.isUpperCase()) Side.WHITE else Side.BLACK
                val kind = piece.uppercaseChar()
                val material = VALUES[kind] ?: 0
                val centerDistance = kotlin.math.abs(3.5 - row) + kotlin.math.abs(3.5 - col)
                val centerBonus = when (kind) {
                    'N', 'B' -> ((7.0 - centerDistance) * 5).toInt()
                    'P' -> if (side == Side.WHITE) (6 - row) * 3 else (row - 1) * 3
                    else -> 0
                }
                val value = material + centerBonus
                score += if (side == perspective) value else -value
            }
        }
        return score
    }
}
