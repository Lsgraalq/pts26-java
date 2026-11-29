package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

// Power plant card. An empty {@code acceptedResources} list means the plant is ecological (needs no resources).
public record PowerPlant(PowerPlantNumber number, List<Resource> acceptedResources, int resourceAmount,
        int numberOfCities) {

    public PowerPlant {
        acceptedResources = List.copyOf(acceptedResources);
    }
}
