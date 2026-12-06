package com.gifthunt.mixin;

import com.gifthunt.GiftHuntClient;
import com.gifthunt.GiftHuntProgress;
import com.gifthunt.GiftLocation;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class InteractionMixin {

    @Inject(method = "attack", at = @At("HEAD"))
    private void gifthunt$onAttack(Player player, Entity entity, CallbackInfo ci) {
        gifthunt$checkEntityNearGift(entity);
    }

    @Inject(method = "interact", at = @At("HEAD"))
    private void gifthunt$onInteract(Player player, Entity entity, EntityHitResult hitResult, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        gifthunt$checkEntityNearGift(entity);
    }

    @Unique
    private static void gifthunt$checkEntityNearGift(Entity entity) {
        double ex = entity.getX();
        double ey = entity.getY();
        double ez = entity.getZ();

        for (GiftLocation loc : GiftHuntClient.LOCATIONS) {
            if (GiftHuntProgress.isFinished(loc)) continue;

            double dx = loc.x() + 0.5 - ex;
            double dy = loc.y() - ey;
            double dz = loc.z() + 0.5 - ez;
            if (dx * dx + dy * dy + dz * dz <= GiftHuntClient.GLOW_DIST_SQ) {
                if (GiftHuntProgress.markFinished(loc)) {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null) {
                        int done = GiftHuntProgress.finishedCount();
                        int total = GiftHuntClient.LOCATIONS.length;
                        mc.player.sendSystemMessage(
                            Component.literal("Gift found! (" + done + "/" + total + ")")
                                .withStyle(loc.gold() ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE)
                        );
                    }
                }
                return;
            }
        }
    }
}
