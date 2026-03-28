package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.agents.heuristics.LineCompletion
import kotlin.test.Test
import kotlin.test.assertNotNull

class MinimaxTest {
    @Test
    fun test() {
        val game = Minimax(depth = 10, heuristic = LineCompletion())
        assertNotNull(game)
    }
}
