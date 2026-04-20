package com.planetwars.model;

//Player order: send numShips from sourcePlanetId to destPlanetId.
 
public class Order {
    private final int sourcePlanetId;
    private final int destPlanetId;
    private final int numShips;

    public Order(int sourcePlanetId, int destPlanetId, int numShips) {
        this.sourcePlanetId = sourcePlanetId;
        this.destPlanetId = destPlanetId;
        this.numShips = numShips;
    }

    public int getSourcePlanetId() { return sourcePlanetId; }
    public int getDestPlanetId() { return destPlanetId; }
    public int getNumShips() { return numShips; }
}
