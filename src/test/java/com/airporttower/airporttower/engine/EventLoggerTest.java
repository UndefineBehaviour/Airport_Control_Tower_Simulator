package com.airporttower.airporttower.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventLoggerTest {

    @Test
    void emptyLogGivesNothing() {
        assertEquals(0, new EventLogger().recent(5).length);
    }

    @Test
    void blankAndNullMessagesAreIgnored() {
        EventLogger log = new EventLogger();
        log.log("first");
        log.log("second");
        log.log("   ");
        log.log(null);
        assertEquals(2, log.size());
    }

    @Test
    void newestEntriesComeFirst() {
        EventLogger log = new EventLogger();
        log.log("first");
        log.log("second");
        String[] recent = log.recent(10);
        assertEquals(2, recent.length);
        assertEquals("second", recent[0]);
        assertEquals("first", recent[1]);
        assertEquals(1, log.recent(1).length);
        assertEquals("second", log.recent(1)[0]);
        assertEquals(0, log.recent(-3).length);
        assertEquals(0, log.recent(0).length);
    }

    @Test
    void keepsAtMost500EntriesAndDropsTheOldest() {
        EventLogger log = new EventLogger();
        for (int i = 0; i < 700; i++) {
            log.log("entry " + i);
        }
        assertEquals(500, log.size());
        assertEquals("entry 699", log.recent(1)[0]);
        assertEquals("entry 200", log.recent(500)[499]);
    }

    @Test
    void clearEmptiesTheLog() {
        EventLogger log = new EventLogger();
        log.log("x");
        log.clear();
        assertEquals(0, log.size());
    }
}
