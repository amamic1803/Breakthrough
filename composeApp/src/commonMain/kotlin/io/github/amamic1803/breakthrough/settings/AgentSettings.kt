package io.github.amamic1803.breakthrough.settings

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.russhwolf.settings.Settings
import io.github.amamic1803.breakthrough.agents.Agent
import io.github.amamic1803.breakthrough.agents.AlphaZero
import io.github.amamic1803.breakthrough.agents.Human
import io.github.amamic1803.breakthrough.agents.MCTS
import io.github.amamic1803.breakthrough.agents.Minimax
import io.github.amamic1803.breakthrough.agents.PolicyNet
import io.github.amamic1803.breakthrough.agents.Random
import io.github.amamic1803.breakthrough.agents.heuristics.Combined
import io.github.amamic1803.breakthrough.agents.heuristics.Heuristic
import io.github.amamic1803.breakthrough.agents.heuristics.Mobility
import io.github.amamic1803.breakthrough.agents.heuristics.SidesProximity
import io.github.amamic1803.breakthrough.agents.heuristics.heuristics

/**
 * Settings of a single player's agent: which agent is selected, and the configuration of each configurable agent.
 *
 * The configuration of every agent is kept even while another agent is selected.
 *
 * @param store The key-value store the settings are read from and written to.
 * @param id The prefix of all keys used by these settings in the [store].
 */
class AgentSettings(store: Settings = Settings(), id: String = "agent"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private val DEFAULT_IDENTIFIER = Human().identifier()

        /**
         * Maps the identifier of each selectable agent to a function that creates it from the settings.
         * To make a new agent selectable, add it here.
         */
        private val AGENT_FACTORIES: Map<String, (AgentSettings) -> Agent> = mapOf(
            Human().identifier() to { _ -> Human() },
            Random().identifier() to { _ -> Random() },
            Minimax().identifier() to { settings ->
                Minimax(settings.minimaxSettings.depth, settings.minimaxSettings.heuristicSettings.createHeuristic())
            },
            PolicyNet().identifier() to { _ -> PolicyNet() },
            MCTS().identifier() to { settings -> MCTS(settings.mctsSettings.simulations) },
            AlphaZero().identifier() to { settings -> AlphaZero(settings.alphaZeroSettings.simulations) }
        )

        /** Identifiers of all agents that can be selected. */
        val AGENT_IDENTIFIERS: List<String> = AGENT_FACTORIES.keys.toList()
    }

    // fall back to the default if the stored agent no longer exists
    private var _identifier by mutableStateOf(
        store.getString("$id.identifier", DEFAULT_IDENTIFIER).takeIf { it in AGENT_FACTORIES } ?: DEFAULT_IDENTIFIER
    )
    /**
     * The [Agent.identifier] of the selected agent, one of [AGENT_IDENTIFIERS].
     *
     * @throws IllegalArgumentException if set to an identifier that is not in [AGENT_IDENTIFIERS].
     */
    var identifier: String
        get() = _identifier
        set(value) {
            require(value in AGENT_FACTORIES) { "Agent with identifier $value not found" }
            store.putString("$id.identifier", value)
            _identifier = value
        }

    /** Settings used when the [Minimax] agent is selected. */
    val minimaxSettings: MinimaxSettings = MinimaxSettings(store, "$id.minimax")
    /** Settings used when the [MCTS] agent is selected. */
    val mctsSettings: MCTSSettings = MCTSSettings(store, "$id.mcts")
    /** Settings used when the [AlphaZero] agent is selected. */
    val alphaZeroSettings: AlphaZeroSettings = AlphaZeroSettings(store, "$id.alphazero")

    /** Settings of the selected agent, or `null` if it has nothing to configure. */
    val selectedAgentSettings: io.github.amamic1803.breakthrough.settings.Settings?
        get() = when (identifier) {
            Minimax().identifier() -> minimaxSettings
            MCTS().identifier() -> mctsSettings
            AlphaZero().identifier() -> alphaZeroSettings
            else -> null
        }

    /** Whether the selected agent is [Human], meaning that the moves are made by the user. */
    val isHuman: Boolean
        get() = identifier == Human().identifier()

    /**
     * The selected agent, configured with its current settings.
     *
     * The same instance is returned until one of the settings it uses changes,
     * so that an agent that loads a model doesn't have to load it again for every game.
     */
    val agent: Agent by derivedStateOf { AGENT_FACTORIES.getValue(identifier)(this) }

    override fun clear() {
        store.remove("$id.identifier")
        _identifier = DEFAULT_IDENTIFIER
        minimaxSettings.clear()
        mctsSettings.clear()
        alphaZeroSettings.clear()
    }
}

