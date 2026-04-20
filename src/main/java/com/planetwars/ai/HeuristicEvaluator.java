package com.planetwars.ai;

import com.planetwars.model.GameState;
import com.planetwars.model.Planet;

import java.util.List;

//Simple heuristic: ship count and growth weighted by ownership.

public final class HeuristicEvaluator {

    public static double evaluate(GameState state, int playerId) {
        int opponentId = playerId == 1 ? 2 : 1;
        double score = 0;
        for (Planet p : state.getPlanets()) {
            double v = p.getNumShips() + 2.0 * p.getGrowthRate();
            if (p.getOwner() == playerId) score += v;
            else if (p.getOwner() == opponentId) score -= v;
        }
        int myShips = state.getFleets().stream()
                .filter(f -> f.getOwner() == playerId)
                .mapToInt(f -> f.getNumShips())
                .sum();
        int oppShips = state.getFleets().stream()
                .filter(f -> f.getOwner() == opponentId)
                .mapToInt(f -> f.getNumShips())
                .sum();
        score += 0.5 * (myShips - oppShips);
        return score;
    }
}
