package sk.uniba.fmph.dcs.power_grid;

/**
 * What the phase classes (CheckAndBumpStep, Bureaucracy) need from PowerPlantMarket. PowerPlantMarket is an individual
 * (red) class, so team code depends only on this interface.
 */
public interface InterfacePowerPlantMarket {

    // True once the Step 3 card has been drawn and step 3 has not started yet.
    boolean isStep3Start();

    // Once, at the start of step 2: the lowest plant leaves the game and is replaced.
    void startStep2();

    // Removes the Step 3 card and the lowest plant; from now on all plants can be bought.
    void startStep3();

    // Bureaucracy: update the market (steps 1-2: highest plant under the deck, step 3: lowest plant out).
    void prepareNextTurn();
}
