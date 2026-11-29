package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PowerGridGameAdapterTest {

    private static final int RED = 0;
    private static final int BLUE = 1;

    private static final PowerPlant OIL_3 = new PowerPlant(new PowerPlantNumber(3), List.of(Resource.OIL), 2, 1);
    private static final PowerPlant COAL_4 = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);
    private static final PowerPlant HYBRID_5 = new PowerPlant(new PowerPlantNumber(5),
            List.of(Resource.COAL, Resource.OIL), 2, 1);

    @Test
    public void wholeRoundThroughTheExternalInterface() {
        Fixture fixture = new Fixture();
        PowerGridGameAdapter game = fixture.adapter;

        ActionResult<SerializedGameState> result = game.selectPowerPlantToBid(RED, 5, 5);
        assertTrue(result.isSuccess());
        assertEquals("AUCTION_POWER_PLANTS", phase(result));
        assertEquals("BUY_RESOURCES", phase(game.selectPowerPlantToBid(BLUE, 4, 4)));

        // Resources are bought in reverse order: BLUE (worse plant) first.
        assertTrue(game.buyResources(BLUE, "CC").isSuccess());
        result = game.buyResources(RED, "O O,C O");
        assertEquals("BUY_HOUSES", phase(result));
        assertEquals(4, state(result).getJSONObject("players").getJSONObject("RED").getJSONArray("resources")
                .length());

        assertTrue(game.buyHouses(BLUE, List.of("Kiel")).isSuccess());
        assertEquals("BUREAUCRACY", phase(game.buyHouses(RED, List.of("Berlin", "Hamburg"))));

        // Plant 3 (oil) gets O O although the hybrid plant 5 is listed first; the hybrid gets C O.
        assertEquals("BUREAUCRACY", phase(game.usePowerPlants(RED, List.of(5, 3), "OOCO")));
        result = game.usePowerPlants(BLUE, List.of(4), "CC");
        assertEquals("AUCTION_POWER_PLANTS", phase(result));
        assertEquals(2, state(result).getInt("round"));
        assertEquals(0, state(result).getJSONObject("players").getJSONObject("RED").getJSONArray("resources")
                .length());
    }

    @Test
    public void unknownPlayerIdAndBadResourceStringsAreRejected() {
        Fixture fixture = new Fixture();

        assertEquals("Unknown player id 2", fixture.adapter.doNotWantPowerPlant(2).error().orElseThrow()
                .description());
        assertFalse(fixture.adapter.selectPowerPlantToBid(-1, 5, 5).isSuccess());
        assertFalse(fixture.adapter.buyResources(RED, "CX").isSuccess());
        assertFalse(fixture.adapter.removePowerPlant(RED, 5, "?").isSuccess());
        assertFalse(fixture.adapter.usePowerPlants(RED, List.of(5), "Z").isSuccess());
        assertFalse(fixture.adapter.buyHouses(RED, null).isSuccess());
    }

    @Test
    public void controllerErrorsAreReturnedAsRequestErrors() {
        Fixture fixture = new Fixture();

        // Wrong phase.
        assertTrue(fixture.adapter.buyResources(RED, "").error().orElseThrow().description()
                .contains("BUY_RESOURCES"));
        // Error from the auction.
        assertEquals("Not your turn", fixture.adapter.selectPowerPlantToBid(BLUE, 4, 4).error().orElseThrow()
                .description());
        assertEquals("No bidding in progress",
                fixture.adapter.bidForCurrentPowerPlant(RED, 10).error().orElseThrow().description());
        assertEquals("No bidding in progress",
                fixture.adapter.doNotBidForCurrentPowerPlant(RED).error().orElseThrow().description());
    }

    @Test
    public void removePowerPlantConvertsNumberAndResources() {
        Fixture fixture = new Fixture();

        fixture.adapter.removePowerPlant(BLUE, 3, "CU");

        assertEquals(PlayerColor.BLUE, fixture.auction.removedBy);
        assertEquals(new PowerPlantNumber(3), fixture.auction.removedPlant);
        assertEquals(List.of(Resource.COAL, Resource.URANIUM), fixture.auction.removedResources);
    }

    @Test
    public void resourceStringIsParsed() {
        assertEquals(List.of(Resource.COAL, Resource.OIL, Resource.GARBAGE, Resource.URANIUM),
                PowerGridGameAdapter.parseResources("cO g,U").value().orElseThrow());
        assertEquals(List.of(), PowerGridGameAdapter.parseResources("").value().orElseThrow());
    }

    @Test
    public void resourcesThatNoPlantCanBurnAreAnError() {
        List<PowerPlantNumber> numbers = List.of(OIL_3.number(), HYBRID_5.number());
        List<PowerPlant> owned = List.of(OIL_3, HYBRID_5);

        assertEquals(List.of(List.of(Resource.OIL, Resource.OIL), List.of(Resource.COAL, Resource.COAL)),
                PowerGridGameAdapter.splitResources(numbers, List.of(Resource.COAL, Resource.OIL, Resource.COAL,
                        Resource.OIL), owned).value().orElseThrow());
        assertFalse(PowerGridGameAdapter.splitResources(numbers, List.of(Resource.OIL, Resource.OIL,
                Resource.OIL, Resource.OIL, Resource.URANIUM), owned).isSuccess());
    }

    @Test(expected = IllegalArgumentException.class)
    public void everyPlayerIdNeedsItsOwnColor() {
        new PowerGridGameAdapter(new Fixture().controller, List.of(PlayerColor.RED, PlayerColor.RED));
    }

    private static JSONObject state(final ActionResult<SerializedGameState> result) {
        return new JSONObject(result.value().orElseThrow().state());
    }

    private static String phase(final ActionResult<SerializedGameState> result) {
        return state(result).getString("phase");
    }

    private static final class Fixture {
        private final AuctionFake auction;
        private final GameController controller;
        private final PowerGridGameAdapter adapter;

        Fixture() {
            TownsFake towns = new TownsFake();
            PlantMarketFake plantMarket = new PlantMarketFake();
            ResourcePool pool = new ResourcePool(List.of());
            Map<Resource, Integer> zero = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                    Resource.URANIUM, 0);
            List<Resource> market = new ArrayList<>(Collections.nCopies(6, Resource.COAL));
            market.addAll(Collections.nCopies(6, Resource.OIL));
            ResourceMarket resources = new ResourceMarket(pool, market, Map.of(1, zero, 2, zero, 3, zero));
            PlayerPowerPlants redPlants = new PlayerPowerPlants();
            redPlants.receivePowerPlant(OIL_3);
            PlayerBoardFacade red = new PlayerBoardFacade(PlayerColor.RED, 100, redPlants, resources, pool, towns);
            PlayerBoardFacade blue = new PlayerBoardFacade(PlayerColor.BLUE, 100, new PlayerPowerPlants(), resources,
                    pool, towns);
            Map<PlayerColor, PlayerBoardFacade> players = Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue);
            CheckAndBumpStep steps = new CheckAndBumpStep(2, towns, resources, plantMarket);
            auction = new AuctionFake(players, List.of(COAL_4, HYBRID_5));
            List<PlayerColor> order = List.of(PlayerColor.RED, PlayerColor.BLUE);
            controller = new GameController(order, players, auction, new BuyingResources(players),
                    new BuildingHouses(players, steps), new Bureaucracy(players, resources, plantMarket, steps),
                    steps);
            adapter = new PowerGridGameAdapter(controller, order);
        }
    }

    // Every player in turn buys the selected plant for the first bid; the auction ends after the last player.
    private static final class AuctionFake implements InterfaceAuctionPowerPlants {
        private final Map<PlayerColor, PlayerBoardFacade> players;
        private final List<PowerPlant> market;
        private List<PlayerColor> order = List.of();
        private int current;
        private PlayerColor removedBy;
        private PowerPlantNumber removedPlant;
        private List<Resource> removedResources;

        AuctionFake(final Map<PlayerColor, PlayerBoardFacade> players, final List<PowerPlant> market) {
            this.players = players;
            this.market = market;
        }

        @Override
        public void startPhase(final List<PlayerColor> playerOrder) {
            order = List.copyOf(playerOrder);
            current = 0;
        }

        @Override
        public ActionResult<PhaseStatus> selectPowerPlantToBid(final PlayerColor player,
                final PowerPlantNumber powerPlant, final int firstBid) {
            if (current >= order.size() || !order.get(current).equals(player)) {
                return ActionResult.failure("Not your turn");
            }
            PowerPlant plant = market.stream().filter(p -> p.number().equals(powerPlant)).findFirst()
                    .orElseThrow();
            players.get(player).receivePowerPlant(plant, firstBid);
            current++;
            if (current == order.size()) {
                return ActionResult.success(PhaseStatus.PHASE_ENDS);
            }
            return ActionResult.success(PhaseStatus.PHASE_CONTINUES);
        }

        @Override
        public ActionResult<PhaseStatus> doNotWantPowerPlant(final PlayerColor player) {
            return ActionResult.failure("Every player must buy a plant in the first round");
        }

        @Override
        public ActionResult<PhaseStatus> bidForCurrentPowerPlant(final PlayerColor player, final int bid) {
            return ActionResult.failure("No bidding in progress");
        }

        @Override
        public ActionResult<PhaseStatus> doNotBidForCurrentPowerPlant(final PlayerColor player) {
            return ActionResult.failure("No bidding in progress");
        }

        @Override
        public ActionResult<PhaseStatus> removePowerPlant(final PlayerColor player,
                final PowerPlantNumber powerPlant, final List<Resource> resources) {
            removedBy = player;
            removedPlant = powerPlant;
            removedResources = resources;
            return ActionResult.failure("Nobody has to remove a power plant");
        }

        @Override
        public String getState() {
            return new JSONObject(Map.of("phase", "AUCTION")).toString();
        }
    }

    // Every house costs 10, connections are free.
    private static final class TownsFake implements InterfaceTowns {
        private final Map<PlayerColor, Integer> houses = new EnumMap<>(PlayerColor.class);

        @Override
        public ActionResult<Integer> buyHouses(final PlayerColor player, final List<String> townNames,
                final int maxMoney) {
            int cost = townNames.size() * 10;
            if (cost > maxMoney) {
                return ActionResult.failure("Not enough money");
            }
            houses.merge(player, townNames.size(), Integer::sum);
            return ActionResult.success(cost);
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
