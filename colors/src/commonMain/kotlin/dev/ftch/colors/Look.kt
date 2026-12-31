package dev.ftch.colors

/** How a [Palette] is drawn on a surface. */
public enum class Look {
    /** The palette flows slowly over the whole surface, like silk. The pointer stirs it. */
    Flow,

    /** The palette is a grid of small squares on a dark surface. They part around the pointer and join again. */
    Dots,

    /** The surface stays dark and calm. The palette runs along its border, and its light follows the pointer. */
    Edge,
}
