package com.soarclient.mixin.mixins.minecraft.client;

import com.mojang.blaze3d.platform.Window;
import java.io.InputStream;
import java.util.List;
import net.minecraft.server.packs.resources.IoSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Window.class)
public abstract class MixinWindow {
    @ModifyArg(method="setIcon(Lnet/minecraft/server/packs/PackMetadataResources;Lcom/mojang/blaze3d/platform/IconSet;)V",
        at=@At(value="INVOKE", target="Lcom/mojang/blaze3d/platform/Window;setIcon(Ljava/util/List;)V"), index=0)
    private List<IoSupplier<InputStream>> soarIcon(List<IoSupplier<InputStream>> icons) {
        var logo = Window.class.getResource("/assets/soar/logo.dark.png");
        return logo == null ? icons : List.of(logo::openStream);
    }
}
