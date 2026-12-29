package com.soarclient.mixin.mixins.minecraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.soarclient.Soar;
import com.soarclient.management.mod.settings.impl.KeybindSetting;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import com.soarclient.management.mod.impl.settings.ModMenuSettings;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class MixinKeyboard {

    @Inject(method = "keyPress", at = @At("TAIL"))
    private void handleKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (event.key() == InputConstants.KEY_RSHIFT) {
            ModMenuSettings.getInstance().getKeybindSetting().setPressed();
        }
        InputConstants.Key key = InputConstants.getKey(event);
        boolean down = action != InputConstants.RELEASE;
        for (KeybindSetting setting : Soar.getInstance().getModManager().getKeybindSettings()) {
            if (setting.getKey().equals(key)) {
                if (action == InputConstants.PRESS) {
                    setting.setPressed();
                }
                setting.setKeyDown(down);
            }
        }
    }
}
