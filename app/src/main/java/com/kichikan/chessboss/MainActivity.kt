package com.kichikan.chessboss

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

private enum class Screen { HOME, BOARD }

@Composable
private fun ChessBossApp() {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var isPersian by remember { mutableStateOf(true) }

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
                    onPlay = { screen = Screen.BOARD }
                )
                Screen.BOARD -> BoardScreen(
                    isPersian = isPersian,
                    onBack = { screen = Screen.HOME }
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
private fun BoardScreen(isPersian: Boolean, onBack: () -> Unit) {
    val initial = listOf(
        listOf("♜", "♞", "♝", "♛", "♚", "♝", "♞", "♜"),
        List(8) { "♟" },
        List(8) { "" }, List(8) { "" }, List(8) { "" }, List(8) { "" },
        List(8) { "♙" },
        listOf("♖", "♘", "♗", "♕", "♔", "♗", "♘", "♖")
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text(if (isPersian) "بازگشت" else "Back") }
            Spacer(Modifier.weight(1f))
            Text(if (isPersian) "بازی دوستانه" else "Casual game", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
        Text(
            if (isPersian) "صفحه شروع بازی" else "Starting position",
            color = Color(0xFFD8B46A),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(18.dp))
        Column(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            initial.forEachIndexed { row, rank ->
                Row(modifier = Modifier.weight(1f)) {
                    rank.forEachIndexed { col, piece ->
                        val light = (row + col) % 2 == 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(if (light) Color(0xFFE7DCC7) else Color(0xFF78917D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                piece,
                                fontSize = 29.sp,
                                color = if (row < 2) Color(0xFF17212B) else Color(0xFFFAFAF5)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (isPersian) "صفحه و چیدمان اولیه آماده است؛ قوانین حرکت و موتور بازی در گام بعد اضافه می‌شوند." else "Board layout is ready. Move validation and the game engine are next.",
            color = Color(0xFFB7C2CC),
            fontSize = 13.sp
        )
    }
}
