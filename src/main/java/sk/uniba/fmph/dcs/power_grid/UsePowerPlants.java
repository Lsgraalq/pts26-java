package sk.uniba.fmph.dcs.power_grid;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks one production request: which plants to run and which resources to burn in each of them. Every plant must
 * be owned, used at most once, and get exactly its resource amount of accepted resources.
 */
public final class UsePowerPlants {

    private UsePowerPlants() {
    }

    // Returns the number of cities the chosen plants can supply, or an error.
    // resourcesToBurn.get(i) are the resources burned in the plant numbers.get(i).
    public static ActionResult<Integer> numberOfSuppliableTowns(final List<PowerPlantNumber> numbers,
            final List<List<Resource>> resourcesToBurn, final List<PowerPlant> owned) {
        if (numbers.size() != resourcesToBurn.size()) {
            return ActionResult.failure("Give one list of resources for every power plant (empty for ecological)");
        }
        if (new HashSet<>(numbers).size() != numbers.size()) {
            return ActionResult.failure("A power plant can be used only once per round");
        }
        int towns = 0;
        for (int i = 0; i < numbers.size(); i++) {
            PowerPlant plant = find(numbers.get(i), owned);
            if (plant == null) {
                return ActionResult.failure("Player does not own power plant " + numbers.get(i).number());
            }
            List<Resource> burn = resourcesToBurn.get(i);
            if (burn.size() != plant.resourceAmount()) {
                return ActionResult.failure("Power plant " + plant.number().number() + " needs exactly "
                        + plant.resourceAmount() + " resources");
            }
            Set<Resource> accepted = new HashSet<>(plant.acceptedResources());
            for (Resource r : burn) {
                if (!accepted.contains(r)) {
                    return ActionResult.failure("Power plant " + plant.number().number() + " cannot burn " + r);
                }
            }
            towns += plant.numberOfCities();
        }
        return ActionResult.success(towns);
    }

    private static PowerPlant find(final PowerPlantNumber number, final List<PowerPlant> owned) {
        for (PowerPlant p : owned) {
            if (p.number().equals(number)) {
                return p;
            }
        }
        return null;
    }
}
