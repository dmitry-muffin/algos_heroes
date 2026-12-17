import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.*;
import com.battle.heroes.army.programs.computer.ComputerKnightProgram;
import com.battle.heroes.army.programs.user.UserKnightProgram;
import com.battle.heroes.loader.ClassLoader;
import com.battle.heroes.util.GameSpeedUtil;

import java.lang.reflect.Field;
import java.util.*;

public class HeroesChecks {
    public static void main(String[] args) throws Exception {
        checkGeneration(ClassLoader.getGeneratePreset());
        SuitableForAttackUnitsFinder finder = ClassLoader.getSuitableForAttackUnitsFinder();
        checkTargets(finder);
        UnitTargetPathFinder paths = ClassLoader.getUnitTargetPathFinder();
        checkPaths(paths);
        SimulateBattle battle = ClassLoader.getSimulateBattle();
        checkBattle(battle);
        checkGamePrograms(battle, finder, paths);
        System.out.println("OK: generation, targets, shortest paths, battle rounds, load and game integration");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static Unit type(String name, int health, int attack, int cost) {
        return new Unit(name, name, health, attack, cost, "Close combat",
                Map.of("Knight", 0.1), Map.of(), 0, 0);
    }

    private static Unit at(int x, int y) {
        Unit u = type("Knight", 10, 5, 50);
        u.setxCoordinate(x);
        u.setyCoordinate(y);
        return u;
    }

    private static void checkGeneration(GeneratePreset generator) {
        Unit knight = type("Knight", 30, 5, 50);
        Unit archer = type("Archer", 10, 2, 20);
        List<Unit> types = List.of(knight, type("Swordsman", 20, 4, 40),
                type("Pikeman", 15, 3, 30), archer);
        Army army = generator.generate(types, 1500);
        Set<String> names = new HashSet<>();
        Set<Integer> cells = new HashSet<>();
        Map<String, Integer> counts = new HashMap<>();
        int spent = 0;
        for (Unit u : army.getUnits()) {
            check(names.add(u.getName()) && u.isAlive(), "Duplicate name or dead recruit");
            check(u.getxCoordinate() >= 0 && u.getxCoordinate() < 3
                    && u.getyCoordinate() >= 0 && u.getyCoordinate() < 21, "Deployment zone");
            check(cells.add(21 * u.getxCoordinate() + u.getyCoordinate()), "Overlapping units");
            check(counts.merge(u.getUnitType(), 1, Integer::sum) <= 11, "Type limit");
            spent += u.getCost();
        }
        check(spent == 1500 && spent == army.getPoints(), "Budget and points");
        check(counts.equals(Map.of("Knight", 11, "Swordsman", 11, "Pikeman", 11, "Archer", 9)), "Game preset");
        check(generator.generate(List.of(archer, knight), 50).getUnits().get(0).getUnitType().equals("Knight"),
                "Health breaks efficiency tie");
        check(generator.generate(types, 19).getUnits().isEmpty(), "Insufficient budget");
        check(generator.generate(List.of(), 0).getPoints() == 0, "Empty input");
        Unit efficient = type("Fast", 1, 3, 20);
        Unit first = generator.generate(List.of(knight, efficient), 50).getUnits().get(0);
        check(first != efficient && first.getUnitType().equals("Fast")
                && first.getAttackBonuses().equals(efficient.getAttackBonuses()), "Attack priority and copy");
        check(generator.generate(types, 51).getPoints() == 50, "Unspendable remainder");
    }

    private static void checkTargets(SuitableForAttackUnitsFinder finder) {
        Unit a = at(0, 0), b = at(0, 1), gap = at(0, 3), dead = at(0, 2), other = at(1, 1);
        dead.setAlive(false);
        var rows = List.of(List.of(b, dead, gap, a), List.of(other), List.<Unit>of());
        check(finder.getSuitableUnits(rows, true).equals(List.of(gap, a, other)), "Left neighbour");
        check(finder.getSuitableUnits(rows, false).equals(List.of(b, gap, other)), "Right neighbour");
        check(finder.getSuitableUnits(List.of(List.of(dead), List.of()), true).isEmpty(), "No live targets");
    }

    private static void checkPaths(UnitTargetPathFinder finder) {
        Unit start = at(0, 0), goal = at(26, 20);
        check(finder.getTargetPath(start, start, List.of(start)).size() == 1, "Identical endpoints");
        check(finder.getTargetPath(start, goal, List.of(start, goal)).size() == 27, "Open diagonal");
        Unit gate = at(1, 1);
        List<Unit> wall = List.of(at(0, 1), at(1, 0), gate);
        check(finder.getTargetPath(start, goal, wall).isEmpty(), "Sealed corner");
        gate.setAlive(false);
        check(finder.getTargetPath(start, goal, wall).size() == 27, "Dead unit blocks passage");
        Random random = new Random(2026);
        for (int i = 0; i < 200; i++) {
            boolean[][] blocked = new boolean[27][21];
            List<Unit> units = new ArrayList<>(List.of(start, goal));
            for (int x = 0; x < 27; x++) {
                for (int y = 0; y < 21; y++) {
                    if ((x == 0 && y == 0) || (x == 26 && y == 20)) continue;
                    if (random.nextDouble() < 0.35) {
                        blocked[x][y] = true;
                        units.add(at(x, y));
                    }
                }
            }
            List<Edge> path = finder.getTargetPath(start, goal, units);
            check(path.size() == bfsLength(blocked), "Shortest path, map " + i);
            if (path.isEmpty()) continue;
            Edge prev = path.get(0);
            check(prev.getX() == 0 && prev.getY() == 0, "Path start");
            for (Edge step : path.subList(1, path.size())) {
                int dx = Math.abs(step.getX() - prev.getX()), dy = Math.abs(step.getY() - prev.getY());
                check(Math.max(dx, dy) == 1 && !blocked[step.getX()][step.getY()], "Invalid step");
                prev = step;
            }
            check(prev.getX() == 26 && prev.getY() == 20, "Path end");
        }
    }

    private static int bfsLength(boolean[][] blocked) {
        int[][] length = new int[27][21];
        Queue<Edge> queue = new ArrayDeque<>();
        queue.add(new Edge(0, 0));
        length[0][0] = 1;
        while (!queue.isEmpty()) {
            Edge p = queue.remove();
            for (int x = Math.max(0, p.getX() - 1); x <= Math.min(26, p.getX() + 1); x++) {
                for (int y = Math.max(0, p.getY() - 1); y <= Math.min(20, p.getY() + 1); y++) {
                    if (blocked[x][y] || length[x][y] != 0) continue;
                    length[x][y] = length[p.getX()][p.getY()] + 1;
                    queue.add(new Edge(x, y));
                }
            }
        }
        return length[26][20];
    }

    private interface Attack {
        Unit run() throws InterruptedException;
    }

    private static void onAttack(Unit actor, Attack attack) {
        actor.setProgram(new Program(actor, null, null, null) {
            public Unit attack() throws InterruptedException { return attack.run(); }
        });
    }

    private static void setLog(SimulateBattle battle, PrintBattleLog log) throws Exception {
        Field field = battle.getClass().getDeclaredField("printBattleLog");
        field.setAccessible(true);
        field.set(battle, log);
    }

    private static void checkBattle(SimulateBattle battle) throws Exception {
        List<String> log = new ArrayList<>();
        setLog(battle, (a, t) -> log.add(a.getName() + "/" + (t == null ? "-" : t.getName())));
        Unit fast = type("A", 10, 8, 1), slow = type("B", 10, 3, 1);
        Unit strong = type("C", 10, 9, 1), weak = type("D", 10, 1, 1);
        int[] turns = {0};
        onAttack(fast, () -> {
            if (++turns[0] == 1) {
                strong.setAlive(false);
                return strong;
            }
            fast.setAlive(false);
            weak.setAlive(false);
            return weak;
        });
        onAttack(weak, () -> null);
        onAttack(slow, () -> null);
        battle.simulate(new Army(List.of(slow, fast)), new Army(List.of(weak, strong)));
        check(log.equals(List.of("A/C", "D/-", "B/-", "A/D")), "Rounds, losses and nulls: " + log);
        log.clear();
        battle.simulate(new Army(List.of(fast)), new Army(List.of(slow)));
        check(log.isEmpty(), "Already defeated army");

        // The extra player unit still gets its turn after the computer queue is exhausted.
        Unit middle = type("M", 8, 6, 1);
        fast.setAlive(true);
        weak.setAlive(true);
        strong.setAlive(true);
        for (Unit actor : List.of(slow, middle, fast, weak, strong)) onAttack(actor, () -> null);
        battle.simulate(new Army(List.of(slow, middle, fast)), new Army(List.of(weak, strong)));
        check(log.equals(List.of("A/-", "C/-", "M/-", "D/-", "B/-")), "Alternating initiative");
        log.clear();

        List<Unit> many = new ArrayList<>();
        for (int i = 0; i < 10000; i++) {
            Unit u = type("P" + i, 1, i % 13, 1);
            onAttack(u, () -> null);
            many.add(u);
        }
        battle.simulate(new Army(many), new Army(List.of(slow)));
        check(log.size() == 10001, "Full round without a target");
        onAttack(slow, () -> { throw new InterruptedException("test"); });
        try {
            battle.simulate(new Army(List.of(slow)), new Army(many));
            throw new AssertionError("Interrupted battle continued");
        } catch (InterruptedException expected) {
            check(log.size() == 10001, "Interrupted attack logged as completed");
        }
    }

    private static void checkGamePrograms(SimulateBattle battle, SuitableForAttackUnitsFinder finder,
                                          UnitTargetPathFinder paths) throws Exception {
        Unit player = at(24, 10), computer = at(2, 10);
        Army right = new Army(List.of(player)), left = new Army(List.of(computer));
        GameSpeedUtil speed = new GameSpeedUtil(0);
        player.setProgram(new UserKnightProgram(player, right, left, speed, finder, paths));
        computer.setProgram(new ComputerKnightProgram(computer, left, right, speed, finder, paths));
        List<Unit> hits = new ArrayList<>();
        setLog(battle, (actor, target) -> hits.add(target));
        battle.simulate(right, left);
        check(hits.equals(List.of(computer, player, computer))
                && player.isAlive() && !computer.isAlive(), "Battle with real game programs");
    }
}
