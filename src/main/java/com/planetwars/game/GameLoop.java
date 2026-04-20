package com.planetwars.game;

import com.planetwars.ai.Agent;
import com.planetwars.engine.GameEngine;
import com.planetwars.model.GameState;
import com.planetwars.model.Order;

import java.util.List;

// Runs a game between two agents; notifies listener on each state update.

public class GameLoop {
    private final Agent agent1;
    private final Agent agent2;
    private final int maxTurns;
    private GameLoopListener listener;

    public GameLoop(Agent agent1, Agent agent2, int maxTurns) {
        this.agent1 = agent1;
        this.agent2 = agent2;
        this.maxTurns = maxTurns;
    }

    public void setListener(GameLoopListener listener) {
        this.listener = listener;
    }

    // Returns winner: 1, 2, or 0 for draw/timeout. Passes state copy to listener for thread safety. */
    public int run(GameState state) {
        if (listener != null) listener.onState(state.copy());
        for (int t = 0; t < maxTurns; t++) {
            int w = state.getWinner();
            if (w != 0) return w;
            List<Order> orders1 = agent1.getOrders(state, 1);
            List<Order> orders2 = agent2.getOrders(state, 2);
            GameEngine.advanceTwoPlayers(state, orders1, orders2);
            if (listener != null) listener.onState(state.copy());
        }
        int w = state.getWinner();
        if (w != 0) return w;
        return 0;
    }

    public interface GameLoopListener {
        void onState(GameState state);
    }
}
