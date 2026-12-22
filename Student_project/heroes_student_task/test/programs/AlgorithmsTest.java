package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AlgorithmsTest {
    private static int checks;

    public static void main(String[] args) throws Exception {
        testGenerate();
        testSuitableUnits();
        testTargetPath();
        testBattleOrder();
        testDeadUnitDoesNotAttack();
        testUnequalArmies();
        testBattleWithoutTargets();
        testLargeBattle();
        System.out.println("All tests passed. Checks: " + checks);
    }

    private static void testGenerate() {
        Unit weak = unit("Weak", 50, 10, 100, 0, 0);
        Unit strong = unit("Strong", 100, 30, 100, 0, 0);
        Unit tough = unit("Tough", 200, 30, 100, 0, 0);
        List<Unit> types = new ArrayList<>(Arrays.asList(weak, strong, tough));

        Army army = new GeneratePresetImpl().generate(types, 2300);

        check(army.getUnits().size() == 23, "Army size and budget usage");
        check(army.getPoints() == 2300, "Army points");
        check(types.get(0) == weak && types.get(1) == strong && types.get(2) == tough,
                "Source unit list is unchanged");
        Map<String, Integer> counts = new HashMap<>();
        Set<String> names = new HashSet<>();
        int cost = 0;
        for (Unit generated : army.getUnits()) {
            counts.merge(generated.getUnitType(), 1, Integer::sum);
            cost += generated.getCost();
            check(generated.getxCoordinate() >= 0 && generated.getxCoordinate() <= 2,
                    "Computer x coordinate on the left side");
            check(generated.getyCoordinate() >= 0 && generated.getyCoordinate() <= 20,
                    "Computer y coordinate");
            check(names.add(generated.getName()), "Unique unit name");
        }
        check(cost <= 2300, "Cost does not exceed maxPoints");
        check(counts.get("Tough") == 11 && counts.get("Strong") == 11 && counts.get("Weak") == 1,
                "Attack ratio, health tie-break and type limit");
        check(army.getUnits().get(0) != tough, "Templates are copied");

        check(new GeneratePresetImpl().generate(types, 99).getUnits().isEmpty(),
                "Insufficient budget");
        check(new GeneratePresetImpl().generate(null, 100).getUnits().isEmpty(),
                "Null unit list");
        Unit free = unit("Free", 10, 1, 0, 0, 0);
        Army freeArmy = new GeneratePresetImpl().generate(Collections.singletonList(free), 0);
        check(freeArmy.getUnits().size() == 11 && freeArmy.getPoints() == 0,
                "Zero-cost units remain limited");
    }

    private static void testSuitableUnits() {
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
        Unit back = unit("Back", 10, 1, 1, 0, 1);
        Unit middle = unit("Middle", 10, 1, 1, 1, 2);
        Unit front = unit("Front", 10, 1, 1, 2, 1);
        Unit deadBlocker = unit("Dead", 10, 1, 1, 2, 2);
        deadBlocker.setAlive(false);
        Unit otherLane = unit("OtherLane", 10, 1, 1, 2, 3);
        List<List<Unit>> computerRows = Arrays.asList(
                Collections.singletonList(back),
                Collections.singletonList(middle),
                Arrays.asList(front, deadBlocker, otherLane)
        );

        List<Unit> computerTargets = finder.getSuitableUnits(computerRows, true);
        check(computerTargets.size() == 3, "Left army exposed units");
        check(!computerTargets.contains(back), "Unit covered through empty column");
        check(computerTargets.contains(middle), "Dead unit does not cover");
        check(computerTargets.contains(front) && computerTargets.contains(otherLane),
                "Front units are suitable");

        Unit playerBack = unit("PlayerBack", 10, 1, 1, 2, 1);
        Unit playerMiddle = unit("PlayerMiddle", 10, 1, 1, 1, 1);
        Unit playerFront = unit("PlayerFront", 10, 1, 1, 0, 1);
        Unit playerOtherLane = unit("PlayerOtherLane", 10, 1, 1, 1, 2);
        List<List<Unit>> playerRows = Arrays.asList(
                Collections.singletonList(playerFront),
                Arrays.asList(playerMiddle, playerOtherLane),
                Collections.singletonList(playerBack)
        );
        List<Unit> playerTargets = finder.getSuitableUnits(playerRows, false);
        check(playerTargets.size() == 2 && playerTargets.contains(playerFront)
                        && playerTargets.contains(playerOtherLane),
                "Right army exposed units and different y lanes");

        check(finder.getSuitableUnits(Arrays.asList(
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList()), true).isEmpty(),
                "Empty rows");
        check(finder.getSuitableUnits(Collections.singletonList(
                Collections.singletonList(deadBlocker)), false).isEmpty(), "No living targets");
        check(finder.getSuitableUnits(null, false).isEmpty(), "Null rows");
    }

    private static void testTargetPath() {
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();
        Unit attacker = unit("Attacker", 10, 1, 1, 1, 2);
        Unit target = unit("Target", 10, 1, 1, 0, 0);
        List<Edge> example = finder.getTargetPath(attacker, target, Arrays.asList(attacker, target));
        checkPath(example, attacker, target);
        check(example.size() == 3, "Example shortest path length");
        check(example.get(1).getX() == 0 && example.get(1).getY() == 1,
                "Example diagonal route");

        attacker = unit("Attacker", 10, 1, 1, 2, 2);
        target = unit("Target", 10, 1, 1, 5, 2);
        Unit obstacle = unit("Obstacle", 10, 1, 1, 3, 2);
        List<Edge> around = finder.getTargetPath(attacker, target,
                Arrays.asList(attacker, target, obstacle));
        checkPath(around, attacker, target);
        check(around.size() == 4, "Diagonal movement preserves shortest distance");
        for (Edge edge : around) {
            check(edge.getX() != 3 || edge.getY() != 2, "Path avoids living obstacle");
        }

        List<Unit> surrounded = new ArrayList<>();
        surrounded.add(attacker);
        surrounded.add(target);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    surrounded.add(unit("Blocker", 10, 1, 1, 5 + dx, 2 + dy));
                }
            }
        }
        check(finder.getTargetPath(attacker, target, surrounded).isEmpty(),
                "Unreachable target");

        Unit dead = unit("DeadObstacle", 10, 1, 1, 3, 2);
        dead.setAlive(false);
        List<Edge> throughDead = finder.getTargetPath(attacker, target,
                Arrays.asList(attacker, target, dead));
        check(throughDead.size() == 4, "Dead units do not block");

        List<Edge> sameCell = finder.getTargetPath(attacker, attacker,
                Collections.singletonList(attacker));
        check(sameCell.size() == 1 && sameCell.get(0).getX() == 2 && sameCell.get(0).getY() == 2,
                "Start equals target");
        Unit outside = unit("Outside", 10, 1, 1, 27, 0);
        check(finder.getTargetPath(attacker, outside, Arrays.asList(attacker, outside)).isEmpty(),
                "Out-of-grid target");

        for (int i = 0; i < 1000; i++) {
            List<Edge> path = finder.getTargetPath(attacker, target,
                    Arrays.asList(attacker, target, obstacle));
            check(path.size() == 4, "Repeated path search " + i);
        }
    }

    private static void testBattleOrder() throws Exception {
        List<String> turns = new ArrayList<>();
        int[] calls = {0};
        Army player = new Army();
        Army computer = new Army();
        Unit p1 = unit("P1", 10, 30, 1, 0, 0);
        Unit p2 = unit("P2", 10, 20, 1, 0, 1);
        Unit c1 = unit("C1", 10, 25, 1, 26, 0);
        Unit c2 = unit("C2", 10, 15, 1, 26, 1);
        player.setUnits(Arrays.asList(p2, p1));
        computer.setUnits(Arrays.asList(c2, c1));
        AttackBehavior behavior = self -> {
            Army enemy = self == p1 || self == p2 ? computer : player;
            turns.add(self.getName());
            calls[0]++;
            Unit target = firstAlive(enemy);
            if (calls[0] == 4) {
                killAll(enemy);
            }
            return target;
        };
        for (Unit unit : player.getUnits()) {
            setProgram(unit, player, computer, behavior);
        }
        for (Unit unit : computer.getUnits()) {
            setProgram(unit, computer, player, behavior);
        }

        List<String> logs = runBattle(player, computer);
        check(turns.equals(Arrays.asList("P1", "C1", "P2", "C2")),
                "Attack sorting and alternating turns: " + turns);
        check(logs.size() == 4, "Log after every attack");
    }

    private static void testDeadUnitDoesNotAttack() throws Exception {
        List<String> turns = new ArrayList<>();
        int[] calls = {0};
        Army player = new Army();
        Army computer = new Army();
        Unit p1 = unit("P1", 10, 100, 1, 0, 0);
        Unit p2 = unit("P2", 10, 70, 1, 0, 1);
        Unit c1 = unit("C1", 10, 90, 1, 26, 0);
        Unit c2 = unit("C2", 10, 80, 1, 26, 1);
        player.setUnits(Arrays.asList(p1, p2));
        computer.setUnits(Arrays.asList(c1, c2));
        AttackBehavior behavior = self -> {
            Army enemy = self == p1 || self == p2 ? computer : player;
            turns.add(self.getName());
            calls[0]++;
            if (calls[0] == 1) {
                c2.setAlive(false);
                c2.setHealth(0);
            }
            if (calls[0] == 3) {
                killAll(computer);
            }
            return firstAlive(enemy);
        };
        for (Unit unit : player.getUnits()) {
            setProgram(unit, player, computer, behavior);
        }
        for (Unit unit : computer.getUnits()) {
            setProgram(unit, computer, player, behavior);
        }

        runBattle(player, computer);
        check(turns.equals(Arrays.asList("P1", "C1", "P2")),
                "Killed unit is removed before its turn: " + turns);
    }

    private static void testUnequalArmies() throws Exception {
        List<String> turns = new ArrayList<>();
        int[] calls = {0};
        Army player = new Army();
        Army computer = new Army();
        Unit p1 = unit("P1", 10, 40, 1, 0, 0);
        Unit p2 = unit("P2", 10, 30, 1, 0, 1);
        Unit p3 = unit("P3", 10, 20, 1, 0, 2);
        Unit c1 = unit("C1", 10, 35, 1, 26, 0);
        player.setUnits(Arrays.asList(p1, p2, p3));
        computer.setUnits(Collections.singletonList(c1));
        AttackBehavior behavior = self -> {
            Army enemy = self == c1 ? player : computer;
            turns.add(self.getName());
            calls[0]++;
            if (calls[0] == 4) {
                killAll(computer);
            }
            return firstAlive(enemy);
        };
        for (Unit unit : player.getUnits()) {
            setProgram(unit, player, computer, behavior);
        }
        setProgram(c1, computer, player, behavior);

        runBattle(player, computer);
        check(turns.equals(Arrays.asList("P1", "C1", "P2", "P3")),
                "Exhausted queue waits for remaining opponents: " + turns);
    }

    private static void testBattleWithoutTargets() throws Exception {
        Army player = new Army();
        Army computer = new Army();
        Unit p1 = unit("P1", 10, 20, 1, 0, 0);
        Unit c1 = unit("C1", 10, 10, 1, 26, 0);
        player.setUnits(Collections.singletonList(p1));
        computer.setUnits(Collections.singletonList(c1));
        int[] attacks = {0};
        AttackBehavior noTarget = self -> {
            attacks[0]++;
            return null;
        };
        setProgram(p1, player, computer, noTarget);
        setProgram(c1, computer, player, noTarget);

        List<String> logs = runBattle(player, computer);
        check(attacks[0] == 2, "No-target round terminates");
        check(logs.size() == 2 && logs.get(0).endsWith(":null") && logs.get(1).endsWith(":null"),
                "Null targets are logged");
        check(p1.isAlive() && c1.isAlive(), "No-target battle leaves units alive");
        new SimulateBattleImpl().simulate(new Army(), new Army());
        new SimulateBattleImpl().simulate(null, null);
        check(true, "Empty and null armies");
    }

    private static void testLargeBattle() throws Exception {
        Army player = new Army();
        Army computer = new Army();
        int[] attacks = {0};
        AttackBehavior kill = self -> {
            attacks[0]++;
            Army enemy = self.getxCoordinate() == 0 ? computer : player;
            Unit target = firstAlive(enemy);
            if (target != null) {
                target.setAlive(false);
                target.setHealth(0);
            }
            return target;
        };
        for (int i = 0; i < 300; i++) {
            Unit p = unit("P" + i, 1, 1, 1, 0, i % 21);
            Unit c = unit("C" + i, 1, 1, 1, 26, i % 21);
            player.getUnits().add(p);
            computer.getUnits().add(c);
            setProgram(p, player, computer, kill);
            setProgram(c, computer, player, kill);
        }

        runBattle(player, computer);
        check(attacks[0] <= 600, "Large battle performs linear number of attacks");
        check(firstAlive(player) == null || firstAlive(computer) == null,
                "Large battle finishes with a defeated army");
    }

    private static List<String> runBattle(Army player, Army computer) throws Exception {
        SimulateBattleImpl simulate = new SimulateBattleImpl();
        List<String> logs = new ArrayList<>();
        PrintBattleLog logger = (attacking, target) ->
                logs.add(attacking.getName() + ":" + (target == null ? "null" : target.getName()));
        Field field = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        field.setAccessible(true);
        field.set(simulate, logger);
        simulate.simulate(player, computer);
        return logs;
    }

    private static void setProgram(Unit unit, Army ally, Army enemy, AttackBehavior behavior) {
        unit.setProgram(new TestProgram(unit, ally, enemy, behavior));
    }

    private static Unit firstAlive(Army army) {
        for (Unit unit : army.getUnits()) {
            if (unit.isAlive()) {
                return unit;
            }
        }
        return null;
    }

    private static void killAll(Army army) {
        for (Unit unit : army.getUnits()) {
            unit.setAlive(false);
            unit.setHealth(0);
        }
    }

    private static Unit unit(String type, int health, int attack, int cost, int x, int y) {
        return new Unit(type, type, health, attack, cost, "Range",
                Collections.emptyMap(), Collections.emptyMap(), x, y);
    }

    private static void checkPath(List<Edge> path, Unit attacker, Unit target) {
        check(!path.isEmpty(), "Path exists");
        Edge first = path.get(0);
        Edge last = path.get(path.size() - 1);
        check(first.getX() == attacker.getxCoordinate() && first.getY() == attacker.getyCoordinate(),
                "Path includes start");
        check(last.getX() == target.getxCoordinate() && last.getY() == target.getyCoordinate(),
                "Path includes target");
        for (int i = 1; i < path.size(); i++) {
            int dx = Math.abs(path.get(i).getX() - path.get(i - 1).getX());
            int dy = Math.abs(path.get(i).getY() - path.get(i - 1).getY());
            check(dx <= 1 && dy <= 1 && dx + dy > 0, "Adjacent path cells");
        }
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private interface AttackBehavior {
        Unit attack(Unit self);
    }

    private static class TestProgram extends Program {
        private final AttackBehavior behavior;

        private TestProgram(Unit unit, Army ally, Army enemy, AttackBehavior behavior) {
            super(unit, ally, enemy, null);
            this.behavior = behavior;
        }

        @Override
        public Unit attack() {
            return behavior.attack(unit);
        }
    }
}
