package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CheckAndBumpStepTest {
    @Test
    public void twoPlayerStepTwoStartsAtSevenCitiesAndGameEndsAtEighteen() {
        List<String> names = names(18);
        Map<String, List<PlayerColor>> houses = new java.util.HashMap<>();
        for (int index = 0; index < names.size(); index++) {
            houses.put(names.get(index), index < 6 ? List.of(PlayerColor.RED) : List.of());
        }
        Towns towns = new Towns(houses, (from, to) -> 1);
        ResourcePool pool = new ResourcePool(List.of());
        ResourceMarket resources = new ResourceMarket(pool, List.of(), refillPattern());
        PowerPlantMarket plants = new PowerPlantMarket(plants(3, 13), List.of());
        CheckAndBumpStep manager = new CheckAndBumpStep(2, towns, resources, plants);

        manager.checkAndBumpToStep2();
        assertEquals(1, manager.getStep());
        assertFalse(manager.gameEndsAfterBuilding());
        assertTrue(towns.buyHouses(PlayerColor.RED, List.of("City6"), 100).isSuccess());
        manager.checkAndBumpToStep2();

        assertEquals(2, manager.getStep());
        assertEquals(2, resources.getStep());
        List<String> remaining = new ArrayList<>();
        for (int index = 7; index < 18; index++) {
            remaining.add("City" + index);
        }
        assertTrue(towns.buyHouses(PlayerColor.RED, remaining, 200).isSuccess());
        assertTrue(manager.gameEndsAfterBuilding());
    }

    @Test
    public void stepTwoThresholdMatchesEveryPlayerCount() {
        for (int playerCount = 2; playerCount <= 6; playerCount++) {
            int threshold = playerCount == 6 ? 6 : 7;
            List<String> names = names(threshold);
            Map<String, List<PlayerColor>> houses = new java.util.HashMap<>();
            for (int index = 0; index < names.size(); index++) {
                houses.put(names.get(index), index < threshold - 1 ? List.of(PlayerColor.RED) : List.of());
            }
            Towns towns = new Towns(houses, (from, to) -> 1);
            ResourcePool pool = new ResourcePool(List.of());
            ResourceMarket resources = new ResourceMarket(pool, List.of(), refillPattern());
            PowerPlantMarket plants = new PowerPlantMarket(plants(3, 13), List.of());
            CheckAndBumpStep manager = new CheckAndBumpStep(playerCount, towns, resources, plants);

            manager.checkAndBumpToStep2();
            assertEquals(1, manager.getStep());
            assertTrue(towns.buyHouses(PlayerColor.RED, List.of("City" + (threshold - 1)), 100).isSuccess());
            manager.checkAndBumpToStep2();
            assertEquals(2, manager.getStep());
        }
    }

    @Test
    public void stepThreeBeforeStepTwoAppliesBothTransitions() {
        Towns towns = new Towns(List.of("A"), (from, to) -> 1);
        ResourcePool pool = new ResourcePool(List.of());
        ResourceMarket resources = new ResourceMarket(pool, List.of(), refillPattern());
        PowerPlantMarket plants = new PowerPlantMarket(plants(3, 11), plants(50, 52));
        plants.prepareNextTurn();
        CheckAndBumpStep manager = new CheckAndBumpStep(3, towns, resources, plants);

        manager.checkAndBumpToStep3();

        assertEquals(3, manager.getStep());
        assertEquals(3, resources.getStep());
        assertTrue(plants.getRow2().isEmpty());
        assertEquals(6, plants.getRow1().size());
    }

    private static List<String> names(final int count) {
        List<String> result = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            result.add("City" + index);
        }
        return result;
    }

    private static List<PowerPlant> plants(final int first, final int endExclusive) {
        List<PowerPlant> result = new ArrayList<>();
        for (int number = first; number < endExclusive; number++) {
            result.add(new PowerPlant(new PowerPlantNumber(number), List.of(Resource.COAL), 1, number));
        }
        return result;
    }

    private static Map<Integer, Map<Resource, Integer>> refillPattern() {
        Map<Resource, Integer> zero = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                Resource.URANIUM, 0);
        return Map.of(1, zero, 2, zero, 3, zero);
    }
}
