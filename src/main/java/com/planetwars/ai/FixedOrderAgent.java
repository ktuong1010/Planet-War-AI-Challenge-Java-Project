package com.planetwars.ai;

import com.planetwars.model.GameState;
import com.planetwars.model.Order;

import java.util.Collections;
import java.util.List;

// Agent that always returns the same orders (used for human control).
public final class FixedOrderAgent implements Agent {
    private final List<Order> orders;

    public FixedOrderAgent(Order order) {
        this.orders = order == null ? Collections.emptyList() : Collections.singletonList(order);
    }

    public FixedOrderAgent(List<Order> orders) {
        this.orders = orders == null ? Collections.emptyList() : orders;
    }

    @Override
    public List<Order> getOrders(GameState state, int playerId) {
        return orders;
    }
}

