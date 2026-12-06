package com.gifthunt;

import java.util.HashSet;
import java.util.Set;

/** Session-scoped progress: kept only in memory and cleared on every client launch. */
public class GiftHuntProgress {

    private static final Set<String> finished = new HashSet<>();

    private GiftHuntProgress() {}

    public static void load() {
        finished.clear();
    }

    public static boolean isFinished(GiftLocation loc) {
        return finished.contains(key(loc));
    }

    public static boolean markFinished(GiftLocation loc) {
        return finished.add(key(loc));
    }

    public static int markAllFinished() {
        int added = 0;
        for (GiftLocation loc : GiftHuntClient.LOCATIONS) {
            if (finished.add(key(loc))) {
                added++;
            }
        }
        return added;
    }

    public static void reset() {
        finished.clear();
    }

    public static int finishedCount() {
        int count = 0;
        for (GiftLocation loc : GiftHuntClient.LOCATIONS) {
            if (isFinished(loc)) {
                count++;
            }
        }
        return count;
    }

    private static String key(GiftLocation loc) {
        return loc.x() + "," + loc.y() + "," + loc.z();
    }
}
