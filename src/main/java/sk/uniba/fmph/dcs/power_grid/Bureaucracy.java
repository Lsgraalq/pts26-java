package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public final class Bureaucracy {
    private final Map<PlayerColor, PlayerBoardFacade> players;
    private final ResourceMarket resourceMarket;
    private final InterfacePowerPlantMarket plantMarket;
    private final CheckAndBumpStep stepManager;
    private final List<PlayerColor> playerOrder = new ArrayList<>();
    private int currentIndex;

    public Bureaucracy(final Map<PlayerColor, PlayerBoardFacade> players, final ResourceMarket resourceMarket,
            final InterfacePowerPlantMarket plantMarket, final CheckAndBumpStep stepManager) {
        this.players = Map.copyOf(players);
        this.resourceMarket = resourceMarket;
        this.plantMarket = plantMarket;
        this.stepManager = stepManager;
    }

    public synchronized void startPhase(final List<PlayerColor> order) {
        if (order == null || order.isEmpty() || new HashSet<>(order).size() != order.size()
                || !players.keySet().containsAll(order)) {
            throw new IllegalArgumentException("Invalid player order");
        }
        playerOrder.clear();
        playerOrder.addAll(order);
        currentIndex = 0;
        if (!finalScoring) {
            stepManager.checkAndBumpToStep2();
            stepManager.checkAndBumpToStep3();
        }
    }

    public synchronized ActionResult<PhaseStatus> usePowerPlants(final PlayerColor player,
            final List<PowerPlantNumber> numbers, final List<List<Resource>> resourcesToBurn) {
        if (currentIndex >= playerOrder.size() || !playerOrder.get(currentIndex).equals(player)) {
            return ActionResult.failure("Power plants are used in player order");
        }
        PlayerBoardFacade board = players.get(player);
        ActionResult<Integer> result = board.usePowerPlants(numbers, resourcesToBurn);
        if (!result.isSuccess()) {
            return ActionResult.failure(result.error().orElseThrow().description());
        }
        int poweredTowns = Math.min(result.value().orElseThrow(), board.numberOfConnectableCities());
        board.recordPoweredTowns(poweredTowns);
        if (finalScoring) {
            currentIndex++;
            if (currentIndex == playerOrder.size()) {
                return ActionResult.success(PhaseStatus.GAME_ENDS);
            }
            return ActionResult.success(PhaseStatus.PHASE_CONTINUES);
        }
        board.receiveMoney(poweredTowns);
        currentIndex++;
        if (currentIndex < playerOrder.size()) {
            return ActionResult.success(PhaseStatus.PHASE_CONTINUES);
        }
        resourceMarket.refill();
        plantMarket.prepareNextTurn();
        return ActionResult.success(PhaseStatus.PHASE_ENDS);
    }

    private boolean finalScoring;

    public synchronized void setFinalScoring(final boolean finalScoring) {
        this.finalScoring = finalScoring;
    }

    public synchronized String getState() {
        Object currentPlayer = org.json.JSONObject.NULL;
        if (currentIndex < playerOrder.size()) {
            currentPlayer = playerOrder.get(currentIndex).name();
        }
        return new org.json.JSONObject(Map.of("phase", "BUREAUCRACY", "currentPlayer", currentPlayer)).toString();
    }
}
