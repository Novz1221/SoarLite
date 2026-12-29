package com.soarclient.ui.component.impl;
import com.mojang.blaze3d.platform.InputConstants;

import com.soarclient.skia.gl.Canvas.*;

import java.awt.Color;

import com.soarclient.management.mod.impl.settings.ModMenuSettings;

import com.soarclient.Soar;
import com.soarclient.management.color.api.ColorPalette;
import com.soarclient.skia.Skia;
import com.soarclient.skia.font.Fonts;
import com.soarclient.ui.component.Component;
import com.soarclient.ui.component.api.PressAnimation;
import com.soarclient.ui.component.handler.impl.ButtonHandler;
import com.soarclient.utils.language.I18n;
import com.soarclient.utils.mouse.MouseUtils;


public class Button extends Component {

	private final PressAnimation pressAnimation = new PressAnimation();

	private final String text;
	private final Style style;

	public Button(String text, float x, float y, Style style) {
		super(x, y);
		this.text = text;
		this.height = 40;
		this.style = style;
		Rect bounds = Skia.getTextBounds(I18n.get(text), Fonts.getRegular(16));
		this.width = bounds.getWidth() + (24 * 2);
	}

	@Override
	public void draw(double mouseX, double mouseY) {
        boolean hovered = MouseUtils.isInside(mouseX, mouseY, x, y, width, height);
        boolean dark = ModMenuSettings.getInstance().getDarkModeSetting().isEnabled();
        int shade = dark ? (pressAnimation.isPressed() ? 52 : hovered ? 68 : 60) : (pressAnimation.isPressed() ? 222 : hovered ? 241 : 255);
        int border = dark ? 90 : 210;
        Color textColor = dark ? Color.WHITE : Color.BLACK;
        Skia.drawRoundedRect(x, y, width, height, 10, new Color(shade, shade, shade));
        Skia.drawOutline(x, y, width, height, 10, 1f, new Color(border, border, border));
        var font = Fonts.getRegular(16);
        Skia.drawFullCenteredText(Skia.getLimitText(I18n.get(text), font, width - 12), x + width/2, y + height/2, textColor, font);
    }

	@Override
	public void mousePressed(double mouseX, double mouseY, int button) {

		if (MouseUtils.isInside(mouseX, mouseY, x, y, width, height) && button == InputConstants.MOUSE_BUTTON_LEFT) {
			pressAnimation.onPressed(mouseX, mouseY, x, y);
		}
	}

	@Override
	public void mouseReleased(double mouseX, double mouseY, int button) {
		if (MouseUtils.isInside(mouseX, mouseY, x, y, width, height) && button == InputConstants.MOUSE_BUTTON_LEFT) {
			if (handler instanceof ButtonHandler) {
				((ButtonHandler) handler).onAction();
			}
		}
		pressAnimation.onReleased(mouseX, mouseY, x, y);
	}

	public enum Style {
		FILLED, ELEVATED, TONAL
	}
}
