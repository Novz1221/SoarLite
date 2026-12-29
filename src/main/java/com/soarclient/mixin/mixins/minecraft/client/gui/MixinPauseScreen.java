package com.soarclient.mixin.mixins.minecraft.client.gui;

import com.soarclient.gui.SoarMenuButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class MixinPauseScreen extends Screen {

    @Shadow @Final private Minecraft minecraft;
    @Shadow protected int width;
    @Shadow protected int height;

    protected MixinPauseScreen(Component title) {
        super(title);
    }

    @Inject(method = "init()V", at = @At("TAIL"))
    private void addSoarMenuButton(CallbackInfo ci) {
        addRenderableWidget(Button.builder(Component.literal("Soar Menu"),
                b -> this.minecraft.gui.setScreen(SoarMenuButton.getMenu()))
            .bounds(this.width - 120, 10, 110, 20)
            .build());
    }
}
