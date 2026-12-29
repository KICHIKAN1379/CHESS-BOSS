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
 @Test fun allowsBothCastlesWhenPathIsClearAndSafe(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[56]='R';b[63]='R';b[4]='k'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,true,true,false,false,null)
  val moves=g.legalMoves(Square(7,4))
  assertTrue(moves.any{it.to==Square(7,6)&&it.castle})
  assertTrue(moves.any{it.to==Square(7,2)&&it.castle})
 }
 @Test fun offersFourPromotionChoices(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[8]='P'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null)
  val promotions=g.legalMoves(Square(1,0)).filter{it.to==Square(0,0)}
  assertEquals(4,promotions.size)
  assertTrue(promotions.any{it.promotion=='Q'})
 }
 @Test fun recordsMovesAndUndoRestoresBoardAndTurn(){
  val g=ChessGame.newGame()
  val first=Move(Square(6,4),Square(4,4))
  assertTrue(g.play(first))
  assertEquals(listOf("e2-e4"),g.history())
  assertTrue(g.undo())
  assertEquals('P',g.pieceAt(Square(6,4)))
  assertNull(g.pieceAt(Square(4,4)))
  assertEquals(Side.WHITE,g.turn)
  assertTrue(g.history().isEmpty())
  assertFalse(g.undo())
 }
 @Test fun undoRestoresEnPassantOpportunity(){
  val g=ChessGame.newGame()
  assertTrue(g.play(Move(Square(6,4),Square(4,4))))
  assertTrue(g.play(Move(Square(1,0),Square(2,0))))
  assertTrue(g.play(Move(Square(4,4),Square(3,4))))
  assertTrue(g.play(Move(Square(1,3),Square(3,3))))
  val enPassant=g.legalMoves(Square(3,4)).firstOrNull{it.to==Square(2,3)&&it.enPassant}
  assertNotNull(enPassant)
  assertTrue(g.play(enPassant!!))
  assertTrue(g.undo())
  assertTrue(g.legalMoves(Square(3,4)).any{it.to==Square(2,3)&&it.enPassant})
 }
 @Test fun undoRestoresCastlingRights(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[56]='R';b[63]='R'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,true,true,false,false,null)
  assertTrue(g.play(Move(Square(7,7),Square(6,7))))
  assertTrue(g.undo())
  assertTrue(g.legalMoves(Square(7,4)).any{it.to==Square(7,6)&&it.castle})
 }
 @Test fun detectsThreefoldRepetition(){
  val g=ChessGame.newGame()
  repeat(2){
   assertTrue(g.play(Move(Square(7,6),Square(5,5))))
   assertTrue(g.play(Move(Square(0,6),Square(2,5))))
   assertTrue(g.play(Move(Square(5,5),Square(7,6))))
   assertTrue(g.play(Move(Square(2,5),Square(0,6))))
  }
  assertTrue(g.canClaimDraw())
  assertEquals(GameStatus.ACTIVE,g.status())
  assertTrue(g.claimDraw())
  assertEquals(GameStatus.DRAW_CLAIMED,g.status())
 }
 @Test fun detectsFiftyMoveRule(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[56]='R'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null,99)
  assertTrue(g.play(Move(Square(7,0),Square(6,0))))
  assertTrue(g.canClaimDraw())
  assertEquals(GameStatus.ACTIVE,g.status())
  assertTrue(g.claimDraw())
  assertEquals(GameStatus.DRAW_CLAIMED,g.status())
 }
 @Test fun detectsInsufficientMaterial(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null)
  assertEquals(GameStatus.DRAW_INSUFFICIENT_MATERIAL,g.status())
 }
 @Test fun undoRestoresRepetitionAndHalfmoveState(){
  val g=ChessGame.newGame()
  assertTrue(g.play(Move(Square(7,6),Square(5,5))))
  assertTrue(g.play(Move(Square(0,6),Square(2,5))))
  assertTrue(g.play(Move(Square(5,5),Square(7,6))))
  assertTrue(g.play(Move(Square(2,5),Square(0,6))))
  assertEquals(GameStatus.ACTIVE,g.status())
  assertTrue(g.undo())
  assertEquals(Side.BLACK,g.turn)
  assertEquals(GameStatus.ACTIVE,g.status())
 }


 @Test fun detectsAutomaticFivefoldRepetition(){
  val g=ChessGame.newGame()
  repeat(4){
   assertTrue(g.play(Move(Square(7,6),Square(5,5))))
   assertTrue(g.play(Move(Square(0,6),Square(2,5))))
   assertTrue(g.play(Move(Square(5,5),Square(7,6))))
   assertTrue(g.play(Move(Square(2,5),Square(0,6))))
  }
  assertEquals(GameStatus.DRAW_FIVEFOLD_REPETITION,g.status())
  assertFalse(g.canClaimDraw())
 }
 @Test fun detectsAutomaticSeventyFiveMoveRule(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[56]='R'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null,149)
  assertFalse(g.canClaimDrawByMove(Move(Square(7,0),Square(6,0))))
  assertTrue(g.play(Move(Square(7,0),Square(6,0))))
  assertEquals(GameStatus.DRAW_SEVENTY_FIVE_MOVE,g.status())
 }
 @Test fun claimableDrawIsRestoredByUndo(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[56]='R'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null,99)
  assertTrue(g.play(Move(Square(7,0),Square(6,0))))
  assertTrue(g.claimDraw())
  assertEquals(GameStatus.DRAW_CLAIMED,g.status())
  assertTrue(g.undo())
  assertEquals(GameStatus.ACTIVE,g.status())
 }
 @Test fun kingAndTwoKnightsVersusKingIsNotAutomaticallyDrawn(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[57]='N';b[42]='N'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null)
  assertEquals(GameStatus.ACTIVE,g.status())
 }

 @Test fun timeoutAgainstTwoKnightsIsNotAutomaticallyDrawn(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[1]='n';b[18]='n'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null)
  assertTrue(g.finishOnTime(Side.WHITE))
  assertEquals(GameStatus.TIMEOUT_WHITE,g.status())
 }

 @Test fun resignationEndsGameAndRejectsFurtherMoves(){
  val g=ChessGame.newGame()
  assertTrue(g.resign(Side.WHITE))
  assertEquals(GameStatus.RESIGNED_WHITE,g.status())
  assertFalse(g.play(Move(Square(6,4),Square(4,4))))
 }
 @Test fun agreedDrawEndsGameAndCanBeUndone(){
  val g=ChessGame.newGame()
  assertTrue(g.play(Move(Square(6,4),Square(4,4))))
  assertTrue(g.agreeDraw())
  assertEquals(GameStatus.DRAW_AGREED,g.status())
  assertFalse(g.play(Move(Square(1,4),Square(3,4))))
  assertTrue(g.undo())
  assertEquals(GameStatus.ACTIVE,g.status())
 }
 @Test fun resignationCanBeUndone(){
  val g=ChessGame.newGame()
  assertTrue(g.resign(Side.WHITE))
  assertTrue(g.undo())
  assertEquals(GameStatus.ACTIVE,g.status())
 }

 @Test fun deadPositionIsAlreadyDrawnBeforeTimeout(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[57]='N'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null)
  assertEquals(GameStatus.DRAW_INSUFFICIENT_MATERIAL,g.status())
  assertFalse(g.finishOnTime(Side.WHITE))
 }
 @Test fun timeoutIsDrawWhenOnlyFlaggedSideHasMatingMaterial(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[56]='R'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null)
  assertTrue(g.finishOnTime(Side.WHITE))
  assertEquals(GameStatus.DRAW_TIMEOUT,g.status())
 }

 @Test fun timeoutCanBeWonByMinorPieceWhenFlaggedSideHasMaterialToAssist(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[57]='b';b[8]='P'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null)
  assertTrue(g.finishOnTime(Side.WHITE))
  assertEquals(GameStatus.TIMEOUT_WHITE,g.status())
 }

 @Test fun timeoutIsDrawWhenNonFlaggingSideHasOnlyKing(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[56]='R'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null)
  assertTrue(g.finishOnTime(Side.WHITE))
  assertEquals(GameStatus.DRAW_TIMEOUT,g.status())
 }

 @Test fun timeoutAwardsWinWhenNonFlaggingSideHasRook(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[0]='r'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null)
  assertTrue(g.finishOnTime(Side.WHITE))
  assertEquals(GameStatus.TIMEOUT_WHITE,g.status())
 }
 @Test fun timeoutResultCanBeUndone(){
  val g=ChessGame.newGame()
  assertTrue(g.finishOnTime(Side.WHITE))
  assertTrue(g.undo())
  assertEquals(GameStatus.ACTIVE,g.status())
 }

 @Test fun canClaimFiftyMoveDrawBeforeMakingTheHundredthHalfMove(){
  val b=MutableList<Char?>(64){null};b[60]='K';b[4]='k';b[56]='R'
  val g=ChessGame(b.toTypedArray(),Side.WHITE,false,false,false,false,null,99)
  val intended=Move(Square(7,0),Square(6,0))
  assertTrue(g.canClaimDrawByMove(intended))
  assertTrue(g.claimDrawByMove(intended))
  assertEquals(GameStatus.DRAW_CLAIMED,g.status())
  assertEquals('R',g.pieceAt(Square(7,0)))
 }
 @Test fun canClaimThreefoldByIntendedMove(){
  val g=ChessGame.newGame()
  assertTrue(g.play(Move(Square(7,6),Square(5,5))))
  assertTrue(g.play(Move(Square(0,6),Square(2,5))))
  assertTrue(g.play(Move(Square(5,5),Square(7,6))))
  assertTrue(g.play(Move(Square(2,5),Square(0,6))))
  assertTrue(g.play(Move(Square(7,6),Square(5,5))))
  assertTrue(g.play(Move(Square(0,6),Square(2,5))))
  assertTrue(g.play(Move(Square(5,5),Square(7,6))))
  val intended=Move(Square(2,5),Square(0,6))
  assertTrue(g.canClaimDrawByMove(intended))
  assertTrue(g.claimDrawByMove(intended))
  assertEquals(GameStatus.DRAW_CLAIMED,g.status())
  assertEquals('n',g.pieceAt(Square(2,5)))
 }
}
