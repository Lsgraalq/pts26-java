package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Resources stored on the power plants of one player (kept as one list; which plant holds what is checked by
 * {@link StoreResources}).
 */
public final class PlayerResources {

    private final List<Resource> resources = new ArrayList<>();

    public PlayerResources() {
    }

    public List<Resource> getResources() {
        return List.copyOf(resources);
    }

    public void addResources(final List<Resource> added) {
        resources.addAll(added);
    }

    public boolean hasResources(final List<Resource> wanted) {
        Map<Resource, Integer> have = StoreResources.count(resources);
        for (Map.Entry<Resource, Integer> e : StoreResources.count(wanted).entrySet()) {
            if (have.getOrDefault(e.getKey(), 0) < e.getValue()) {
                return false;
            }
        }
        return true;
    }

    public void removeResources(final List<Resource> removed) {
        assert hasResources(removed);
        for (Resource r : removed) {
            resources.remove(r);
        }
    }

    // What would remain after removing the given resources (no change to this object).
    public List<Resource> withoutResources(final List<Resource> removed) {
        List<Resource> rest = new ArrayList<>(resources);
        for (Resource r : removed) {
            rest.remove(r);
        }
        return rest;
    }
}
