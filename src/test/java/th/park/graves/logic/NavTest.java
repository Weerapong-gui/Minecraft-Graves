package th.park.graves.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class NavTest {
    // Minecraft yaw: 0 faces south (+z), 90 west (-x), 180 north (-z), -90 east (+x); turning right increases yaw.
    @Test void straightAhead() { assertEquals("↑", Nav.arrow(0, 10, 0)); }
    @Test void behind() { assertEquals("↓", Nav.arrow(0, -10, 0)); }
    @Test void rightWhenFacingSouth() { assertEquals("→", Nav.arrow(-10, 0, 0)); }
    @Test void leftWhenFacingSouth() { assertEquals("←", Nav.arrow(10, 0, 0)); }
    @Test void aheadWhenFacingEast() { assertEquals("↑", Nav.arrow(10, 0, -90)); }
    @Test void diagonalAheadRight() { assertEquals("↗", Nav.arrow(-10, 10, 0)); }
    @Test void yawOutsideRangeWraps() { assertEquals("↑", Nav.arrow(0, 10, 720)); }
    @Test void onTopOfIt() { assertEquals("•", Nav.arrow(0, 0, 0)); }

    @Test void metres() { assertEquals("230m", Nav.distance(230.4)); }
    @Test void kilometres() { assertEquals("1.2km", Nav.distance(1234)); }
    @Test void justUnderAKilometre() { assertEquals("999m", Nav.distance(999.4)); }

    @Test void verticalHiddenWhenClose() { assertEquals("", Nav.vertical(3)); assertEquals("", Nav.vertical(-3)); }
    @Test void verticalUpDown() { assertEquals("  ▲12", Nav.vertical(12)); assertEquals("  ▼5", Nav.vertical(-5)); }
}
