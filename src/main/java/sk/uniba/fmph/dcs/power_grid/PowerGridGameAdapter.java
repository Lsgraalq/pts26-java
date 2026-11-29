package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Converts the external types of PowerGridRulesGameInterface (player ids, plant numbers, resource strings) to
 * the internal ones and forwards the calls to {@link GameController}.
 */
public final class PowerGridGameAdapter {

    private final GameController controller;
    private final List<PlayerColor> players;

    // players.get(i) is the color of the player with id i.
    public PowerGridGameAdapter(final GameController controller, final List<PlayerColor> players) {
        if (players.isEmpty() || new HashSet<>(players).size() != players.size()) {
            throw new IllegalArgumentException("Every player id needs its own color");
        }
        this.controller = controller;
        this.players = List.copyOf(players);
    }

    public ActionResult<SerializedGameState> selectPowerPlantToBid(final int playerId, final int powerPlantNumber,
            final int firstBid) {
        return forPlayer(playerId,
                color -> controller.selectPowerPlantToBid(color, new PowerPlantNumber(powerPlantNumber), firstBid));
    }

    public ActionResult<SerializedGameState> doNotWantPowerPlant(final int playerId) {
        return forPlayer(playerId, controller::doNotWantPowerPlant);
    }

    public ActionResult<SerializedGameState> bidForCurrentPowerPlant(final int playerId, final int bid) {
        return forPlayer(playerId, color -> controller.bidForCurrentPowerPlant(color, bid));
    }

    public ActionResult<SerializedGameState> doNotBidForCurrentPowerPlant(final int playerId) {
        return forPlayer(playerId, controller::doNotBidForCurrentPowerPlant);
    }

    public ActionResult<SerializedGameState> removePowerPlant(final int playerId, final int powerPlantNumber,
            final String removedResources) {
        ActionResult<List<Resource>> resources = parseResources(removedResources);
        if (!resources.isSuccess()) {
            return ActionResult.failure(resources.error().orElseThrow());
        }
        return forPlayer(playerId, color -> controller.removePowerPlant(color, new PowerPlantNumber(powerPlantNumber),
                resources.value().orElseThrow()));
    }

    public ActionResult<SerializedGameState> buyResources(final int playerId, final String resources) {
        ActionResult<List<Resource>> parsed = parseResources(resources);
        if (!parsed.isSuccess()) {
            return ActionResult.failure(parsed.error().orElseThrow());
        }
        return forPlayer(playerId, color -> controller.buyResources(color, parsed.value().orElseThrow()));
    }

    public ActionResult<SerializedGameState> buyHouses(final int playerId, final List<String> townNames) {
        if (townNames == null) {
            return ActionResult.failure("Town names are missing");
        }
        return forPlayer(playerId, color -> controller.buyHouses(color, List.copyOf(townNames)));
    }

    public ActionResult<SerializedGameState> usePowerPlants(final int playerId, final List<Integer> powerPlantNumbers,
            final String resourcesToBurn) {
        if (powerPlantNumbers == null) {
            return ActionResult.failure("Power plant numbers are missing");
        }
        ActionResult<List<Resource>> parsed = parseResources(resourcesToBurn);
        if (!parsed.isSuccess()) {
            return ActionResult.failure(parsed.error().orElseThrow());
        }
        return forPlayer(playerId, color -> {
            List<PowerPlantNumber> numbers = powerPlantNumbers.stream().map(PowerPlantNumber::new).toList();
            ActionResult<List<List<Resource>>> split = splitResources(numbers, parsed.value().orElseThrow(),
                    controller.getPowerPlants(color));
            if (!split.isSuccess()) {
                return split.error();
            }
            return controller.usePowerPlants(color, numbers, split.value().orElseThrow());
        });
    }

    // "C" coal, "O" oil, "G" garbage, "U" uranium; whitespace and commas are ignored. Null means no resources.
    static ActionResult<List<Resource>> parseResources(final String encoded) {
        List<Resource> resources = new ArrayList<>();
        if (encoded == null) {
            return ActionResult.success(resources);
        }
        for (char c : encoded.toCharArray()) {
            switch (Character.toUpperCase(c)) {
                case 'C' -> resources.add(Resource.COAL);
                case 'O' -> resources.add(Resource.OIL);
                case 'G' -> resources.add(Resource.GARBAGE);
                case 'U' -> resources.add(Resource.URANIUM);
                case ' ', ',', '\t' -> {
                }
                default -> {
                    return ActionResult.failure("Unknown resource '" + c + "' (use C, O, G, U)");
                }
            }
        }
        return ActionResult.success(resources);
    }

    // Splits the burned resources between the chosen plants: plants with a single resource type are served first,
    // hybrid plants then take the remaining coal and oil. A plant the player does not own gets nothing (the
    // controller reports it). Resources that no plant can take are an error.
    static ActionResult<List<List<Resource>>> splitResources(final List<PowerPlantNumber> numbers,
            final List<Resource> resources, final List<PowerPlant> owned) {
        List<Resource> remaining = new ArrayList<>(resources);
        List<List<Resource>> split = new ArrayList<>();
        for (int i = 0; i < numbers.size(); i++) {
            split.add(new ArrayList<>());
        }
        for (boolean hybridPass : new boolean[] {false, true}) {
            for (int i = 0; i < numbers.size(); i++) {
                Optional<PowerPlant> plant = find(numbers.get(i), owned);
                if (plant.isEmpty() || (plant.get().acceptedResources().size() > 1) != hybridPass) {
                    continue;
                }
                take(plant.get(), remaining, split.get(i));
            }
        }
        if (!remaining.isEmpty()) {
            return ActionResult.failure("Resources " + remaining + " cannot be burned in the chosen power plants");
        }
        List<List<Resource>> result = new ArrayList<>();
        for (List<Resource> part : split) {
            result.add(List.copyOf(part));
        }
        return ActionResult.success(result);
    }

    private static void take(final PowerPlant plant, final List<Resource> remaining, final List<Resource> into) {
        for (int j = 0; j < remaining.size() && into.size() < plant.resourceAmount();) {
            if (plant.acceptedResources().contains(remaining.get(j))) {
                into.add(remaining.remove(j));
            } else {
                j++;
            }
        }
    }

    private static Optional<PowerPlant> find(final PowerPlantNumber number, final List<PowerPlant> owned) {
        return owned.stream().filter(p -> p.number().equals(number)).findFirst();
    }

    private ActionResult<SerializedGameState> forPlayer(final int playerId,
            final Function<PlayerColor, Optional<RequestError>> action) {
        if (playerId < 0 || playerId >= players.size()) {
            return ActionResult.failure("Unknown player id " + playerId);
        }
        Optional<RequestError> error = action.apply(players.get(playerId));
        if (error.isPresent()) {
            return ActionResult.failure(error.get());
        }
        return ActionResult.success(new SerializedGameState(controller.getState()));
    }
}
