package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    private static final int HEIGHT = 21;

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        List<Unit> suitableUnits = new ArrayList<>();
        if (unitsByRow == null || unitsByRow.isEmpty()) {
            return suitableUnits;
        }

        int[] frontRows = new int[HEIGHT];
        Arrays.fill(frontRows, -1);

        for (int row = 0; row < unitsByRow.size(); row++) {
            List<Unit> unitsInRow = unitsByRow.get(row);
            if (unitsInRow == null) {
                continue;
            }
            for (Unit unit : unitsInRow) {
                if (unit == null || !unit.isAlive()) {
                    continue;
                }
                int y = unit.getyCoordinate();
                if (y < 0 || y >= HEIGHT) {
                    continue;
                }
                if (frontRows[y] == -1
                        || isLeftArmyTarget && row > frontRows[y]
                        || !isLeftArmyTarget && row < frontRows[y]) {
                    frontRows[y] = row;
                }
            }
        }

        for (int row = 0; row < unitsByRow.size(); row++) {
            List<Unit> unitsInRow = unitsByRow.get(row);
            if (unitsInRow == null) {
                continue;
            }
            for (Unit unit : unitsInRow) {
                if (unit != null && unit.isAlive()) {
                    int y = unit.getyCoordinate();
                    if (y >= 0 && y < HEIGHT && frontRows[y] == row) {
                        suitableUnits.add(unit);
                    }
                }
            }
        }

        return suitableUnits;
    }
}
