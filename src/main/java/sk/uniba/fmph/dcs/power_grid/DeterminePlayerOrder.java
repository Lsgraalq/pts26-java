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
                .thenComparing(DeterminePlayerOrder::bestPlantNumber, Comparator.reverseOrder()));
        return ordered.stream().map(PlayerBoardFacade::color).toList();
    }

    public synchronized List<PlayerColor> gameResult() {
        List<PlayerBoardFacade> ranked = new ArrayList<>(players);
        ranked.sort(Comparator.comparingInt(PlayerBoardFacade::lastPoweredTowns).reversed()
                .thenComparing(Comparator.comparingInt(PlayerBoardFacade::outstandingMoney).reversed()));
        return ranked.stream().map(PlayerBoardFacade::color).toList();
    }

    private static PowerPlantNumber bestPlantNumber(final PlayerBoardFacade player) {
        try {
            return player.bestPowerPlantNumber();
        } catch (IllegalStateException exception) {
            return new PowerPlantNumber(1);
        }
    }
}
