package sk.uniba.fmph.dcs.power_grid;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class PlayerBoardFacadeTest {

    /** Towns fake: every house costs 10, the player can build anywhere. */
    static final class TownsFake implements InterfaceTowns {
        List<String> built = new ArrayList<>();

        @Override
        public ActionResult<Integer> buyHouses(PlayerColor player, List<String> townNames, int maxMoney) {
            int price = 10 * townNames.size();
            if (price > maxMoney) {
                return ActionResult.failure("too expensive");
            }
            built.addAll(townNames);
            return ActionResult.success(price);
        }

        @Override
        public int getNumberOfHouses(PlayerColor player) {
            return built.size();
        }

        @Override
        public int getMaxNumberOfHouses() {
            return built.size();
        }

        @Override
        public void startStep2() {
        }

        @Override
        public void startStep3() {
        }
    }

    private TownsFake towns;
    private ResourcePool pool;
    private ResourceMarket market;
    private PlayerBoardFacade player;

    static PowerPlant coal(int number) {
        return new PowerPlant(new PowerPlantNumber(number), List.of(Resource.COAL), 2, 1);
    }

    static List<Resource> coals(int count) {
        List<Resource> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(Resource.COAL);
        }
        return list;
    }

    @Before
    public void setUp() {
        towns = new TownsFake();
        pool = new ResourcePool(List.of());
        Map<Resource, Integer> zero = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                Resource.URANIUM, 0);
        // 6 coal in the market: prices 7, 7, 7, 8, 8, 8 from the cheapest
        market = new ResourceMarket(pool, coals(6), Map.of(1, zero, 2, zero, 3, zero));
        player = new PlayerBoardFacade(PlayerColor.RED, 50, new PlayerPowerPlants(), market, pool, towns);
    }

    @Test
    public void testReceivePowerPlantPaysAndChecksLimit() {
        assertTrue(player.receivePowerPlant(coal(4), 4));
        assertTrue(player.receivePowerPlant(coal(5), 5));
        assertTrue(player.receivePowerPlant(coal(6), 6));
        assertFalse(player.receivePowerPlant(coal(7), 7));
        assertTrue(player.isAbovePowerPlantLimit());
        assertEquals(28, player.outstandingMoney());
        assertEquals(7, player.bestPowerPlantNumber().number());
    }

    @Test(expected = IllegalStateException.class)
    public void testBestPowerPlantWithoutPlants() {
        player.bestPowerPlantNumber();
    }

    @Test
    public void testBuyResources() {
        player.receivePowerPlant(coal(4), 0);
        ActionResult<Integer> result = player.buyResources(coals(2));
        assertEquals(Integer.valueOf(14), result.value().orElseThrow());
        assertEquals(36, player.outstandingMoney());
        assertEquals(coals(2), player.getResources());
    }

    @Test
    public void testCannotBuyWhatPlantsCannotStore() {
        player.receivePowerPlant(coal(4), 0);
        assertFalse(player.buyResources(coals(5)).isSuccess());
        assertFalse(player.buyResources(List.of(Resource.OIL)).isSuccess());
        assertEquals(50, player.outstandingMoney());
        assertTrue(player.getResources().isEmpty());
    }

    @Test
    public void testCannotBuyWithoutMoney() {
        player = new PlayerBoardFacade(PlayerColor.RED, 10, new PlayerPowerPlants(), market, pool, towns);
        player.receivePowerPlant(coal(4), 0);
        assertFalse(player.buyResources(coals(2)).isSuccess());
        assertEquals(10, player.outstandingMoney());
    }

    @Test
    public void testBuyHousesPaysThePrice() {
        assertEquals(Integer.valueOf(20), player.buyHouses(List.of("A", "B")).value().orElseThrow());
        assertEquals(30, player.outstandingMoney());
        assertEquals(2, player.numberOfConnectableCities());
        assertFalse(player.buyHouses(List.of("C", "D", "E", "F")).isSuccess());
        assertEquals(30, player.outstandingMoney());
    }

    @Test
    public void testUsePowerPlantsBurnsResourcesIntoSupply() {
        player.receivePowerPlant(coal(4), 0);
        player.buyResources(coals(3));
        ActionResult<Integer> result = player.usePowerPlants(List.of(new PowerPlantNumber(4)),
                List.of(coals(2)));
        assertEquals(Integer.valueOf(1), result.value().orElseThrow());
        assertEquals(coals(1), player.getResources());
        assertEquals(2, pool.getAmount(Resource.COAL));
    }

    @Test
    public void testUsePowerPlantsWithoutResourcesFails() {
        player.receivePowerPlant(coal(4), 0);
        assertFalse(player.usePowerPlants(List.of(new PowerPlantNumber(4)), List.of(coals(2))).isSuccess());
    }

    @Test
    public void testRemovePowerPlantKeepsResourcesThatFit() {
        player.receivePowerPlant(coal(4), 0);
        player.receivePowerPlant(coal(5), 0);
        player.buyResources(coals(6));
        // 6 coal do not fit on one plant (max 4) -> must give up 2
        assertTrue(player.removePowerPlant(new PowerPlantNumber(4), coals(1)).isPresent());
        assertTrue(player.removePowerPlant(new PowerPlantNumber(4), coals(2)).isEmpty());
        assertEquals(1, player.getPowerPlants().size());
        assertEquals(coals(4), player.getResources());
        assertEquals(2, pool.getAmount(Resource.COAL));
    }

    @Test
    public void testIncomeAndRecordedTowns() {
        player.receiveMoney(1);
        player.recordPoweredTowns(1);
        assertEquals(72, player.outstandingMoney());
        assertEquals(1, player.lastPoweredTowns());
    }

    @Test
    public void testState() {
        player.receivePowerPlant(coal(4), 4);
        JSONObject state = new JSONObject(player.state());
        assertEquals("RED", state.getString("color"));
        assertEquals(46, state.getInt("money"));
        assertEquals(4, state.getJSONArray("powerPlants").getInt(0));
    }
}
