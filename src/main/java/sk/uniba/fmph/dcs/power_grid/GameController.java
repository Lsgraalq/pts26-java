package sk.uniba.fmph.dcs.power_grid;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Runs the rounds of the game: forwards every player action to the class of the current phase and moves to the next
 * phase when that phase ends.
 *
 * <p>
 * Round: auction (player order is redetermined right after the auction in the first round), buying resources,
 * building houses, bureaucracy (player order is redetermined for the next round). If building ends the game, one
 * last bureaucracy is played as the final scoring and the game ends after it.
 */
public final class GameController {

    private final Map<PlayerColor, PlayerBoardFacade> players;
    private final InterfaceAuctionPowerPlants auction;
    private final BuyingResources buyingResources;
    private final BuildingHouses buildingHouses;
    private final Bureaucracy bureaucracy;
    private final DeterminePlayerOrder determinePlayerOrder;
    private final CheckAndBumpStep stepManager;

    private List<PlayerColor> playerOrder;
    private GamePhase gamePhase;
    private boolean isFirstTurn;
    private boolean finalScoring;
    private int round;

    // initialOrder is the (random) player order of the first round; it must contain every player exactly once.
    // The auction of the first round starts immediately.
    public GameController(final List<PlayerColor> initialOrder, final Map<PlayerColor, PlayerBoardFacade> players,
            final InterfaceAuctionPowerPlants auction, final BuyingResources buyingResources,
            final BuildingHouses buildingHouses, final Bureaucracy bureaucracy, final CheckAndBumpStep stepManager) {
        if (initialOrder == null || initialOrder.size() != players.size()
                || new HashSet<>(initialOrder).size() != initialOrder.size()
                || !players.keySet().containsAll(initialOrder)) {
            throw new IllegalArgumentException("The initial order must contain every player exactly once");
        }
        this.players = Map.copyOf(players);
        this.auction = auction;
        this.buyingResources = buyingResources;
        this.buildingHouses = buildingHouses;
        this.bureaucracy = bureaucracy;
        this.determinePlayerOrder = new DeterminePlayerOrder(initialOrder.stream().map(players::get).toList());
        this.stepManager = stepManager;
        this.playerOrder = List.copyOf(initialOrder);
        this.isFirstTurn = true;
        this.finalScoring = false;
        this.round = 1;
        this.gamePhase = GamePhase.AUCTION_POWER_PLANTS;
        auction.startPhase(playerOrder);
    }

    public synchronized Optional<RequestError> selectPowerPlantToBid(final PlayerColor player,
            final PowerPlantNumber powerPlant, final int firstBid) {
        return act(GamePhase.AUCTION_POWER_PLANTS,
                () -> auction.selectPowerPlantToBid(player, powerPlant, firstBid));
    }

    public synchronized Optional<RequestError> doNotWantPowerPlant(final PlayerColor player) {
        return act(GamePhase.AUCTION_POWER_PLANTS, () -> auction.doNotWantPowerPlant(player));
    }

    public synchronized Optional<RequestError> bidForCurrentPowerPlant(final PlayerColor player, final int bid) {
        return act(GamePhase.AUCTION_POWER_PLANTS, () -> auction.bidForCurrentPowerPlant(player, bid));
    }

    public synchronized Optional<RequestError> doNotBidForCurrentPowerPlant(final PlayerColor player) {
        return act(GamePhase.AUCTION_POWER_PLANTS, () -> auction.doNotBidForCurrentPowerPlant(player));
    }

    public synchronized Optional<RequestError> removePowerPlant(final PlayerColor player,
            final PowerPlantNumber powerPlant, final List<Resource> removedResources) {
        return act(GamePhase.AUCTION_POWER_PLANTS,
                () -> auction.removePowerPlant(player, powerPlant, removedResources));
    }

    public synchronized Optional<RequestError> buyResources(final PlayerColor player,
            final List<Resource> resources) {
        return act(GamePhase.BUY_RESOURCES, () -> buyingResources.buyResources(player, resources));
    }

    public synchronized Optional<RequestError> buyHouses(final PlayerColor player, final List<String> townNames) {
        return act(GamePhase.BUY_HOUSES, () -> buildingHouses.buyHouses(player, townNames));
    }

