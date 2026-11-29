package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

/**
 * What the team classes need from Towns. Towns itself is an individual (red) class: every team member has their own
 * implementation, so team code depends only on this interface.
 */
public interface InterfaceTowns {

    // Builds houses for the player in all given towns at once. Returns the total price (houses + connections), or an
    // error if anything is invalid or the price is above maxMoney; on error nothing changes. Does not touch money.
    ActionResult<Integer> buyHouses(PlayerColor player, List<String> townNames, int maxMoney);

    int getNumberOfHouses(PlayerColor player);

    // Number of houses of the player with the most houses.
    int getMaxNumberOfHouses();

    void startStep2();

    void startStep3();
}
