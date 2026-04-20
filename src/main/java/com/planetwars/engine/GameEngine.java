package com.planetwars.engine;

import com.planetwars.model.Fleet;
import com.planetwars.model.GameState;
import com.planetwars.model.Order;
import com.planetwars.model.Planet;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Forward model: applies orders and advances one turn (growth, move fleets, resolve arrivals).

public final class GameEngine {

    //Advance one full turn: both players' orders, then growth, move, resolve.
     
    public static void advanceTwoPlayers(GameState state, List<Order> orders1, List<Order> orders2) {
        applyOrders(state, 1, orders1);
        applyOrders(state, 2, orders2);
        growPlanets(state);
        moveFleets(state);
        resolveArrivals(state);
    }

    // Single-player advance (e.g. for testing). Modifies state in place. 
    public static void advance(GameState state, int playerId, List<Order> orders) {
        applyOrders(state, playerId, orders);
        growPlanets(state);
        moveFleets(state);
        resolveArrivals(state);
    }

    // Create new fleets from orders and deduct ships from source planets. 
    private static void applyOrders(GameState state, int playerId, List<Order> orders) {
        for (Order o : orders) {
            Planet src = state.getPlanetById(o.getSourcePlanetId());
            if (src == null || src.getOwner() != playerId || src.getNumShips() < o.getNumShips()) continue;
            src.setNumShips(src.getNumShips() - o.getNumShips());
            Planet dest = state.getPlanetById(o.getDestPlanetId());
            if (dest == null) continue;
            int turns = (int) Math.ceil(src.distanceTo(dest));
            if (turns < 1) turns = 1;
            state.getFleets().add(new Fleet(playerId, o.getNumShips(), o.getSourcePlanetId(), o.getDestPlanetId(), turns));
        }
    }

    private static void growPlanets(GameState state) {
        for (Planet p : state.getPlanets()) {
            if (p.getOwner() != 0)
                p.setNumShips(p.getNumShips() + 1);
        }
    }

    private static void moveFleets(GameState state) {
        for (Fleet f : state.getFleets())
            f.decrementTurns();
    }

    //Fleets with turnsRemaining == 0 arrive and participate in combat. 
    private static void resolveArrivals(GameState state) {
        Map<Integer, List<Fleet>> byDest = state.getFleets().stream()
                .filter(f -> f.getTurnsRemaining() == 0)
                .collect(Collectors.groupingBy(Fleet::getDestPlanetId));

        List<Fleet> remaining = state.getFleets().stream()
                .filter(f -> f.getTurnsRemaining() > 0)
                .collect(Collectors.toList());
        state.getFleets().clear();
        state.getFleets().addAll(remaining);

        for (Map.Entry<Integer, List<Fleet>> e : byDest.entrySet()) {
            Planet planet = state.getPlanetById(e.getKey());
            if (planet == null) continue;
            int ships0 = planet.getOwner() == 0 ? planet.getNumShips() : 0;
            int ships1 = planet.getOwner() == 1 ? planet.getNumShips() : 0;
            int ships2 = planet.getOwner() == 2 ? planet.getNumShips() : 0;
            for (Fleet f : e.getValue()) {
                if (f.getOwner() == 1) ships1 += f.getNumShips();
                else ships2 += f.getNumShips();
            }

            // Resolve as a single 3-way combat (neutral/P1/P2):
            // winner is unique largest force; survivors = largest - second largest.
            int[] counts = {ships0, ships1, ships2};
            int topOwner = 0;
            int top = counts[0];
            int second = -1;
            boolean tieTop = false;
            for (int owner = 1; owner <= 2; owner++) {
                int c = counts[owner];
                if (c > top) {
                    second = top;
                    top = c;
                    topOwner = owner;
                    tieTop = false;
                } else if (c == top) {
                    tieTop = true;
                    if (c > second) second = c;
                } else if (c > second) {
                    second = c;
                }
            }
            if (second < 0) second = 0;

            if (tieTop) {
                planet.setOwner(0);
                planet.setNumShips(0);
            } else {
                planet.setOwner(topOwner);
                planet.setNumShips(Math.max(0, top - second));
            }
        }
    }
}
