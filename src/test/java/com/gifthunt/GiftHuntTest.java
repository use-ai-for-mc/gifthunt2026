package com.gifthunt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GiftHuntTest {

    @Test
    void locationsHave30UniqueCoordinatesWithSequentialIds() {
        GiftLocation[] locations = GiftLocations.LOCATIONS;
        assertEquals(30, locations.length);

        Set<String> keys = new HashSet<>();
        for (int i = 0; i < locations.length; i++) {
            GiftLocation loc = locations[i];
            assertEquals(i + 1, loc.id());
            assertTrue(keys.add(loc.key()), "Duplicate coordinate: " + loc.key());
        }

        assertEquals(new GiftLocation(1, -962, 65, -248), locations[0]);
        assertEquals(new GiftLocation(3, -1007, 64, -241), locations[2]);
        assertEquals(new GiftLocation(4, -1012, 64, -241), locations[3]);
        assertEquals(new GiftLocation(30, -1021, 67, -211), locations[29]);
    }

    @Test
    void parsesFoundPresentMessageWithProgress() {
        GiftChatParser.ChatMatch match =
            GiftChatParser.parse("IF: You have found a present! (7/30)");
        assertTrue(match.matched());
        assertFalse(match.alreadyCollected());
        assertEquals(7, match.serverDone());
        assertEquals(30, match.serverTotal());
    }

    @Test
    void parsesAlreadyCollectedMessage() {
        GiftChatParser.ChatMatch match =
            GiftChatParser.parse("IF: You have already collected this present!");
        assertTrue(match.matched());
        assertTrue(match.alreadyCollected());
    }

    @Test
    void parsesFinalPresentMessage() {
        GiftChatParser.ChatMatch match =
            GiftChatParser.parse("IF: You have found a present! (30/30)");
        assertTrue(match.matched());
        assertFalse(match.alreadyCollected());
        assertEquals(30, match.serverDone());
        assertEquals(30, match.serverTotal());
    }

    @Test
    void ignoresUnrelatedChatMessages() {
        assertFalse(GiftChatParser.parse("EmoWeef: [coins].").matched());
        assertFalse(GiftChatParser.parse("You have found a present?").matched());
        assertFalse(GiftChatParser.parse("").matched());
        assertFalse(GiftChatParser.parse(null).matched());
    }

    @Test
    void disambiguatesCloseLocationsOnClick() {
        List<GiftLocation> candidates = List.of(GiftLocations.LOCATIONS);
        double maxDistSq = 3.5 * 3.5;

        GiftLocation near3 = GiftChatParser.findClosestCandidate(candidates, -1006.5, 65.2, -240.5, maxDistSq);
        assertNotNull(near3);
        assertEquals(3, near3.id());

        GiftLocation near4 = GiftChatParser.findClosestCandidate(candidates, -1011.5, 64.5, -240.5, maxDistSq);
        assertNotNull(near4);
        assertEquals(4, near4.id());

        GiftLocation farAway = GiftChatParser.findClosestCandidate(candidates, 0.0, 64.0, 0.0, maxDistSq);
        assertNull(farAway);
    }
}
