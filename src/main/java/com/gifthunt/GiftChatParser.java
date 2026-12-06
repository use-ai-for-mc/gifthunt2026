package com.gifthunt;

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

        Matcher found = FOUND_PATTERN.matcher(message);
        if (found.find()) {
            int done = -1;
            int total = -1;
            if (found.group(1) != null && found.group(2) != null) {
                try {
                    done = Integer.parseInt(found.group(1));
                    total = Integer.parseInt(found.group(2));
                } catch (NumberFormatException ignored) {
                    done = -1;
                    total = -1;
                }
            }
            return new ChatMatch(true, false, done, total);
        }

        return new ChatMatch(false, false, -1, -1);
    }

}
