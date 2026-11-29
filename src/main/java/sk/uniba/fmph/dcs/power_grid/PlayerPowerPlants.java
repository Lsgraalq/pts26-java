package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Power plants owned by one player.
 */
public final class PlayerPowerPlants {

    public static final int POWER_PLANT_LIMIT = 3;

    private final List<PowerPlant> powerPlants = new ArrayList<>();

    public PlayerPowerPlants() {
    }

    public List<PowerPlant> getPowerPlants() {
        return List.copyOf(powerPlants);
    }

    // Adds the plant. Returns false if the player now has more plants than allowed and has to remove one.
    public boolean receivePowerPlant(final PowerPlant powerPlant) {
        powerPlants.add(powerPlant);
        return powerPlants.size() <= POWER_PLANT_LIMIT;
    }

    public boolean isAboveLimit() {
        return powerPlants.size() > POWER_PLANT_LIMIT;
    }

    public Optional<RequestError> removePowerPlant(final PowerPlantNumber number) {
        if (!powerPlants.removeIf(p -> p.number().equals(number))) {
            return Optional.of(new RequestError("Player does not own power plant " + number.number()));
        }
        return Optional.empty();
    }

    // Throws IllegalStateException if the player has no power plant.
    public PowerPlantNumber bestPowerPlant() {
        PowerPlantNumber best = null;
        for (PowerPlant p : powerPlants) {
            if (best == null || p.number().number() > best.number()) {
                best = p.number();
            }
        }
        if (best == null) {
            throw new IllegalStateException("Player has no power plant");
        }
        return best;
    }

    public boolean canStoreResources(final List<Resource> resources) {
        return StoreResources.canStoreResources(resources, powerPlants);
    }

    public ActionResult<Integer> numberOfSuppliableTowns(final List<PowerPlantNumber> numbers,
            final List<List<Resource>> resourcesToBurn) {
        return UsePowerPlants.numberOfSuppliableTowns(numbers, resourcesToBurn, powerPlants);
    }

    public int maximumSuppliableTowns(final List<Resource> resources) {
        return MaximumNumberOfUsablePowerPlants.numberOfSuppliableTowns(resources, powerPlants);
    }
}
