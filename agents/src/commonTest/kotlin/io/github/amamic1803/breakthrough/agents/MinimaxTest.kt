package io.github.amamic1803.breakthrough.agents

import kotlin.test.Test
import kotlin.test.assertNotNull

class MinimaxTest {
    @Test
    fun test() {
        val game = Minimax()
        assertNotNull(game)
    }
}
