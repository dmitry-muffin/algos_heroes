package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {

    private PrintBattleLog printBattleLog;
    private static final Comparator<Unit> INITIATIVE = Comparator.comparingInt(Unit::getBaseAttack).reversed();

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        List<Unit> players = new ArrayList<>(playerArmy.getUnits());
        List<Unit> computers = new ArrayList<>(computerArmy.getUnits());
        while (true) {
            players.removeIf(unit -> !unit.isAlive());
            computers.removeIf(unit -> !unit.isAlive());
            int playersAlive = players.size();
            int computersAlive = computers.size();
            if (playersAlive == 0 || computersAlive == 0) return;

            players.sort(INITIATIVE);
            computers.sort(INITIATIVE);
            int p = 0;
            int c = 0;
            boolean playerTurn = true;
            boolean foundTarget = false;
            while (playersAlive > 0 && computersAlive > 0) {
                while (p < players.size() && !players.get(p).isAlive()) p++;
                while (c < computers.size() && !computers.get(c).isAlive()) c++;
                if (p == players.size() && c == computers.size()) break;

                boolean fromPlayer = c == computers.size() || (playerTurn && p < players.size());
                Unit actor = fromPlayer ? players.get(p++) : computers.get(c++);
                Unit target = actor.getProgram().attack();
                printBattleLog.printBattleLog(actor, target);

                if (target != null) {
                    foundTarget = true;
                    if (!target.isAlive()) {
                        if (fromPlayer) computersAlive--;
                        else playersAlive--;
                    }
                }

                if (!actor.isAlive()) {
                    if (fromPlayer) playersAlive--;
                    else computersAlive--;
                }
                playerTurn = !fromPlayer;
            }

            if (!foundTarget || playersAlive == 0 || computersAlive == 0) return;
        }
    }
}
