package com.gifthunt.mixin;

import com.gifthunt.GiftHuntTracker;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class SystemChatMixin {

    @Inject(method = "handleSystemChat", at = @At("HEAD"))
    private void gifthunt$onSystemChat(ClientboundSystemChatPacket packet, CallbackInfo ci) {
        if (!packet.overlay()) {
            GiftHuntTracker.onSystemChatMessage(packet.content().getString());
        }
    }
}
