package com.planetwars.ui;

import com.planetwars.Main;
import com.planetwars.ai.MCTSAgent;
import com.planetwars.engine.GameEngine;
import com.planetwars.model.Fleet;
import com.planetwars.model.GameState;
import com.planetwars.model.Order;
import com.planetwars.model.Planet;
import com.planetwars.parser.MapParser;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.util.Duration;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

//Click planets to set source → target, queue multiple orders per turn.

public class GameView extends BorderPane {
    private static final int AI_ATTACK_EVERY_N_TICKS = 3;
    private static final Path LATENCY_FILE = Path.of("metrics", "tick_latency_ms.txt");

    private final GameCanvas canvas;
    private final Label hudP1;
    private final Label hudCenter;
    private final Label hudP2;
    private final Label statusLabel;
    private final Label queueLabel;
    private final Button resetBtn;
    private final Button nextTurnBtn;
    private final Button addBtn;
    private final Button clearQueueBtn;
    private final TextField shipsField;

    private final AtomicReference<GameState> currentState = new AtomicReference<>();
    private final AtomicInteger turnCounter = new AtomicInteger(0);
    private final ExecutorService executor;
    private final AtomicBoolean turnInProgress = new AtomicBoolean(false);
    private final AtomicInteger pendingTicks = new AtomicInteger(0);
    private final Timeline realtimeTicker;
    private boolean realtimeRunning = true;

    private final List<Order> orderQueue = new ArrayList<>();
    private Integer pendingSourceId;
    private Integer pendingDestId;

