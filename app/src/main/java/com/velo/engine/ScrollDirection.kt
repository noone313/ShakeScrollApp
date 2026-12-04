package com.velo.engine

/** Direction of a scroll gesture. Only {@link #NEXT} is triggered by shake; {@link #PREVIOUS}
 * exists solely on the floating capsule. */
enum class ScrollDirection {
    NEXT, PREVIOUS
}
