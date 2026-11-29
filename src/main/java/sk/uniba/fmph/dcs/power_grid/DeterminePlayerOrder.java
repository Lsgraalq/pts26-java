package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DeterminePlayerOrder {
    private final List<PlayerBoardFacade> players;

    public DeterminePlayerOrder(final List<PlayerBoardFacade> players) {
        this.players = List.copyOf(players);
    }

    public synchronized List<PlayerColor> reorder() {
        List<PlayerBoardFacade> ordered = new ArrayList<>(players);
        ordered.sort(Comparator.comparingInt(PlayerBoardFacade::numberOfConnectableCities).reversed()
                .thenComparing(Comparator.comparingInt(DeterminePlayerOrder::bestPlantNumber).reversed()));
        return ordered.stream().map(PlayerBoardFacade::color).toList();
    }

    public synchronized List<PlayerColor> gameResult() {
        List<PlayerBoardFacade> ranked = new ArrayList<>(players);
        ranked.sort(Comparator.comparingInt(PlayerBoardFacade::lastPoweredTowns).reversed()
                .thenComparing(Comparator.comparingInt(PlayerBoardFacade::outstandingMoney).reversed()));
        return ranked.stream().map(PlayerBoardFacade::color).toList();
    }

    private static int bestPlantNumber(final PlayerBoardFacade player) {
        try {
            return player.bestPowerPlantNumber().number();
        } catch (IllegalStateException exception) {
            return 1;
        }
    }
}
