package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Most cities a player can supply with the resources they have (used for the final scoring). Tries every subset of
 * plants (a player has at most 3) and checks that the resources are enough, coal and oil being shared by hybrids.
 */
public final class MaximumNumberOfUsablePowerPlants {

    private MaximumNumberOfUsablePowerPlants() {
    }

    public static int numberOfSuppliableTowns(final List<Resource> resources, final List<PowerPlant> powerPlants) {
        Map<Resource, Integer> have = StoreResources.count(resources);
        int best = 0;
        int subsets = 1 << powerPlants.size();
        for (int mask = 0; mask < subsets; mask++) {
            List<PowerPlant> chosen = new ArrayList<>();
            for (int i = 0; i < powerPlants.size(); i++) {
                if ((mask & (1 << i)) != 0) {
                    chosen.add(powerPlants.get(i));
                }
            }
            if (enoughResources(chosen, have)) {
                int towns = 0;
                for (PowerPlant p : chosen) {
                    towns += p.numberOfCities();
                }
                best = Math.max(best, towns);
            }
        }
        return best;
    }

    private static boolean enoughResources(final List<PowerPlant> plants, final Map<Resource, Integer> have) {
        Map<Resource, Integer> need = new EnumMap<>(Resource.class);
        int hybridNeed = 0;
        for (PowerPlant p : plants) {
            if (p.acceptedResources().size() > 1) {
                hybridNeed += p.resourceAmount();
            } else if (p.acceptedResources().size() == 1) {
                need.merge(p.acceptedResources().get(0), p.resourceAmount(), Integer::sum);
            }
        }
        int coalOilLeft = 0;
        for (Resource r : Resource.values()) {
            int left = have.getOrDefault(r, 0) - need.getOrDefault(r, 0);
            if (left < 0) {
                return false;
            }
            if (r == Resource.COAL || r == Resource.OIL) {
                coalOilLeft += left;
            }
        }
        return hybridNeed <= coalOilLeft;
    }
}