    // resourcesToBurn.get(i) are the resources burned in powerPlants.get(i) (empty list for an ecological plant).
    public synchronized Optional<RequestError> usePowerPlants(final PlayerColor player,
            final List<PowerPlantNumber> powerPlants, final List<List<Resource>> resourcesToBurn) {
        return act(GamePhase.BUREAUCRACY, () -> bureaucracy.usePowerPlants(player, powerPlants, resourcesToBurn));
    }

    public synchronized GamePhase getGamePhase() {
        return gamePhase;
    }

    public synchronized boolean isFirstTurn() {
        return isFirstTurn;
    }

    public synchronized List<PlayerColor> getPlayerOrder() {
        return playerOrder;
    }

    // Plants of the given player (the adapter needs them to split the resources to burn between the plants).
    public synchronized List<PowerPlant> getPowerPlants(final PlayerColor player) {
        PlayerBoardFacade board = players.get(player);
        if (board == null) {
            return List.of();
        }
        return board.getPowerPlants();
    }

    // Final ranking, best player first. Empty until the game ends.
    public synchronized List<PlayerColor> getGameResult() {
        if (gamePhase != GamePhase.GAME_END) {
            return List.of();
        }
        return determinePlayerOrder.gameResult();
    }

    public synchronized String getState() {
        JSONObject state = new JSONObject();
        state.put("phase", gamePhase.name());
        state.put("round", round);
        state.put("isFirstTurn", isFirstTurn);
        state.put("finalScoring", finalScoring);
        state.put("step", stepManager.getStep());
        state.put("playerOrder", names(playerOrder));
        JSONObject playerStates = new JSONObject();
        for (PlayerColor color : playerOrder) {
            playerStates.put(color.name(), new JSONObject(players.get(color).state()));
        }
        state.put("players", playerStates);
        if (gamePhase == GamePhase.GAME_END) {
            state.put("result", names(determinePlayerOrder.gameResult()));
        } else {
            state.put("phaseState", new JSONObject(currentPhaseState()));
        }
        return state.toString();
    }

    private Optional<RequestError> act(final GamePhase expected, final Supplier<ActionResult<PhaseStatus>> action) {
        if (gamePhase != expected) {
            return Optional.of(new RequestError("Action not allowed in phase " + gamePhase.name()
                    + ", expected phase " + expected.name()));
        }
        ActionResult<PhaseStatus> result = action.get();
        if (!result.isSuccess()) {
            return result.error();
        }
        PhaseStatus status = result.value().orElseThrow();
        if (status != PhaseStatus.PHASE_CONTINUES) {
            endPhase(status);
        }
        return Optional.empty();
    }

    private void endPhase(final PhaseStatus status) {
        switch (gamePhase) {
            case AUCTION_POWER_PLANTS -> {
                if (isFirstTurn) {
                    playerOrder = determinePlayerOrder.reorder();
                }
                buyingResources.startPhase(playerOrder);
                gamePhase = GamePhase.BUY_RESOURCES;
            }
            case BUY_RESOURCES -> {
                buildingHouses.startPhase(playerOrder);
                gamePhase = GamePhase.BUY_HOUSES;
            }
            case BUY_HOUSES -> {
                if (status == PhaseStatus.GAME_ENDS) {
                    finalScoring = true;
                    bureaucracy.setFinalScoring(true);
                }
                bureaucracy.startPhase(playerOrder);
                gamePhase = GamePhase.BUREAUCRACY;
            }
            case BUREAUCRACY -> {
                if (finalScoring || status == PhaseStatus.GAME_ENDS) {
                    gamePhase = GamePhase.GAME_END;
                    return;
                }
                isFirstTurn = false;
                round++;
                playerOrder = determinePlayerOrder.reorder();
                auction.startPhase(playerOrder);
                gamePhase = GamePhase.AUCTION_POWER_PLANTS;
            }
            default -> throw new IllegalStateException("No phase is running");
        }
    }

    private String currentPhaseState() {
        return switch (gamePhase) {
            case AUCTION_POWER_PLANTS -> auction.getState();
            case BUY_RESOURCES -> buyingResources.getState();
            case BUY_HOUSES -> buildingHouses.getState();
            case BUREAUCRACY -> bureaucracy.getState();
            default -> "{}";
        };
    }

    private static JSONArray names(final List<PlayerColor> colors) {
        JSONArray array = new JSONArray();
        for (PlayerColor color : colors) {
            array.put(color.name());
        }
        return array;
    }
}
