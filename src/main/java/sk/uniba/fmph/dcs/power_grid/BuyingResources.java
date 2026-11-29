package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public final class BuyingResources {
    private final Map<PlayerColor, PlayerBoardFacade> players;
    private final List<PlayerColor> playerOrder = new ArrayList<>();
    private int currentIndex;

    public BuyingResources(final Map<PlayerColor, PlayerBoardFacade> players) {
        this.players = Map.copyOf(players);
    }

    public synchronized void startPhase(final List<PlayerColor> order) {
        validateOrder(order);
        playerOrder.clear();
        playerOrder.addAll(order);
        currentIndex = playerOrder.size() - 1;
    }

    public synchronized ActionResult<PhaseStatus> buyResources(final PlayerColor player,
            final List<Resource> resourcesToBuy) {
        if (!isCurrentPlayer(player)) {
            return ActionResult.failure("Resources are bought in reverse player order");
        }
        ActionResult<Integer> result = players.get(player).buyResources(resourcesToBuy);
        if (!result.isSuccess()) {
            return ActionResult.failure(result.error().orElseThrow().description());
        }
        currentIndex--;
        return ActionResult.success(currentIndex < 0 ? PhaseStatus.PHASE_ENDS : PhaseStatus.PHASE_CONTINUES);
    }

    public synchronized String getState() {
        return new org.json.JSONObject(Map.of("phase", "BUY_RESOURCES", "currentPlayer",
                currentIndex < 0 ? org.json.JSONObject.NULL : playerOrder.get(currentIndex).name(), "players",
                players.keySet().toString())).toString();
    }

    private boolean isCurrentPlayer(final PlayerColor player) {
        return currentIndex >= 0 && playerOrder.get(currentIndex).equals(player) && players.containsKey(player);
    }

    private void validateOrder(final List<PlayerColor> order) {
        if (order == null || order.isEmpty() || new HashSet<>(order).size() != order.size()
                || !players.keySet().containsAll(order)) {
            throw new IllegalArgumentException("Invalid player order");
        }
    }
}
