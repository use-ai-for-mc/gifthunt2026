package com.gifthunt;

import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

public class GiftHuntClient implements ClientModInitializer {

    private static final String MOD_ID = "gifthunt";
    private static final double RENDER_DISTANCE = 300.0;
    private static final double RENDER_DIST_SQ = RENDER_DISTANCE * RENDER_DISTANCE;

    public static final double GLOW_DIST_SQ = 3.0 * 3.0;

    private static final int GOLD = ARGB.color(255, 255, 215, 0);
    private static final int GIFT_RED = ARGB.color(255, 255, 75, 85);

    private static boolean enabled = true;

    private static final RenderPipeline BEAM_OPAQUE_PIPELINE =
        throughWallPipeline(RenderPipelines.BEACON_BEAM_OPAQUE, "beam_opaque");

    private static final RenderPipeline BEAM_TRANSLUCENT_PIPELINE =
        throughWallPipeline(RenderPipelines.BEACON_BEAM_TRANSLUCENT, "beam_translucent");

    private static final RenderType BEAM_OPAQUE_TYPE =
        RenderType.create(
            "gifthunt_beam_opaque",
            RenderSetup.builder(BEAM_OPAQUE_PIPELINE)
                .withTexture("Sampler0", BeaconRenderer.BEAM_LOCATION)
                .sortOnUpload()
                .createRenderSetup());

    private static final RenderType BEAM_TRANSLUCENT_TYPE =
        RenderType.create(
            "gifthunt_beam_translucent",
            RenderSetup.builder(BEAM_TRANSLUCENT_PIPELINE)
                .withTexture("Sampler0", BeaconRenderer.BEAM_LOCATION)
                .sortOnUpload()
                .createRenderSetup());

