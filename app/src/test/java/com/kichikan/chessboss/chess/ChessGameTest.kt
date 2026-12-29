package com.kichikan.chessboss.chess
import org.junit.Assert.*
import org.junit.Test
class ChessGameTest{
 @Test fun initialPositionHasTwentyMoves(){val g=ChessGame.newGame();assertEquals(20,g.legalMoves().size);assertEquals(GameStatus.ACTIVE,g.status())}
 @Test fun pawnDoubleStepAndTurnChange(){val g=ChessGame.newGame();assertTrue(g.play(Move(Square(6,4),Square(4,4))));assertEquals(Side.BLACK,g.turn);assertTrue(g.play(Move(Square(1,4),Square(3,4))))}
 @Test fun rejectsIllegalAndWrongSideMoves(){val g=ChessGame.newGame();assertFalse(g.play(Move(Square(6,4),Square(3,4))));assertFalse(g.play(Move(Square(7,0),Square(5,0))));assertEquals(Side.WHITE,g.turn)}
 @Test fun supportsEnPassant(){val g=ChessGame.newGame();assertTrue(g.play(Move(Square(6,4),Square(4,4))));assertTrue(g.play(Move(Square(1,0),Square(2,0))));assertTrue(g.play(Move(Square(4,4),Square(3,4))));assertTrue(g.play(Move(Square(1,3),Square(3,3))));assertTrue(g.legalMoves(Square(3,4)).any{it.to==Square(2,3)&&it.enPassant})}
 @Test fun detectsFoolsMate(){val g=ChessGame.newGame();assertTrue(g.play(Move(Square(6,5),Square(5,5))));assertTrue(g.play(Move(Square(1,4),Square(3,4))));assertTrue(g.play(Move(Square(6,6),Square(4,6))));assertTrue(g.play(Move(Square(0,3),Square(4,7))));assertEquals(GameStatus.CHECKMATE,g.status())}
 @Test fun kingCannotMoveIntoRookAttack(){val b=MutableList<Char?>(64){null};b[60]='K';b[4]='r';b[0]='k';val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null);assertFalse(g.legalMoves(Square(7,4)).any{it.to==Square(6,4)})}
}