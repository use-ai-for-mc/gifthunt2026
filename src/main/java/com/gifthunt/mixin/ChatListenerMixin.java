package com.gifthunt.mixin;

import com.gifthunt.GiftHuntTracker;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatListener.class)
public class ChatListenerMixin {

    @Inject(method = "handleSystemMessage", at = @At("HEAD"))
    private void gifthunt$onSystemMessage(Component message, boolean overlay, CallbackInfo ci) {
        if (!overlay && message != null) {
            GiftHuntTracker.onSystemChatMessage(message.getString());
        }
    }
}
