package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BuildingHousesTest {
    @Test
    public void housesAreBuiltInReverseOrderAndPhaseEndsAfterLastPlayer() {
        Towns towns = new Towns(Map.of("A", List.of(PlayerColor.RED), "B", List.of(), "C", List.of()),
                (from, to) -> 0);
        ResourceMarket resources = new ResourceMarket(new ResourcePool(List.of()), List.of(), refillPattern());
        PowerPlantMarket plants = new PowerPlantMarket(List.of(plant()), List.of());
        PlayerBoardFacade red = new PlayerBoardFacade(PlayerColor.RED, 50, new PlayerPowerPlants(), resources,
                plants, towns);
        PlayerBoardFacade blue = new PlayerBoardFacade(PlayerColor.BLUE, 50, new PlayerPowerPlants(), resources,
                plants, towns);
        CheckAndBumpStep steps = new CheckAndBumpStep(2, towns, resources, plants);
        BuildingHouses phase = new BuildingHouses(Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue), steps);
        phase.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertFalse(phase.buyHouses(PlayerColor.RED, List.of()).isSuccess());
        assertEquals(PhaseStatus.PHASE_CONTINUES,
                phase.buyHouses(PlayerColor.BLUE, List.of("C")).value().orElseThrow());
        assertEquals(PhaseStatus.PHASE_ENDS,
                phase.buyHouses(PlayerColor.RED, List.of("B")).value().orElseThrow());
        assertEquals(2, towns.getNumberOfHouses(PlayerColor.RED));
        assertEquals(1, towns.getNumberOfHouses(PlayerColor.BLUE));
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
