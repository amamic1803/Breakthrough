package io.github.amamic1803.breakthrough.core

enum class Player {
    WHITE, BLACK, NONE;

    /** Returns the opponent of the current player. For WHITE, it returns BLACK; for BLACK, it returns WHITE; for NONE, it returns NONE. */
    fun opponent(): Player {
        return when (this) {
            WHITE -> BLACK
            BLACK -> WHITE
            NONE -> NONE
        }
    }
}
