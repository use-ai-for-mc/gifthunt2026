package com.gifthunt;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GiftChatParser {

    private static final Pattern FOUND_PATTERN =
        Pattern.compile("(?i)\\bYou have found a present!(?:\\s*\\((\\d+)/(\\d+)\\))?");
    private static final Pattern ALREADY_PATTERN =
        Pattern.compile("(?i)\\bYou have already collected this present!");

    private GiftChatParser() {}

    public record ChatMatch(boolean matched, boolean alreadyCollected, int serverDone, int serverTotal) {}

    public static ChatMatch parse(String message) {
        if (message == null || message.isEmpty()) {
            return new ChatMatch(false, false, -1, -1);
        }

        if (ALREADY_PATTERN.matcher(message).find()) {
            return new ChatMatch(true, true, -1, -1);
        }

        Matcher foundMatcher = FOUND_PATTERN.matcher(message);
        if (foundMatcher.find()) {
            int done = -1;
            int total = -1;
            if (foundMatcher.group(1) != null && foundMatcher.group(2) != null) {
                try {
                    done = Integer.parseInt(foundMatcher.group(1));
                    total = Integer.parseInt(foundMatcher.group(2));
                } catch (NumberFormatException ignored) {
                    done = -1;
                    total = -1;
                }
            }
            return new ChatMatch(true, false, done, total);
        }

        return new ChatMatch(false, false, -1, -1);
    }

    public static GiftLocation findClosestCandidate(
        List<GiftLocation> unfinished, double tx, double ty, double tz, double maxDistSq) {
        GiftLocation best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (GiftLocation loc : unfinished) {
            double dx = (loc.x() + 0.5) - tx;
            double dz = (loc.z() + 0.5) - tz;
            double clampedY = Math.max(loc.y(), Math.min(loc.y() + 1.8, ty));
            double dy = clampedY - ty;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq <= maxDistSq && distSq < bestDistSq) {
                bestDistSq = distSq;
                best = loc;
            }
        }
        return best;
    }
}
