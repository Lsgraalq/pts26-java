package sk.uniba.fmph.dcs.power_grid;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

/**
 * Tests for the small player classes: PlayerMoney, StoreResources, UsePowerPlants, MaximumNumberOfUsablePowerPlants.
 */
public class PlayerPartsTest {

    static PowerPlant coal(int number, int amount, int cities) {
        return new PowerPlant(new PowerPlantNumber(number), List.of(Resource.COAL), amount, cities);
    }

    static PowerPlant hybrid(int number, int amount, int cities) {
        return new PowerPlant(new PowerPlantNumber(number), List.of(Resource.COAL, Resource.OIL), amount, cities);
    }

    static PowerPlant eco(int number, int cities) {
        return new PowerPlant(new PowerPlantNumber(number), List.of(), 0, cities);
    }

    static PowerPlantNumber ppn(int n) {
        return new PowerPlantNumber(n);
    }

    @Test
    public void testPlayerMoneyPaymentTable() {
        PlayerMoney money = new PlayerMoney(PlayerColor.RED, 50);
        money.receiveMoney(0);
        assertEquals(60, money.getCurrentMoney());
        money.receiveMoney(2);
        assertEquals(93, money.getCurrentMoney());
        money.receiveMoney(25);
        assertEquals(243, money.getCurrentMoney());
        money.spendMoney(43);
        assertEquals(200, money.getCurrentMoney());
        assertFalse(money.hasEnoughMoney(201));
    }

    @Test
    public void testStoreAtMostTwiceTheAmount() {
        List<PowerPlant> plants = List.of(coal(4, 2, 1));
        assertTrue(StoreResources.canStoreResources(List.of(Resource.COAL, Resource.COAL, Resource.COAL,
                Resource.COAL), plants));
        assertFalse(StoreResources.canStoreResources(List.of(Resource.COAL, Resource.COAL, Resource.COAL,
                Resource.COAL, Resource.COAL), plants));
        assertFalse(StoreResources.canStoreResources(List.of(Resource.OIL), plants));
    }

    @Test
    public void testHybridSharesCapacity() {
        List<PowerPlant> plants = List.of(coal(4, 1, 1), hybrid(5, 2, 1));
        // coal plant: 2 coal, hybrid: 4 coal/oil
        assertTrue(StoreResources.canStoreResources(List.of(Resource.COAL, Resource.COAL, Resource.COAL,
                Resource.OIL, Resource.OIL, Resource.OIL), plants));
        assertFalse(StoreResources.canStoreResources(List.of(Resource.COAL, Resource.COAL, Resource.COAL,
                Resource.OIL, Resource.OIL, Resource.OIL, Resource.OIL), plants));
        assertFalse(StoreResources.canStoreResources(List.of(Resource.GARBAGE), List.of(eco(13, 1))));
    }

    @Test
    public void testUsePowerPlantsValidation() {
        List<PowerPlant> owned = List.of(coal(4, 2, 1), eco(13, 2));
        assertEquals(Integer.valueOf(3), UsePowerPlants.numberOfSuppliableTowns(List.of(ppn(4), ppn(13)),
                List.of(List.of(Resource.COAL, Resource.COAL), List.of()), owned).value().orElseThrow());
        assertFalse(UsePowerPlants.numberOfSuppliableTowns(List.of(ppn(4)), List.of(List.of(Resource.COAL)), owned)
                .isSuccess());
        assertFalse(UsePowerPlants
                .numberOfSuppliableTowns(List.of(ppn(4)), List.of(List.of(Resource.OIL, Resource.OIL)), owned)
                .isSuccess());
        assertFalse(UsePowerPlants.numberOfSuppliableTowns(List.of(ppn(7)), List.of(List.of()), owned).isSuccess());
        assertFalse(UsePowerPlants.numberOfSuppliableTowns(List.of(ppn(13), ppn(13)), List.of(List.of(), List.of()),
                owned).isSuccess());
        assertFalse(UsePowerPlants.numberOfSuppliableTowns(List.of(ppn(13)), List.of(), owned).isSuccess());
    }

    @Test
    public void testMaximumSuppliableTowns() {
        List<PowerPlant> plants = List.of(coal(4, 2, 1), hybrid(5, 2, 2), eco(13, 1));
        assertEquals(1, MaximumNumberOfUsablePowerPlants.numberOfSuppliableTowns(List.of(), plants));
        // 2 coal: either the coal plant (1) or the hybrid (2) -> hybrid
        assertEquals(3, MaximumNumberOfUsablePowerPlants.numberOfSuppliableTowns(
                List.of(Resource.COAL, Resource.COAL), plants));
        assertEquals(4, MaximumNumberOfUsablePowerPlants.numberOfSuppliableTowns(
                List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.OIL), plants));
    }
}
