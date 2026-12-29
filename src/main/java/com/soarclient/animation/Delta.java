package com.soarclient.animation;


import com.soarclient.event.EventBus;
import com.soarclient.event.client.GameLoopEvent;

public class Delta {

	private static double deltaTime;
	private double lastFrame;

	public final EventBus.EventListener<GameLoopEvent> onGameLoop = event -> {
		final double currentTime = System.nanoTime() / 1_000_000.0;
		final double deltaTime = currentTime - lastFrame;
		lastFrame = currentTime;
		Delta.deltaTime = deltaTime;
	};

	public static double getDeltaTime() {
		return deltaTime;
	}
}
