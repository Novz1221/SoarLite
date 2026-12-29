package com.soarclient.management.mod.api.hud.design.impl;

import com.soarclient.skia.gl.Canvas.*;

import java.awt.Color;

import com.soarclient.management.mod.api.hud.design.HUDDesign;
import com.soarclient.skia.Skia;


public class ClearDesign extends HUDDesign {

	public ClearDesign() {
		super("design.clear");
	}

	@Override
	public void drawBackground(float x, float y, float width, float height, float radius) {
		Skia.drawRoundedRect(x, y, width, height, radius, new Color(255, 255, 255, 180));
		
		
	}

	@Override
	public void drawText(String text, float x, float y, Font font) {
		Skia.drawText(text, x, y, getTextColor(), font);
	}

	@Override
	public Color getTextColor() {
		return Color.BLACK;
	}

	@Override
	public Color getOnTextColor() {
		return Color.WHITE;
	}
}
