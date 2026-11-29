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
        Map<String, List<PlayerColor>> houses = Map.of("A", List.of(PlayerColor.RED),
                "B", redCities > 1 ? List.of(PlayerColor.RED) : List.of(),
                "C", redCities > 2 ? List.of(PlayerColor.RED) : List.of(),
                "D", blueCities > 0 ? List.of(PlayerColor.BLUE) : List.of(),
                "E", blueCities > 1 ? List.of(PlayerColor.BLUE) : List.of());
        Towns towns = new Towns(houses, (from, to) -> 0);
        ResourceMarket resources = new ResourceMarket(new ResourcePool(List.of()), List.of(), refillPattern());
        PowerPlantMarket market = new PowerPlantMarket(List.of(plant(30)), List.of());
        PlayerPowerPlants redPlants = new PlayerPowerPlants();
        PlayerPowerPlants bluePlants = new PlayerPowerPlants();
        redPlants.receivePowerPlant(plant(10));
        bluePlants.receivePowerPlant(plant(20));
        return List.of(new PlayerBoardFacade(PlayerColor.RED, redMoney, redPlants, resources, market, towns),
                new PlayerBoardFacade(PlayerColor.BLUE, blueMoney, bluePlants, resources, market, towns));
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
