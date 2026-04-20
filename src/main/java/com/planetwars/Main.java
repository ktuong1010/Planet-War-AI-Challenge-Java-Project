package com.planetwars;

import com.planetwars.ui.GameView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Portrait window (9:16).
 */
public class Main extends Application {

    public static final double VIEW_WIDTH = 540;
    public static final double VIEW_HEIGHT = 960;

    @Override
    public void start(Stage stage) {
        GameView view = new GameView();
        stage.setTitle("Planet Wars");
        Scene scene = new Scene(view, VIEW_WIDTH, VIEW_HEIGHT);
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setOnCloseRequest(e -> view.shutdown());
        stage.show();
    }

    public static void main(String[] args) {
        Application.launch(Main.class, args);
    }
}
