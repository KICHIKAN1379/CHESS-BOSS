package com.kichikan.chessboss.chess

import org.junit.Assert.*
import java.util.concurrent.CancellationException
import org.junit.Test

class ChessAiTest {
    @Test fun returnsALegalFallbackWhenSearchBudgetExpires() {
        val game = ChessGame.newGame()

        val move = ChessAi().chooseMove(
            game,
            AiDifficulty.HARD,
            timeBudgetMillis = 1
        )

        assertNotNull(move)
        assertTrue(move in game.legalMoves())
        assertTrue(game.history().isEmpty())
    }

    @Test fun cancelledSearchThrowsAndDoesNotChangeOriginalGame() {
        val game = ChessGame.newGame()
        val beforeTurn = game.turn
        val beforeHistory = game.history()
        val beforeBoard = (0..7).flatMap { row ->
            (0..7).map { col -> game.pieceAt(Square(row, col)) }
        }

        try {
            ChessAi().chooseMove(
                game,
                AiDifficulty.HARD,
                isCancelled = { true }
            )
            fail("Expected cancelled AI search to stop")
        } catch (_: CancellationException) {
            // Expected: cancellation must propagate to the calling coroutine.
        }

        val afterBoard = (0..7).flatMap { row ->
            (0..7).map { col -> game.pieceAt(Square(row, col)) }
        }
        assertEquals(beforeBoard, afterBoard)
        assertEquals(beforeTurn, game.turn)
        assertEquals(beforeHistory, game.history())
    }

    @Test fun returnsALegalMoveForEachDifficulty() {
        for (difficulty in AiDifficulty.values()) {
            val game = ChessGame.newGame()
            val move = ChessAi().chooseMove(game, difficulty)
            assertNotNull("Expected a move for $difficulty", move)
            assertTrue(move in game.legalMoves())
        }
    }

    @Test fun searchDoesNotChangeThePositionOrMoveHistory() {
        val game = ChessGame.newGame()
        game.play(Move(Square(6, 4), Square(4, 4)))
        game.play(Move(Square(1, 4), Square(3, 4)))
        val beforeBoard = (0..7).flatMap { row ->
            (0..7).map { col -> game.pieceAt(Square(row, col)) }
        }
        val beforeTurn = game.turn
        val beforeHistory = game.history()

        val move = ChessAi().chooseMove(game, AiDifficulty.MEDIUM)

        val afterBoard = (0..7).flatMap { row ->
            (0..7).map { col -> game.pieceAt(Square(row, col)) }
        }
        assertNotNull(move)
        assertEquals(beforeBoard, afterBoard)
        assertEquals(beforeTurn, game.turn)
        assertEquals(beforeHistory, game.history())
    }

    @Test fun returnsNullWhenThereAreNoLegalMoves() {
        val board = MutableList<Char?>(64) { null }
        board[0] = 'k'
        board[10] = 'Q'
        board[18] = 'K'
        val game = ChessGame(board.toTypedArray(), Side.BLACK, false, false, false, false, null)
        assertNull(ChessAi().chooseMove(game, AiDifficulty.EASY))
    }
    @Test fun doesNotMoveAfterInsufficientMaterialDraw() {
        val board = MutableList<Char?>(64) { null }
        board[60] = 'K'
        board[4] = 'k'
        val game = ChessGame(board.toTypedArray(), Side.WHITE, false, false, false, false, null)
        assertNull(ChessAi().chooseMove(game, AiDifficulty.EASY))
    }

    @Test fun findsMateInOne() {
        val board = MutableList<Char?>(64) { null }
        board[Square(2, 5).row * 8 + Square(2, 5).col] = 'K'
        board[Square(2, 6).row * 8 + Square(2, 6).col] = 'Q'
        board[Square(0, 7).row * 8 + Square(0, 7).col] = 'k'
        val game = ChessGame(board.toTypedArray(), Side.WHITE, false, false, false, false, null)

        val move = ChessAi().chooseMove(game, AiDifficulty.EASY)

        assertEquals(Move(Square(2, 6), Square(1, 6)), move)
        assertTrue(game.play(move!!))
        assertEquals(GameStatus.CHECKMATE, game.status())
    }

    @Test fun capturesAnUndefendedQueenWhenAvailable() {
        val board = MutableList<Char?>(64) { null }
        board[Square(0, 0).row * 8 + Square(0, 0).col] = 'q'
        board[Square(0, 7).row * 8 + Square(0, 7).col] = 'k'
        board[Square(7, 0).row * 8 + Square(7, 0).col] = 'R'
        board[Square(7, 4).row * 8 + Square(7, 4).col] = 'K'
        val game = ChessGame(board.toTypedArray(), Side.WHITE, false, false, false, false, null)

        val move = ChessAi().chooseMove(game, AiDifficulty.EASY)

        assertEquals(Move(Square(7, 0), Square(0, 0)), move)
    }

    @Test fun movesQueenOutOfAnEnemyRooksLineOfAttack() {
        val board = MutableList<Char?>(64) { null }
        board[Square(7, 0).row * 8 + Square(7, 0).col] = 'K'
        board[Square(4, 4).row * 8 + Square(4, 4).col] = 'Q'
        board[Square(1, 5).row * 8 + Square(1, 5).col] = 'k' // Protects the rook on e8
        board[Square(0, 4).row * 8 + Square(0, 4).col] = 'r'
        val game = ChessGame(board.toTypedArray(), Side.WHITE, false, false, false, false, null)

        val move = ChessAi().chooseMove(game, AiDifficulty.MEDIUM)

        assertNotNull(move)
        assertEquals(Square(4, 4), move!!.from)
        assertNotEquals("The queen must leave the rook's e-file", 4, move.to.col)
    }

    @Test fun capturesAnUndefendedQueenWhenInCheck() {
        val board = MutableList<Char?>(64) { null }
        board[Square(7, 7).row * 8 + Square(7, 7).col] = 'K'
        board[Square(7, 0).row * 8 + Square(7, 0).col] = 'R'
        board[Square(0, 7).row * 8 + Square(0, 7).col] = 'k'
        board[Square(0, 0).row * 8 + Square(0, 0).col] = 'q'
        val game = ChessGame(board.toTypedArray(), Side.WHITE, false, false, false, false, null)

        val move = ChessAi().chooseMove(game, AiDifficulty.EASY)

        assertEquals(Move(Square(7, 0), Square(0, 0)), move)
        assertTrue(game.play(move!!))
        assertEquals('R', game.pieceAt(Square(0, 0)))
    }

}
