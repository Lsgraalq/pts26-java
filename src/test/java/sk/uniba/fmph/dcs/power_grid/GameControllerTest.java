package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GameControllerTest {

    private static final PowerPlantNumber PLANT_10 = new PowerPlantNumber(10);
    private static final PowerPlantNumber PLANT_13 = new PowerPlantNumber(13);

    @Test
    public void gameStartsWithAuctionInTheInitialOrderAndRejectsActionsOfOtherPhases() {
        Fixture fixture = new Fixture();

        assertEquals(GamePhase.AUCTION_POWER_PLANTS, fixture.controller.getGamePhase());
        assertTrue(fixture.controller.isFirstTurn());
        assertEquals(List.of(List.of(PlayerColor.RED, PlayerColor.BLUE)), fixture.auction.startedWith);
        assertTrue(fixture.controller.buyResources(PlayerColor.RED, List.of()).isPresent());
        assertTrue(fixture.controller.buyHouses(PlayerColor.RED, List.of()).isPresent());
        assertTrue(fixture.controller.usePowerPlants(PlayerColor.RED, List.of(), List.of()).isPresent());
        assertEquals(GamePhase.AUCTION_POWER_PLANTS, fixture.controller.getGamePhase());
    }

    @Test
    public void auctionErrorIsReturnedAndThePhaseDoesNotChange() {
        Fixture fixture = new Fixture();

        Optional<RequestError> error = fixture.controller.selectPowerPlantToBid(PlayerColor.BLUE, PLANT_13, 13);

        assertTrue(error.isPresent());
        assertEquals("Not your turn", error.orElseThrow().description());
        assertEquals(GamePhase.AUCTION_POWER_PLANTS, fixture.controller.getGamePhase());
    }

    @Test
    public void wholeRoundMovesThroughAllPhasesAndStartsTheNextAuction() {
        Fixture fixture = new Fixture();
        GameController controller = fixture.controller;

        assertTrue(controller.selectPowerPlantToBid(PlayerColor.RED, PLANT_10, 10).isEmpty());
        assertEquals(GamePhase.AUCTION_POWER_PLANTS, controller.getGamePhase());
        assertTrue(controller.selectPowerPlantToBid(PlayerColor.BLUE, PLANT_13, 13).isEmpty());

        // First round: order is redetermined after the auction (BLUE has the better plant).
        assertEquals(GamePhase.BUY_RESOURCES, controller.getGamePhase());
        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.RED), controller.getPlayerOrder());

        // Resources and houses are bought in reverse player order.
        assertTrue(controller.buyResources(PlayerColor.BLUE, List.of()).isPresent());
        assertTrue(controller.buyResources(PlayerColor.RED, List.of()).isEmpty());
        assertTrue(controller.buyResources(PlayerColor.BLUE, List.of()).isEmpty());
        assertEquals(GamePhase.BUY_HOUSES, controller.getGamePhase());

        assertTrue(controller.buyHouses(PlayerColor.RED, List.of("Berlin")).isEmpty());
        assertTrue(controller.buyHouses(PlayerColor.BLUE, List.of("Hamburg", "Kiel")).isEmpty());
        assertEquals(GamePhase.BUREAUCRACY, controller.getGamePhase());

        assertTrue(controller.usePowerPlants(PlayerColor.BLUE, List.of(PLANT_13), List.of(List.of())).isEmpty());
        assertTrue(controller.usePowerPlants(PlayerColor.RED, List.of(PLANT_10), List.of(List.of())).isEmpty());

        assertEquals(GamePhase.AUCTION_POWER_PLANTS, controller.getGamePhase());
        assertFalse(controller.isFirstTurn());
        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.RED), controller.getPlayerOrder());
        assertEquals(List.of(PlayerColor.RED, PlayerColor.BLUE), fixture.auction.startedWith.get(0));
        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.RED), fixture.auction.startedWith.get(1));
        // 50 - 10 (plant) - 10 (house) + 22 (one powered city)
        assertEquals(52, fixture.red.outstandingMoney());
        // 50 - 13 (plant) - 20 (houses) + 22 (one powered city)
        assertEquals(39, fixture.blue.outstandingMoney());
        assertEquals(1, fixture.plantMarket.turnsPrepared);
        assertEquals(2, new JSONObject(controller.getState()).getInt("round"));
    }

    @Test
    public void reachingTheEndThresholdRunsFinalScoringAndEndsTheGame() {
        Fixture fixture = new Fixture();
        GameController controller = fixture.controller;
        fixture.towns.set(PlayerColor.BLUE, 17);

        controller.selectPowerPlantToBid(PlayerColor.RED, PLANT_10, 10);
        controller.selectPowerPlantToBid(PlayerColor.BLUE, PLANT_13, 13);
        controller.buyResources(PlayerColor.RED, List.of());
        controller.buyResources(PlayerColor.BLUE, List.of());
        controller.buyHouses(PlayerColor.RED, List.of("Berlin"));
        assertTrue(controller.buyHouses(PlayerColor.BLUE, List.of("Munchen")).isEmpty());

        assertEquals(GamePhase.BUREAUCRACY, controller.getGamePhase());
        assertTrue(new JSONObject(controller.getState()).getBoolean("finalScoring"));
        controller.usePowerPlants(PlayerColor.BLUE, List.of(PLANT_13), List.of(List.of()));
        assertTrue(controller.usePowerPlants(PlayerColor.RED, List.of(PLANT_10), List.of(List.of())).isEmpty());

        assertEquals(GamePhase.GAME_END, controller.getGamePhase());
        // Both power one city; RED wins on money. No income is paid in the final scoring.
        assertEquals(List.of(PlayerColor.RED, PlayerColor.BLUE), controller.getGameResult());
        assertEquals(30, fixture.red.outstandingMoney());
        assertEquals(0, fixture.plantMarket.turnsPrepared);
        assertTrue(controller.doNotWantPowerPlant(PlayerColor.BLUE).isPresent());
        assertTrue(controller.usePowerPlants(PlayerColor.BLUE, List.of(), List.of()).isPresent());
        assertEquals("RED", new JSONObject(controller.getState()).getJSONArray("result").getString(0));
    }

    @Test
    public void stateDescribesThePhaseThePlayersAndThePhaseState() {
        Fixture fixture = new Fixture();

        JSONObject state = new JSONObject(fixture.controller.getState());

        assertEquals("AUCTION_POWER_PLANTS", state.getString("phase"));
        assertEquals(1, state.getInt("step"));
        assertEquals("RED", state.getJSONArray("playerOrder").getString(0));
        assertEquals(50, state.getJSONObject("players").getJSONObject("BLUE").getInt("money"));
        assertEquals("RED", state.getJSONObject("phaseState").getString("currentPlayer"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void initialOrderMustContainEveryPlayer() {
        Fixture fixture = new Fixture();
        new GameController(List.of(PlayerColor.RED), fixture.players, fixture.auction, null, null, null, null);
    }

    private static final class Fixture {
        private final TownsFake towns = new TownsFake();
        private final PlantMarketFake plantMarket = new PlantMarketFake();
        private final PlayerBoardFacade red;
        private final PlayerBoardFacade blue;
        private final Map<PlayerColor, PlayerBoardFacade> players;
        private final AuctionFake auction;
        private final GameController controller;

        Fixture() {
            ResourcePool pool = new ResourcePool(List.of());
            Map<Resource, Integer> zero = Map.of(Resource.COAL, 0, Resource.OIL, 0, Resource.GARBAGE, 0,
                    Resource.URANIUM, 0);
            ResourceMarket resources = new ResourceMarket(pool, List.of(), Map.of(1, zero, 2, zero, 3, zero));
            red = new PlayerBoardFacade(PlayerColor.RED, 50, new PlayerPowerPlants(), resources, pool, towns);
            blue = new PlayerBoardFacade(PlayerColor.BLUE, 50, new PlayerPowerPlants(), resources, pool, towns);
            players = Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue);
            CheckAndBumpStep steps = new CheckAndBumpStep(2, towns, resources, plantMarket);
            auction = new AuctionFake(players);
            controller = new GameController(List.of(PlayerColor.RED, PlayerColor.BLUE), players, auction,
                    new BuyingResources(players), new BuildingHouses(players, steps),
                    new Bureaucracy(players, resources, plantMarket, steps), steps);
        }
    }

    // Every player in turn either buys the selected plant for the first bid (ecological, powers one city) or
    // passes. The auction ends after the last player.
    private static final class AuctionFake implements InterfaceAuctionPowerPlants {
        private final Map<PlayerColor, PlayerBoardFacade> players;
        private final List<List<PlayerColor>> startedWith = new ArrayList<>();
        private List<PlayerColor> order = List.of();
        private int current;

        AuctionFake(final Map<PlayerColor, PlayerBoardFacade> players) {
            this.players = players;
        }

        @Override
        public void startPhase(final List<PlayerColor> playerOrder) {
            startedWith.add(List.copyOf(playerOrder));
            order = List.copyOf(playerOrder);
            current = 0;
        }

        @Override
        public ActionResult<PhaseStatus> selectPowerPlantToBid(final PlayerColor player,
                final PowerPlantNumber powerPlant, final int firstBid) {
            if (!isCurrent(player)) {
                return ActionResult.failure("Not your turn");
            }
            players.get(player).receivePowerPlant(new PowerPlant(powerPlant, List.of(), 0, 1), firstBid);
            return next();
        }

        @Override
        public ActionResult<PhaseStatus> doNotWantPowerPlant(final PlayerColor player) {
            if (!isCurrent(player)) {
                return ActionResult.failure("Not your turn");
            }
            return next();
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
                final PowerPlantNumber powerPlant, final List<Resource> removedResources) {
            return ActionResult.failure("Nobody has to remove a power plant");
        }

        @Override
        public String getState() {
            Object currentPlayer = JSONObject.NULL;
            if (current < order.size()) {
                currentPlayer = order.get(current).name();
            }
            return new JSONObject(Map.of("phase", "AUCTION", "currentPlayer", currentPlayer)).toString();
        }

        private boolean isCurrent(final PlayerColor player) {
            return current < order.size() && order.get(current).equals(player);
        }

        private ActionResult<PhaseStatus> next() {
            current++;
            if (current == order.size()) {
                return ActionResult.success(PhaseStatus.PHASE_ENDS);
            }
            return ActionResult.success(PhaseStatus.PHASE_CONTINUES);
        }
    }

    // Every house costs 10, connections are free.
    private static final class TownsFake implements InterfaceTowns {
        private final Map<PlayerColor, Integer> houses = new EnumMap<>(PlayerColor.class);

        void set(final PlayerColor player, final int count) {
            houses.put(player, count);
        }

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