    private static RenderPipeline throughWallPipeline(RenderPipeline vanilla, String name) {
        RenderPipeline.Builder builder =
            RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/" + name))
                .withVertexShader(vanilla.getVertexShader())
                .withFragmentShader(vanilla.getFragmentShader())
                .withVertexBinding(0, vanilla.getVertexFormatBinding(0))
                .withPrimitiveTopology(vanilla.getPrimitiveTopology())
                .withCull(vanilla.isCull())
                .withPolygonMode(vanilla.getPolygonMode())
                .withColorTargetState(vanilla.getColorTargetState())
                .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false));
        vanilla.getBindGroupLayouts().forEach(builder::withBindGroupLayout);
        return builder.build();
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean toggleEnabled() {
        enabled = !enabled;
        return enabled;
    }

    @Override
    public void onInitializeClient() {
        GiftHuntProgress.load();
        LevelRenderEvents.COLLECT_SUBMITS.register(this::onLevelRender);

        ClientTickEvents.END_CLIENT_TICK.register(
            client -> {
                if (enabled
                    && client.player != null
                    && client.player.input.hasForwardImpulse()
                    && (client.player.getFoodData().getFoodLevel() > 6
                        || client.player.getAbilities().flying)
                    && !client.player.isUsingItem()) {
                    client.player.setSprinting(true);
                }
            });

        UseBlockCallback.EVENT.register(
            (player, world, hand, hitResult) -> {
                if (world.isClientSide()) {
                    BlockPos pos = hitResult.getBlockPos();
                    GiftHuntTracker.recordInteraction(
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                }
                return InteractionResult.PASS;
            });

        AttackBlockCallback.EVENT.register(
            (player, world, hand, pos, direction) -> {
                if (world.isClientSide()) {
                    GiftHuntTracker.recordInteraction(
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                }
                return InteractionResult.PASS;
            });

        ClientCommandRegistrationCallback.EVENT.register(
            (dispatcher, registryAccess) -> {
                dispatcher.register(
                    ClientCommands.literal("resetgifthunt")
                        .executes(
                            context -> {
                                GiftHuntProgress.reset();
                                sendMessage(
                                    Component.literal("Gift hunt progress reset!")
                                        .withStyle(ChatFormatting.GREEN));
                                return 1;
                            }));

                dispatcher.register(
                    ClientCommands.literal("togglegifthunt")
                        .executes(
                            context -> {
                                boolean nowEnabled = toggleEnabled();
                                sendMessage(
                                    Component.literal(
                                            "Gift Hunt "
                                                + (nowEnabled ? "enabled" : "disabled")
                                                + ".")
                                        .withStyle(
                                            nowEnabled
                                                ? ChatFormatting.GREEN
                                                : ChatFormatting.YELLOW));
                                return 1;
                            }));

                dispatcher.register(
                    ClientCommands.literal("markgifthunt")
                        .then(
                            ClientCommands.argument(
                                    "id",
                                    IntegerArgumentType.integer(
                                        1, GiftLocations.LOCATIONS.length))
                                .executes(
                                    context -> {
                                        int id = IntegerArgumentType.getInteger(context, "id");
                                        GiftLocation target = GiftLocations.LOCATIONS[id - 1];
                                        boolean newlyMarked =
                                            GiftHuntProgress.markFinished(target);
                                        int done = GiftHuntProgress.finishedCount();
                                        int total = GiftLocations.LOCATIONS.length;
                                        String suffix =
                                            newlyMarked
                                                ? " marked collected! ("
                                                : " was already collected. (";
                                        sendMessage(
                                            Component.literal(
                                                    "Present #"
                                                        + target.id()
                                                        + suffix
                                                        + done
                                                        + "/"
                                                        + total
                                                        + ")")
                                                .withStyle(ChatFormatting.AQUA));
                                        return 1;
                                    })));

                dispatcher.register(
                    ClientCommands.literal("checkgifthunt")
                        .executes(
                            context -> {
                                int done = GiftHuntProgress.finishedCount();
                                int total = GiftLocations.LOCATIONS.length;
                                sendMessage(
                                    Component.literal(
                                            "=== Gift Hunt Progress: " + done + "/" + total + " ===")
                                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));

                                LocalPlayer player = Minecraft.getInstance().player;
                                List<GiftLocation> remaining = new ArrayList<>();
                                for (GiftLocation loc : GiftLocations.LOCATIONS) {
                                    if (!GiftHuntProgress.isFinished(loc)) {
                                        remaining.add(loc);
                                    }
                                }

                                if (remaining.isEmpty()) {
                                    sendMessage(
                                        Component.literal("All presents collected!")
                                            .withStyle(ChatFormatting.GREEN));
                                    return 1;
                                }

                                if (player != null) {
                                    remaining.sort(
                                        Comparator.comparingDouble(
                                            loc -> distanceSq(player, loc)));
                                }

                                for (GiftLocation loc : remaining) {
                                    Component line =
                                        Component.literal("  #" + loc.id() + " ")
                                            .withStyle(ChatFormatting.GOLD)
                                            .append(
                                                Component.literal(
                                                        "["
                                                            + loc.x()
                                                            + ", "
                                                            + loc.y()
                                                            + ", "
                                                            + loc.z()
                                                            + "]")
                                                    .withStyle(ChatFormatting.WHITE));
                                    if (player != null) {
                                        double dist = Math.sqrt(distanceSq(player, loc));
                                        line =
                                            line.copy()
                                                .append(
                                                    Component.literal(
                                                            String.format(" [%.1fm]", dist))
                                                        .withStyle(ChatFormatting.GRAY));
                                    }
                                    sendMessage(line);
                                }
                                return 1;
                            }));
            });
    }

    private static void sendMessage(Component msg) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendSystemMessage(msg);
        }
    }

    private static double distanceSq(LocalPlayer player, GiftLocation loc) {
        double dx = loc.x() + 0.5 - player.getX();
        double dy = loc.y() - player.getY();
        double dz = loc.z() + 0.5 - player.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    private void onLevelRender(LevelRenderContext context) {
        if (!enabled) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        Vec3 camPos = context.levelState().cameraRenderState.pos;
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float animationTime = Math.floorMod(mc.level.getGameTime(), 40L) + partialTick;

        PoseStack poseStack = context.poseStack();
        SubmitNodeCollector collector = context.submitNodeCollector();
        GiftLocation nearest =
            mc.player != null ? GiftHuntTracker.findNearestUnfinished(mc.player) : null;

        for (GiftLocation loc : GiftLocations.LOCATIONS) {
            if (GiftHuntProgress.isFinished(loc)) {
                continue;
            }
            double dx = loc.x() + 0.5 - camPos.x;
            double dz = loc.z() + 0.5 - camPos.z;
            if (dx * dx + dz * dz > RENDER_DIST_SQ) {
                continue;
            }

            int color = (nearest != null && nearest.id() == loc.id()) ? GOLD : GIFT_RED;

            poseStack.pushPose();
            poseStack.translate(dx, -camPos.y, dz);

            submitBeam(poseStack, collector, animationTime, loc.y() + 3.0F, color, 0.2F, 0.25F);

            poseStack.popPose();
        }
    }

    // Reimplemented from BeaconRenderer.submitBeaconBeam, using our no-depth-test render types
    private static void submitBeam(
        PoseStack poseStack,
        SubmitNodeCollector collector,
        float animationTime,
        float beamStart,
        int color,
        float solidRadius,
        float glowRadius) {
        float beamEnd = 320.0F;
        float height = beamEnd - beamStart;

        float scroll = -animationTime;
        float texVOff = Mth.frac(scroll * 0.2F - Mth.floor(scroll * 0.1F));

        // Inner solid beam (rotates)
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(animationTime * 2.25F - 45.0F));
        float vv2 = -1.0F + texVOff;
        float vv1 = height * (0.5F / solidRadius) + vv2;
        collector.submitCustomGeometry(
            poseStack,
            BEAM_OPAQUE_TYPE,
            (pose, buffer) ->
                renderPart(
                    pose,
                    buffer,
                    color,
                    beamStart,
                    beamEnd,
                    0.0F,
                    solidRadius,
                    solidRadius,
                    0.0F,
                    -solidRadius,
                    0.0F,
                    0.0F,
                    -solidRadius,
                    0.0F,
                    1.0F,
                    vv1,
                    vv2));
        poseStack.popPose();

        // Outer translucent glow (static)
        float gvv2 = -1.0F + texVOff;
        float gvv1 = height + gvv2;
        collector.submitCustomGeometry(
            poseStack,
            BEAM_TRANSLUCENT_TYPE,
            (pose, buffer) ->
                renderPart(
                    pose,
                    buffer,
                    ARGB.color(32, color),
                    beamStart,
                    beamEnd,
                    -glowRadius,
                    -glowRadius,
                    glowRadius,
                    -glowRadius,
                    -glowRadius,
                    glowRadius,
                    glowRadius,
                    glowRadius,
                    0.0F,
                    1.0F,
                    gvv1,
                    gvv2));
    }

    private static void renderPart(
        PoseStack.Pose pose,
        VertexConsumer buffer,
        int color,
        float beamStart,
        float beamEnd,
        float wnx,
        float wnz,
        float enx,
        float enz,
        float wsx,
        float wsz,
        float esx,
        float esz,
        float uu1,
        float uu2,
        float vv1,
        float vv2) {
        renderQuad(pose, buffer, color, beamStart, beamEnd, wnx, wnz, enx, enz, uu1, uu2, vv1, vv2);
        renderQuad(pose, buffer, color, beamStart, beamEnd, esx, esz, wsx, wsz, uu1, uu2, vv1, vv2);
        renderQuad(pose, buffer, color, beamStart, beamEnd, enx, enz, esx, esz, uu1, uu2, vv1, vv2);
        renderQuad(pose, buffer, color, beamStart, beamEnd, wsx, wsz, wnx, wnz, uu1, uu2, vv1, vv2);
    }

    private static void renderQuad(
        PoseStack.Pose pose,
        VertexConsumer buffer,
        int color,
        float beamStart,
        float beamEnd,
        float x1,
        float z1,
        float x2,
        float z2,
        float uu1,
        float uu2,
        float vv1,
        float vv2) {
        buffer
            .addVertex(pose, x1, beamEnd, z1)
            .setColor(color)
            .setUv(uu2, vv1)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(pose, 0.0F, 1.0F, 0.0F);
        buffer
            .addVertex(pose, x1, beamStart, z1)
            .setColor(color)
            .setUv(uu2, vv2)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(pose, 0.0F, 1.0F, 0.0F);
        buffer
            .addVertex(pose, x2, beamStart, z2)
            .setColor(color)
            .setUv(uu1, vv2)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(pose, 0.0F, 1.0F, 0.0F);
        buffer
            .addVertex(pose, x2, beamEnd, z2)
            .setColor(color)
            .setUv(uu1, vv1)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
