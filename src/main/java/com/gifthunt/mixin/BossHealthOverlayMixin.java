package com.gifthunt.mixin;

import com.gifthunt.GiftHuntTracker;
import java.util.Map;
import java.util.UUID;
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

@Mixin(BossHealthOverlay.class)
public class BossHealthOverlayMixin {

    @Shadow private Map<UUID, LerpingBossEvent> events;

    @Unique private LerpingBossEvent gifthuntBossEvent;

    @Unique
    private static final UUID GIFTHUNT_UUID = UUID.nameUUIDFromBytes("gifthunt_tracker".getBytes());

    @Inject(method = "<init>", at = @At("RETURN"))
    private void gifthunt$init(CallbackInfo ci) {
        this.gifthuntBossEvent =
            new LerpingBossEvent(
                GIFTHUNT_UUID,
                Component.empty(),
                1.0f,
                BossEvent.BossBarColor.GREEN,
                BossEvent.BossBarOverlay.PROGRESS,
                false,
                false,
                false);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void gifthunt$injectBossBar(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Component display = GiftHuntTracker.getDisplay();
        if (display == null) {
            this.events.remove(GIFTHUNT_UUID);
            return;
        }

        this.gifthuntBossEvent.setName(display);
        this.gifthuntBossEvent.setProgress(GiftHuntTracker.getProgress());
        this.events.put(GIFTHUNT_UUID, this.gifthuntBossEvent);
    }
}
