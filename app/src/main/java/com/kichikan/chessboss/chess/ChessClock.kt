package com.kichikan.chessboss.chess

class ChessClock(initialMillis: Long = 10 * 60 * 1000L) {
    data class State(
        val whiteMillis: Long,
        val blackMillis: Long,
        val activeSide: Side?,
        val isRunning: Boolean,
        val flaggedSide: Side?
    )
    private val startingMillis = initialMillis.coerceAtLeast(0L)
    private var whiteMillis = startingMillis
    private var blackMillis = startingMillis

    var activeSide: Side? = null
        private set
    var isRunning: Boolean = false
        private set
    var flaggedSide: Side? = null
        private set

    fun snapshot() = State(whiteMillis, blackMillis, activeSide, isRunning, flaggedSide)

    fun restore(state: State) {
        whiteMillis = state.whiteMillis.coerceAtLeast(0L)
        blackMillis = state.blackMillis.coerceAtLeast(0L)
        activeSide = state.activeSide
        isRunning = state.isRunning && state.flaggedSide == null
        flaggedSide = state.flaggedSide
    }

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
