package com.soarclient.mixin.mixins.minecraft.client.gui;

import com.soarclient.gui.appearance.MenuWallpaper;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class MixinScreenWallpaper {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void prepareWallpaper(CallbackInfo ci) { MenuWallpaper.prepare((Screen)(Object)this); }

    @Inject(method = {"extractBackground", "extractBlurredBackground", "extractPanorama",
            "extractTransparentBackground", "extractMenuBackground"}, at = @At("HEAD"), cancellable = true)
    private void replaceMenuBackground(CallbackInfo ci) {
        if (MenuWallpaper.replaces((Screen)(Object)this)) ci.cancel();
    }

    @Inject(method = "extractMenuBackgroundTexture", at = @At("HEAD"), cancellable = true)
    private static void replaceMenuTexture(CallbackInfo ci) {
        if (MenuWallpaper.replacesCurrent()) ci.cancel();
    }
}
