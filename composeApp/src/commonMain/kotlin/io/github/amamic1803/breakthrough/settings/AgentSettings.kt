package io.github.amamic1803.breakthrough.settings

import com.russhwolf.settings.Settings
import io.github.amamic1803.breakthrough.agents.Human
import io.github.amamic1803.breakthrough.agents.heuristics.Mobility
import io.github.amamic1803.breakthrough.agents.heuristics.SidesProximity
import io.github.amamic1803.breakthrough.agents.heuristics.heuristics

class AgentSettings(store: Settings = Settings(), id: String = "agent"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private val DEFAULT_IDENTIFIER = Human().identifier()
    }

    private var _idenitifer = store.getString("$id.identifier", DEFAULT_IDENTIFIER)
    var identifier: String
        get() = _idenitifer
        set(value) {
            store.putString("$id.identifier", value)
            _idenitifer = value
        }

    val minimaxSettings: MinimaxSettings = MinimaxSettings(store, "$id.minimax")
    val mctsSettings: MCTSSettings = MCTSSettings(store, "$id.mcts")
    val alphaZeroSettings: AlphaZeroSettings = AlphaZeroSettings(store, "$id.alphazero")
    
    override fun clear() {
        store.remove("$id.identifier")
        _idenitifer = DEFAULT_IDENTIFIER
        minimaxSettings.clear()
        mctsSettings.clear()
        alphaZeroSettings.clear()
    }
}

class MinimaxSettings(store: Settings = Settings(), id: String = "minimax"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private const val DEFAULT_DEPTH = 5
    }

    private var _depth = store.getInt("$id.depth", DEFAULT_DEPTH)
    var depth: Int
        get() = _depth
        set(value) {
            store.putInt("$id.depth", value)
            _depth = value
        }
    val heuristicSettings: HeuristicSettings = HeuristicSettings(store, "$id.heuristic")

    override fun clear() {
        store.remove("$id.depth")
        _depth = DEFAULT_DEPTH
        heuristicSettings.clear()
    }
}

class HeuristicSettings(store: Settings = Settings(), id: String = "heuristic"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private val DEFAULT_WEIGHTS = mapOf(
            Mobility().identifier() to 1.0,
            SidesProximity().identifier() to 0.2
        )
    }

    private var _weights: MutableMap<String, Double> = mutableMapOf()

    init {
        for (h in heuristics) {
            _weights[h.identifier()] = store.getDouble("$id.${h.identifier()}", 0.0)
        }
        if (_weights.all { it.value == 0.0 }) {
            clear()
        }
    }

    fun getWeight(heuristicIdentifier: String): Double {
        return _weights[heuristicIdentifier] ?: throw IllegalArgumentException("Heuristic with identifier $heuristicIdentifier not found")
    }
    fun setWeight(heuristicIdentifier: String, weight: Double) {
        if (_weights.containsKey(heuristicIdentifier)) {
            store.putDouble("$id.$heuristicIdentifier", weight)
            _weights[heuristicIdentifier] = weight
        } else {
            throw IllegalArgumentException("Heuristic with identifier $heuristicIdentifier not found")
        }
    }

    override fun clear() {
        _weights.clear()
        for (h in heuristics) {
            val weight = DEFAULT_WEIGHTS[h.identifier()] ?: 0.0
            store.putDouble("$id.${h.identifier()}", weight)
            _weights[h.identifier()] = weight
        }
    }
}

class MCTSSettings(store: Settings = Settings(), id: String = "mcts"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private const val DEFAULT_SIMULATIONS = 5000
    }

    private var _simulations = store.getInt("$id.simulations", DEFAULT_SIMULATIONS)
    var simulations: Int
        get() = _simulations
        set(value) {
            store.putInt("$id.simulations", value)
            _simulations = value
        }

    override fun clear() {
        store.remove("$id.simulations")
        _simulations = DEFAULT_SIMULATIONS
    }
}

class AlphaZeroSettings(store: Settings = Settings(), id: String = "alphazero"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private const val DEFAULT_SIMULATIONS = 1000
    }

    private var _simulations = store.getInt("$id.simulations", DEFAULT_SIMULATIONS)

    var simulations: Int
        get() = _simulations
        set(value) {
            store.putInt("$id.simulations", value)
            _simulations = value
        }

    override fun clear() {
        store.remove("$id.simulations")
        _simulations = DEFAULT_SIMULATIONS
    }
}
