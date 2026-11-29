package sk.uniba.fmph.dcs.power_grid;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class ConnectionsTest {

    // A -5- B -7- C, A -15- C, C -4- D, E is not connected to anything
    private Connections connections;

    @Before
    public void setUp() {
        connections = new Connections(List.of(new Connections.Connection("A", "B", 5),
                new Connections.Connection("B", "C", 7), new Connections.Connection("A", "C", 15),
                new Connections.Connection("C", "D", 4)));
    }

    @Test
    public void testFirstTownIsFree() {
        assertEquals(0, connections.calculateConnectingCost(List.of(), List.of("C")));
    }

    @Test
    public void testCheapestPathThroughOtherTowns() {
        assertEquals(12, connections.calculateConnectingCost(List.of("A"), List.of("C")));
    }

    @Test
    public void testSeveralTownsConnectedOneByOne() {
        assertEquals(5 + 7 + 4, connections.calculateConnectingCost(List.of("A"), List.of("D", "B", "C")));
    }

    @Test
    public void testTownAlreadyInNetworkCostsNothing() {
        assertEquals(0, connections.calculateConnectingCost(List.of("A"), List.of("A")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testUnreachableTown() {
        connections.calculateConnectingCost(List.of("A"), List.of("E"));
    }
}
