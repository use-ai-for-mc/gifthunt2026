package com.gifthunt.mixin;

import com.gifthunt.GiftHuntTracker;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class InteractionMixin {

    @Inject(method = "attack", at = @At("HEAD"))
    private void gifthunt$onAttack(Player player, Entity entity, CallbackInfo ci) {
        if (entity != null) {
            GiftHuntTracker.recordInteraction(
                entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ());
        }
    }

    @Inject(method = "interact", at = @At("HEAD"))
    private void gifthunt$onInteract(
        Player player,
        Entity entity,
        EntityHitResult hitResult,
        InteractionHand hand,
        CallbackInfoReturnable<InteractionResult> cir) {
        if (entity != null) {
            GiftHuntTracker.recordInteraction(
                entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ());
        }
    }
}
