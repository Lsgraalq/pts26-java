package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONObject;

/**
 * Resource supply next to the resource market. Used resources come back here and the market is refilled from here.
 *
 * <p>
 * Some maps (USA: coal) have a storage space: the supply of that resource can be bought directly when the market runs
 * out. Such resources are listed in {@code storageResources}.
 */
public final class ResourcePool implements InterfaceResourcePoolResourceMarket {

    private final Map<Resource, Integer> supply = new EnumMap<>(Resource.class);
    private final Set<Resource> storageResources = EnumSet.noneOf(Resource.class);

    public ResourcePool(final List<Resource> startingSupply, final Set<Resource> storageResources) {
        for (Resource r : Resource.values()) {
            supply.put(r, 0);
        }
        putResources(startingSupply);
        this.storageResources.addAll(storageResources);
    }

    // Supply without a storage space (Germany map).
    public ResourcePool(final List<Resource> startingSupply) {
        this(startingSupply, Set.of());
    }

    @Override
    public boolean canTakeResourcesFromStorageSpace(final List<Resource> resources) {
        Map<Resource, Integer> wanted = count(resources);
        for (Map.Entry<Resource, Integer> e : wanted.entrySet()) {
            if (!storageResources.contains(e.getKey()) || supply.get(e.getKey()) < e.getValue()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void getFromStorageSpace(final List<Resource> resources) {
        assert canTakeResourcesFromStorageSpace(resources);
        for (Resource r : resources) {
            supply.merge(r, -1, Integer::sum);
        }
    }

    // Gives as many of the requested resources as the supply has (used when refilling the market).
    @Override
    public List<Resource> takeResources(final List<Resource> resources) {
        List<Resource> taken = new ArrayList<>();
        for (Resource r : resources) {
            if (supply.get(r) > 0) {
                supply.merge(r, -1, Integer::sum);
                taken.add(r);
            }
        }
        return taken;
    }

    // Resources burned in power plants or from a scrapped power plant come back to the supply.
    public void putResources(final List<Resource> resources) {
        for (Resource r : resources) {
            supply.merge(r, 1, Integer::sum);
        }
    }

    public int getAmount(final Resource resource) {
        return supply.get(resource);
    }

    @Override
    public String getStateString() {
        JSONObject state = new JSONObject();
        for (Resource r : Resource.values()) {
            state.put(r.name().toLowerCase(), supply.get(r));
        }
        return state.toString();
    }

    @Override
    public String toString() {
        return getStateString();
    }

    private static Map<Resource, Integer> count(final List<Resource> resources) {
        Map<Resource, Integer> counts = new EnumMap<>(Resource.class);
        for (Resource r : resources) {
            counts.merge(r, 1, Integer::sum);
        }
        return counts;
    }
}
