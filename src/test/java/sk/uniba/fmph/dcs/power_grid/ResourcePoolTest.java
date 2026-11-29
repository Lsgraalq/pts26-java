package sk.uniba.fmph.dcs.power_grid;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

public class ResourcePoolTest {

    private ResourcePool pool;

    @Before
    public void setUp() {
        pool = new ResourcePool(List.of(Resource.COAL, Resource.COAL, Resource.OIL), Set.of(Resource.COAL));
    }

    @Test
    public void testTakeResourcesGivesOnlyWhatIsAvailable() {
        List<Resource> taken = pool
                .takeResources(List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.URANIUM));
        assertEquals(List.of(Resource.COAL, Resource.COAL), taken);
        assertEquals(0, pool.getAmount(Resource.COAL));
    }

    @Test
    public void testPutResourcesReturnsThemToSupply() {
        pool.putResources(List.of(Resource.GARBAGE, Resource.GARBAGE));
        assertEquals(2, pool.getAmount(Resource.GARBAGE));
    }

    @Test
    public void testStorageSpaceOnlyForStorageResources() {
        assertTrue(pool.canTakeResourcesFromStorageSpace(List.of(Resource.COAL, Resource.COAL)));
        assertFalse(pool.canTakeResourcesFromStorageSpace(List.of(Resource.COAL, Resource.COAL, Resource.COAL)));
        assertFalse(pool.canTakeResourcesFromStorageSpace(List.of(Resource.OIL)));
    }

    @Test
    public void testGetFromStorageSpace() {
        pool.getFromStorageSpace(List.of(Resource.COAL));
        assertEquals(1, pool.getAmount(Resource.COAL));
    }

    @Test
    public void testStateString() {
        JSONObject state = new JSONObject(pool.getStateString());
        assertEquals(2, state.getInt("coal"));
        assertEquals(1, state.getInt("oil"));
        assertEquals(0, state.getInt("uranium"));
    }

    @Test
    public void testRefillsResourceMarket() {
        pool = new ResourcePool(List.of(Resource.OIL, Resource.OIL));
        assertFalse(pool.canTakeResourcesFromStorageSpace(List.of(Resource.OIL)));
        Map<Resource, Integer> nothing = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                Resource.URANIUM, 0);
        Map<Resource, Integer> oneOil = Map.of(Resource.COAL, 0, Resource.OIL, 1, Resource.GARBAGE, 0,
                Resource.URANIUM, 0);
        ResourceMarket market = new ResourceMarket(pool, List.of(), Map.of(1, oneOil, 2, nothing, 3, nothing));
        market.refill();
        assertEquals(1, pool.getAmount(Resource.OIL));
        assertEquals(1, new JSONObject(market.toString()).getInt("oil"));
    }
}