/**
 * Settings of the [Minimax] agent.
 *
 * @param store The key-value store the settings are read from and written to.
 * @param id The prefix of all keys used by these settings in the [store].
 */
class MinimaxSettings(store: Settings = Settings(), id: String = "minimax"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private const val DEFAULT_DEPTH = 5
    }

    private var _depth by mutableStateOf(store.getInt("$id.depth", DEFAULT_DEPTH))
    /** The number of moves (of either player) the agent looks ahead. */
    var depth: Int
        get() = _depth
        set(value) {
            store.putInt("$id.depth", value)
            _depth = value
        }

    /** Settings of the heuristic used to evaluate positions. */
    val heuristicSettings: HeuristicSettings = HeuristicSettings(store, "$id.heuristic")

    override fun clear() {
        store.remove("$id.depth")
        _depth = DEFAULT_DEPTH
        heuristicSettings.clear()
    }
}

/**
 * Weights of all available [heuristics], used to combine them into a single heuristic.
 *
 * If all stored weights are zero, or none are stored, the default weights are used.
 *
 * @param store The key-value store the settings are read from and written to.
 * @param id The prefix of all keys used by these settings in the [store].
 */
class HeuristicSettings(store: Settings = Settings(), id: String = "heuristic"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private val DEFAULT_WEIGHTS = mapOf(
            Mobility().identifier() to 1.0,
            SidesProximity().identifier() to 0.2
        )
    }

    private val _weights = mutableStateMapOf<String, Double>()

    init {
        for (h in heuristics) {
            _weights[h.identifier()] = store.getDouble("$id.${h.identifier()}", 0.0)
        }
        if (_weights.all { it.value == 0.0 }) {
            clear()
        }
    }

    /**
     * Returns the weight of a heuristic.
     *
     * @param heuristicIdentifier The [Heuristic.identifier] of the heuristic.
     * @return The weight of the heuristic, where zero means that the heuristic is not used.
     * @throws IllegalArgumentException if there is no heuristic with the given identifier.
     */
    fun getWeight(heuristicIdentifier: String): Double {
        return _weights[heuristicIdentifier] ?: throw IllegalArgumentException("Heuristic with identifier $heuristicIdentifier not found")
    }

    /**
     * Sets the weight of a heuristic.
     *
     * @param heuristicIdentifier The [Heuristic.identifier] of the heuristic.
     * @param weight The new weight, where zero means that the heuristic is not used.
     * @throws IllegalArgumentException if there is no heuristic with the given identifier.
     */
    fun setWeight(heuristicIdentifier: String, weight: Double) {
        if (_weights.containsKey(heuristicIdentifier)) {
            store.putDouble("$id.$heuristicIdentifier", weight)
            _weights[heuristicIdentifier] = weight
        } else {
            throw IllegalArgumentException("Heuristic with identifier $heuristicIdentifier not found")
        }
    }

    /** Creates a heuristic that combines all heuristics with a non-zero weight. */
    fun createHeuristic(): Heuristic =
        Combined(heuristics.map { it to getWeight(it.identifier()) }.filter { [_, weight] -> weight != 0.0 })

    override fun clear() {
        _weights.clear()
        for (h in heuristics) {
            val weight = DEFAULT_WEIGHTS[h.identifier()] ?: 0.0
            store.putDouble("$id.${h.identifier()}", weight)
            _weights[h.identifier()] = weight
        }
    }
}

/**
 * Settings of the [MCTS] agent.
 *
 * @param store The key-value store the settings are read from and written to.
 * @param id The prefix of all keys used by these settings in the [store].
 */
class MCTSSettings(store: Settings = Settings(), id: String = "mcts"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private const val DEFAULT_SIMULATIONS = 5000
    }

    private var _simulations by mutableStateOf(store.getInt("$id.simulations", DEFAULT_SIMULATIONS))
    /** The number of simulations the agent runs for each move. */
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

/**
 * Settings of the [AlphaZero] agent.
 *
 * @param store The key-value store the settings are read from and written to.
 * @param id The prefix of all keys used by these settings in the [store].
 */
class AlphaZeroSettings(store: Settings = Settings(), id: String = "alphazero"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private const val DEFAULT_SIMULATIONS = 1000
    }

    private var _simulations by mutableStateOf(store.getInt("$id.simulations", DEFAULT_SIMULATIONS))

    /** The number of simulations the agent runs for each move. */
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
