package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DeterminePlayerOrderTest {
    @Test
    public void connectedCitiesTakePriorityAndLargestPlantBreaksTies() {
        List<PlayerBoardFacade> moreCities = players(3, 2, 50, 100);
        DeterminePlayerOrder order = new DeterminePlayerOrder(moreCities);

        assertEquals(List.of(PlayerColor.RED, PlayerColor.BLUE), order.reorder());

        List<PlayerBoardFacade> tiedCities = players(2, 2, 50, 100);
        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.RED), new DeterminePlayerOrder(tiedCities).reorder());
    }

    @Test
    public void finalResultUsesPoweredCitiesThenRemainingMoney() {
        List<PlayerBoardFacade> players = players(2, 2, 40, 100);
        players.get(0).recordPoweredTowns(2);
        players.get(1).recordPoweredTowns(2);

        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.RED), new DeterminePlayerOrder(players).gameResult());

        players.get(0).recordPoweredTowns(3);
        assertEquals(List.of(PlayerColor.RED, PlayerColor.BLUE), new DeterminePlayerOrder(players).gameResult());
    }

    private static List<PlayerBoardFacade> players(final int redCities, final int blueCities,
            final int redMoney, final int blueMoney) {
        TownsFake towns = new TownsFake();
        towns.set(PlayerColor.RED, redCities);
        towns.set(PlayerColor.BLUE, blueCities);
        ResourceMarket resources = new ResourceMarket(new ResourcePool(List.of()), List.of(), refillPattern());
        PlayerPowerPlants redPlants = new PlayerPowerPlants();
        PlayerPowerPlants bluePlants = new PlayerPowerPlants();
        redPlants.receivePowerPlant(plant(10));
        bluePlants.receivePowerPlant(plant(20));
        return List.of(new PlayerBoardFacade(PlayerColor.RED, redMoney, redPlants, resources,
                        new ResourcePool(List.of()), towns),
                new PlayerBoardFacade(PlayerColor.BLUE, blueMoney, bluePlants, resources,
                        new ResourcePool(List.of()), towns));
    }

    private static final class TownsFake implements InterfaceTowns {
        private final java.util.Map<PlayerColor, Integer> houses = new java.util.EnumMap<>(PlayerColor.class);

        void set(final PlayerColor player, final int count) {
            houses.put(player, count);
        }

        @Override
        public ActionResult<Integer> buyHouses(final PlayerColor player, final List<String> towns, final int maxMoney) {
            return ActionResult.success(0);
        }

        @Override
        public int getNumberOfHouses(final PlayerColor player) {
            return houses.getOrDefault(player, 0);
        }

        @Override
        public int getMaxNumberOfHouses() {
            return houses.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        }

        @Override
        public void startStep2() {
        }

        @Override
        public void startStep3() {
        }
    }

    private static PowerPlant plant(final int number) {
        return new PowerPlant(new PowerPlantNumber(number), List.of(Resource.COAL), 1, 1);
    }

    private static Map<Integer, Map<Resource, Integer>> refillPattern() {
        Map<Resource, Integer> empty = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                Resource.URANIUM, 0);
        return Map.of(1, empty, 2, empty, 3, empty);
    }
}
