package com.planetwars.ui;

import com.planetwars.model.Fleet;
import com.planetwars.model.GameState;
import com.planetwars.model.Planet;

import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

//Portrait map: flow-field, stars, planets, fleets. Supports hit-testing for click UI.

public class GameCanvas extends Canvas {

    private static final Color BG = Color.BLACK;
    private static final Color P1_PLANET = Color.web("#00D4FF");
    private static final Color P2_PLANET = Color.web("#FFE135");
    private static final Color NEUTRAL_PLANET = Color.web("#8A8A8A");
    private static final Color P1_FLEET = Color.web("#00E5FF");
    private static final Color P2_FLEET = Color.web("#FFEB3B");
    private static final Color HIGHLIGHT = Color.web("#FFFFFF", 0.85);

    private static final double MARGIN = 28;

    private GameState state;
    //P1 selection highlight (click-to-select).
    private Integer highlightSourceId;
    private Integer highlightDestId;

    //Cached flow-field + stars; redraw only when size changes (avoids stacked strokes).
    private Image cachedStaticBg;
    private double cachedBgW;
    private double cachedBgH;

    public GameCanvas(double width, double height) {
        super(width, height);
        widthProperty().addListener((o, a, b) -> {
            cachedStaticBg = null;
            draw();
        });
        heightProperty().addListener((o, a, b) -> {
            cachedStaticBg = null;
            draw();
        });
    }

    public void setState(GameState state) {
        this.state = state;
        draw();
    }

    public void setHighlights(Integer sourcePlanetId, Integer destPlanetId) {
        this.highlightSourceId = sourcePlanetId;
        this.highlightDestId = destPlanetId;
        draw();
    }

    //Returns planet id under screen coordinates, or null.

    public Integer findPlanetAt(double screenX, double screenY) {
        if (state == null) return null;
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) return null;

