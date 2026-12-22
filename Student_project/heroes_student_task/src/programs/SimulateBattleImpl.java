package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SimulateBattleImpl implements SimulateBattle {
    private PrintBattleLog printBattleLog;

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        if (playerArmy == null || computerArmy == null) {
            return;
        }

        int playerAlive = countAlive(playerArmy);
        int computerAlive = countAlive(computerArmy);

        while (playerAlive > 0 && computerAlive > 0) {
            List<Unit> playerUnits = getLivingUnits(playerArmy);
            List<Unit> computerUnits = getLivingUnits(computerArmy);
            playerUnits.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
            computerUnits.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());

            Set<Unit> playerLiving = new HashSet<>(playerUnits);
            Set<Unit> computerLiving = new HashSet<>(computerUnits);
            int playerIndex = 0;
            int computerIndex = 0;
            boolean playerTurn = true;
            boolean madeProgress = false;

            while ((playerIndex < playerUnits.size() || computerIndex < computerUnits.size())
                    && playerAlive > 0 && computerAlive > 0) {
                boolean playerAttacking;
                Unit unit;

                if (playerTurn && playerIndex < playerUnits.size()) {
                    playerAttacking = true;
                    unit = playerUnits.get(playerIndex++);
                } else if (!playerTurn && computerIndex < computerUnits.size()) {
                    playerAttacking = false;
                    unit = computerUnits.get(computerIndex++);
                } else if (playerIndex < playerUnits.size()) {
                    playerAttacking = true;
                    unit = playerUnits.get(playerIndex++);
                } else {
                    playerAttacking = false;
                    unit = computerUnits.get(computerIndex++);
                }

                if (!unit.isAlive()) {
                    continue;
                }

                Unit target = unit.getProgram().attack();
                if (printBattleLog != null) {
                    printBattleLog.printBattleLog(unit, target);
                }

                if (target != null && target != unit) {
                    madeProgress = true;
                    if (!target.isAlive()) {
                        if (playerAttacking && computerLiving.remove(target)) {
                            computerAlive--;
                        } else if (!playerAttacking && playerLiving.remove(target)) {
                            playerAlive--;
                        }
                    }
                }

                playerTurn = !playerAttacking;
            }

            playerAlive = countAlive(playerArmy);
            computerAlive = countAlive(computerArmy);
            if (!madeProgress) {
                break;
            }
        }
    }

    private List<Unit> getLivingUnits(Army army) {
        List<Unit> livingUnits = new ArrayList<>();
        if (army.getUnits() != null) {
            for (Unit unit : army.getUnits()) {
                if (unit != null && unit.isAlive()) {
                    livingUnits.add(unit);
                }
            }
        }
        return livingUnits;
    }

    private int countAlive(Army army) {
        int count = 0;
        if (army.getUnits() != null) {
            for (Unit unit : army.getUnits()) {
                if (unit != null && unit.isAlive()) {
                    count++;
                }
            }
        }
        return count;
    }
}
