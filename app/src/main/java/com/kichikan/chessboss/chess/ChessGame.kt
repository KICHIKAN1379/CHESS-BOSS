package com.kichikan.chessboss.chess
enum class Side { WHITE, BLACK; fun opposite()=if(this==WHITE) BLACK else WHITE }
data class Square(val row:Int,val col:Int){init{require(row in 0..7&&col in 0..7)}}
data class Move(val from:Square,val to:Square,val promotion:Char?=null,val enPassant:Boolean=false,val castle:Boolean=false)
enum class GameStatus{ACTIVE,CHECK,CHECKMATE,STALEMATE,RESIGNED_WHITE,RESIGNED_BLACK,TIMEOUT_WHITE,TIMEOUT_BLACK,DRAW_TIMEOUT,DRAW_CLAIMED,DRAW_AGREED,DRAW_FIVEFOLD_REPETITION,DRAW_SEVENTY_FIVE_MOVE,DRAW_INSUFFICIENT_MATERIAL}
class ChessGame internal constructor(private val b:Array<Char?>,var turn:Side,private var wk:Boolean,private var wq:Boolean,private var bk:Boolean,private var bq:Boolean,private var ep:Square?,private var halfmoveClock:Int=0){
 private data class Snapshot(val board:Array<Char?>,val turn:Side,val wk:Boolean,val wq:Boolean,val bk:Boolean,val bq:Boolean,val ep:Square?,val halfmoveClock:Int,val claimedDraw:Boolean,val terminalResult:GameStatus?,val recordsMove:Boolean)
 private val undoStack=mutableListOf<Snapshot>()
 private val playedMoves=mutableListOf<String>()
 private val repetitions=mutableMapOf<String,Int>()
 private var claimedDraw=false
 private var terminalResult:GameStatus?=null
 init { repetitions[positionKey()]=1 }
 fun history():List<String> = playedMoves.toList()
 fun undo():Boolean{
  val previous=undoStack.removeLastOrNull()?:return false
  if(previous.recordsMove){val currentKey=positionKey();val count=(repetitions[currentKey]?:1)-1
   if(count<=0)repetitions.remove(currentKey)else repetitions[currentKey]=count}
  previous.board.copyInto(b);turn=previous.turn;wk=previous.wk;wq=previous.wq;bk=previous.bk;bq=previous.bq;ep=previous.ep;halfmoveClock=previous.halfmoveClock;claimedDraw=previous.claimedDraw;terminalResult=previous.terminalResult
  if(previous.recordsMove&&playedMoves.isNotEmpty())playedMoves.removeAt(playedMoves.lastIndex)
  return true
 }
 private fun saveSnapshot(){undoStack+=Snapshot(b.copyOf(),turn,wk,wq,bk,bq,ep,halfmoveClock,claimedDraw,terminalResult,false)}
 private fun squareName(s:Square) = "${('a'.code+s.col).toChar()}${8-s.row}"
 companion object{fun newGame()=ChessGame(("rnbqkbnr"+"pppppppp"+".".repeat(32)+"PPPPPPPP"+"RNBQKBNR").map{if(it=='.')null else it}.toTypedArray(),Side.WHITE,true,true,true,true,null)}
 fun pieceAt(s:Square)=b[idx(s)]
 fun legalMoves(from:Square?=null):List<Move> = (0..63).flatMap{i->val p=b[i];if(p==null||side(p)!=turn) emptyList() else pseudo(sq(i))}.filter{from==null||it.from==from}.filter{m->val c=copy();c.apply(m);!c.inCheck(turn)}
 fun play(m:Move):Boolean{
  if(terminalResult!=null||claimedDraw||status() in setOf(GameStatus.CHECKMATE,GameStatus.STALEMATE,GameStatus.DRAW_FIVEFOLD_REPETITION,GameStatus.DRAW_SEVENTY_FIVE_MOVE,GameStatus.DRAW_INSUFFICIENT_MATERIAL))return false
  if(m !in legalMoves(m.from))return false
  undoStack+=Snapshot(b.copyOf(),turn,wk,wq,bk,bq,ep,halfmoveClock,claimedDraw,terminalResult,true)
  val suffix=m.promotion?.let{"=${it.uppercaseChar()}"}?:""
  playedMoves+="${squareName(m.from)}-${squareName(m.to)}$suffix"
  val movingPiece=pieceAt(m.from);val isCapture=m.enPassant||pieceAt(m.to)!=null
  halfmoveClock=if(movingPiece?.uppercaseChar()=='P'||isCapture)0 else halfmoveClock+1
  apply(m);turn=turn.opposite();claimedDraw=false;val key=positionKey();repetitions[key]=(repetitions[key]?:0)+1;return true
 }
 fun inCheck(s:Side=turn):Boolean{val k=(0..63).firstOrNull{b[it]==(if(s==Side.WHITE)'K' else 'k')}?:return true;return attacked(sq(k),s.opposite())}
 fun canClaimDraw():Boolean = !claimedDraw && status() in setOf(GameStatus.ACTIVE,GameStatus.CHECK) && ((repetitions[positionKey()]?:0)>=3 || halfmoveClock>=100)
 fun canClaimDrawByMove(move:Move):Boolean {
  if(claimedDraw||status() !in setOf(GameStatus.ACTIVE,GameStatus.CHECK)||move !in legalMoves(move.from))return false
  val candidate=searchCopy()
  if(!candidate.play(move))return false
  if(candidate.status() in setOf(GameStatus.CHECKMATE,GameStatus.STALEMATE,GameStatus.DRAW_FIVEFOLD_REPETITION,GameStatus.DRAW_SEVENTY_FIVE_MOVE,GameStatus.DRAW_INSUFFICIENT_MATERIAL))return false
  return (candidate.repetitions[candidate.positionKey()]?:0)>=3 || candidate.halfmoveClock>=100
 }
 fun claimDraw():Boolean { if(!canClaimDraw())return false;saveSnapshot();claimedDraw=true;return true }
 fun claimDrawByMove(move:Move):Boolean { if(!canClaimDrawByMove(move))return false;saveSnapshot();claimedDraw=true;return true }
 fun resign(side:Side=turn):Boolean {
  if(status() !in setOf(GameStatus.ACTIVE,GameStatus.CHECK))return false
  saveSnapshot();terminalResult=if(side==Side.WHITE)GameStatus.RESIGNED_WHITE else GameStatus.RESIGNED_BLACK
  return true
 }
 fun finishOnTime(flaggedSide:Side):Boolean {
  if(status() !in setOf(GameStatus.ACTIVE,GameStatus.CHECK))return false
  saveSnapshot()
  val winningSide=flaggedSide.opposite()
  terminalResult=if(!canPossiblyMate(winningSide))GameStatus.DRAW_TIMEOUT
   else if(flaggedSide==Side.WHITE)GameStatus.TIMEOUT_WHITE else GameStatus.TIMEOUT_BLACK
  return true
 }
 fun agreeDraw():Boolean {
  if(status() !in setOf(GameStatus.ACTIVE,GameStatus.CHECK))return false
  saveSnapshot();terminalResult=GameStatus.DRAW_AGREED
  return true
 }
 fun status():GameStatus{
  terminalResult?.let{return it}
  val check=inCheck();val moves=legalMoves().isNotEmpty()
  if(!moves)return if(check)GameStatus.CHECKMATE else GameStatus.STALEMATE
  if(insufficientMaterial())return GameStatus.DRAW_INSUFFICIENT_MATERIAL
  if((repetitions[positionKey()]?:0)>=5)return GameStatus.DRAW_FIVEFOLD_REPETITION
  if(halfmoveClock>=150)return GameStatus.DRAW_SEVENTY_FIVE_MOVE
  if(claimedDraw)return GameStatus.DRAW_CLAIMED
  return if(check)GameStatus.CHECK else GameStatus.ACTIVE
 }
 internal fun searchPositionKey():String = buildString {
  append(positionKey()).append("|hm=").append(halfmoveClock)
  append("|rep=")
  repetitions.toSortedMap().forEach{(key,count)->append(key).append(':').append(count).append(';')}
 }
 private fun positionKey():String = buildString {
  b.forEach{append(it?:'.')}
  append('|').append(turn)
  append('|').append(if(wk)'K' else '-').append(if(wq)'Q' else '-').append(if(bk)'k' else '-').append(if(bq)'q' else '-')
  append('|').append(effectiveEnPassantSquare()?.let{squareName(it)}?:'-')
 }
 private fun effectiveEnPassantSquare():Square? {
  val target=ep?:return null
  val sourceRow=target.row+(if(turn==Side.WHITE)1 else -1)
  for(col in listOf(target.col-1,target.col+1)){
   if(sourceRow !in 0..7||col !in 0..7)continue
   val from=Square(sourceRow,col);val pawn=b[idx(from)]?:continue
   if(pawn.uppercaseChar()!='P'||side(pawn)!=turn)continue
   val candidate=ChessGame(b.copyOf(),turn,wk,wq,bk,bq,null,halfmoveClock);candidate.apply(Move(from,target,enPassant=true))
   if(!candidate.inCheck(turn))return target
  }
  return null
 }
 private fun canPossiblyMate(side:Side):Boolean {
  val ownPieces=b.indices.mapNotNull{i->b[i]?.takeIf{pieceSide(it)==side}?.let{it to sq(i)}}
   .filter{it.first.uppercaseChar()!='K'}
  val opposingPieces=b.filterNotNull().filter{pieceSide(it)==side.opposite()&&it.uppercaseChar()!='K'}
  if(ownPieces.isEmpty())return false
  if(ownPieces.any{it.first.uppercaseChar() in setOf('P','R','Q')})return true
  val bishops=ownPieces.filter{it.first.uppercaseChar()=='B'}
  val knights=ownPieces.count{it.first.uppercaseChar()=='N'}
  if(bishops.isNotEmpty()&&knights>0)return true
  if(knights>=2)return true
  if(bishops.map{(_,square)->(square.row+square.col)%2}.toSet().size>=2)return true
  // A lone minor piece cannot mate a bare king, but opposing material can
  // participate in a legal mating position (for example by blocking an escape).
  return opposingPieces.isNotEmpty()
 }
 private fun insufficientMaterial():Boolean{
  val pieces=b.filterNotNull().filter{it.uppercaseChar()!='K'}
  if(pieces.isEmpty())return true
  if(pieces.any{it.uppercaseChar()=='P'||it.uppercaseChar()=='R'||it.uppercaseChar()=='Q'})return false
  if(pieces.size==1)return pieces[0].uppercaseChar()=='B'||pieces[0].uppercaseChar()=='N'
  if(pieces.all{it.uppercaseChar()=='B'}){
   val bishopSquares=b.indices.filter{b[it]?.uppercaseChar()=='B'}
   val colors=bishopSquares.map{(it/8+it%8)%2}.toSet()
   return colors.size==1
  }
  return false
 }
 private fun pseudo(f:Square):List<Move>{
  val p=b[idx(f)]?:return emptyList();val side=side(p);val out=mutableListOf<Move>()
  fun add(r:Int,c:Int,promo:Char?=null,pass:Boolean=false,castle:Boolean=false){if(r !in 0..7||c !in 0..7)return;val t=b[r*8+c];if((t==null||side(t)!=side)&&t?.uppercaseChar()!='K')out+=Move(f,Square(r,c),promo,pass,castle)}
  when(p.uppercaseChar()){
   'P'->{val d=if(side==Side.WHITE)-1 else 1;val start=if(side==Side.WHITE)6 else 1;val last=if(side==Side.WHITE)0 else 7;val r=f.row+d
    if(r in 0..7&&b[r*8+f.col]==null){if(r==last)"QRBN".forEach{add(r,f.col,if(side==Side.WHITE)it else it.lowercaseChar())}else{add(r,f.col);val rr=f.row+2*d;if(f.row==start&&b[rr*8+f.col]==null)add(rr,f.col)}}
    for(dc in listOf(-1,1)){val rr=f.row+d;val cc=f.col+dc;if(rr in 0..7&&cc in 0..7){val t=b[rr*8+cc];if(t!=null&&side(t)!=side&&t.uppercaseChar()!='K'){if(rr==last)"QRBN".forEach{add(rr,cc,if(side==Side.WHITE)it else it.lowercaseChar())}else add(rr,cc)}else if(ep==Square(rr,cc))add(rr,cc,pass=true)}}
   }
   'N'->listOf(-2 to -1,-2 to 1,-1 to -2,-1 to 2,1 to -2,1 to 2,2 to -1,2 to 1).forEach{add(f.row+it.first,f.col+it.second)}
   'B','R','Q'->{val dirs=when(p.uppercaseChar()){'B'->listOf(-1 to -1,-1 to 1,1 to -1,1 to 1);'R'->listOf(-1 to 0,1 to 0,0 to -1,0 to 1);else->listOf(-1 to -1,-1 to 1,1 to -1,1 to 1,-1 to 0,1 to 0,0 to -1,0 to 1)}
    dirs.forEach{(dr,dc)->var r=f.row+dr;var c=f.col+dc;while(r in 0..7&&c in 0..7){val t=b[r*8+c];if(t==null)add(r,c)else{if(side(t)!=side)add(r,c);break};r+=dr;c+=dc}}
   }
   'K'->{for(dr in -1..1)for(dc in -1..1)if(dr!=0||dc!=0)add(f.row+dr,f.col+dc);val home=if(side==Side.WHITE)7 else 0;val kr=if(side==Side.WHITE)wk else bk;val qr=if(side==Side.WHITE)wq else bq
    if(f==Square(home,4)&&!inCheck(side)){val rook=if(side==Side.WHITE)'R' else 'r'
     if(kr&&b[home*8+5]==null&&b[home*8+6]==null&&b[home*8+7]==rook&&!attacked(Square(home,5),side.opposite())&&!attacked(Square(home,6),side.opposite()))add(home,6,castle=true)
     if(qr&&b[home*8+1]==null&&b[home*8+2]==null&&b[home*8+3]==null&&b[home*8]==rook&&!attacked(Square(home,3),side.opposite())&&!attacked(Square(home,2),side.opposite()))add(home,2,castle=true)
    }
   }
  };return out
 }
 private fun attacked(t:Square,by:Side):Boolean{for(i in 0..63){val p=b[i]?:continue;if(side(p)!=by)continue;val f=sq(i);val dr=t.row-f.row;val dc=t.col-f.col
  when(p.uppercaseChar()){
   'P'->if(dr==(if(by==Side.WHITE)-1 else 1)&&kotlin.math.abs(dc)==1)return true
   'N'->if((kotlin.math.abs(dr)==2&&kotlin.math.abs(dc)==1)||(kotlin.math.abs(dr)==1&&kotlin.math.abs(dc)==2))return true
   'K'->if(maxOf(kotlin.math.abs(dr),kotlin.math.abs(dc))==1)return true
   'B','R','Q'->{val diag=kotlin.math.abs(dr)==kotlin.math.abs(dc)&&dr!=0;val straight=(dr==0) xor (dc==0);val match=when(p.uppercaseChar()){'B'->diag;'R'->straight;else->diag||straight}
    if(match){val sr=dr.compareTo(0);val sc=dc.compareTo(0);var r=f.row+sr;var c=f.col+sc;var clear=true;while(r!=t.row||c!=t.col){if(b[r*8+c]!=null){clear=false;break};r+=sr;c+=sc};if(clear)return true}}
  }
 };return false}
 private fun apply(m:Move){val fi=idx(m.from);val ti=idx(m.to);val p=b[fi]?:return;if(m.enPassant)b[m.from.row*8+m.to.col]=null;b[fi]=null;b[ti]=m.promotion?:p
  if(m.castle){val r=m.from.row;if(m.to.col==6){b[r*8+5]=b[r*8+7];b[r*8+7]=null}else{b[r*8+3]=b[r*8];b[r*8]=null}}
  if(p=='K'){wk=false;wq=false};if(p=='k'){bk=false;bq=false};if(m.from==Square(7,0)||m.to==Square(7,0))wq=false;if(m.from==Square(7,7)||m.to==Square(7,7))wk=false;if(m.from==Square(0,0)||m.to==Square(0,0))bq=false;if(m.from==Square(0,7)||m.to==Square(0,7))bk=false
  ep=if(p.uppercaseChar()=='P'&&kotlin.math.abs(m.to.row-m.from.row)==2)Square((m.to.row+m.from.row)/2,m.from.col)else null
 }
 internal fun searchCopy():ChessGame{
  val result=ChessGame(b.copyOf(),turn,wk,wq,bk,bq,ep,halfmoveClock)
  result.repetitions.clear();result.repetitions.putAll(repetitions);result.claimedDraw=claimedDraw;result.terminalResult=terminalResult
  return result
 }
 private fun copy()=searchCopy()
 private fun pieceSide(p:Char)=if(p.isUpperCase())Side.WHITE else Side.BLACK
 private fun side(p:Char)=if(p.isUpperCase())Side.WHITE else Side.BLACK
 private fun idx(s:Square)=s.row*8+s.col
 private fun sq(i:Int)=Square(i/8,i%8)
}