    public GameView() {
        setStyle("-fx-background-color: black;");

        statusLabel = new Label("Tap your planet → tap target → ships → Add.");
        statusLabel.setWrapText(true);
        statusLabel.setStyle("-fx-text-fill: #CCCCCC; -fx-font-size: 11px;");
        statusLabel.setMaxWidth(Double.MAX_VALUE);

        queueLabel = new Label("Queue: (empty)");
        queueLabel.setWrapText(true);
        queueLabel.setStyle("-fx-text-fill: #AAAAAA; -fx-font-size: 10px;");
        queueLabel.setMaxWidth(Double.MAX_VALUE);

        canvas = new GameCanvas(Main.VIEW_WIDTH, Main.VIEW_HEIGHT - 220);
        StackPane playfield = new StackPane();
        playfield.setMinSize(200, 300);
        playfield.getChildren().add(canvas);
        canvas.widthProperty().bind(playfield.widthProperty());
        canvas.heightProperty().bind(playfield.heightProperty());

        canvas.setOnMouseClicked(e -> {
            if (e.getButton() != MouseButton.PRIMARY) return;
            if (turnInProgress.get()) return;
            GameState st = currentState.get();
            if (st == null || st.getWinner() != 0) return;
            Integer id = canvas.findPlanetAt(e.getX(), e.getY());
            if (id == null) return;
            Planet pl = st.getPlanetById(id);
            if (pl == null) return;

            if (pendingSourceId == null) {
                if (pl.getOwner() != 1) {
                    statusLabel.setText("Tap a cyan (your) planet first.");
                    return;
                }
                pendingSourceId = id;
                canvas.setHighlights(pendingSourceId, pendingDestId);
                statusLabel.setText("Now tap target (grey or yellow).");
                return;
            }
            if (pendingDestId == null) {
                if (pl.getOwner() == 1) {
                    pendingSourceId = id;
                    canvas.setHighlights(pendingSourceId, null);
                    statusLabel.setText("Source changed. Now tap target.");
                    return;
                }
                if (id.equals(pendingSourceId)) {
                    statusLabel.setText("Choose a different planet as target.");
                    return;
                }
                pendingDestId = id;
                canvas.setHighlights(pendingSourceId, pendingDestId);
                statusLabel.setText("Enter ships → Add. (Tap another cyan to change source.)");
                return;
            }
            if (pl.getOwner() == 1) {
                pendingSourceId = id;
                pendingDestId = null;
                canvas.setHighlights(pendingSourceId, null);
                statusLabel.setText("New source. Tap target planet.");
            }
        });

        VBox.setVgrow(playfield, Priority.ALWAYS);
        setCenter(playfield);

        hudP1 = new Label("P1: 0");
        hudP1.setFont(Font.font("System", FontWeight.BOLD, 15));
        hudP1.setStyle("-fx-text-fill: #00D4FF;");

        hudCenter = new Label("Ready");
        hudCenter.setFont(Font.font("System", FontWeight.BOLD, 14));
        hudCenter.setStyle("-fx-text-fill: #EEEEEE;");

        hudP2 = new Label("P2: 0");
        hudP2.setFont(Font.font("System", FontWeight.BOLD, 15));
        hudP2.setStyle("-fx-text-fill: #FFE135;");

        Region spacerL = new Region();
        Region spacerR = new Region();
        HBox.setHgrow(spacerL, Priority.ALWAYS);
        HBox.setHgrow(spacerR, Priority.ALWAYS);

        HBox hud = new HBox(8, hudP1, spacerL, hudCenter, spacerR, hudP2);
        hud.setAlignment(Pos.CENTER);
        hud.setPadding(new Insets(10, 14, 10, 14));
        hud.setStyle("-fx-background-color: rgba(0,0,0,0.55);");
        setTop(hud);

        resetBtn = new Button("Reset");
        nextTurnBtn = new Button("Pause");
        addBtn = new Button("Add");
        clearQueueBtn = new Button("Clear queue");
        nextTurnBtn.setDisable(true);
        nextTurnBtn.setDefaultButton(true);

        shipsField = new TextField("5");
        shipsField.setPrefWidth(56);

        HBox row1 = new HBox(8, new Label("Ships"), shipsField, addBtn, clearQueueBtn);
        row1.setAlignment(Pos.CENTER_LEFT);
        HBox row2 = new HBox(8, resetBtn, nextTurnBtn);
        row2.setAlignment(Pos.CENTER_LEFT);

        VBox bottom = new VBox(8, statusLabel, queueLabel, row1, row2);
        bottom.setPadding(new Insets(10, 14, 14, 14));
        bottom.setStyle("-fx-background-color: rgba(0,0,0,0.88);");
        setBottom(bottom);

        executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "game-loop");
            t.setDaemon(true);
            return t;
        });

        addBtn.setOnAction(e -> addOrderFromSelection());
        clearQueueBtn.setOnAction(e -> {
            orderQueue.clear();
            pendingSourceId = null;
            pendingDestId = null;
            canvas.setHighlights(null, null);
            refreshQueueLabel();
            statusLabel.setText("Queue cleared. Tap cyan → tap target.");
        });
        resetBtn.setOnAction(e -> resetGame());
        nextTurnBtn.setOnAction(e -> toggleRealtime());

        realtimeTicker = new Timeline(new KeyFrame(Duration.seconds(2), e -> onRealtimeTickSignal()));
        realtimeTicker.setCycleCount(Timeline.INDEFINITE);

        resetGame();
    }

    private void addOrderFromSelection() {
        GameState state = currentState.get();
        if (state == null || pendingSourceId == null || pendingDestId == null) {
            statusLabel.setText("Select source (cyan) then target (tap map).");
            return;
        }
        int ships;
        try {
            ships = Integer.parseInt(shipsField.getText().trim());
        } catch (Exception ex) {
            statusLabel.setText("Invalid ship count.");
            return;
        }
        if (ships < 1) {
            statusLabel.setText("Ships must be >= 1.");
            return;
        }

        int available = shipsAvailableOnPlanet(state, pendingSourceId);
        if (ships > available) {
            statusLabel.setText("Only " + available + " ships available on that planet (after queue).");
            return;
        }

        orderQueue.add(new Order(pendingSourceId, pendingDestId, ships));
        pendingSourceId = null;
        pendingDestId = null;
        canvas.setHighlights(null, null);
        refreshQueueLabel();
        statusLabel.setText("Order added. It will be sent on next 2s tick.");
    }

    /** Ships on planet minus already queued from that planet this turn. */
    private int shipsAvailableOnPlanet(GameState state, int planetId) {
        Planet p = state.getPlanetById(planetId);
        if (p == null || p.getOwner() != 1) return 0;
        int used = 0;
        for (Order o : orderQueue) {
            if (o.getSourcePlanetId() == planetId) used += o.getNumShips();
        }
        return Math.max(0, p.getNumShips() - used);
    }

    private void refreshQueueLabel() {
        if (orderQueue.isEmpty()) {
            queueLabel.setText("Queue: (empty) — e.g. 20+10 from two planets to take a 30 world.");
            return;
        }
        StringBuilder sb = new StringBuilder("Queue: ");
        for (int i = 0; i < orderQueue.size(); i++) {
            Order o = orderQueue.get(i);
            if (i > 0) sb.append(" | ");
            sb.append("P").append(o.getSourcePlanetId()).append("→P").append(o.getDestPlanetId()).append(":").append(o.getNumShips());
        }
        queueLabel.setText(sb.toString());
    }

    private static int totalShips(GameState s, int owner) {
        int sum = 0;
        for (Planet p : s.getPlanets()) {
            if (p.getOwner() == owner) sum += p.getNumShips();
        }
        for (Fleet f : s.getFleets()) {
            if (f.getOwner() == owner) sum += f.getNumShips();
        }
        return sum;
    }

    private GameState loadDefaultMap() {
        try (InputStream in = getClass().getResourceAsStream("/maps/default.txt")) {
            if (in != null) return MapParser.parseMap(in);
        } catch (Exception ex) {
            statusLabel.setText("Failed to load map: " + ex.getMessage());
        }
        return null;
    }

    private void resetGame() {
        GameState state = loadDefaultMap();
        if (state == null) return;
        orderQueue.clear();
        pendingSourceId = null;
        pendingDestId = null;
        currentState.set(state.copy());
        turnCounter.set(0);
        canvas.setState(state);
        canvas.setHighlights(null, null);
        refreshQueueLabel();
        updateHudLabels(hudP1, hudCenter, hudP2, state, 0, realtimeRunning);
        statusLabel.setText("Realtime ON (2s/tick). Tap cyan → tap target → ships → Add.");
        realtimeRunning = true;
        pendingTicks.set(0);
        nextTurnBtn.setText("Pause");
        nextTurnBtn.setDisable(false);
        realtimeTicker.playFromStart();
    }

    private boolean isPlayer1Blocked(GameState state) {
        return state.getPlanetsByOwner(1).isEmpty();
    }

    private void onRealtimeTickSignal() {
        if (!realtimeRunning) return;
        pendingTicks.incrementAndGet();
        tryProcessQueuedTick();
    }

    private void tryProcessQueuedTick() {
        if (!realtimeRunning) return;
        if (pendingTicks.get() <= 0) return;
        if (!turnInProgress.compareAndSet(false, true)) return;
        pendingTicks.decrementAndGet();

        GameState state = currentState.get();
        if (state == null) {
            turnInProgress.set(false);
            return;
        }

        List<Order> playerOrders = new ArrayList<>(orderQueue);
        orderQueue.clear();
        refreshQueueLabel();
        MCTSAgent player2 = new MCTSAgent(2, 80);
        statusLabel.setText("Tick running…");

        executor.submit(() -> {
            long tickStartNs = System.nanoTime();
            try {
                GameState forLoopState = state.copy();
                int nextTickNumber = turnCounter.get() + 1;
                List<Order> aiOrders = (nextTickNumber % AI_ATTACK_EVERY_N_TICKS == 0)
                        ? player2.getOrders(forLoopState, 2)
                        : Collections.emptyList();
                GameEngine.advanceTwoPlayers(forLoopState, playerOrders, aiOrders);
                Platform.runLater(() -> {
                    writeTickLatencyMs(tickStartNs);
                    currentState.set(forLoopState);
                    canvas.setState(forLoopState);
                    int w = forLoopState.getWinner();
                    int t = turnCounter.incrementAndGet();
                    updateHudLabels(hudP1, hudCenter, hudP2, forLoopState, t, realtimeRunning);
                    if (w == 1) {
                        statusLabel.setText("You win.");
                        realtimeRunning = false;
                        nextTurnBtn.setText("Resume");
                        pendingTicks.set(0);
                        realtimeTicker.pause();
                    } else if (w == 2) {
                        statusLabel.setText("AI wins.");
                        realtimeRunning = false;
                        nextTurnBtn.setText("Resume");
                        pendingTicks.set(0);
                        realtimeTicker.pause();
                    } else if (isPlayer1Blocked(forLoopState)) {
                        statusLabel.setText("No P1 planet left.");
                        realtimeRunning = false;
                        nextTurnBtn.setText("Resume");
                        pendingTicks.set(0);
                        realtimeTicker.pause();
                    } else {
                        statusLabel.setText("Realtime ON (2s/tick). Queue orders anytime.");
                    }
                });
            } finally {
                Platform.runLater(() -> {
                    turnInProgress.set(false);
                    tryProcessQueuedTick();
                });
            }
        });
    }

    private static void writeTickLatencyMs(long tickStartNs) {
        try {
            Files.createDirectories(LATENCY_FILE.getParent());
            double ms = (System.nanoTime() - tickStartNs) / 1_000_000.0;
            Files.writeString(LATENCY_FILE, String.format(java.util.Locale.US, "%.3f", ms), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private void toggleRealtime() {
        realtimeRunning = !realtimeRunning;
        if (realtimeRunning) {
            nextTurnBtn.setText("Pause");
            statusLabel.setText("Realtime resumed.");
            realtimeTicker.play();
            tryProcessQueuedTick();
        } else {
            nextTurnBtn.setText("Resume");
            statusLabel.setText("Realtime paused.");
            realtimeTicker.pause();
        }
        GameState s = currentState.get();
        if (s != null) updateHudLabels(hudP1, hudCenter, hudP2, s, turnCounter.get(), realtimeRunning);
    }

    private static void updateHudLabels(Label hudP1, Label hudCenter, Label hudP2, GameState s, int turn, boolean realtime) {
        hudP1.setText("P1: " + totalShips(s, 1));
        hudP2.setText("P2: " + totalShips(s, 2));
        String mode = realtime ? "RT" : "PAUSE";
        if (turn <= 0) hudCenter.setText(mode + " T0");
        else hudCenter.setText(mode + " T" + turn);
    }

    public void shutdown() {
        realtimeTicker.stop();
        if (executor != null) executor.shutdown();
    }
}
