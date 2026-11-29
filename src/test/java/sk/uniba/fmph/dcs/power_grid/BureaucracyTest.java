package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class BureaucracyTest {
    @Test
    public void playersProduceInOrderAndReceiveIncomeForPoweredCities() {
        Towns towns = new Towns(Map.of("A", List.of(PlayerColor.RED), "B", List.of(PlayerColor.RED),
                "C", List.of(PlayerColor.BLUE)), (from, to) -> 0);
        ResourceMarket resources = new ResourceMarket(new ResourcePool(List.of()), List.of(), refillPattern());
        PowerPlantMarket plants = new PowerPlantMarket(List.of(plant()), List.of());
        PlayerBoardFacade red = new PlayerBoardFacade(PlayerColor.RED, 50, plantsFor(20), resources, plants, towns);
        PlayerBoardFacade blue = new PlayerBoardFacade(PlayerColor.BLUE, 50, plantsFor(21), resources, plants, towns);
        CheckAndBumpStep steps = new CheckAndBumpStep(2, towns, resources, plants);
        Bureaucracy phase = new Bureaucracy(Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue), resources, plants,
                steps);
        phase.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertTrue(phase.usePowerPlants(PlayerColor.BLUE, List.of(), List.of()).error().isPresent());
        assertEquals(PhaseStatus.PHASE_CONTINUES,
                phase.usePowerPlants(PlayerColor.RED, List.of(new PowerPlantNumber(20)), List.of()).value()
                        .orElseThrow());
        assertEquals(PhaseStatus.PHASE_ENDS,
                phase.usePowerPlants(PlayerColor.BLUE, List.of(new PowerPlantNumber(21)), List.of()).value()
                        .orElseThrow());
        assertEquals(83, red.outstandingMoney());
        assertEquals(72, blue.outstandingMoney());
    }

    private static PlayerPowerPlants plantsFor(final int number) {
        PlayerPowerPlants plants = new PlayerPowerPlants();
        plants.receivePowerPlant(new PowerPlant(new PowerPlantNumber(number), List.of(), 0, 2));
        return plants;
    }

    private static PowerPlant plant() {
        return new PowerPlant(new PowerPlantNumber(3), List.of(Resource.COAL), 1, 1);
    }

    private static Map<Integer, Map<Resource, Integer>> refillPattern() {
        Map<Resource, Integer> empty = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                Resource.URANIUM, 0);
        return Map.of(1, empty, 2, empty, 3, empty);
    }
}
