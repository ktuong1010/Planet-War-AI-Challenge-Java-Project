package com.planetwars.ai;

import com.planetwars.engine.GameEngine;
import com.planetwars.model.*;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

//MCTS agent: UCT selection, single-order expansion, heuristic rollout, backpropagation.

public class MCTSAgent implements Agent {
    private static final double UCB_C = Math.sqrt(2);
    private static final int ROLLOUT_DEPTH = 20;
    // AI attacks only when a planet has enough reserve.
    private static final int MIN_ATTACK_SHIPS = 18;
    // Always keep this many ships as defensive garrison.
    private static final int MIN_GARRISON = 12;
    // Ignore tiny 1-ship trickles; they hide growth behavior.
    private static final int MIN_SEND = 3;
    private final int maxIterations;
    private final int playerId;

    public MCTSAgent(int playerId, int maxIterations) {
        this.playerId = playerId;
        this.maxIterations = maxIterations;
    }

    @Override
    public List<Order> getOrders(GameState state, int myId) {
        if (state.getWinner() != 0) return Collections.emptyList();
        List<Order> legal = getLegalOrders(state, myId);
        if (legal.isEmpty()) return Collections.emptyList();

        Node root = new Node(state.copy(), null, null, myId);
        int oppId = myId == 1 ? 2 : 1;
        for (int i = 0; i < maxIterations; i++) {
            Node leaf = select(root);
            if (leaf.state.getWinner() != 0) {
                backprop(leaf, leaf.state.getWinner() == myId ? 1.0 : 0.0);
                continue;
            }
            Node expanded = expand(leaf, myId, oppId);
            double reward = simulate(expanded.state.copy(), myId, oppId);
            backprop(expanded, reward);
        }
        return bestChildOrders(root);
    }

    private Node select(Node node) {
        while (node.state.getWinner() == 0 && node.untriedOrders.isEmpty() && !node.children.isEmpty()) {
            node = Collections.max(node.children, Comparator.comparingDouble(this::ucb));
        }
        return node;
    }

    private double ucb(Node n) {
        if (n.visits == 0) return Double.MAX_VALUE;
        return n.reward / n.visits + UCB_C * Math.sqrt(Math.log(n.parent.visits) / n.visits);
    }

    private Node expand(Node node, int myId, int oppId) {
        if (node.state.getWinner() != 0) return node;
        List<Order> orders = node.untriedOrders;
        if (orders.isEmpty()) return node;
        Order order = orders.remove(ThreadLocalRandom.current().nextInt(orders.size()));
        GameState childState = node.state.copy();
        List<Order> myOrders = Collections.singletonList(order);
        List<Order> oppOrders = randomOrders(childState, oppId);
        GameEngine.advanceTwoPlayers(childState, myId == 1 ? myOrders : oppOrders, myId == 2 ? myOrders : oppOrders);
        Node child = new Node(childState, node, order, myId);
        node.children.add(child);
        return child;
    }

    private double simulate(GameState state, int myId, int oppId) {
        for (int t = 0; t < ROLLOUT_DEPTH && state.getWinner() == 0; t++) {
            GameEngine.advanceTwoPlayers(state, randomOrders(state, 1), randomOrders(state, 2));
        }
        int w = state.getWinner();
        if (w == myId) return 1.0;
        if (w != 0) return 0.0;
        return 0.5 + 0.5 * Math.tanh(HeuristicEvaluator.evaluate(state, myId) / 100.0);
    }

    private void backprop(Node node, double reward) {
        while (node != null) {
            node.visits++;
            node.reward += reward;
            node = node.parent;
        }
    }

    private List<Order> bestChildOrders(Node root) {
        if (root.children.isEmpty())
            return getLegalOrders(root.state, playerId).isEmpty() ? Collections.emptyList()
                    : Collections.singletonList(getLegalOrders(root.state, playerId).get(0));
        Node best = Collections.max(root.children, Comparator.comparingDouble(c -> c.visits));
        return Collections.singletonList(best.incomingOrder);
    }

    private List<Order> getLegalOrders(GameState state, int pid) {
        List<Order> out = new ArrayList<>();
        for (Planet src : state.getPlanetsByOwner(pid)) {
            if (src.getNumShips() < MIN_ATTACK_SHIPS) continue;
            int send = Math.max(MIN_SEND, (src.getNumShips() - MIN_GARRISON) / 3);
            if (send < MIN_SEND || src.getNumShips() - send < MIN_GARRISON) continue;
            for (Planet dest : state.getPlanets()) {
                if (dest.getId() == src.getId()) continue;
                out.add(new Order(src.getId(), dest.getId(), send));
            }
        }
        return out;
    }

    private List<Order> randomOrders(GameState state, int pid) {
        List<Order> legal = getLegalOrders(state, pid);
        if (legal.isEmpty()) return Collections.emptyList();
        return Collections.singletonList(legal.get(ThreadLocalRandom.current().nextInt(legal.size())));
    }

    private static class Node {
        final GameState state;
        final Node parent;
        final Order incomingOrder;
        final List<Order> untriedOrders;
        final List<Node> children = new ArrayList<>();
        int visits;
        double reward;

        Node(GameState state, Node parent, Order incomingOrder, int myId) {
            this.state = state;
            this.parent = parent;
            this.incomingOrder = incomingOrder;
            this.untriedOrders = new ArrayList<>(legalOrdersForState(state, myId));
        }
    }

    private static List<Order> legalOrdersForState(GameState state, int pid) {
        List<Order> out = new ArrayList<>();
        for (Planet src : state.getPlanetsByOwner(pid)) {
            if (src.getNumShips() < MIN_ATTACK_SHIPS) continue;
            int send = Math.max(MIN_SEND, (src.getNumShips() - MIN_GARRISON) / 3);
            if (send < MIN_SEND || src.getNumShips() - send < MIN_GARRISON) continue;
            for (Planet dest : state.getPlanets()) {
                if (dest.getId() == src.getId()) continue;
                out.add(new Order(src.getId(), dest.getId(), send));
            }
        }
        return out;
    }
}

