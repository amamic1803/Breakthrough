package io.github.amamic1803.breakthrough.core

import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerTest {
    @Test
    fun whiteOpponentIsBlack() {
        assertEquals(Player.BLACK, Player.WHITE.opponent())
    }

    @Test
    fun blackOpponentIsWhite() {
        assertEquals(Player.WHITE, Player.BLACK.opponent())
    }

    @Test
    fun noneOpponentIsNone() {
        assertEquals(Player.NONE, Player.NONE.opponent())
    }
}
