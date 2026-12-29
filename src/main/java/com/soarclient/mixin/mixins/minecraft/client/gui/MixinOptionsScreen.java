package com.soarclient.mixin.mixins.minecraft.client.gui;

import com.soarclient.gui.settings.MinecraftSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OptionsScreen.class)
public abstract class MixinOptionsScreen {
    @Inject(method = "init()V", at = @At("HEAD"), cancellable = true)
    private void openSoarSettings(CallbackInfo ci) {
        if ((Object) this instanceof MinecraftSettingsScreen.VanillaOptions) return;
        var options = (OptionsScreen) (Object) this;
        Minecraft.getInstance().gui.setScreen(new MinecraftSettingsScreen(options.getLastScreen()));
        ci.cancel();
    }
}
