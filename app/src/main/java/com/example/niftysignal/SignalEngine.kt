package com.example.niftysignal
class SignalEngine(private val onSignal: (Double) -> Unit) {
    private enum class State { WAITING, CROSSED, SIGNALLED }
    private var state = State.WAITING
    private var runningHigh = 0.0
    private var supportHigh = 0.0
    private var prevAbove = false
    private var brokeAbove = false
    private val retestPoints = 3.0
    fun reset() {
        state = State.WAITING
        runningHigh = 0.0
        supportHigh = 0.0
        prevAbove = false
        brokeAbove = false
    }
    fun update(price: Double, vwap: Double, ema9: Double) {
        val above = price > vwap && price > ema9
        when (state) {
            State.WAITING -> {
                if (!above && price > runningHigh) runningHigh = price
                if (above && !prevAbove) {
                    supportHigh = maxOf(runningHigh, price)
                    brokeAbove = false
                    state = State.CROSSED
                }
            }
            State.CROSSED -> {
                if (price > supportHigh + retestPoints) brokeAbove = true
                if (brokeAbove && price <= supportHigh + retestPoints && price >= supportHigh - retestPoints) {
                    state = State.SIGNALLED
                    onSignal(supportHigh)
                }
                if (!above && !brokeAbove) {
                    state = State.WAITING
                    runningHigh = price
                }
            }
            State.SIGNALLED -> {
                if (!above) {
                    state = State.WAITING
                    brokeAbove = false
                    runningHigh = price
                }
            }
        }
        prevAbove = above
    }
}
