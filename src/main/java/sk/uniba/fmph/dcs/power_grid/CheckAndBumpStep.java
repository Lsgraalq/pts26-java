package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

public final class CheckAndBumpStep {
    private int step = 1;
    private final int step2Threshold;
    private final int gameEndThreshold;
    private final Towns towns;
    private final ResourceMarket resourceMarket;
    private final PowerPlantMarket plantMarket;

    public CheckAndBumpStep(final int playerCount, final Towns towns, final ResourceMarket resourceMarket,
            final PowerPlantMarket plantMarket) {
        if (playerCount < 2 || playerCount > 6) {
            throw new IllegalArgumentException("Power Grid supports 2 to 6 players");
        }
        this.towns = towns;
        this.resourceMarket = resourceMarket;
        this.plantMarket = plantMarket;
        step2Threshold = switch (playerCount) {
            case 2, 3, 4, 5 -> 7;
            case 6 -> 6;
            default -> throw new IllegalArgumentException("Unsupported player count");
        };
        gameEndThreshold = switch (playerCount) {
            case 2 -> 18;
            case 3, 4 -> 17;
            case 5 -> 15;
            case 6 -> 14;
            default -> throw new IllegalArgumentException("Unsupported player count");
        };
    }

    public synchronized int getStep() {
        return step;
    }

    public synchronized void checkAndBumpToStep2() {
        if (step == 1 && getLargestNetwork() >= step2Threshold) {
            startStep2();
        }
    }

    public synchronized void checkAndBumpToStep3() {
        if (step < 3 && plantMarket.isStep3Start()) {
            startStep2();
            step = 3;
            towns.startStep3();
            resourceMarket.startStep3();
            plantMarket.startStep3();
        }
    }

    public synchronized boolean gameEndsAfterBuilding() {
        for (PlayerColor color : PlayerColor.values()) {
            if (towns.getNumberOfHouses(color) >= gameEndThreshold) {
                return true;
            }
        }
        return false;
    }

    private void startStep2() {
        if (step < 2) {
            step = 2;
            towns.startStep2();
            resourceMarket.startStep2();
            List<PowerPlant> current = plantMarket.getRow1();
            if (!current.isEmpty()) {
                plantMarket.removeDiscountedPowerPlant(current.get(0).number().number());
            }
        }
    }

    private int getLargestNetwork() {
        int largest = 0;
        for (PlayerColor color : PlayerColor.values()) {
            largest = Math.max(largest, towns.getNumberOfHouses(color));
        }
        return largest;
    }
}
