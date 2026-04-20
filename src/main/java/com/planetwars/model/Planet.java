package com.planetwars.model;

/**
 * Represents a planet: position, owner, ship count, and growth rate.
 * Owner: 1 = player 1, 2 = player 2, 0 = neutral.
 */
public class Planet {
    private final int id;
    private final double x;
    private final double y;
    private int owner;
    private int numShips;
    private final int growthRate;

    public Planet(int id, double x, double y, int owner, int numShips, int growthRate) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.owner = owner;
        this.numShips = numShips;
        this.growthRate = growthRate;
    }

    //Copy constructor for forward model simulation.
    public Planet(Planet other) {
        this.id = other.id;
        this.x = other.x;
        this.y = other.y;
        this.owner = other.owner;
        this.numShips = other.numShips;
        this.growthRate = other.growthRate;
    }

    public int getId() { return id; }
    public double getX() { return x; }
    public double getY() { return y; }
    public int getOwner() { return owner; }
    public void setOwner(int owner) { this.owner = owner; }
    public int getNumShips() { return numShips; }
    public void setNumShips(int numShips) { this.numShips = numShips; }
    public int getGrowthRate() { return growthRate; }

    public boolean isMine(int playerId) { return owner == playerId; }
    public boolean isNeutral() { return owner == 0; }
    public boolean isEnemy(int playerId) { return owner != 0 && owner != playerId; }

    public double distanceTo(Planet other) {
        double dx = x - other.x;
        double dy = y - other.y;
        return Math.sqrt(dx * dx + dy * dy);
    }
}
