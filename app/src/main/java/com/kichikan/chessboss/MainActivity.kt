package com.kichikan.chessboss

import android.os.Bundle
import com.kichikan.chessboss.chess.AiDifficulty
import com.kichikan.chessboss.chess.ChessAi
import com.kichikan.chessboss.chess.ChessGame
import com.kichikan.chessboss.chess.GameStatus
import com.kichikan.chessboss.chess.Move
import com.kichikan.chessboss.chess.Side
import com.kichikan.chessboss.chess.Square

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ChessBossApp() }
    }
}

private enum class Screen { HOME, MODE, BOARD }

@Composable
private fun ChessBossApp() {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var isPersian by remember { mutableStateOf(true) }
    var vsAi by remember { mutableStateOf(false) }
    var difficulty by remember { mutableStateOf(AiDifficulty.MEDIUM) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFD8B46A),
            background = Color(0xFF101820),
            surface = Color(0xFF1B2732)
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF101820)) {
            when (screen) {
                Screen.HOME -> HomeScreen(
                    isPersian = isPersian,
                    onLanguageChange = { isPersian = !isPersian },
                    onPlay = { screen = Screen.MODE }
                )
                Screen.MODE -> ModeScreen(
                    isPersian = isPersian,
                    difficulty = difficulty,
                    onDifficultyChange = { difficulty = it },
                    onLocal = { vsAi = false; screen = Screen.BOARD },
                    onAi = { vsAi = true; screen = Screen.BOARD },
                    onBack = { screen = Screen.HOME }
                )
                Screen.BOARD -> BoardScreen(
                    isPersian = isPersian,
                    vsAi = vsAi,
                    difficulty = difficulty,
                    onBack = { screen = Screen.MODE }
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    isPersian: Boolean,
    onLanguageChange: () -> Unit,
    onPlay: () -> Unit
) {
    val title = if (isPersian) "CHESS-BOSS" else "CHESS-BOSS"
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onLanguageChange) {
                Text(if (isPersian) "EN  |  فارسی" else "فارسی  |  EN", color = Color(0xFFD8B46A))
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("♞", fontSize = 76.sp, color = Color(0xFFD8B46A))
        Spacer(Modifier.height(12.dp))
        Text(title, fontSize = 32.sp, fontWeight = FontWeight.Black, color = Color.White)
        Text(
            if (isPersian) "هوشمندانه بازی کن؛ عمیق‌تر یاد بگیر" else "Play smarter. Learn deeper.",
            color = Color(0xFFB7C2CC),
            fontSize = 15.sp
        )
        Spacer(Modifier.height(44.dp))
        MenuButton(if (isPersian) "بازی جدید" else "New game", onPlay)
        MenuButton(if (isPersian) "آموزش شطرنج" else "Learn chess", {})
        MenuButton(if (isPersian) "تمرین و پازل" else "Puzzles & practice", {})
        MenuButton(if (isPersian) "تنظیمات" else "Settings", {})
        Spacer(Modifier.height(32.dp))
        Text(
            if (isPersian) "نسخه آغازین • بازی آفلاین" else "Early build • Offline first",
            color = Color(0xFF71808D),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun MenuButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(54.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF263746),
            contentColor = Color.White
        )
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ModeScreen(
    isPersian: Boolean,
    difficulty: AiDifficulty,
    onDifficultyChange: (AiDifficulty) -> Unit,
    onLocal: () -> Unit,
    onAi: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(if (isPersian) "انتخاب نوع بازی" else "Choose game mode", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        MenuButton(if (isPersian) "دونفره روی یک دستگاه" else "Two players on one device", onLocal)
        Spacer(Modifier.height(18.dp))
        Text(if (isPersian) "سطح هوش مصنوعی" else "AI difficulty", color = Color(0xFFD8B46A), fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiDifficulty.values().forEach { level ->
                val label = when (level) {
                    AiDifficulty.EASY -> if (isPersian) "آسان" else "Easy"
                    AiDifficulty.MEDIUM -> if (isPersian) "متوسط" else "Medium"
                    AiDifficulty.HARD -> if (isPersian) "سخت" else "Hard"
                }
                FilterChip(
                    selected = difficulty == level,
                    onClick = { onDifficultyChange(level) },
                    label = { Text(label) }
                )
            }
        }
        MenuButton(if (isPersian) "بازی با هوش مصنوعی" else "Play against AI", onAi)
        TextButton(onClick = onBack) { Text(if (isPersian) "بازگشت" else "Back", color = Color(0xFFD8B46A)) }
    }
}

@Composable
private fun BoardScreen(isPersian:Boolean,vsAi:Boolean,difficulty:AiDifficulty,onBack:()->Unit){
 var game by remember { mutableStateOf(ChessGame.newGame()) }
 var selected by remember { mutableStateOf<Square?>(null) }
 var promotionChoices by remember { mutableStateOf<List<Move>>(emptyList()) }
 var actionDialog by remember { mutableStateOf<String?>(null) }
 var pendingClaimMove by remember { mutableStateOf<Move?>(null) }
 var revision by remember { mutableIntStateOf(0) }
 val clock=remember { com.kichikan.chessboss.chess.ChessClock().apply { start(Side.WHITE) } }
 val clockHistory=remember { mutableStateListOf<com.kichikan.chessboss.chess.ChessClock.State>() }
 var clockRevision by remember { mutableIntStateOf(0) }
 val legal=remember(selected,revision){selected?.let{game.legalMoves(it)}?:emptyList()}
 val status=remember(revision){game.status()}
 fun commitMove(move:Move){
  clockHistory.add(clock.snapshot())
  if(game.play(move)){clock.switchTurn(game.turn);clockRevision++;revision++;selected=null}
  else clockHistory.removeAt(clockHistory.lastIndex)
 }
 LaunchedEffect(clock,status) {
  while(true) { delay(1000); if(status==GameStatus.ACTIVE||status==GameStatus.CHECK){clock.advance(1000);clockRevision++;clock.flaggedSide?.let{if(game.finishOnTime(it))revision++}} }
 }
 LaunchedEffect(revision, vsAi, game.turn, status) {
  if(vsAi && game.turn==Side.BLACK && status !in setOf(GameStatus.CHECKMATE,GameStatus.STALEMATE,GameStatus.RESIGNED_WHITE,GameStatus.RESIGNED_BLACK,GameStatus.TIMEOUT_WHITE,GameStatus.TIMEOUT_BLACK,GameStatus.DRAW_TIMEOUT,GameStatus.DRAW_AGREED,GameStatus.DRAW_CLAIMED,GameStatus.DRAW_FIVEFOLD_REPETITION,GameStatus.DRAW_SEVENTY_FIVE_MOVE,GameStatus.DRAW_INSUFFICIENT_MATERIAL) && clock.flaggedSide==null) {
   // Snapshot on the UI coroutine before dispatching. The search must never
   // read a ChessGame instance that the clock/UI may mutate concurrently.
   val expectedRevision=revision
   val searchPosition=game.searchCopy()
   val aiJob=currentCoroutineContext()[Job]
   val aiMove=withContext(Dispatchers.Default){
    ChessAi().chooseMove(searchPosition,difficulty,isCancelled={aiJob?.isActive!=true})
   }
   val stillSameTurn=revision==expectedRevision && game.turn==Side.BLACK &&
    game.status() in setOf(GameStatus.ACTIVE,GameStatus.CHECK) && clock.flaggedSide==null
   if(aiMove!=null && stillSameTurn) {
    clockHistory.add(clock.snapshot())
    if(game.play(aiMove)) { clock.switchTurn(game.turn);clockRevision++;revision++ }
    else clockHistory.removeAt(clockHistory.lastIndex)
   }
  }
 }
 val glyph=mapOf('K' to "♔",'Q' to "♕",'R' to "♖",'B' to "♗",'N' to "♘",'P' to "♙",'k' to "♚",'q' to "♛",'r' to "♜",'b' to "♝",'n' to "♞",'p' to "♟")
 Column(Modifier.fillMaxSize().padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally){
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){TextButton(onClick=onBack){Text(if(isPersian)"بازگشت" else "Back")};Spacer(Modifier.weight(1f));Text(if(vsAi){if(isPersian)"بازی با هوش مصنوعی" else "Play vs AI"}else{if(isPersian)"بازی دونفره محلی" else "Local two-player"},color=Color.White,fontWeight=FontWeight.Bold)}
  Spacer(Modifier.height(12.dp))
  val whiteTime=clock.remaining(Side.WHITE)
  val blackTime=clock.remaining(Side.BLACK)
  fun formatTime(ms:Long)="${ms/60000}:${((ms%60000)/1000).toString().padStart(2,'0')}"
  Text((if(isPersian)"سفید  ${formatTime(whiteTime)}     |     سیاه  ${formatTime(blackTime)}" else "White  ${formatTime(whiteTime)}     |     Black  ${formatTime(blackTime)}") + if(clockRevision>=0) "" else "",color=if(clock.flaggedSide!=null)Color(0xFFFF8A80)else Color(0xFFB7C2CC),fontSize=16.sp,fontWeight=FontWeight.Bold)
  if(clock.flaggedSide!=null) Text(if(isPersian){if(clock.flaggedSide==Side.WHITE)"زمان سفید تمام شد" else "زمان سیاه تمام شد"}else{if(clock.flaggedSide==Side.WHITE)"White ran out of time" else "Black ran out of time"},color=Color(0xFFFF8A80))
  Text(when(status){GameStatus.CHECK->if(isPersian)"کیش!" else "Check!";GameStatus.CHECKMATE->if(isPersian)"کیش و مات" else "Checkmate";GameStatus.STALEMATE->if(isPersian)"پات؛ مساوی" else "Stalemate";GameStatus.RESIGNED_WHITE->if(isPersian)"سفید تسلیم شد؛ سیاه برنده است" else "White resigned; Black wins";GameStatus.RESIGNED_BLACK->if(isPersian)"سیاه تسلیم شد؛ سفید برنده است" else "Black resigned; White wins";GameStatus.TIMEOUT_WHITE->if(isPersian)"زمان سفید تمام شد؛ سیاه برنده است" else "White ran out of time; Black wins";GameStatus.TIMEOUT_BLACK->if(isPersian)"زمان سیاه تمام شد؛ سفید برنده است" else "Black ran out of time; White wins";GameStatus.DRAW_TIMEOUT->if(isPersian)"زمان تمام شد؛ وضعیت مساوی است" else "Time expired; draw";GameStatus.DRAW_AGREED->if(isPersian)"بازی با توافق مساوی شد" else "Draw by agreement";GameStatus.DRAW_CLAIMED->if(isPersian)"مساوی؛ ادعای تساوی پذیرفته شد" else "Draw claimed";GameStatus.DRAW_FIVEFOLD_REPETITION->if(isPersian)"مساوی خودکار؛ تکرار پنج‌باره وضعیت" else "Automatic draw: fivefold repetition";GameStatus.DRAW_SEVENTY_FIVE_MOVE->if(isPersian)"مساوی خودکار؛ قانون ۷۵ حرکت" else "Automatic draw: seventy-five-move rule";GameStatus.DRAW_INSUFFICIENT_MATERIAL->if(isPersian)"مساوی؛ مهره کافی برای مات وجود ندارد" else "Draw: insufficient mating material";else->if(game.turn==Side.WHITE){if(isPersian)"نوبت سفید" else "White to move"}else{if(isPersian)"نوبت سیاه" else "Black to move"}},color=if(status==GameStatus.CHECK||status==GameStatus.CHECKMATE)Color(0xFFFF8A80)else Color(0xFFD8B46A),fontSize=18.sp,fontWeight=FontWeight.Bold)
  Spacer(Modifier.height(16.dp))
  Column(Modifier.fillMaxWidth().aspectRatio(1f)){
   for(r in 0..7){Row(Modifier.weight(1f)){for(c in 0..7){val s=Square(r,c);val p=game.pieceAt(s);val chosen=selected==s;val target=legal.any{it.to==s};val base=if((r+c)%2==0)Color(0xFFE7DCC7)else Color(0xFF78917D);val tile=when{chosen->Color(0xFFE8C35D);target->Color(0xFF9ABF72);else->base}
    Box(Modifier.weight(1f).fillMaxHeight().background(tile).clickable{
     val from=selected
     if(from!=null&&clock.flaggedSide==null&&(status==GameStatus.ACTIVE||status==GameStatus.CHECK)&&(!vsAi||game.turn==Side.WHITE)){val candidates=game.legalMoves(from).filter{it.to==s}
      if(candidates.size>1&&candidates.all{it.promotion!=null})promotionChoices=candidates
      else {val move=candidates.firstOrNull();if(move!=null){if(game.canClaimDrawByMove(move))pendingClaimMove=move else commitMove(move)}
       else if((status==GameStatus.ACTIVE||status==GameStatus.CHECK)&&(!vsAi||game.turn==Side.WHITE)&&p!=null&&((p.isUpperCase()&&game.turn==Side.WHITE)||(p.isLowerCase()&&game.turn==Side.BLACK)))selected=s else selected=null}
     }else if((status==GameStatus.ACTIVE||status==GameStatus.CHECK)&&(!vsAi||game.turn==Side.WHITE)&&p!=null&&((p.isUpperCase()&&game.turn==Side.WHITE)||(p.isLowerCase()&&game.turn==Side.BLACK)))selected=s
    },contentAlignment=Alignment.Center){
     Text(glyph[p]?: "",fontSize=30.sp,color=if(p?.isUpperCase()==true)Color(0xFFFAFAF5)else Color(0xFF17212B))
     if(target&&p==null)Box(Modifier.size(10.dp).background(Color(0xFF405A3D),RoundedCornerShape(50)))
    }
   }}}
  }
  Spacer(Modifier.height(18.dp))
  Text(if(game.history().isEmpty())"حرکتی ثبت نشده" else game.history().takeLast(8).joinToString("   "),color=Color(0xFFB7C2CC),fontSize=12.sp)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
   if(game.canClaimDraw()) OutlinedButton(onClick={if(game.claimDraw()){revision++;selected=null;promotionChoices=emptyList()}}){Text(if(isPersian)"اعلام تساوی" else "Claim draw")}
   if(status==GameStatus.ACTIVE||status==GameStatus.CHECK) {
    OutlinedButton(onClick={actionDialog="draw"}){Text(if(isPersian)"توافق بر مساوی" else "Agree draw")}
    OutlinedButton(onClick={actionDialog="resign"}){Text(if(isPersian)"تسلیم" else "Resign")}
   }
   OutlinedButton(onClick={
     if(vsAi){if(game.undo()){game.undo();if(clockHistory.size>=2){val state=clockHistory[clockHistory.size-2];repeat(2){clockHistory.removeAt(clockHistory.lastIndex)};clock.restore(state)}else{clock.reset();clock.start(game.turn)}}}
     else if(game.undo()){if(clockHistory.isNotEmpty())clock.restore(clockHistory.removeAt(clockHistory.lastIndex))else clock.switchTurn(game.turn)}
     revision++;selected=null;promotionChoices=emptyList()
    } ,enabled=if(vsAi)game.history().size>=2 else game.history().isNotEmpty()){Text(if(isPersian)"بازگشت حرکت" else "Undo")}
   OutlinedButton(onClick={selected=null}){Text(if(isPersian)"لغو انتخاب" else "Clear")}
   Button(onClick={game=ChessGame.newGame();clock.reset();clock.start(Side.WHITE);clockHistory.clear();clockRevision++;selected=null;promotionChoices=emptyList();revision++}){Text(if(isPersian)"شروع دوباره" else "Restart")}
  }
  Spacer(Modifier.height(10.dp))
  Text(if(isPersian)"برای حرکت، مهره را انتخاب کن و خانه مقصد را بزن." else "Select a piece, then tap its destination.",color=Color(0xFFB7C2CC),fontSize=13.sp)
 }
 if(pendingClaimMove!=null){
  val intended=pendingClaimMove!!
  AlertDialog(
   onDismissRequest={pendingClaimMove=null},
   title={Text(if(isPersian)"امکان اعلام تساوی" else "Draw claim available")},
   text={Text(if(isPersian)"این حرکت باعث می‌شود شرایط قانونی اعلام تساوی برقرار شود. می‌توانی تساوی را اعلام کنی یا حرکت را اجرا کنی." else "This intended move makes a draw claim valid. You may claim the draw or play the move.")},
   confirmButton={Row{
    TextButton(onClick={if(game.claimDrawByMove(intended)){revision++;selected=null;promotionChoices=emptyList()};pendingClaimMove=null}){Text(if(isPersian)"اعلام تساوی" else "Claim draw")}
    TextButton(onClick={commitMove(intended);pendingClaimMove=null}){Text(if(isPersian)"اجرای حرکت" else "Play move")}
   }}
  )
 }
 if(actionDialog!=null){
  val resigning=actionDialog=="resign"
  AlertDialog(
   onDismissRequest={actionDialog=null},
   title={Text(if(resigning){if(isPersian)"تأیید تسلیم" else "Confirm resignation"}else{if(isPersian)"تأیید توافق بر مساوی" else "Confirm draw agreement"})},
   text={Text(if(resigning){if(isPersian)"با تسلیم، بازی به سود حریف پایان می‌یابد. ادامه می‌دهی؟" else "Resigning ends the game in your opponent's favor. Continue?"}else{if(isPersian)"این گزینه فقط وقتی درست است که هر دو بازیکن با مساوی موافق باشند." else "Use this only when both players agree to a draw."})},
   confirmButton={TextButton(onClick={
    if(resigning)game.resign(if(vsAi)Side.WHITE else game.turn) else game.agreeDraw()
    revision++;selected=null;promotionChoices=emptyList();actionDialog=null
   }){Text(if(isPersian)"تأیید" else "Confirm")}},
   dismissButton={TextButton(onClick={actionDialog=null}){Text(if(isPersian)"انصراف" else "Cancel")}}
  )
 }
 if(promotionChoices.isNotEmpty()){
  val symbols=mapOf('Q' to "♕",'R' to "♖",'B' to "♗",'N' to "♘",'q' to "♛",'r' to "♜",'b' to "♝",'n' to "♞")
  AlertDialog(
   onDismissRequest={promotionChoices=emptyList()},
   title={Text(if(isPersian)"مهرهٔ ارتقا را انتخاب کن" else "Choose promotion piece")},
   text={Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    promotionChoices.forEach{move->TextButton(onClick={
     if(game.canClaimDrawByMove(move))pendingClaimMove=move else commitMove(move);promotionChoices=emptyList()
    }){Text(symbols[move.promotion]?: "?",fontSize=30.sp)}}
   }},
   confirmButton={TextButton(onClick={promotionChoices=emptyList()}){Text(if(isPersian)"انصراف" else "Cancel")}}
  )
 }
}
