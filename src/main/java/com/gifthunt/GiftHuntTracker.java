package com.gifthunt;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class GiftHuntTracker {

    private static final String[] ARROWS = {"⬆", "↗", "➡", "↘", "⬇", "↙", "⬅", "↖"};

    private static final double EDGE_GLOW_MAX_DISTANCE = 300.0;
    private static final double CLICK_MATCH_DIST_SQ = 3.5 * 3.5;
    private static final double CROSSHAIR_MATCH_DIST_SQ = 2.0 * 2.0;
    private static final double AMBIGUITY_MARGIN_BLOCKS = 1.5;
    private static final long PENDING_TIMEOUT_MS = 5000L;

    private static GiftLocation pendingLocation;
    private static long pendingTimestampMs;

    public static void recordInteraction(double tx, double ty, double tz) {
        Candidate candidate = findCandidate(allLocations(), tx, ty, tz, CLICK_MATCH_DIST_SQ);
        // Two presents can sit a few blocks apart; an ambiguous click must not be attributed.
        pendingLocation = candidate != null && !candidate.ambiguous() ? candidate.location() : null;
        pendingTimestampMs = System.currentTimeMillis();
    }

    public static void onSystemChatMessage(String text) {
        GiftChatParser.ChatMatch match = GiftChatParser.parse(text);
        if (!match.matched()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        int total = GiftHuntClient.LOCATIONS.length;

        if (!match.alreadyCollected()
            && match.serverTotal() == total
            && match.serverDone() == match.serverTotal()) {
            int added = GiftHuntProgress.markAllFinished();
            pendingLocation = null;
            if (added > 0 && mc.player != null) {
                mc.player.sendSystemMessage(
                    Component.literal("Gift Hunt: All " + total + " gifts marked collected!")
                        .withStyle(ChatFormatting.GREEN));
            }
            return;
        }

        GiftLocation target = takePending();
        if (target == null) {
            target = targetFromCrosshair(mc);
        }

        if (target == null) {
            if (!match.alreadyCollected()) {
                sendUncertainHint(mc);
            }
            return;
        }
        if (GiftHuntProgress.isFinished(target)) {
            return;
        }

        if (GiftHuntProgress.markFinished(target)) {
            int done = GiftHuntProgress.finishedCount();
            if (mc.player != null) {
                mc.player.sendSystemMessage(
                    Component.literal(
                            "Gift Hunt: Present ["
                                + target.x()
                                + ", "
                                + target.y()
                                + ", "
                                + target.z()
                                + "] marked! ("
                                + done
                                + "/"
                                + total
                                + ")")
                        .withStyle(ChatFormatting.AQUA));
            }
        }
    }

    private static void sendUncertainHint(Minecraft mc) {
        if (mc.player != null) {
            mc.player.sendSystemMessage(
                Component.literal(
                        "Gift Hunt: present not marked — click the present itself so it can be identified.")
                    .withStyle(ChatFormatting.YELLOW));
        }
    }

    private static GiftLocation targetFromCrosshair(Minecraft mc) {
        if (!(mc.hitResult instanceof BlockHitResult hit)) {
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        Candidate candidate =
            findCandidate(
                allLocations(),
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                CROSSHAIR_MATCH_DIST_SQ);
        return candidate != null && !candidate.ambiguous() ? candidate.location() : null;
    }

    private record Candidate(GiftLocation location, boolean ambiguous) {}

    private static Candidate findCandidate(
        List<GiftLocation> candidates, double tx, double ty, double tz, double maxDistSq) {
        GiftLocation best = null;
        double bestDistSq = Double.MAX_VALUE;
        double secondDistSq = Double.MAX_VALUE;
        for (GiftLocation loc : candidates) {
            double distSq = distanceSqTo(loc, tx, ty, tz);
            if (distSq > maxDistSq) {
                continue;
            }
            if (distSq < bestDistSq) {
                secondDistSq = bestDistSq;
                bestDistSq = distSq;
                best = loc;
            } else if (distSq < secondDistSq) {
                secondDistSq = distSq;
            }
        }
        if (best == null) {
            return null;
        }
        boolean ambiguous =
            secondDistSq != Double.MAX_VALUE
                && Math.sqrt(secondDistSq) - Math.sqrt(bestDistSq) < AMBIGUITY_MARGIN_BLOCKS;
        return new Candidate(best, ambiguous);
    }

    private static double distanceSqTo(GiftLocation loc, double tx, double ty, double tz) {
        double dx = (loc.x() + 0.5) - tx;
        double dz = (loc.z() + 0.5) - tz;
        double clampedY = Math.max(loc.y(), Math.min(loc.y() + 1.8, ty));
        double dy = clampedY - ty;
        return dx * dx + dy * dy + dz * dz;
    }

    private static GiftLocation takePending() {
        GiftLocation loc = pendingLocation;
        pendingLocation = null;
        if (loc == null) {
            return null;
        }
        return System.currentTimeMillis() - pendingTimestampMs <= PENDING_TIMEOUT_MS ? loc : null;
    }

    /** The single gift the player is being guided to: the nearest unfinished one. */
    public static GiftLocation currentTarget() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return null;
        }

        double bestDistSq = Double.MAX_VALUE;
        GiftLocation best = null;
        for (GiftLocation loc : GiftHuntClient.LOCATIONS) {
            if (GiftHuntProgress.isFinished(loc)) continue;
            double dx = loc.x() + 0.5 - player.getX();
            double dy = loc.y() - player.getY();
            double dz = loc.z() + 0.5 - player.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = loc;
            }
        }
        return best;
    }

    /** One stable through-wall beam origin; the next one only appears after a collection. */
    public static List<Vec3> beamOrigins() {
        GiftLocation target = currentTarget();
        if (target == null) {
            return List.of();
        }
        return List.of(new Vec3(target.x() + 0.5, target.y() + 3.0, target.z() + 0.5));
    }

    /** Recomputes the direction to the current beam from the rendered camera on every HUD frame. */
    public static double currentGlowAngle() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) {
            return Double.NaN;
        }
        List<Vec3> origins = beamOrigins();
        if (origins.isEmpty()) {
            return Double.NaN;
        }
        Vec3 origin = origins.get(0);
        double dx = origin.x - client.player.getX();
        double dz = origin.z - client.player.getZ();
        if (dx * dx + dz * dz > EDGE_GLOW_MAX_DISTANCE * EDGE_GLOW_MAX_DISTANCE) {
            return Double.NaN;
        }
        var camera = client.gameRenderer.mainCamera();
        if (!camera.isInitialized()) {
            return Double.NaN;
        }
        return GiftGlowDirection.angleToNearestBeam(origins, camera.position(), camera.yRot());
    }

    public static Component getDisplay() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return null;

        int done = GiftHuntProgress.finishedCount();
        int total = GiftHuntClient.LOCATIONS.length;
        GiftLocation loc = currentTarget();

        if (loc == null) {
            // All presents collected: stop occupying the boss bar entirely.
            return null;
        }

        double dx = loc.x() + 0.5 - player.getX();
        double dy = loc.y() - player.getY();
        double dz = loc.z() + 0.5 - player.getZ();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        String arrow = getDirection(player, loc);

        MutableComponent msg =
            Component.literal("Nearest Gift (" + done + "/" + total + ") ")
                .withStyle(
                    Style.EMPTY
                        .withBold(true)
                        .withColor(loc.gold() ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE))
                .append(
                    Component.literal(String.format("[%.1fm] %s ", distance, arrow))
                        .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.GRAY)))
                .append(
                    Component.literal("[" + loc.x() + ", " + loc.y() + ", " + loc.z() + "]")
                        .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.WHITE)));

        if (!loc.warp().isEmpty()) {
            msg.append(
                Component.literal(" /w " + loc.warp())
                    .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.YELLOW)));
        }
        if (!loc.hint().isEmpty()) {
            msg.append(
                Component.literal(" — " + loc.hint())
                    .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.WHITE)));
        }
        return msg;
    }

    public static float getProgress() {
        int total = GiftHuntClient.LOCATIONS.length;
        if (total == 0) {
            return 1.0f;
        }
        return (float) GiftHuntProgress.finishedCount() / total;
    }

    private static List<GiftLocation> allLocations() {
        return List.of(GiftHuntClient.LOCATIONS);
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
