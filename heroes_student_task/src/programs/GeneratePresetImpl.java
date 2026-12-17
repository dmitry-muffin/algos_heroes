package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int TYPE_LIMIT = 11;
    private static final int DEPLOYMENT_WIDTH = 3;
    private static final int HEIGHT = 21;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> types = new ArrayList<>(unitList);
        types.sort((a, b) -> {
            int byAttack = Long.compare((long) b.getBaseAttack() * a.getCost(),
                    (long) a.getBaseAttack() * b.getCost());
            if (byAttack != 0) return byAttack;
            return Long.compare((long) b.getHealth() * a.getCost(),
                    (long) a.getHealth() * b.getCost());
        });

        Army army = new Army();
        for (Unit type : types) {
            int freeCells = DEPLOYMENT_WIDTH * HEIGHT - army.getUnits().size();
            int affordable = (maxPoints - army.getPoints()) / type.getCost();
            int count = Math.min(TYPE_LIMIT, Math.min(affordable, freeCells));
            for (int i = 1; i <= count; i++) {
                int slot = army.getUnits().size();
                int y = slot % HEIGHT;
                int x = (y + slot / HEIGHT) % DEPLOYMENT_WIDTH;
                army.getUnits().add(new Unit(type.getUnitType() + " " + i, type.getUnitType(), type.getHealth(), type.getBaseAttack(), type.getCost(), type.getAttackType(), new HashMap<>(type.getAttackBonuses()), new HashMap<>(type.getDefenceBonuses()), x, y));
            }
            if (count > 0) army.setPoints(army.getPoints() + count * type.getCost());
        }
        return army;
    }
}
