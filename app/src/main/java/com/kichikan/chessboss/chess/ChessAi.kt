package com.kichikan.chessboss.chess

enum class AiDifficulty(val searchDepth: Int) {
    EASY(1),
    MEDIUM(2),
    HARD(3)
}

/**
 * Offline chess opponent using iterative deepening, alpha-beta minimax,
 * tactical move ordering and a bounded quiescence search.
 */
class ChessAi {
    private enum class Bound { EXACT, LOWER, UPPER }
    private data class TableEntry(val depth: Int, val score: Int, val bound: Bound, val bestMove: Move?)
    private val transpositionTable = HashMap<String, TableEntry>()

    private companion object {
        const val MATE_SCORE = 100_000
        const val MAX_QUIESCENCE_PLY = 6
        val VALUES = mapOf('P' to 100, 'N' to 320, 'B' to 335, 'R' to 500, 'Q' to 900, 'K' to 20_000)
        val TERMINAL_DRAW_OR_LOSS = setOf(
            GameStatus.CHECKMATE, GameStatus.STALEMATE,
            GameStatus.RESIGNED_WHITE, GameStatus.RESIGNED_BLACK,
            GameStatus.TIMEOUT_WHITE, GameStatus.TIMEOUT_BLACK,
            GameStatus.DRAW_TIMEOUT, GameStatus.DRAW_AGREED, GameStatus.DRAW_CLAIMED,
            GameStatus.DRAW_FIVEFOLD_REPETITION, GameStatus.DRAW_SEVENTY_FIVE_MOVE,
            GameStatus.DRAW_INSUFFICIENT_MATERIAL
        )
    }

    fun chooseMove(game: ChessGame, difficulty: AiDifficulty): Move? {
        val position = game.searchCopy()
        if (position.status() in TERMINAL_DRAW_OR_LOSS) return null
        val moves = orderedMoves(position)
        if (moves.isEmpty()) return null

        val aiSide = position.turn
        transpositionTable.clear()
        var bestMove: Move? = null

        // Keep the best completed iteration if a later, deeper one is interrupted
        // by a future time budget/cancellation mechanism.
        for (depth in 1..difficulty.searchDepth) {
            var iterationBest: Move? = null
            var iterationScore = Int.MIN_VALUE
            var alpha = Int.MIN_VALUE + 1
            for (move in moves) {
                if (!position.play(move)) continue
                val score = search(position, depth - 1, alpha, Int.MAX_VALUE, aiSide, 1)
                position.undo()
                if (score > iterationScore) {
                    iterationScore = score
                    iterationBest = move
                }
                alpha = maxOf(alpha, iterationScore)
            }
            if (iterationBest != null) bestMove = iterationBest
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
        if (status in TERMINAL_DRAW_OR_LOSS) return 0
        if (depth <= 0) return quiescence(game, alphaStart, betaStart, aiSide, ply, 0)

        val key = game.searchPositionKey()
        val alphaOriginal = alphaStart
        val betaOriginal = betaStart
        val cached = transpositionTable[key]
        if (cached != null && cached.depth >= depth) {
            when (cached.bound) {
                Bound.EXACT -> return cached.score
                Bound.LOWER -> if (cached.score >= betaStart) return cached.score
                Bound.UPPER -> if (cached.score <= alphaStart) return cached.score
            }
        }

        val maximizing = game.turn == aiSide
        var alpha = alphaStart
        var beta = betaStart
        var best = if (maximizing) Int.MIN_VALUE + 1 else Int.MAX_VALUE
        val moves = orderedMoves(game).let { ordered ->
            val preferred = cached?.bestMove
            if (preferred == null) ordered else listOf(preferred) + ordered.filter { it != preferred }
        }
        var bestMove: Move? = null
        for (move in moves) {
            if (!game.play(move)) continue
            val score = search(game, depth - 1, alpha, beta, aiSide, ply + 1)
            game.undo()
            if ((maximizing && score > best) || (!maximizing && score < best)) {
                best = score
                bestMove = move
            }
            if (maximizing) {
                alpha = maxOf(alpha, best)
            } else {
                beta = minOf(beta, best)
            }
            if (beta <= alpha) break
        }
        // Avoid caching mate-distance scores: they are ply-relative.
        if (kotlin.math.abs(best) < MATE_SCORE - 1_000) {
            val bound = when {
                best <= alphaOriginal -> Bound.UPPER
                best >= betaOriginal -> Bound.LOWER
                else -> Bound.EXACT
            }
            val old = transpositionTable[key]
            if (old == null || depth >= old.depth) {
                transpositionTable[key] = TableEntry(depth, best, bound, bestMove)
            }
        }
        return best
    }

    /**
     * Extends leaf evaluation through forcing captures/promotions so the
     * search is less likely to stop in the middle of an exchange.
     */
    private fun quiescence(
        game: ChessGame,
        alphaStart: Int,
        betaStart: Int,
        aiSide: Side,
        ply: Int,
        qPly: Int
    ): Int {
        val status = game.status()
        if (status == GameStatus.CHECKMATE) {
            return if (game.turn == aiSide) -MATE_SCORE + ply else MATE_SCORE - ply
        }
        if (status in TERMINAL_DRAW_OR_LOSS) return 0

        val maximizing = game.turn == aiSide
        val inCheck = game.inCheck()
        val standPat = evaluate(game, aiSide)
        if (qPly >= MAX_QUIESCENCE_PLY) {
            if (!inCheck) return standPat

            // Never stand pat while in check. At the quiescence boundary,
            // inspect every legal evasion one ply so the king can still escape
            // and forced mates are not hidden by the depth cap.
            var evasionBest = if (maximizing) Int.MIN_VALUE + 1 else Int.MAX_VALUE
            for (move in orderedMoves(game)) {
                if (!game.play(move)) continue
                val childStatus = game.status()
                val score = when {
                    childStatus == GameStatus.CHECKMATE ->
                        if (game.turn == aiSide) -MATE_SCORE + ply + 1 else MATE_SCORE - ply - 1
                    childStatus in TERMINAL_DRAW_OR_LOSS -> 0
                    else -> evaluate(game, aiSide)
                }
                game.undo()
                evasionBest = if (maximizing) maxOf(evasionBest, score) else minOf(evasionBest, score)
            }
            return evasionBest
        }

        var alpha = alphaStart
        var beta = betaStart
        var best = if (maximizing) Int.MIN_VALUE + 1 else Int.MAX_VALUE

        if (!inCheck) {
            best = standPat
            if (maximizing) {
                if (standPat >= beta) return standPat
                alpha = maxOf(alpha, standPat)
            } else {
                if (standPat <= alpha) return standPat
                beta = minOf(beta, standPat)
            }
        }

        val candidates = orderedMoves(game).filter { move ->
            inCheck || move.promotion != null || move.enPassant || game.pieceAt(move.to) != null
        }
        if (candidates.isEmpty()) return if (inCheck) {
            // A checked side with no legal evasion is checkmated.
            if (maximizing) -MATE_SCORE + ply else MATE_SCORE - ply
        } else best

        for (move in candidates) {
            if (!game.play(move)) continue
            val score = quiescence(game, alpha, beta, aiSide, ply + 1, qPly + 1)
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
