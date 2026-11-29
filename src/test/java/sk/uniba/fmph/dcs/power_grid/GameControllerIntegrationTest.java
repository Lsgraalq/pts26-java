package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GameControllerIntegrationTest {
    @Test
    public void gameEndsAfterBuildingAndRanksPlayersByFinalPowerProduction() {
        Map<String, List<PlayerColor>> initialHouses = new HashMap<>();
        List<Connections.Connection> links = new ArrayList<>();
        for (int index = 0; index < 18; index++) {
            String city = "City" + index;
            initialHouses.put(city, index < 17 ? List.of(PlayerColor.RED) : List.of());
            if (index > 0) {
                links.add(new Connections.Connection("City" + (index - 1), city, 1));
            }
        }
        Connections connections = new Connections(links);
        Towns towns = new Towns(initialHouses, connections);
        ResourceMarket resources = new ResourceMarket(new ResourcePool(List.of()), List.of(),
                Map.of(1, refillCounts(0), 2, refillCounts(0), 3, refillCounts(0)));
        List<PowerPlant> deck = new ArrayList<>();
        for (int number = 3; number <= 10; number++) {
            deck.add(new PowerPlant(new PowerPlantNumber(number), List.of(Resource.COAL), 1, number));
        }
        PowerPlantMarket plants = new PowerPlantMarket(deck, List.of());
        PowerPlant green = new PowerPlant(new PowerPlantNumber(20), List.of(), 0, 1);
        PlayerBoardFacade red = new PlayerBoardFacade(PlayerColor.RED, 50,
                plantsFor(green), resources, plants, towns);
        PlayerBoardFacade blue = new PlayerBoardFacade(PlayerColor.BLUE, 50,
                plantsFor(green), resources, plants, towns);
        List<PlayerBoardFacade> players = List.of(red, blue);
        Map<PlayerColor, PlayerBoardFacade> byColor = Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue);
        AuctionPowerPlants auction = new AuctionPowerPlants(plants, players);
        CheckAndBumpStep step = new CheckAndBumpStep(2, towns, resources, plants);
        GameController controller = new GameController(players, List.of(PlayerColor.RED, PlayerColor.BLUE),
                new GameController.Components(auction, new BuyingResources(byColor),
                        new BuildingHouses(byColor, step), new Bureaucracy(byColor, resources, plants, step),
                        new DeterminePlayerOrder(players), step));
        PowerGridGameAdapter adapter = new PowerGridGameAdapter(controller,
                Map.of(1, PlayerColor.RED, 2, PlayerColor.BLUE), players);

        assertTrue(adapter.selectPowerPlantToBid(1, 3, 1).isSuccess());
        assertFalse(adapter.usePowerPlants(1, null, "").isSuccess());
        assertTrue(adapter.doNotBidForCurrentPowerPlant(2).isSuccess());
        assertTrue(adapter.selectPowerPlantToBid(2, 4, 4).isSuccess());
        assertTrue(adapter.buyResources(2, "").isSuccess());
        assertTrue(adapter.buyResources(1, "").isSuccess());
        assertTrue(adapter.buyHouses(2, List.of()).isSuccess());
        assertTrue(adapter.buyHouses(1, List.of("City17")).isSuccess());
        assertEquals("BUREAUCRACY", new JSONObject(controller.getState()).getString("phase"));
        assertTrue(adapter.usePowerPlants(1, List.of(20), "").isSuccess());
        assertTrue(adapter.usePowerPlants(2, List.of(20), "").isSuccess());

        assertEquals("GAME_END", new JSONObject(controller.getState()).getString("phase"));
        assertEquals(List.of(PlayerColor.RED, PlayerColor.BLUE), controller.gameResult());
        assertEquals(38, red.outstandingMoney());
        assertEquals(46, blue.outstandingMoney());
    }

    @Test
    public void playersCompleteOneFullRoundThroughTheExternalAdapter() {
        List<PowerPlant> deck = new ArrayList<>();
        for (int number = 3; number <= 12; number++) {
            deck.add(new PowerPlant(new PowerPlantNumber(number), List.of(Resource.COAL), 1, number));
        }
        PowerPlantMarket plants = new PowerPlantMarket(deck, List.of());
        ResourcePool pool = new ResourcePool(times(Resource.COAL, 10));
        Map<Integer, Map<Resource, Integer>> refill = Map.of(1, refillCounts(0), 2, refillCounts(0), 3,
                refillCounts(0));
        ResourceMarket resources = new ResourceMarket(pool, times(Resource.COAL, 24), refill);
        Connections connections = new Connections(List.of(new Connections.Connection("A", "B", 2),
                new Connections.Connection("B", "C", 1), new Connections.Connection("A", "C", 4)));
        Towns towns = new Towns(Map.of("A", List.of(PlayerColor.RED), "B", List.of(), "C", List.of()), connections);

        PlayerBoardFacade red = new PlayerBoardFacade(PlayerColor.RED, 50, new PlayerPowerPlants(), resources, plants,
                towns);
        PlayerBoardFacade blue = new PlayerBoardFacade(PlayerColor.BLUE, 50, new PlayerPowerPlants(), resources,
                plants, towns);
        List<PlayerBoardFacade> players = List.of(red, blue);
        Map<PlayerColor, PlayerBoardFacade> byColor = Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue);

        AuctionPowerPlants auction = new AuctionPowerPlants(plants, players);
        CheckAndBumpStep stepManager = new CheckAndBumpStep(2, towns, resources, plants);
        BuyingResources buying = new BuyingResources(byColor);
        BuildingHouses building = new BuildingHouses(byColor, stepManager);
        Bureaucracy bureaucracy = new Bureaucracy(byColor, resources, plants, stepManager);
        GameController.Components components = new GameController.Components(auction, buying, building, bureaucracy,
                new DeterminePlayerOrder(players), stepManager);
        GameController controller = new GameController(players, List.of(PlayerColor.RED, PlayerColor.BLUE), components);
        PowerGridGameAdapter adapter = new PowerGridGameAdapter(controller,
                Map.of(1, PlayerColor.RED, 2, PlayerColor.BLUE), players);

        assertTrue(adapter.selectPowerPlantToBid(1, 3, 1).isSuccess());
        assertTrue(adapter.doNotBidForCurrentPowerPlant(2).isSuccess());
        assertTrue(adapter.selectPowerPlantToBid(2, 4, 4).isSuccess());
        assertEquals("BUY_RESOURCES", new JSONObject(controller.getState()).getString("phase"));
        assertTrue(adapter.buyResources(2, "C").isSuccess());
        assertTrue(adapter.buyResources(1, "C").isSuccess());
        assertTrue(adapter.buyHouses(2, List.of("C")).isSuccess());
        assertTrue(adapter.buyHouses(1, List.of("B")).isSuccess());
        assertEquals("BUREAUCRACY", new JSONObject(controller.getState()).getString("phase"));
        assertTrue(adapter.usePowerPlants(1, List.of(3), "C").isSuccess());
        assertTrue(adapter.usePowerPlants(2, List.of(4), "C").isSuccess());

        assertEquals(69, red.outstandingMoney());
        assertEquals(57, blue.outstandingMoney());
        assertEquals(2, red.numberOfConnectableCities());
        assertEquals(1, blue.numberOfConnectableCities());
        assertEquals("AUCTION_POWER_PLANTS", new JSONObject(controller.getState()).getString("phase"));
    }

    private static List<Resource> times(final Resource resource, final int count) {
        List<Resource> result = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            result.add(resource);
        }
        return result;
    }

    private static PlayerPowerPlants plantsFor(final PowerPlant plant) {
        PlayerPowerPlants powerPlants = new PlayerPowerPlants();
        powerPlants.receivePowerPlant(plant);
        return powerPlants;
    }

    private static Map<Resource, Integer> refillCounts(final int count) {
        return Map.of(Resource.COAL, count, Resource.OIL, count, Resource.GARBAGE, count, Resource.URANIUM, count);
    }
}
