package nro.models.map;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import org.junit.Test;
import static org.junit.Assert.*;

public class SantaCityScheduleTest {
    private static class Event extends SantaCity {
        int resets, closes;
        Event() {
            super(126, "fixture", (byte)0, (byte)1, (byte)0, (byte)0, (byte)0,
                    new int[1][1], new int[]{0}, 0, false, 30, new ArrayList<>(), new ArrayList<>());
        }
        @Override public void reset() { resets++; super.reset(); }
        @Override public void close() { closes++; super.close(); }
        void tick(String instant) {
            updateSchedule(ZonedDateTime.parse(instant), 21, 0, 0, 7200000);
        }
    }

    @Test public void restartInsideWindowOpensImmediatelyUsingVietnamTime() {
        Event event = new Event();
        event.tick("2026-12-04T14:37:00Z"); // 21:37 Vietnam, host timezone irrelevant.
        assertTrue(event.isOpened()); assertFalse(event.isClosed()); assertEquals(1, event.resets);
        event.tick("2026-12-04T15:59:59Z");
        assertEquals(1, event.resets);
        event.tick("2026-12-04T16:00:00Z");
        assertTrue(event.isClosed()); assertEquals(1, event.closes);
        event.tick("2026-12-04T16:00:01Z"); assertEquals(1, event.closes);
        event.tick("2026-12-05T14:00:00Z");
        assertTrue(event.isOpened()); assertFalse(event.isClosed()); assertEquals(2, event.resets);
    }

    @Test public void openingBoundaryAndRestartAfterClosingDoNotStartAnExtraRound() {
        Event event = new Event();
        event.tick("2026-12-04T20:59:59+07:00"); assertFalse(event.isOpened());
        event.tick("2026-12-04T21:00:00+07:00"); assertTrue(event.isOpened());
        Event afterClose = new Event();
        afterClose.tick("2026-12-04T23:00:00+07:00"); assertFalse(afterClose.isOpened());
        assertEquals(0, afterClose.resets);
    }
}
