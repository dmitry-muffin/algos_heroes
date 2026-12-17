package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private record Step(int cell, int distance, int estimate) {}

    private static boolean inside(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    private static int cell(Unit unit) {
        return unit.getyCoordinate() * WIDTH + unit.getxCoordinate();
    }

    private static int remaining(int x, int y, Unit goal) {
        return Math.max(Math.abs(x - goal.getxCoordinate()), Math.abs(y - goal.getyCoordinate()));
    }

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        if (!inside(attackUnit.getxCoordinate(), attackUnit.getyCoordinate()) || !inside(targetUnit.getxCoordinate(), targetUnit.getyCoordinate())) return List.of();

        int start = cell(attackUnit);
        int goal = cell(targetUnit);
        boolean[] blocked = new boolean[WIDTH * HEIGHT];

        for (Unit unit : existingUnitList) {
            if (unit.isAlive() && inside(unit.getxCoordinate(), unit.getyCoordinate())) {
                blocked[cell(unit)] = true;
            }
        }
        blocked[goal] = false;

        int[] distance = new int[WIDTH * HEIGHT];
        Arrays.fill(distance, Integer.MAX_VALUE);
        distance[start] = 0;
        int[] parent = new int[distance.length];
        parent[start] = -1;
        PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingInt(Step::estimate).thenComparing(Comparator.comparingInt(Step::distance).reversed()));
        open.add(new Step(start, 0, remaining(attackUnit.getxCoordinate(), attackUnit.getyCoordinate(), targetUnit)));

        while (!open.isEmpty()) {
            Step current = open.remove();
            if (current.distance() != distance[current.cell()]) continue;

            if (current.cell() == goal) {
                List<Edge> path = new ArrayList<>();
                for (int i = goal; i != -1; i = parent[i]) path.add(new Edge(i % WIDTH, i / WIDTH));
                Collections.reverse(path);
                return path;
            }

            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (dx == 0 && dy == 0) continue;
                    int x = current.cell() % WIDTH + dx;
                    int y = current.cell() / WIDTH + dy;
                    if (!inside(x, y)) continue;
                    int next = y * WIDTH + x;
                    int steps = current.distance() + 1;
                    if (blocked[next] || steps >= distance[next]) continue;
                    distance[next] = steps;
                    parent[next] = current.cell();
                    open.add(new Step(next, steps, steps + remaining(x, y, targetUnit)));
                }
            }
        }
        return List.of();
    }
}
