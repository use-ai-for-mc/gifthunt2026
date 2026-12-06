package com.gifthunt.mixin;

import com.gifthunt.GiftHuntTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

@Mixin(BossHealthOverlay.class)
public class BossHealthOverlayMixin {

    @Shadow
    private Map<UUID, LerpingBossEvent> events;

    @Unique
    private static final UUID GIFTHUNT_UUID = UUID.nameUUIDFromBytes("gifthunt_tracker".getBytes());

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void gifthunt$injectBossBar(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Component display = GiftHuntTracker.getDisplay();
        if (display == null) {
            this.events.remove(GIFTHUNT_UUID);
            return;
        }

        LerpingBossEvent event = this.events.get(GIFTHUNT_UUID);
        if (event == null) {
            event = new LerpingBossEvent(
                GIFTHUNT_UUID, display, GiftHuntTracker.getProgress(),
                BossEvent.BossBarColor.PINK,
                BossEvent.BossBarOverlay.PROGRESS,
                false, false, false
            );
            this.events.put(GIFTHUNT_UUID, event);
        } else {
            event.setName(display);
            event.setProgress(GiftHuntTracker.getProgress());
        }
    }
}
