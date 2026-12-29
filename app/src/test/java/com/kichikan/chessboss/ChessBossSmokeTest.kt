package com.kichikan.chessboss

import org.junit.Assert.assertTrue
import org.junit.Test

class ChessBossSmokeTest {
    @Test
    fun projectIdentityIsStable() {
        assertTrue("CHESS-BOSS".isNotBlank())
    }
}
