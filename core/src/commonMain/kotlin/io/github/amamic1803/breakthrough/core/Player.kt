package io.github.amamic1803.breakthrough.core

enum class Player {
    WHITE, BLACK;

    /** Returns the opponent of the current player. */
    fun opponent(): Player {
        return when (this) {
            WHITE -> BLACK
            BLACK -> WHITE
        }
    }
}
