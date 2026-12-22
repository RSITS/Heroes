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
    private static final int[][] DIRECTIONS = {
            {-1, -1}, {-1, 0}, {-1, 1},
            {0, -1},           {0, 1},
            {1, -1},  {1, 0},  {1, 1}
    };

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        List<Edge> emptyPath = new ArrayList<>();
        if (attackUnit == null || targetUnit == null) {
            return emptyPath;
        }

        int startX = attackUnit.getxCoordinate();
        int startY = attackUnit.getyCoordinate();
        int targetX = targetUnit.getxCoordinate();
        int targetY = targetUnit.getyCoordinate();

        if (!isInside(startX, startY) || !isInside(targetX, targetY)) {
            return emptyPath;
        }

        int cellCount = WIDTH * HEIGHT;
        boolean[] blocked = new boolean[cellCount];
        if (existingUnitList != null) {
            for (Unit unit : existingUnitList) {
                if (unit != null && unit.isAlive()
                        && isInside(unit.getxCoordinate(), unit.getyCoordinate())) {
                    blocked[toIndex(unit.getxCoordinate(), unit.getyCoordinate())] = true;
                }
            }
        }
        int start = toIndex(startX, startY);
        int target = toIndex(targetX, targetY);
        blocked[start] = false;
        blocked[target] = false;

        int[] distances = new int[cellCount];
        int[] parents = new int[cellCount];
        boolean[] visited = new boolean[cellCount];
        Arrays.fill(distances, Integer.MAX_VALUE);
        Arrays.fill(parents, -1);
        distances[start] = 0;

        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingInt(node -> node.distance));
        open.add(new Node(start, heuristic(startX, startY, targetX, targetY)));

        while (!open.isEmpty()) {
            Node current = open.poll();
            if (visited[current.index]) {
                continue;
            }
            if (current.index == target) {
                return buildPath(parents, start, target);
            }
            visited[current.index] = true;

            int currentX = current.index % WIDTH;
            int currentY = current.index / WIDTH;

            for (int[] direction : DIRECTIONS) {
                int nextX = currentX + direction[0];
                int nextY = currentY + direction[1];
                if (!isInside(nextX, nextY)) {
                    continue;
                }

                int next = toIndex(nextX, nextY);
                if (blocked[next] || visited[next]) {
                    continue;
                }

                int newDistance = distances[current.index] + 1;
                if (newDistance < distances[next]) {
                    distances[next] = newDistance;
                    parents[next] = current.index;
                    open.add(new Node(next, newDistance + heuristic(nextX, nextY, targetX, targetY)));
                }
            }
        }

        return emptyPath;
    }

    private List<Edge> buildPath(int[] parents, int start, int target) {
        List<Edge> path = new ArrayList<>();
        for (int current = target; current != -1; current = parents[current]) {
            path.add(new Edge(current % WIDTH, current / WIDTH));
            if (current == start) {
                Collections.reverse(path);
                return path;
            }
        }
        return new ArrayList<>();
    }

    private int heuristic(int x, int y, int targetX, int targetY) {
        return Math.max(Math.abs(x - targetX), Math.abs(y - targetY));
    }

    private boolean isInside(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    private int toIndex(int x, int y) {
        return y * WIDTH + x;
    }

    private static class Node {
        private final int index;
        private final int distance;

        private Node(int index, int distance) {
            this.index = index;
            this.distance = distance;
        }
    }
}
