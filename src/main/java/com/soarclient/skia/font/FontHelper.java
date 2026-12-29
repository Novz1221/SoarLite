package com.soarclient.skia.font;

import com.soarclient.skia.gl.Canvas.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.soarclient.skia.utils.SkiaUtils;


public class FontHelper {

	private static final Map<String, Typeface> typefaceCache = new HashMap<>();

	private static Typeface getTypeface(String font, FontType type) {
		return typefaceCache.computeIfAbsent(font, k -> loadTypeface(k, type));
	}

    private static Typeface loadTypeface(String font, FontType type) {
        return new Typeface(SkiaUtils.convertToBytes("/assets/soar/fonts/" + font).orElseThrow());
    }

	public static Font load(String font, float size, FontType fontType) {
		Typeface typeface = getTypeface(font, fontType);
		return new Font(typeface, size);
	}

	public static Font load(String font, float size) {
		return load(font, size, getFontType(font));
	}

	private static FontType getFontType(String font) {
		String fileExtension = font.substring(font.lastIndexOf('.') + 1).toLowerCase();
		return FontType.fromString(fileExtension);
	}

	public static void clearCache() {
		typefaceCache.clear();
	}

	public static void preloadFonts(String... fonts) {
		for (String font : fonts) {
			getTypeface(font, getFontType(font));
		}
	}
}
