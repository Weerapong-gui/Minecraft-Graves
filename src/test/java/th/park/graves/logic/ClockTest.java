package th.park.graves.logic;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ClockTest {
    @Test void mmssFormats() {
        assertEquals("59:12", Clock.mmss(3_552_000));
        assertEquals("60:00", Clock.mmss(3_600_000));
        assertEquals("00:00", Clock.mmss(-5));
        assertEquals("00:01", Clock.mmss(400)); // a part second still shows as a second left
    }

    @Test void tickNeverNegative() {
        assertEquals(0, Clock.tick(500, 1000));
        assertEquals(2000, Clock.tick(3000, 1000));
    }

    @Test void crossedNotices() {
        assertTrue(Clock.crossed(600_500, 599_500, 600_000));
        assertFalse(Clock.crossed(599_500, 598_500, 600_000));
        assertFalse(Clock.crossed(700_000, 699_000, 600_000));
    }
}
