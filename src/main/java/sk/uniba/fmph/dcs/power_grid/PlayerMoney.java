package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

/**
 * Money of one player.
 */
public final class PlayerMoney {

    // Income for 0, 1, 2, ... powered cities (Power Grid Recharged payment table).
    public static final List<Integer> PAYMENT = List.of(10, 22, 33, 44, 54, 64, 73, 82, 90, 98, 105, 112, 118, 124,
            129, 134, 138, 142, 145, 148, 150);

    private final PlayerColor color;
    private int currentMoney;

    public PlayerMoney(final PlayerColor color, final int currentMoney) {
        assert currentMoney >= 0;
        this.color = color;
        this.currentMoney = currentMoney;
    }

    public PlayerColor getColor() {
        return color;
    }

    public int getCurrentMoney() {
        return currentMoney;
    }

    public boolean hasEnoughMoney(final int amount) {
        return currentMoney >= amount;
    }

    // Income for powering the given number of cities (more than 20 pays like 20).
    public void receiveMoney(final int numberOfTowns) {
        assert numberOfTowns >= 0;
        currentMoney += PAYMENT.get(Math.min(numberOfTowns, PAYMENT.size() - 1));
    }

    public void spendMoney(final int amount) {
        assert amount >= 0 && hasEnoughMoney(amount);
        currentMoney -= amount;
    }
}
