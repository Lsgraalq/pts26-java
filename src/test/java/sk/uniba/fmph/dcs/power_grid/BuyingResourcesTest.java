package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BuyingResourcesTest {
    @Test
    public void resourcesAreBoughtInReverseOrderAndPhaseEndsAfterLastPlayer() {
        ResourceMarket market = new ResourceMarket(new ResourcePool(List.of()), List.of(Resource.COAL),
                refillPattern());
        PowerPlantMarket plants = new PowerPlantMarket(List.of(plant()), List.of());
        PlayerPowerPlants redPlants = new PlayerPowerPlants();
        PlayerPowerPlants bluePlants = new PlayerPowerPlants();
        redPlants.receivePowerPlant(plant());
        bluePlants.receivePowerPlant(plant());
        PlayerBoardFacade red = new PlayerBoardFacade(PlayerColor.RED, 50, redPlants, market, plants,
                new Towns(List.of("A"), (from, to) -> 0));
        PlayerBoardFacade blue = new PlayerBoardFacade(PlayerColor.BLUE, 50, bluePlants, market, plants,
                new Towns(List.of("A"), (from, to) -> 0));
        BuyingResources phase = new BuyingResources(Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue));
        phase.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertFalse(phase.buyResources(PlayerColor.RED, List.of()).isSuccess());
        assertEquals(PhaseStatus.PHASE_CONTINUES,
                phase.buyResources(PlayerColor.BLUE, List.of()).value().orElseThrow());
        assertEquals(PhaseStatus.PHASE_ENDS,
                phase.buyResources(PlayerColor.RED, List.of()).value().orElseThrow());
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
