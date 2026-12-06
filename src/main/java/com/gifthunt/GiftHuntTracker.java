package com.gifthunt;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public final class GiftHuntTracker {

    private static final String[] ARROWS = {"⬆", "↗", "➡", "↘", "⬇", "↙", "⬅", "↖"};
    private static final double CLICK_MATCH_DIST_SQ = 3.5 * 3.5;
    private static final long PENDING_TIMEOUT_MS = 5000L;
    private static final double PLAYER_FALLBACK_DIST_SQ = 8.0 * 8.0;

    private static GiftLocation pendingLocation;
    private static long pendingTimestampMs;

    private GiftHuntTracker() {}

    public static void recordInteraction(double tx, double ty, double tz) {
        if (!GiftHuntClient.isEnabled()) {
            return;
        }
        GiftLocation candidate =
            GiftChatParser.findClosestCandidate(unfinishedLocations(), tx, ty, tz, CLICK_MATCH_DIST_SQ);
        if (candidate != null) {
            pendingLocation = candidate;
            pendingTimestampMs = System.currentTimeMillis();
        }
    }

    public static void onSystemChatMessage(String text) {
        GiftChatParser.ChatMatch match = GiftChatParser.parse(text);
        if (!match.matched()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        int total = GiftLocations.LOCATIONS.length;

        if (!match.alreadyCollected()
            && match.serverTotal() == total
            && match.serverDone() == match.serverTotal()) {
            int added = GiftHuntProgress.markAllFinished();
            pendingLocation = null;
            if (added > 0 && mc.player != null) {
                mc.player.sendSystemMessage(
                    Component.literal("Gift Hunt: All " + total + " presents marked collected!")
                        .withStyle(ChatFormatting.GREEN));
            }
            return;
        }

        GiftLocation target = null;
        if (pendingLocation != null
            && !GiftHuntProgress.isFinished(pendingLocation)
            && (System.currentTimeMillis() - pendingTimestampMs) <= PENDING_TIMEOUT_MS) {
            target = pendingLocation;
            pendingLocation = null;
        } else if (mc.player != null) {
            target =
                GiftChatParser.findClosestCandidate(
                    unfinishedLocations(),
                    mc.player.getX(),
                    mc.player.getY(),
                    mc.player.getZ(),
                    PLAYER_FALLBACK_DIST_SQ);
        }

        if (target != null && GiftHuntProgress.markFinished(target)) {
            int done = GiftHuntProgress.finishedCount();
            if (mc.player != null) {
                mc.player.sendSystemMessage(
                    Component.literal(
                            "Gift Hunt: Present #" + target.id() + " marked! (" + done + "/" + total + ")")
                        .withStyle(ChatFormatting.AQUA));
            }
        }
    }

    public static GiftLocation findNearestUnfinished(LocalPlayer player) {
        if (player == null) {
            return null;
        }
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();

        double bestDistSq = Double.MAX_VALUE;
        GiftLocation best = null;
        for (GiftLocation loc : GiftLocations.LOCATIONS) {
            if (GiftHuntProgress.isFinished(loc)) {
                continue;
            }
            double dx = loc.x() + 0.5 - px;
            double dy = loc.y() - py;
            double dz = loc.z() + 0.5 - pz;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = loc;
            }
        }
        return best;
    }

    public static Component getDisplay() {
        if (!GiftHuntClient.isEnabled()) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return null;
        }

        int done = GiftHuntProgress.finishedCount();
        int total = GiftLocations.LOCATIONS.length;
        GiftLocation nearest = findNearestUnfinished(player);

        if (nearest == null) {
            return Component.literal("All " + total + " presents found!")
                .withStyle(Style.EMPTY.withBold(true).withColor(ChatFormatting.GREEN));
        }

        double dx = nearest.x() + 0.5 - player.getX();
        double dy = nearest.y() - player.getY();
        double dz = nearest.z() + 0.5 - player.getZ();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        String arrow = getDirection(player, nearest);

        return Component.literal("Nearest Present (" + done + "/" + total + ") ")
            .withStyle(Style.EMPTY.withBold(true).withColor(ChatFormatting.GREEN))
            .append(
                Component.literal(String.format("[%.1fm] %s ", distance, arrow))
                    .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.GRAY)))
            .append(
                Component.literal("#" + nearest.id() + " ")
                    .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.GOLD)))
            .append(
                Component.literal("[" + nearest.x() + ", " + nearest.y() + ", " + nearest.z() + "]")
                    .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.WHITE)));
    }

    public static float getProgress() {
        int total = GiftLocations.LOCATIONS.length;
        if (total == 0) {
            return 1.0f;
        }
        return (float) GiftHuntProgress.finishedCount() / total;
    }

    private static List<GiftLocation> unfinishedLocations() {
        List<GiftLocation> list = new ArrayList<>();
        for (GiftLocation loc : GiftLocations.LOCATIONS) {
            if (!GiftHuntProgress.isFinished(loc)) {
                list.add(loc);
            }
        }
        return list;
    }

    private static String getDirection(LocalPlayer player, GiftLocation loc) {
        double dx = loc.x() + 0.5 - player.getX();
        double dz = loc.z() + 0.5 - player.getZ();

        double absoluteAngle = Math.atan2(-dx, dz);
        double playerYaw = Math.toRadians(player.getYRot());
        double relative = absoluteAngle - playerYaw + Math.PI;

        while (relative < -Math.PI) relative += 2 * Math.PI;
        while (relative > Math.PI) relative -= 2 * Math.PI;

        double step = 2 * Math.PI / 8;
        int index = (int) Math.round((relative + Math.PI) / step) % 8;
        return ARROWS[index];
    }
}
