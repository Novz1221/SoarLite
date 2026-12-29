package com.soarclient.mixin.mixins.minecraft.client.gui;

import com.soarclient.gui.appearance.MenuWallpaper;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
public abstract class MixinSelectionListWallpaper {
    @Inject(method = "extractListBackground", at = @At("HEAD"), cancellable = true)
    private void showWallpaperBehindLists(CallbackInfo ci) {
        if (MenuWallpaper.replacesCurrent()) ci.cancel();
    }
}
