package com.kichikan.chessboss.chess

class ChessClock(initialMillis: Long = 10 * 60 * 1000L) {
    private val startingMillis = initialMillis.coerceAtLeast(0L)
    private var whiteMillis = startingMillis
    private var blackMillis = startingMillis

    var activeSide: Side? = null
        private set
    var isRunning: Boolean = false
        private set
    var flaggedSide: Side? = null
        private set

    fun remaining(side: Side): Long =
        if (side == Side.WHITE) whiteMillis else blackMillis

    fun start(side: Side = Side.WHITE) {
        if (flaggedSide != null) return
        activeSide = side
        isRunning = true
    }

    fun pause() {
        isRunning = false
    }

    fun switchTurn(nextSide: Side) {
        if (flaggedSide != null) return
        activeSide = nextSide
    }

    fun advance(elapsedMillis: Long) {
        if (!isRunning || elapsedMillis <= 0L) return
        val side = activeSide ?: return
        val remaining = (remaining(side) - elapsedMillis).coerceAtLeast(0L)
        if (side == Side.WHITE) whiteMillis = remaining else blackMillis = remaining
        if (remaining == 0L) {
            flaggedSide = side
            isRunning = false
        }
    }

    fun reset() {
        whiteMillis = startingMillis
        blackMillis = startingMillis
        activeSide = null
        flaggedSide = null
        isRunning = false
    }
}
