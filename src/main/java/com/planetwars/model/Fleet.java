package com.planetwars.model;

//Fleet in transit: owner, size, origin, destination, remaining turns.

public class Fleet {
    private final int owner;
    private final int numShips;
    private final int sourcePlanetId;
    private final int destPlanetId;
    private int turnsRemaining;

    public Fleet(int owner, int numShips, int sourcePlanetId, int destPlanetId, int turnsRemaining) {
        this.owner = owner;
        this.numShips = numShips;
        this.sourcePlanetId = sourcePlanetId;
        this.destPlanetId = destPlanetId;
        this.turnsRemaining = turnsRemaining;
    }

    //Copy constructor.
    public Fleet(Fleet other) {
        this.owner = other.owner;
        this.numShips = other.numShips;
        this.sourcePlanetId = other.sourcePlanetId;
        this.destPlanetId = other.destPlanetId;
        this.turnsRemaining = other.turnsRemaining;
    }

    public int getOwner() { return owner; }
    public int getNumShips() { return numShips; }
    public int getSourcePlanetId() { return sourcePlanetId; }
    public int getDestPlanetId() { return destPlanetId; }
    public int getTurnsRemaining() { return turnsRemaining; }
    public void setTurnsRemaining(int turnsRemaining) { this.turnsRemaining = turnsRemaining; }
    public void decrementTurns() { this.turnsRemaining--; }
}
