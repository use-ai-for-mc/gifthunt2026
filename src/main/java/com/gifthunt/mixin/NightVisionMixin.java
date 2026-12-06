package com.gifthunt.mixin;

import com.gifthunt.GiftHuntClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class NightVisionMixin {

    @Inject(
        method = "hasEffect(Lnet/minecraft/core/Holder;)Z",
        at = @At("RETURN"),
        cancellable = true)
    private void gifthunt$fakeHasNightVision(
        Holder<MobEffect> effect, CallbackInfoReturnable<Boolean> cir) {
        if (GiftHuntClient.isEnabled()
            && !cir.getReturnValue()
            && effect.equals(MobEffects.NIGHT_VISION)
            && (Object) this instanceof LocalPlayer) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
        method =
            "getEffect(Lnet/minecraft/core/Holder;)Lnet/minecraft/world/effect/MobEffectInstance;",
        at = @At("RETURN"),
        cancellable = true)
    private void gifthunt$fakeGetNightVision(
        Holder<MobEffect> effect, CallbackInfoReturnable<MobEffectInstance> cir) {
        if (GiftHuntClient.isEnabled()
            && cir.getReturnValue() == null
            && effect.equals(MobEffects.NIGHT_VISION)
            && (Object) this instanceof LocalPlayer) {
            cir.setReturnValue(new MobEffectInstance(MobEffects.NIGHT_VISION, -1));
        }
    }
}
