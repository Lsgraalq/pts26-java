package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class BuyingResourcesTest {
    @Test
    public void playersBuyInReverseOrderAndTheLastPurchaseEndsThePhase() {
        ResourcePool pool = new ResourcePool(List.of());
        ResourceMarket market = resourceMarket(pool);
        InterfaceTowns towns = new TownsFake();
        PlayerBoardFacade red = player(PlayerColor.RED, market, pool, towns);
        PlayerBoardFacade blue = player(PlayerColor.BLUE, market, pool, towns);
        BuyingResources phase = new BuyingResources(Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue));
        phase.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertFalse(phase.buyResources(PlayerColor.RED, List.of()).isSuccess());
        assertEquals(PhaseStatus.PHASE_CONTINUES,
                phase.buyResources(PlayerColor.BLUE, List.of()).value().orElseThrow());
        assertEquals(PhaseStatus.PHASE_ENDS,
                phase.buyResources(PlayerColor.RED, List.of()).value().orElseThrow());
    }

    private static PlayerBoardFacade player(final PlayerColor color, final ResourceMarket market,
            final ResourcePool pool, final InterfaceTowns towns) {
        return new PlayerBoardFacade(color, 50, new PlayerPowerPlants(), market, pool, towns);
    }

    private static ResourceMarket resourceMarket(final ResourcePool pool) {
        Map<Resource, Integer> zero = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                Resource.URANIUM, 0);
        return new ResourceMarket(pool, List.of(), Map.of(1, zero, 2, zero, 3, zero));
    }

    private static final class TownsFake implements InterfaceTowns {
        @Override
        public ActionResult<Integer> buyHouses(final PlayerColor player, final List<String> towns,
                final int maxMoney) {
            return ActionResult.success(0);
        }

        @Override
        public int getNumberOfHouses(final PlayerColor player) {
            return 0;
        }

        @Override
        public int getMaxNumberOfHouses() {
            return 0;
        }

        @Override
        public void startStep2() {
        }

        @Override
        public void startStep3() {
        }
    }
}
