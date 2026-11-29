package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Everything one player owns: money, power plants and resources. The phase classes talk to a player only through
 * this facade. Towns are reached through {@link InterfaceTowns}, so the team code does not depend on the individual
 * Towns implementation.
 */
public final class PlayerBoardFacade {

    private final PlayerMoney money;
    private final PlayerPowerPlants powerPlants;
    private final PlayerResources resources = new PlayerResources();
    private final ResourceMarket resourceMarket;
    private final ResourcePool resourcePool;
    private final InterfaceTowns towns;
    private int lastPoweredTowns;

    public PlayerBoardFacade(final PlayerColor color, final int money, final PlayerPowerPlants powerPlants,
            final ResourceMarket resourceMarket, final ResourcePool resourcePool, final InterfaceTowns towns) {
        this.money = new PlayerMoney(color, money);
        this.powerPlants = powerPlants;
        this.resourceMarket = resourceMarket;
        this.resourcePool = resourcePool;
        this.towns = towns;
        this.lastPoweredTowns = 0;
    }

    public PlayerColor color() {
        return money.getColor();
    }

    public int outstandingMoney() {
        return money.getCurrentMoney();
    }

    public boolean hasEnoughMoney(final int amount) {
        return money.hasEnoughMoney(amount);
    }

    public void spendMoney(final int amount) {
        money.spendMoney(amount);
    }

    // Income for powering the given number of cities.
    public void receiveMoney(final int poweredTowns) {
        money.receiveMoney(poweredTowns);
    }

    // Number of cities in the player's network.
    public int numberOfConnectableCities() {
        return towns.getNumberOfHouses(color());
    }

    // Throws IllegalStateException if the player has no power plant.
    public PowerPlantNumber bestPowerPlantNumber() {
        return powerPlants.bestPowerPlant();
    }

    public List<PowerPlant> getPowerPlants() {
        return powerPlants.getPowerPlants();
    }

    public List<Resource> getResources() {
        return resources.getResources();
    }

    // Pays the price and adds the plant. Returns false if the player is now above the power plant limit and has to
    // call removePowerPlant.
    public boolean receivePowerPlant(final PowerPlant powerPlant, final int price) {
        money.spendMoney(price);
        return powerPlants.receivePowerPlant(powerPlant);
    }

    public boolean isAbovePowerPlantLimit() {
        return powerPlants.isAboveLimit();
    }

    // Scraps a plant. removedResources are the resources the player gives up (back to the supply); everything else
    // must still fit on the remaining plants. Nothing changes on error.
    public Optional<RequestError> removePowerPlant(final PowerPlantNumber number,
            final List<Resource> removedResources) {
        if (!resources.hasResources(removedResources)) {
            return Optional.of(new RequestError("Player does not have the resources to remove"));
        }
        List<PowerPlant> remaining = new ArrayList<>(powerPlants.getPowerPlants());
        if (!remaining.removeIf(p -> p.number().equals(number))) {
            return Optional.of(new RequestError("Player does not own power plant " + number.number()));
        }
        if (!StoreResources.canStoreResources(resources.withoutResources(removedResources), remaining)) {
            return Optional.of(new RequestError("The remaining resources do not fit on the remaining power plants"));
        }
        powerPlants.removePowerPlant(number);
        resources.removeResources(removedResources);
        resourcePool.putResources(removedResources);
        return Optional.empty();
    }

    // Buys resources from the resource market. Returns the price paid, or an error (nothing changes on error).
    public ActionResult<Integer> buyResources(final List<Resource> wanted) {
        if (wanted.isEmpty()) {
            return ActionResult.success(0);
        }
        Integer price = resourceMarket.getPrice(wanted);
        if (price == null) {
            return ActionResult.failure("Not enough resources in the market");
        }
        if (!money.hasEnoughMoney(price)) {
            return ActionResult.failure("Not enough money: need " + price);
        }
        List<Resource> afterwards = new ArrayList<>(resources.getResources());
        afterwards.addAll(wanted);
        if (!powerPlants.canStoreResources(afterwards)) {
            return ActionResult.failure("The power plants cannot store these resources");
        }
        resourceMarket.takeResources(wanted);
        money.spendMoney(price);
        resources.addResources(wanted);
        return ActionResult.success(price);
    }

    // Builds houses and pays for them. Returns the price paid, or an error (nothing changes on error).
    public ActionResult<Integer> buyHouses(final List<String> townNames) {
        ActionResult<Integer> result = towns.buyHouses(color(), townNames, money.getCurrentMoney());
        if (result.isSuccess()) {
            money.spendMoney(result.value().orElseThrow());
        }
        return result;
    }

    // Runs the chosen plants: resourcesToBurn.get(i) is burned in numbers.get(i) (empty list for an ecological plant).
    // Burned resources go back to the supply. Returns how many cities the plants can supply (not capped by the
    // network size), or an error (nothing changes on error). Money is paid by the caller via receiveMoney.
    public ActionResult<Integer> usePowerPlants(final List<PowerPlantNumber> numbers,
            final List<List<Resource>> resourcesToBurn) {
        ActionResult<Integer> result = powerPlants.numberOfSuppliableTowns(numbers, resourcesToBurn);
        if (!result.isSuccess()) {
            return result;
        }
        List<Resource> burned = new ArrayList<>();
        resourcesToBurn.forEach(burned::addAll);
        if (!resources.hasResources(burned)) {
            return ActionResult.failure("Player does not have these resources");
        }
        resources.removeResources(burned);
        resourcePool.putResources(burned);
        return result;
    }

    // Most cities the player could supply right now with their plants and stored resources (final scoring).
    public int maximumSuppliableTowns() {
        return powerPlants.maximumSuppliableTowns(resources.getResources());
    }

    public void recordPoweredTowns(final int poweredTowns) {
        lastPoweredTowns = poweredTowns;
    }

    public int lastPoweredTowns() {
        return lastPoweredTowns;
    }

    public String state() {
        JSONObject state = new JSONObject();
        state.put("color", color().name());
        state.put("money", outstandingMoney());
        JSONArray plants = new JSONArray();
        for (PowerPlant p : powerPlants.getPowerPlants()) {
            plants.put(p.number().number());
        }
        state.put("powerPlants", plants);
        JSONArray stored = new JSONArray();
        for (Resource r : resources.getResources()) {
            stored.put(r.name());
        }
        state.put("resources", stored);
        state.put("cities", numberOfConnectableCities());
        return state.toString();
    }
}
