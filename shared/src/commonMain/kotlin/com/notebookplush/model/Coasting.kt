package com.notebookplush.model

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign

/**
 * How something runs on that was let go at [speed], in pixels a second: ever slower, to rest at the end of its [way].
 * Up to the speed [still] it stays where it is, as a finger that lifts is seldom quite at rest.
 */
class Coasting(speed: Float, still: Float) {
    val way = sign(speed) * (abs(speed) - still).coerceAtLeast(0f) * SlowsIn

    /** How far it has come after [seconds]. */
    fun gone(seconds: Float): Float = way * (1 - exp(-seconds / SlowsIn))

    private companion object {
        /** The seconds in which it loses about two thirds of its speed. */
        const val SlowsIn = .17f
    }
}
