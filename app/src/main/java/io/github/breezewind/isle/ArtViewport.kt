package io.github.breezewind.isle

import kotlin.math.max

/** Projects spots in the 9:16 source into the visible crop (BiasAlignment(0, -0.34)). */
internal class ArtViewport(width: Float, height: Float) {
    private val frame = width / height
    private val source = 941f / 1672f
    private val sx = max(1f,source/frame)
    private val sy = max(1f,frame/source)
    fun x(u: Float) = .5f + sx*(u-.5f)
    fun y(v: Float) = .33f + sy*(v-.33f)
    val lampVisible get() = x(.039f) >= .012f
    val seaX get() = x(.902f).coerceIn(.82f,.924f)
    val hairX get() = x(.343f).coerceIn(.238f,.36f)
    val hairY get() = y(.234f).coerceAtLeast(.158f)
    val deskY get() = y(.709f)
}
