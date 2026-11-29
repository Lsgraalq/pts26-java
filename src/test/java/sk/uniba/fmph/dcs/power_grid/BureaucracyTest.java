package sk.uniba.fmph.dcs.power_grid;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class BureaucracyTest {
    @Test
    public void playersProduceInOrderAndReceiveIncomeForPoweredCities() {
        Fixture fixture = new Fixture();
        fixture.phase.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertTrue(fixture.phase.usePowerPlants(PlayerColor.BLUE, List.of(), List.of()).error().isPresent());
        assertEquals(PhaseStatus.PHASE_CONTINUES, fixture.phase.usePowerPlants(PlayerColor.RED,
                List.of(new PowerPlantNumber(20)), List.of(List.of())).value().orElseThrow());
        assertEquals(PhaseStatus.PHASE_ENDS, fixture.phase.usePowerPlants(PlayerColor.BLUE,
                List.of(new PowerPlantNumber(21)), List.of(List.of())).value().orElseThrow());
        assertEquals(83, fixture.red.outstandingMoney());
        assertEquals(72, fixture.blue.outstandingMoney());
        assertEquals(1, fixture.plantMarket.turnsPrepared);
    }

    @Test
    public void finalScoringEndsAfterEveryPlayerWithoutPayingIncome() {
        Fixture fixture = new Fixture();
        fixture.phase.setFinalScoring(true);
        fixture.phase.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertEquals(PhaseStatus.PHASE_CONTINUES, fixture.phase.usePowerPlants(PlayerColor.RED,
                List.of(new PowerPlantNumber(20)), List.of(List.of())).value().orElseThrow());
        assertEquals(PhaseStatus.GAME_ENDS, fixture.phase.usePowerPlants(PlayerColor.BLUE,
                List.of(new PowerPlantNumber(21)), List.of(List.of())).value().orElseThrow());
        assertEquals(50, fixture.red.outstandingMoney());
        assertEquals(50, fixture.blue.outstandingMoney());
        assertEquals(0, fixture.plantMarket.turnsPrepared);
    }

    private static final class Fixture {
        private final TownsFake towns = new TownsFake();
        private final ResourcePool pool = new ResourcePool(List.of());
        private final ResourceMarket resources;
        private final PlantMarketFake plantMarket = new PlantMarketFake();
        private final PlayerBoardFacade red;
        private final PlayerBoardFacade blue;
        private final Bureaucracy phase;

        Fixture() {
            Map<Resource, Integer> zero = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                    Resource.URANIUM, 0);
            resources = new ResourceMarket(pool, List.of(), Map.of(1, zero, 2, zero, 3, zero));
            towns.set(PlayerColor.RED, 2);
            towns.set(PlayerColor.BLUE, 1);
            red = player(PlayerColor.RED, 20, resources, pool, towns);
            blue = player(PlayerColor.BLUE, 21, resources, pool, towns);
            Map<PlayerColor, PlayerBoardFacade> players = Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue);
            CheckAndBumpStep stepManager = new CheckAndBumpStep(2, towns, resources, plantMarket);
            phase = new Bureaucracy(players, resources, plantMarket, stepManager);
        }
    }

    private static PlayerBoardFacade player(final PlayerColor color, final int plantNumber,
            final ResourceMarket resources, final ResourcePool pool, final InterfaceTowns towns) {
        PlayerPowerPlants powerPlants = new PlayerPowerPlants();
        powerPlants.receivePowerPlant(new PowerPlant(new PowerPlantNumber(plantNumber), List.of(), 0, 2));
        return new PlayerBoardFacade(color, 50, powerPlants, resources, pool, towns);
    }

    private static final class TownsFake implements InterfaceTowns {
        private final Map<PlayerColor, Integer> houses = new EnumMap<>(PlayerColor.class);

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
        }

        @Override
        public void startStep3() {
        }
    }

    private static final class PlantMarketFake implements InterfacePowerPlantMarket {
        private int turnsPrepared;

        @Override
        public boolean isStep3Start() {
            return false;
        }

        @Override
        public void startStep2() {
        }

        @Override
        public void startStep3() {
        }

        @Override
        public void prepareNextTurn() {
            turnsPrepared++;
        }
    }
}
