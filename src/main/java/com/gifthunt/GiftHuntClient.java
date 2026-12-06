package com.gifthunt;

import static com.gifthunt.GiftLocation.pink;

import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class GiftHuntClient implements ClientModInitializer {

    private static final String MOD_ID = "gifthunt";
    private static final double RENDER_DISTANCE = 300.0;
    private static final double RENDER_DIST_SQ = RENDER_DISTANCE * RENDER_DISTANCE;

    public static final double GLOW_DIST_SQ = 3.0 * 3.0;

    private static final int PINK = ARGB.color(255, 255, 105, 180);
    private static final int GOLD = ARGB.color(255, 255, 215, 0);

    // Beacon beam pipelines with ALWAYS_PASS depth test so beams show through blocks
    private static final RenderPipeline BEAM_OPAQUE_PIPELINE =
        throughWallPipeline(RenderPipelines.BEACON_BEAM_OPAQUE, "beam_opaque");

    private static final RenderPipeline BEAM_TRANSLUCENT_PIPELINE =
        throughWallPipeline(RenderPipelines.BEACON_BEAM_TRANSLUCENT, "beam_translucent");

    private static final RenderType BEAM_OPAQUE_TYPE = RenderType.create(
        "gifthunt_beam_opaque",
        RenderSetup.builder(BEAM_OPAQUE_PIPELINE)
            .withTexture("Sampler0", BeaconRenderer.BEAM_LOCATION)
            .sortOnUpload()
            .createRenderSetup()
    );

    private static final RenderType BEAM_TRANSLUCENT_TYPE = RenderType.create(
        "gifthunt_beam_translucent",
        RenderSetup.builder(BEAM_TRANSLUCENT_PIPELINE)
            .withTexture("Sampler0", BeaconRenderer.BEAM_LOCATION)
            .sortOnUpload()
            .createRenderSetup()
    );

    private static RenderPipeline throughWallPipeline(RenderPipeline vanilla, String name) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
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
        LevelRenderEvents.COLLECT_SUBMITS.register(this::onWorldRender);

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
                            MutableComponent gift = Component.literal(loc.gold() ? "  \u2b50 " : "  \u2022 ")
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

    private void onWorldRender(LevelRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camPos = context.levelState().cameraRenderState.pos;
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float animationTime = Math.floorMod(mc.level.getGameTime(), 40L) + partialTick;

        PoseStack poseStack = context.poseStack();
        SubmitNodeCollector collector = context.submitNodeCollector();

        for (GiftLocation loc : LOCATIONS) {
            if (GiftHuntProgress.isFinished(loc)) continue;
            double dx = loc.x() + 0.5 - camPos.x;
            double dz = loc.z() + 0.5 - camPos.z;
            if (dx * dx + dz * dz > RENDER_DIST_SQ) continue;

            int color = loc.gold() ? GOLD : PINK;

            poseStack.pushPose();
            poseStack.translate(
                loc.x() - camPos.x,
                -camPos.y,
                loc.z() - camPos.z
            );

            submitBeam(poseStack, collector, animationTime, loc.y() + 3, color, 0.2F, 0.25F);

            poseStack.popPose();
        }
    }

    // Reimplemented from BeaconRenderer.submitBeaconBeam, using our no-depth-test render types
    private static void submitBeam(
        PoseStack poseStack, SubmitNodeCollector collector,
        float animationTime, int beamStart, int color,
        float solidRadius, float glowRadius
    ) {
        int beamEnd = 320;
        int height = beamEnd - beamStart;
        poseStack.pushPose();
        poseStack.translate(0.5, 0.0, 0.5);

        float scroll = -animationTime;
        float texVOff = Mth.frac(scroll * 0.2F - Mth.floor(scroll * 0.1F));

        // Inner solid beam (rotates)
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(animationTime * 2.25F - 45.0F));
        float vv2 = -1.0F + texVOff;
        float vv1 = height * (0.5F / solidRadius) + vv2;
        collector.submitCustomGeometry(poseStack, BEAM_OPAQUE_TYPE, (pose, buffer) ->
            renderPart(pose, buffer, color, beamStart, beamEnd,
                0.0F, solidRadius, solidRadius, 0.0F,
                -solidRadius, 0.0F, 0.0F, -solidRadius,
                0.0F, 1.0F, vv1, vv2)
        );
        poseStack.popPose();

        // Outer translucent glow (static)
        float gvv2 = -1.0F + texVOff;
        float gvv1 = height + gvv2;
        collector.submitCustomGeometry(poseStack, BEAM_TRANSLUCENT_TYPE, (pose, buffer) ->
            renderPart(pose, buffer, ARGB.color(32, color), beamStart, beamEnd,
                -glowRadius, -glowRadius, glowRadius, -glowRadius,
                -glowRadius, glowRadius, glowRadius, glowRadius,
                0.0F, 1.0F, gvv1, gvv2)
        );

        poseStack.popPose();
    }

    private static void renderPart(
        PoseStack.Pose pose, VertexConsumer buffer, int color,
        int beamStart, int beamEnd,
        float wnx, float wnz, float enx, float enz,
        float wsx, float wsz, float esx, float esz,
        float uu1, float uu2, float vv1, float vv2
    ) {
        renderQuad(pose, buffer, color, beamStart, beamEnd, wnx, wnz, enx, enz, uu1, uu2, vv1, vv2);
        renderQuad(pose, buffer, color, beamStart, beamEnd, esx, esz, wsx, wsz, uu1, uu2, vv1, vv2);
        renderQuad(pose, buffer, color, beamStart, beamEnd, enx, enz, esx, esz, uu1, uu2, vv1, vv2);
        renderQuad(pose, buffer, color, beamStart, beamEnd, wsx, wsz, wnx, wnz, uu1, uu2, vv1, vv2);
    }

    private static void renderQuad(
        PoseStack.Pose pose, VertexConsumer buffer, int color,
        int beamStart, int beamEnd,
        float x1, float z1, float x2, float z2,
        float uu1, float uu2, float vv1, float vv2
    ) {
        buffer.addVertex(pose, x1, beamEnd, z1).setColor(color).setUv(uu2, vv1)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, 0.0F, 1.0F, 0.0F);
        buffer.addVertex(pose, x1, beamStart, z1).setColor(color).setUv(uu2, vv2)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, 0.0F, 1.0F, 0.0F);
        buffer.addVertex(pose, x2, beamStart, z2).setColor(color).setUv(uu1, vv2)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, 0.0F, 1.0F, 0.0F);
        buffer.addVertex(pose, x2, beamEnd, z2).setColor(color).setUv(uu1, vv1)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
