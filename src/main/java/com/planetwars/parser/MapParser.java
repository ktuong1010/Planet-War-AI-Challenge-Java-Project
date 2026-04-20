package com.planetwars.parser;

import com.planetwars.model.GameState;
import com.planetwars.model.Planet;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

// Parses map files: first line N (planets), then N lines "x y owner ships growth".
 
public final class MapParser {

    public static GameState parseMap(InputStream in) throws IOException {
        List<Planet> planets = new ArrayList<>();
        try (Scanner sc = new Scanner(new BufferedReader(new InputStreamReader(in)))) {
            int n = sc.nextInt();
            for (int i = 0; i < n; i++) {
                double x = sc.nextDouble();
                double y = sc.nextDouble();
                int owner = sc.nextInt();
                int ships = sc.nextInt();
                int growth = sc.nextInt();
                planets.add(new Planet(i, x, y, owner, ships, growth));
            }
        }
        return new GameState(planets, new ArrayList<>(), 0);
    }

    public static GameState parseMap(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return parseMap(in);
        }
    }
}