        Layout L = computeLayout(state, w, h);
        for (Planet p : state.getPlanets()) {
            double cx = L.ox + p.getX() * L.scaleX;
            double cy = L.oy + p.getY() * L.scaleY;
            double r = radiusForPlanet(p);
            double dx = screenX - cx;
            double dy = screenY - cy;
            if (dx * dx + dy * dy <= r * r) return p.getId();
        }
        return null;
    }

    private static double radiusForPlanet(Planet p) {
        return 10 + Math.min(p.getNumShips() / 4.0, 14);
    }

    private static final class Layout {
        final double ox;
        final double oy;
        final double scaleX;
        final double scaleY;

        Layout(double ox, double oy, double scaleX, double scaleY) {
            this.ox = ox;
            this.oy = oy;
            this.scaleX = scaleX;
            this.scaleY = scaleY;
        }
    }

    private Layout computeLayout(GameState state, double w, double h) {
        double minX = 0, maxX = 1, minY = 0, maxY = 1;
        for (Planet p : state.getPlanets()) {
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
        }
        double pad = 0.06;
        minX -= pad;
        maxX += pad;
        minY -= pad;
        maxY += pad;
        double scaleX = (w - 2 * MARGIN) / (maxX - minX);
        double scaleY = (h - 2 * MARGIN) / (maxY - minY);
        double ox = MARGIN - minX * scaleX;
        double oy = MARGIN - minY * scaleY;
        return new Layout(ox, oy, scaleX, scaleY);
    }

    public void draw() {
        GraphicsContext gc = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) return;

        gc.clearRect(0, 0, w, h);
        drawStaticBackground(gc, w, h);

        if (state == null) return;

        Layout L = computeLayout(state, w, h);

        for (Fleet f : state.getFleets()) {
            Planet src = state.getPlanetById(f.getSourcePlanetId());
            Planet dest = state.getPlanetById(f.getDestPlanetId());
            if (src == null || dest == null) continue;
            double total = Math.ceil(src.distanceTo(dest));
            if (total < 1) total = 1;
            double frac = (total - f.getTurnsRemaining()) / total;
            frac = Math.max(0, Math.min(1, frac));
            double sx = src.getX() + frac * (dest.getX() - src.getX());
            double sy = src.getY() + frac * (dest.getY() - src.getY());
            double px = L.ox + sx * L.scaleX;
            double py = L.oy + sy * L.scaleY;
            Color c = f.getOwner() == 1 ? P1_FLEET : P2_FLEET;
            drawFleetDiamond(gc, px, py, 9, c);
            gc.setFill(Color.BLACK);
            gc.setFont(Font.font("System", FontWeight.BOLD, 9));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText(String.valueOf(f.getNumShips()), px, py + 3);
        }

        for (Planet p : state.getPlanets()) {
            double x = L.ox + p.getX() * L.scaleX;
            double y = L.oy + p.getY() * L.scaleY;
            double r = radiusForPlanet(p);

            int pid = p.getId();
            boolean hl = (highlightSourceId != null && pid == highlightSourceId)
                    || (highlightDestId != null && pid == highlightDestId);
            if (hl) {
                gc.setStroke(HIGHLIGHT);
                gc.setLineWidth(3);
                gc.strokeOval(x - r - 4, y - r - 4, (r + 4) * 2, (r + 4) * 2);
            }

            Color fill;
            if (p.getOwner() == 1) fill = P1_PLANET;
            else if (p.getOwner() == 2) fill = P2_PLANET;
            else fill = NEUTRAL_PLANET;

            gc.setFill(fill);
            gc.fillOval(x - r, y - r, r * 2, r * 2);
            gc.setStroke(Color.color(0, 0, 0, 0.35));
            gc.setLineWidth(1);
            gc.strokeOval(x - r, y - r, r * 2, r * 2);

            double nubAngle = p.getId() * 1.7;
            double nx = x + Math.cos(nubAngle) * (r + 3);
            double ny = y + Math.sin(nubAngle) * (r + 3);
            gc.setFill(fill.brighter());
            gc.fillOval(nx - 3, ny - 3, 6, 6);

            String label = String.valueOf(p.getNumShips());
            gc.setFont(Font.font("System", FontWeight.BOLD, Math.max(10, r * 0.55)));
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(2);
            gc.strokeText(label, x, y + 4);
            gc.setFill(Color.BLACK);
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText(label, x, y + 4);
        }
    }

    private void drawStaticBackground(GraphicsContext gc, double w, double h) {
        if (cachedStaticBg == null || Math.abs(w - cachedBgW) > 0.5 || Math.abs(h - cachedBgH) > 0.5) {
            Canvas off = new Canvas(w, h);
            GraphicsContext ogc = off.getGraphicsContext2D();
            ogc.setFill(BG);
            ogc.fillRect(0, 0, w, h);
            drawFlowField(ogc, w, h);
            drawStarDots(ogc, w, h);
            SnapshotParameters sp = new SnapshotParameters();
            sp.setFill(Color.TRANSPARENT);
            cachedStaticBg = off.snapshot(sp, null);
            cachedBgW = w;
            cachedBgH = h;
        }
        gc.drawImage(cachedStaticBg, 0, 0);
    }

    private static void drawFleetDiamond(GraphicsContext gc, double cx, double cy, double s, Color c) {
        gc.save();
        gc.setFill(c);
        gc.setStroke(Color.color(0, 0, 0, 0.45));
        gc.setLineWidth(1);
        double[] xs = {cx, cx + s, cx, cx - s};
        double[] ys = {cy - s, cy, cy + s, cy};
        gc.fillPolygon(xs, ys, 4);
        gc.strokePolygon(xs, ys, 4);
        gc.restore();
    }

    private static void drawFlowField(GraphicsContext gc, double w, double h) {
        gc.setStroke(Color.color(1, 1, 1, 0.09));
        gc.setLineWidth(0.55);
        int lines = 28;
        for (int i = 0; i < lines; i++) {
            double seed = i * 17.13;
            gc.beginPath();
            double x0 = (seed * 13.7) % w;
            double y0 = (seed * 7.3) % h;
            gc.moveTo(x0, y0);
            for (int s = 0; s < 22; s++) {
                double t = s * 0.04;
                double x = x0 + t * w * 0.35 + 40 * Math.sin(t * 6 + seed);
                double y = y0 + t * h * 0.4 + 35 * Math.cos(t * 5 + seed * 0.5);
                if (x < -20 || x > w + 20 || y < -20 || y > h + 20) break;
                gc.lineTo(x, y);
            }
            gc.stroke();
        }
    }

    private static void drawStarDots(GraphicsContext gc, double w, double h) {
        for (int i = 0; i < 120; i++) {
            double sx = (i * 97.31 + 11) % w;
            double sy = (i * 53.17 + 29) % h;
            Color c = (i % 3 == 0) ? Color.web("#FF6B9D", 0.55) : Color.web("#69F0AE", 0.45);
            if (i % 5 == 0) c = Color.web("#B0BEC5", 0.35);
            gc.setFill(c);
            gc.fillOval(sx, sy, 2, 2);
        }
    }
}
