package com.gifthunt;

import static com.gifthunt.GiftLocation.pink;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;

public class GiftHuntClient implements ClientModInitializer {

    public static final String MOD_ID = "gifthunt";

    public static final double GLOW_DIST_SQ = 3.0 * 3.0;

    // Land display order for /checkgifthunt
    public static final String[] LANDS = {
        "Gift Hunt",
    };

    public static final GiftLocation[] LOCATIONS = {
        pink(-962, 65, -248, "Gift Hunt", "", ""),
        pink(-957, 66, -211, "Gift Hunt", "", ""),
        pink(-1007, 64, -241, "Gift Hunt", "", ""),
        pink(-1012, 64, -241, "Gift Hunt", "", ""),
        pink(-1002, 67, -205, "Gift Hunt", "", ""),
        pink(-1001, 65, -190, "Gift Hunt", "", ""),
        pink(-999, 65, -278, "Gift Hunt", "", ""),
        pink(-1020, 62, -204, "Gift Hunt", "", ""),
        pink(-989, 64, -180, "Gift Hunt", "", ""),
        pink(-1028, 61, -257, "Gift Hunt", "", ""),
        pink(-969, 67, -171, "Gift Hunt", "", ""),
        pink(-995, 70, -290, "Gift Hunt", "", ""),
        pink(-1014, 64, -280, "Gift Hunt", "", ""),
        pink(-942, 67, -294, "Gift Hunt", "", ""),
        pink(-1025, 65, -182, "Gift Hunt", "", ""),
        pink(-1042, 63, -208, "Gift Hunt", "", ""),
        pink(-964, 67, -308, "Gift Hunt", "", ""),
        pink(-1059, 61, -249, "Gift Hunt", "", ""),
        pink(-1036, 55, -164, "Gift Hunt", "", ""),
        pink(-973, 78, -331, "Gift Hunt", "", ""),
        pink(-1081, 65, -211, "Gift Hunt", "", ""),
        pink(-1032, 77, -289, "Gift Hunt", "", ""),
        pink(-953, 65, -267, "Gift Hunt", "", ""),
        pink(-985, 64, -243, "Gift Hunt", "", ""),
        pink(-931, 68, -233, "Gift Hunt", "", ""),
        pink(-994, 75, -157, "Gift Hunt", "", ""),
        pink(-1034, 76, -265, "Gift Hunt", "", ""),
        pink(-932, 67, -215, "Gift Hunt", "", ""),
        pink(-898, 73, -147, "Gift Hunt", "", ""),
        pink(-1021, 67, -211, "Gift Hunt", "", ""),
    };

    @Override
    public void onInitializeClient() {
        GiftHuntProgress.load();
        GiftBeamRenderer.register();
        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath(MOD_ID, "gift_edge_glow"),
            GiftEdgeGlowRenderer::render);

        // Gift presents are player-head blocks on ImagineFun; remember the clicked block
        // and let the server chat message confirm the collection.
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClientSide()) {
                BlockPos pos = hitResult.getBlockPos();
                GiftHuntTracker.recordInteraction(
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            }
            return InteractionResult.PASS;
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClientSide()) {
                GiftHuntTracker.recordInteraction(
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            }
            return InteractionResult.PASS;
        });

        // Auto-sprint: force sprint when moving forward
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null && client.player.input.hasForwardImpulse()
                    && (client.player.getFoodData().getFoodLevel() > 6 || client.player.getAbilities().flying)
                    && !client.player.isUsingItem()) {
                client.player.setSprinting(true);
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommands.literal("resetgifthunt").executes(context -> {
                GiftHuntProgress.reset();
                sendFeedback(
                    Component.literal("Gift hunt progress reset!").withStyle(ChatFormatting.GREEN)
                );
                return 1;
            }));
            dispatcher.register(ClientCommands.literal("checkgifthunt").executes(context -> {
                int done = GiftHuntProgress.finishedCount();
                int total = LOCATIONS.length;
                sendFeedback(
                    Component.literal("=== Gift Hunt Progress: " + done + "/" + total + " ===")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                );

                for (String land : LANDS) {
                    java.util.List<GiftLocation> remaining = new java.util.ArrayList<>();
                    int landTotal = 0;
                    for (GiftLocation loc : LOCATIONS) {
                        if (loc.land().equals(land)) {
                            landTotal++;
                            if (!GiftHuntProgress.isFinished(loc)) remaining.add(loc);
                        }
                    }
                    if (remaining.isEmpty()) {
                        sendFeedback(
                            Component.literal(land + " (" + landTotal + "/" + landTotal + ")")
                                .withStyle(ChatFormatting.GREEN, ChatFormatting.STRIKETHROUGH)
                        );
                    } else {
                        int landDone = landTotal - remaining.size();
                        sendFeedback(
                            Component.literal(land + " (" + landDone + "/" + landTotal + ")")
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        );
                        for (GiftLocation loc : remaining) {
                            MutableComponent gift = Component.literal(loc.gold() ? "  ⭐ " : "  • ")
                                .withStyle(loc.gold() ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE)
                                .append(Component.literal("[" + loc.x() + ", " + loc.y() + ", " + loc.z() + "] ")
                                    .withStyle(ChatFormatting.GRAY));
                            if (!loc.warp().isEmpty()) {
                                gift.append(Component.literal("/w " + loc.warp() + " ")
                                    .withStyle(ChatFormatting.YELLOW));
                            }
                            if (!loc.hint().isEmpty()) {
                                gift.append(Component.literal(loc.hint())
                                    .withStyle(ChatFormatting.WHITE));
                            }
                            sendFeedback(gift);
                        }
                    }
                }
                return 1;
            }));
        });
    }

    private static void sendFeedback(Component message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendSystemMessage(message);
        }
    }
}
