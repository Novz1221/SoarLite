package com.soarclient.gui.settings;

import com.mojang.blaze3d.platform.InputConstants;
import com.soarclient.gui.appearance.AppearanceConfig;
import com.soarclient.gui.appearance.UiAppearance;
import com.soarclient.skia.Skia;
import com.soarclient.skia.context.SkiaContext;
import com.soarclient.skia.font.Fonts;
import java.awt.Color;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** RGB sliders plus editable/pasteable #RRGGBB, with cancel and live preview. */
public final class ColorPickerScreen extends Screen {
    private final Screen parent;
    private final String label;
    private final IntConsumer update;
    private final Runnable cancel;
    private int color;
    private int dragging = -1;
    private int focusedSlider;
    private boolean accepted;
    private boolean invalid;
    private EditBox hex;
    private SettingsLayout layout;
    private float x,y;

    public ColorPickerScreen(Screen parent, String label, int initial, IntConsumer update, Runnable cancel) {
        super(Component.literal(label));
        this.parent = parent; this.label = label; this.color = initial; this.update = update; this.cancel = cancel;
    }
    @Override protected void init() {
        layout = SettingsLayout.of(width,height);
        x=(width/layout.scale()-440)/2; y=(height/layout.scale()-360)/2;
        hex=new EditBox(font,0,0,200,24,Component.literal("Hex color"));
        hex.setMaxLength(7);
        hex.setFilter(value->value.matches("#?[0-9a-fA-F]{0,6}"));
        hex.setValue(AppearanceConfig.hex(color));
        hex.setResponder(value -> {
            if (value.matches("#?[0-9a-fA-F]{6}")) {
                color = AppearanceConfig.parseHex(value); invalid = false; update.accept(color);
            }
        });
        addWidget(hex);
    }
    private SettingsLayout.Bounds hexBounds() { return new SettingsLayout.Bounds(x+24,y+94,260,36); }
    private SettingsLayout.Bounds slider(int i) { return new SettingsLayout.Bounds(x+100,y+159+i*40,300,24); }
    private SettingsLayout.Bounds apply() { return new SettingsLayout.Bounds(x+306,y+304,110,32); }
    private SettingsLayout.Bounds cancel() { return new SettingsLayout.Bounds(x+184,y+304,110,32); }
    @Override public void extractBackground(GuiGraphicsExtractor graphics,int mx,int my,float delta) {
        SkiaContext.draw(canvas->{
            Skia.save();
            try {
                Skia.scale((float)minecraft.getWindow().getGuiScale()*layout.scale());
                Color bg=UiAppearance.color(AppearanceConfig.Role.SURFACE,new Color(0xfffafbfc,true));
                Color ink=UiAppearance.color(AppearanceConfig.Role.TEXT,new Color(0xff20252d,true));
                Color accent=UiAppearance.color(AppearanceConfig.Role.ACCENT,new Color(0xff426ce6,true));
                Skia.drawRect(0,0,width/layout.scale(),height/layout.scale(),new Color(0,0,0,90));
                Skia.drawRoundedRect(x,y,440,360,16,bg);
                text(label,x+24,y+38,20,ink);
                text("RGB sliders or #RRGGBB · preview is live",x+24,y+64,11,ink);
                var field=hexBounds();
                rect(field,UiAppearance.mix(bg,ink,.08));
                if(hex.isFocused()) Skia.drawOutline(field.x(),field.y(),field.width(),field.height(),7,1,accent);
                text(hex.getValue()+(hex.isFocused()&&System.currentTimeMillis()%1000<500?"|":""),x+36,y+118,15,ink);
                Skia.drawRoundedRect(x+306,y+94,110,36,7,new Color(color,true));
                for(int i=0;i<3;i++) {
                    var track=slider(i);
                    int value=(color>>>((2-i)*8))&255;
                    text(new String[]{"Red","Green","Blue"}[i],x+24,track.y()+17,12,ink);
                    Skia.drawRoundedRect(track.x(),track.y()+10,track.width(),4,2,UiAppearance.mix(bg,ink,.14));
                    Skia.drawRoundedRect(track.x(),track.y()+10,Math.max(1,track.width()*value/255f),4,2,accent);
                    Skia.drawCircle(track.x()+track.width()*value/255f,track.y()+12,6,accent);
                    text(Integer.toString(value),x+367,track.y()+34,10,ink);
                    if(!hex.isFocused()&&focusedSlider==i) Skia.drawOutline(track.x()-5,track.y(),track.width()+10,24,6,1,accent);
                }
                if(invalid) text("Enter exactly six hex digits.",x+24,y+289,11,new Color(0xffd34444,true));
                rect(cancel(),UiAppearance.mix(bg,ink,.08));
                rect(apply(),accent);
                text("Cancel",x+217,y+325,12,ink);
                text("Apply",x+341,y+325,12,new Color(AppearanceConfig.contrast(accent.getRGB()),true));
            } finally { Skia.restore(); }
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics,int mx,int my,float delta) {}
    private void setChannel(int channel,int value) {
        int shift=(2-channel)*8;
        color=0xff000000|(color&~(255<<shift))|(Math.clamp(value,0,255)<<shift);
        hex.setValue(AppearanceConfig.hex(color)); invalid=false;
    }
    private void drag(double mx) {
        var track=slider(dragging);
        setChannel(dragging,(int)Math.round(Math.clamp((mx-track.x())/track.width(),0,1)*255));
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubleClick) {
        if(event.button()!=InputConstants.MOUSE_BUTTON_LEFT) return false;
        double mx=layout.logical(event.x()),my=layout.logical(event.y());
        hex.setFocused(hexBounds().contains(mx,my));
        if(hex.isFocused()) return true;
        if(apply().contains(mx,my)) { accept(); return true; }
        if(cancel().contains(mx,my)) { onClose(); return true; }
        for(int i=0;i<3;i++) if(slider(i).contains(mx,my)) { dragging=i; focusedSlider=i; drag(mx); return true; }
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy) {
        if(dragging<0||event.button()!=InputConstants.MOUSE_BUTTON_LEFT) return false;
        drag(layout.logical(event.x())); return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if(event.button()!=InputConstants.MOUSE_BUTTON_LEFT) return false;
        dragging=-1; return true;
    }
    private void accept() {
        try { color=AppearanceConfig.parseHex(hex.getValue()); }
        catch(IllegalArgumentException exception) { invalid=true; return; }
        update.accept(color); accepted=true; UiAppearance.config().save(); minecraft.gui.setScreen(parent);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public void removed() { if(!accepted) cancel.run(); }
    @Override public boolean charTyped(CharacterEvent event) { return hex.isFocused()&&hex.charTyped(event); }
    @Override public boolean keyPressed(KeyEvent event) {
        if(event.key()==InputConstants.KEY_ESCAPE) { onClose(); return true; }
        if(event.key()==InputConstants.KEY_RETURN) { accept(); return true; }
        if(event.key()==InputConstants.KEY_TAB) { hex.setFocused(!hex.isFocused()); return true; }
        if(hex.isFocused()) return hex.keyPressed(event);
        if(event.key()==InputConstants.KEY_UP||event.key()==InputConstants.KEY_DOWN) { focusedSlider=Math.floorMod(focusedSlider+(event.key()==InputConstants.KEY_UP?-1:1),3); return true; }
        if(event.key()==InputConstants.KEY_LEFT||event.key()==InputConstants.KEY_RIGHT) {
            int value=(color>>>((2-focusedSlider)*8))&255;
            setChannel(focusedSlider,value+(event.key()==InputConstants.KEY_LEFT?-1:1)); return true;
        }
        return super.keyPressed(event);
    }
    private static void rect(SettingsLayout.Bounds b,Color color) { Skia.drawRoundedRect(b.x(),b.y(),b.width(),b.height(),7,color); }
    private static void text(String text,float x,float baseline,float size,Color color) { SettingsText.baseline(Skia.getCanvas(),text,x,baseline,Fonts.getRegular(size),color.getRGB()); }
}
