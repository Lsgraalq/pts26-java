package sk.uniba.fmph.dcs.power_grid;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Can a player store these resources on these power plants? Each plant stores up to twice its resource amount, only
 * of the types it accepts. Hybrid (coal + oil) plants share their capacity between coal and oil. Ecological plants
 * store nothing.
 */
public final class StoreResources {

    private StoreResources() {
    }

    public static boolean canStoreResources(final List<Resource> resources, final List<PowerPlant> powerPlants) {
        Map<Resource, Integer> capacity = new EnumMap<>(Resource.class);
        int hybridCapacity = 0;
        for (PowerPlant p : powerPlants) {
            int space = 2 * p.resourceAmount();
            if (p.acceptedResources().size() > 1) {
                hybridCapacity += space;
            } else if (p.acceptedResources().size() == 1) {
                capacity.merge(p.acceptedResources().get(0), space, Integer::sum);
            }
        }
        Map<Resource, Integer> wanted = count(resources);
        int needHybrid = 0;
        for (Map.Entry<Resource, Integer> e : wanted.entrySet()) {
            int over = e.getValue() - capacity.getOrDefault(e.getKey(), 0);
            if (over > 0) {
                if (e.getKey() != Resource.COAL && e.getKey() != Resource.OIL) {
                    return false;
                }
                needHybrid += over;
            }
        }
        return needHybrid <= hybridCapacity;
    }

    static Map<Resource, Integer> count(final List<Resource> resources) {
        Map<Resource, Integer> counts = new EnumMap<>(Resource.class);
        for (Resource r : resources) {
            counts.merge(r, 1, Integer::sum);
        }
        return counts;
    }
}
