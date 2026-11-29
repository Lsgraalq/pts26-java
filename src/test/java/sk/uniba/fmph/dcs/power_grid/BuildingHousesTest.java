package sk.uniba.fmph.dcs.power_grid;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class BuildingHousesTest {
    @Test
    public void playersBuildInReverseOrderAndTheLastPurchaseEndsThePhase() {
        ResourcePool pool = new ResourcePool(List.of());
        ResourceMarket resources = resourceMarket(pool);
        TownsFake towns = new TownsFake();
        towns.set(PlayerColor.RED, 1);
        Map<PlayerColor, PlayerBoardFacade> players = Map.of(PlayerColor.RED,
                player(PlayerColor.RED, resources, pool, towns), PlayerColor.BLUE,
                player(PlayerColor.BLUE, resources, pool, towns));
        CheckAndBumpStep steps = new CheckAndBumpStep(2, towns, resources, new PlantMarketFake());
        BuildingHouses phase = new BuildingHouses(players, steps);
        phase.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertFalse(phase.buyHouses(PlayerColor.RED, List.of("out of turn")).isSuccess());
        assertEquals(PhaseStatus.PHASE_CONTINUES,
                phase.buyHouses(PlayerColor.BLUE, List.of("B")).value().orElseThrow());
        assertEquals(PhaseStatus.PHASE_ENDS,
                phase.buyHouses(PlayerColor.RED, List.of("C")).value().orElseThrow());
        assertEquals(2, towns.getNumberOfHouses(PlayerColor.RED));
        assertEquals(1, towns.getNumberOfHouses(PlayerColor.BLUE));
        assertEquals(40, players.get(PlayerColor.RED).outstandingMoney());
        assertEquals(40, players.get(PlayerColor.BLUE).outstandingMoney());
    }

    private static PlayerBoardFacade player(final PlayerColor color, final ResourceMarket resources,
            final ResourcePool pool, final InterfaceTowns towns) {
        return new PlayerBoardFacade(color, 50, new PlayerPowerPlants(), resources, pool, towns);
    }

    private static ResourceMarket resourceMarket(final ResourcePool pool) {
        Map<Resource, Integer> zero = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                Resource.URANIUM, 0);
        return new ResourceMarket(pool, List.of(), Map.of(1, zero, 2, zero, 3, zero));
    }

    private static final class TownsFake implements InterfaceTowns {
        private final Map<PlayerColor, Integer> houseCounts = new EnumMap<>(PlayerColor.class);

        void set(final PlayerColor player, final int count) {
            houseCounts.put(player, count);
        }

        @Override
        public ActionResult<Integer> buyHouses(final PlayerColor player, final List<String> towns,
                final int maxMoney) {
            int cost = towns.size() * 10;
            if (cost > maxMoney) {
                return ActionResult.failure("Not enough money");
            }
            houseCounts.merge(player, towns.size(), Integer::sum);
            return ActionResult.success(cost);
        }

        @Override
        public int getNumberOfHouses(final PlayerColor player) {
            return houseCounts.getOrDefault(player, 0);
        }

        @Override
        public int getMaxNumberOfHouses() {
            return houseCounts.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        }

        @Override
        public void startStep2() {
        }

        @Override
        public void startStep3() {
        }
    }

    private static final class PlantMarketFake implements InterfacePowerPlantMarket {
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
        }
    }
}
