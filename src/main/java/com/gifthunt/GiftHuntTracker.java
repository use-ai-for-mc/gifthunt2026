package com.gifthunt;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public class GiftHuntTracker {

    private static final String[] ARROWS = {"⬆", "↗", "➡", "↘", "⬇", "↙", "⬅", "↖"};

    public static Component getDisplay() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return null;

        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();

        double bestDistSq = Double.MAX_VALUE;
        int bestIdx = -1;

        for (int i = 0; i < GiftHuntClient.LOCATIONS.length; i++) {
            GiftLocation loc = GiftHuntClient.LOCATIONS[i];
            if (GiftHuntProgress.isFinished(loc)) continue;
            double dx = loc.x() + 0.5 - px;
            double dy = loc.y() - py;
            double dz = loc.z() + 0.5 - pz;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                bestIdx = i;
            }
        }

        int done = GiftHuntProgress.finishedCount();
        int total = GiftHuntClient.LOCATIONS.length;

        if (bestIdx < 0) {
            return Component.literal("All " + total + " gifts found!")
                .withStyle(Style.EMPTY.withBold(true).withColor(ChatFormatting.GREEN));
        }

        GiftLocation loc = GiftHuntClient.LOCATIONS[bestIdx];
        double distance = Math.sqrt(bestDistSq);
        String arrow = getDirection(player, loc);

        MutableComponent msg = Component.literal("Nearest Gift (" + done + "/" + total + ") ")
            .withStyle(Style.EMPTY.withBold(true).withColor(loc.gold() ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE))
            .append(Component.literal(String.format("[%.1fm] %s ", distance, arrow))
                .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.GRAY)))
            .append(Component.literal("[" + loc.x() + ", " + loc.y() + ", " + loc.z() + "]")
                .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.WHITE)));

        if (!loc.warp().isEmpty()) {
            msg.append(Component.literal(" /w " + loc.warp())
                .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.YELLOW)));
        }
        if (!loc.hint().isEmpty()) {
            msg.append(Component.literal(" — " + loc.hint())
                .withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.WHITE)));
        }
        return msg;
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
