package com.soarclient.skia.utils;

import com.soarclient.skia.gl.Canvas.*;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;


public class SkiaUtils {

	public static Optional<byte[]> convertToBytes(String path) {
		try (InputStream inputStream = getResourceAsStream(path)) {
			return Optional.of(inputStream.readAllBytes());
		} catch (IOException e) {
			return Optional.empty();
		}
	}

	public static InputStream getResourceAsStream(String path) {
		InputStream inputStream = SkiaUtils.class.getResourceAsStream(path);
		if (inputStream == null) {
			throw new IllegalArgumentException("Resource not found: " + path);
		}
		return inputStream;
	}
}
