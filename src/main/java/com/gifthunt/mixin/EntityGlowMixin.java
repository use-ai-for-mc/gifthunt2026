package com.gifthunt.mixin;

import com.gifthunt.GiftHuntClient;
import com.gifthunt.GiftHuntProgress;
import com.gifthunt.GiftLocation;
import com.gifthunt.GiftLocations;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityGlowMixin {

    @Inject(method = "isCurrentlyGlowing", at = @At("RETURN"), cancellable = true)
    private void gifthunt$addGlow(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || !GiftHuntClient.isEnabled()) {
            return;
        }

        Entity self = (Entity) (Object) this;
        if (self instanceof LocalPlayer || self.level() == null || !self.level().isClientSide()) {
            return;
        }

        double ex = self.getX();
        double ey = self.getY();
        double ez = self.getZ();

        for (GiftLocation loc : GiftLocations.LOCATIONS) {
            if (GiftHuntProgress.isFinished(loc)) {
                continue;
            }
            double dx = loc.x() + 0.5 - ex;
            double dy = loc.y() - ey;
            double dz = loc.z() + 0.5 - ez;
            if (dx * dx + dy * dy + dz * dz <= GiftHuntClient.GLOW_DIST_SQ) {
                cir.setReturnValue(true);
                return;
            }
        }
    }
}
