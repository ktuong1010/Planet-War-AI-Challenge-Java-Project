package com.planetwars.ai;

import com.planetwars.model.GameState;
import com.planetwars.model.Order;

import java.util.List;

/**
 * Interface for a Planet Wars agent (player).
 */
public interface Agent {
    /**
     * Returns the list of orders to execute this turn for the given player.
     */
    List<Order> getOrders(GameState state, int playerId);
}
