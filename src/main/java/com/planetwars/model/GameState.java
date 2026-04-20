package com.planetwars.model;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Full game state: planets and fleets. Supports deep copy for MCTS simulation.
 */
public class GameState {
    private final List<Planet> planets;
    private final List<Fleet> fleets;
    private final int turnNumber;

    public GameState(List<Planet> planets, List<Fleet> fleets, int turnNumber) {
        this.planets = new ArrayList<>(planets);
        this.fleets = new ArrayList<>(fleets);
        this.turnNumber = turnNumber;
    }

    /** Deep copy for forward model. */
    public GameState copy() {
        List<Planet> p = planets.stream().map(Planet::new).collect(Collectors.toList());
        List<Fleet> f = fleets.stream().map(Fleet::new).collect(Collectors.toList());
        return new GameState(p, f, turnNumber);
    }

    public List<Planet> getPlanets() { return planets; }
    public List<Fleet> getFleets() { return fleets; }
    public int getTurnNumber() { return turnNumber; }

    public Planet getPlanetById(int id) {
        return planets.stream().filter(p -> p.getId() == id).findFirst().orElse(null);
    }

    public List<Planet> getPlanetsByOwner(int owner) {
        return planets.stream().filter(p -> p.getOwner() == owner).collect(Collectors.toList());
    }

    /** Check if game is over: one player has no planets and no fleets. */
    public int getWinner() {
        boolean has1 = planets.stream().anyMatch(p -> p.getOwner() == 1) || fleets.stream().anyMatch(f -> f.getOwner() == 1);
        boolean has2 = planets.stream().anyMatch(p -> p.getOwner() == 2) || fleets.stream().anyMatch(f -> f.getOwner() == 2);
        if (!has1) return 2;
        if (!has2) return 1;
        return 0;
    }
}
