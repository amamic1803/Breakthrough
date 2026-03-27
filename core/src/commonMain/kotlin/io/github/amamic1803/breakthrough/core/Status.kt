package io.github.amamic1803.breakthrough.core

enum class Status {
    ONGOING, WHITE_WINS, BLACK_WINS;

    /**
     * Returns the winner of the game if it has ended, or null if the game is still ongoing.
     *
     * @return The winning player, or null if the game is ongoing.
     */
    fun winner(): Player? {
        return when (this) {
            ONGOING -> null
            WHITE_WINS -> Player.WHITE
            BLACK_WINS -> Player.BLACK
        }
    }
}
