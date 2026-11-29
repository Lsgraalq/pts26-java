package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public final class BuildingHouses {
    private final Map<PlayerColor, PlayerBoardFacade> players;
    private final CheckAndBumpStep stepManager;
    private final List<PlayerColor> playerOrder = new ArrayList<>();
    private int currentIndex;

    public BuildingHouses(final Map<PlayerColor, PlayerBoardFacade> players, final CheckAndBumpStep stepManager) {
        this.players = Map.copyOf(players);
        this.stepManager = stepManager;
    }

    public synchronized void startPhase(final List<PlayerColor> order) {
        if (order == null || order.isEmpty() || new HashSet<>(order).size() != order.size()
                || !players.keySet().containsAll(order)) {
            throw new IllegalArgumentException("Invalid player order");
        }
        playerOrder.clear();
        playerOrder.addAll(order);
        currentIndex = playerOrder.size() - 1;
    }

    public synchronized ActionResult<PhaseStatus> buyHouses(final PlayerColor player,
            final List<String> townNames) {
        if (currentIndex < 0 || !playerOrder.get(currentIndex).equals(player)) {
            return ActionResult.failure("Houses are built in reverse player order");
        }
        ActionResult<Integer> result = players.get(player).buyHouses(townNames);
        if (!result.isSuccess()) {
            return ActionResult.failure(result.error().orElseThrow().description());
        }
        currentIndex--;
        if (currentIndex < 0 && stepManager.gameEndsAfterBuilding()) {
            return ActionResult.success(PhaseStatus.GAME_ENDS);
        }
        if (currentIndex < 0) {
            return ActionResult.success(PhaseStatus.PHASE_ENDS);
        }
        return ActionResult.success(PhaseStatus.PHASE_CONTINUES);
    }

    public synchronized String getState() {
        Object currentPlayer = org.json.JSONObject.NULL;
        if (currentIndex >= 0) {
            currentPlayer = playerOrder.get(currentIndex).name();
        }
        return new org.json.JSONObject(Map.of("phase", "BUY_HOUSES", "currentPlayer", currentPlayer)).toString();
    }
}
