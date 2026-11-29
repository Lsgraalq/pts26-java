package sk.uniba.fmph.dcs.power_grid;

// Phases of a round. Determining player order happens automatically and the game cannot pause in it.
public enum GamePhase {
    AUCTION_POWER_PLANTS, BUY_RESOURCES, BUY_HOUSES, BUREAUCRACY, GAME_END
}
