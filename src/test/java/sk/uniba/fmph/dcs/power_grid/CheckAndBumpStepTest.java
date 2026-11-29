package sk.uniba.fmph.dcs.power_grid;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CheckAndBumpStepTest {
    @Test
    public void stepTwoStartsAtThePlayerCountThreshold() {
        int[] thresholds = {0, 0, 7, 7, 7, 7, 6};
        for (int playerCount = 2; playerCount <= 6; playerCount++) {
            TownsFake towns = new TownsFake();
            PlantMarketFake plants = new PlantMarketFake();
            CheckAndBumpStep step = stepManager(playerCount, towns, plants);
            towns.set(PlayerColor.RED, thresholds[playerCount] - 1);

            step.checkAndBumpToStep2();
            assertEquals(1, step.getStep());
            assertEquals(0, towns.step2Starts);

            towns.set(PlayerColor.RED, thresholds[playerCount]);
            step.checkAndBumpToStep2();
            assertEquals(2, step.getStep());
            assertEquals(1, towns.step2Starts);
            assertEquals(1, plants.step2Starts);
        }
    }

    @Test
    public void stepThreeStartsSharedInterfacesEvenWhenStepTwoWasSkipped() {
        TownsFake towns = new TownsFake();
        PlantMarketFake plants = new PlantMarketFake();
        plants.step3Start = true;
        CheckAndBumpStep step = stepManager(3, towns, plants);

        step.checkAndBumpToStep3();

        assertEquals(3, step.getStep());
        assertEquals(1, towns.step2Starts);
        assertEquals(1, towns.step3Starts);
        assertEquals(1, plants.step2Starts);
        assertEquals(1, plants.step3Starts);
    }

    @Test
    public void gameEndThresholdMatchesPlayerCount() {
        int[] thresholds = {0, 0, 18, 17, 17, 15, 14};
        for (int playerCount = 2; playerCount <= 6; playerCount++) {
            TownsFake towns = new TownsFake();
            CheckAndBumpStep step = stepManager(playerCount, towns, new PlantMarketFake());
            towns.set(PlayerColor.BLUE, thresholds[playerCount] - 1);
            assertFalse(step.gameEndsAfterBuilding());
            towns.set(PlayerColor.BLUE, thresholds[playerCount]);
            assertTrue(step.gameEndsAfterBuilding());
        }
    }

    private static CheckAndBumpStep stepManager(final int playerCount, final TownsFake towns,
            final PlantMarketFake plants) {
        Map<Resource, Integer> zero = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                Resource.URANIUM, 0);
        ResourceMarket resources = new ResourceMarket(new ResourcePool(List.of()), List.of(),
                Map.of(1, zero, 2, zero, 3, zero));
        return new CheckAndBumpStep(playerCount, towns, resources, plants);
    }

    private static final class TownsFake implements InterfaceTowns {
        private final Map<PlayerColor, Integer> houses = new EnumMap<>(PlayerColor.class);
        private int step2Starts;
        private int step3Starts;

        void set(final PlayerColor player, final int count) {
            houses.put(player, count);
        }

        @Override
        public ActionResult<Integer> buyHouses(final PlayerColor player, final List<String> towns,
                final int maxMoney) {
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
            step2Starts++;
        }

        @Override
        public void startStep3() {
            step3Starts++;
        }
    }

    private static final class PlantMarketFake implements InterfacePowerPlantMarket {
        private boolean step3Start;
        private int step2Starts;
        private int step3Starts;

        @Override
        public boolean isStep3Start() {
            return step3Start;
        }

        @Override
        public void startStep2() {
            step2Starts++;
        }

        @Override
        public void startStep3() {
            step3Starts++;
        }

        @Override
        public void prepareNextTurn() {
        }
    }
}
