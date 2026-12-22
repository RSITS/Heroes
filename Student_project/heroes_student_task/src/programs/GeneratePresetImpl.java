package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int MAX_UNITS_OF_TYPE = 11;
    private static final int ARMY_WIDTH = 3;
    private static final int FIRST_COLUMN = 0;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> unitTypes = new ArrayList<>();
        if (unitList != null) {
            for (Unit unit : unitList) {
                if (unit != null && unit.getCost() >= 0) {
                    unitTypes.add(unit);
                }
            }
        }

        unitTypes.sort(Comparator
                .comparingDouble(GeneratePresetImpl::attackPerCost)
                .thenComparingDouble(GeneratePresetImpl::healthPerCost)
                .reversed());

        Army army = new Army();
        int remainingPoints = Math.max(0, maxPoints);

        for (Unit unitType : unitTypes) {
            for (int number = 1; number <= MAX_UNITS_OF_TYPE; number++) {
                if (unitType.getCost() > remainingPoints) {
                    break;
                }

                int index = army.getUnits().size();
                Unit unit = new Unit(
                        unitType.getUnitType() + " " + number,
                        unitType.getUnitType(),
                        unitType.getHealth(),
                        unitType.getBaseAttack(),
                        unitType.getCost(),
                        unitType.getAttackType(),
                        unitType.getAttackBonuses(),
                        unitType.getDefenceBonuses(),
                        FIRST_COLUMN + index % ARMY_WIDTH,
                        index / ARMY_WIDTH
                );
                army.getUnits().add(unit);
                remainingPoints -= unit.getCost();
            }
        }

        int points = maxPoints > 0 ? maxPoints - remainingPoints : 0;
        army.setPoints(points);
        return army;
    }

    private static double attackPerCost(Unit unit) {
        return unit.getCost() == 0
                ? Double.POSITIVE_INFINITY
                : (double) unit.getBaseAttack() / unit.getCost();
    }

    private static double healthPerCost(Unit unit) {
        return unit.getCost() == 0
                ? Double.POSITIVE_INFINITY
                : (double) unit.getHealth() / unit.getCost();
    }
}
