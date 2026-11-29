package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

/**
 * What GameController needs from AuctionPowerPlants. AuctionPowerPlants is an individual (red) class, so team code
 * depends only on this interface.
 *
 * <p>
 * Every action returns PHASE_CONTINUES while the auction goes on and PHASE_ENDS once every player has bought a plant
 * or passed (and nobody still has to scrap a plant). On error nothing changes.
 */
public interface InterfaceAuctionPowerPlants {

    // Starts the auction phase; players choose plants in the given order.
    void startPhase(List<PlayerColor> playerOrder);

    // The player whose turn it is puts a plant from the current market up for auction with the given first bid.
    ActionResult<PhaseStatus> selectPowerPlantToBid(PlayerColor player, PowerPlantNumber powerPlant, int firstBid);

    // The player whose turn it is passes and buys no plant this round (not allowed in the first round).
    ActionResult<PhaseStatus> doNotWantPowerPlant(PlayerColor player);

    // Raises the bid for the plant currently being auctioned. May end the bidding if nobody else can bid.
    ActionResult<PhaseStatus> bidForCurrentPowerPlant(PlayerColor player, int bid);

    // Leaves the bidding for the plant currently being auctioned. May end the bidding.
    ActionResult<PhaseStatus> doNotBidForCurrentPowerPlant(PlayerColor player);

    // A player above the power plant limit scraps a plant; removedResources go back to the supply.
    ActionResult<PhaseStatus> removePowerPlant(PlayerColor player, PowerPlantNumber powerPlant,
            List<Resource> removedResources);

    // JSON description of the auction (current player, plant on auction, current bid, ...).
    String getState();
}
