package com.goodday360.justanotherbosses;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** JNI entry points between the Java host and the original Rust mod logic. */
public final class NativeBridge {
	private static boolean loaded;

	private NativeBridge() {
	}

	private static native void init();

	private static native String hook(int id, String json);

	/** Called from Rust for every Horizon host API call made by the mod. */
	public static byte[] hostCall(int id, byte[] input) {
		try {
			return HorizonHost.handle(id, input);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("Host call {} failed", id, t);
			return new byte[0];
		}
	}

	static String callHook(int id, String json) {
		if (!loaded) throw new IllegalStateException("native bridge not loaded");
		String result = hook(id, json);
		if (result.contains("\"__error\"")) {
			JustAnotherBossesMod.LOGGER.error("Hook {} failed: {}", id, result);
		}
		return result;
	}

	static String callHook(int id, com.google.gson.JsonObject obj) {
		return callHook(id, obj.toString());
	}

	static synchronized void load() {
		if (loaded) return;
		String arch = switch (System.getProperty("os.arch")) {
			case "amd64" -> "x86_64";
			case "aarch64" -> "aarch64";
			default -> System.getProperty("os.arch");
		};
		String platform = "linux-" + arch;
		String resource = "/native/" + platform + "/libjust_another_bosses_native.so";
		try (InputStream in = NativeBridge.class.getResourceAsStream(resource)) {
			if (in == null) {
				throw new IllegalStateException("Missing native library " + resource);
			}
			Path dir = Files.createTempDirectory("just-another-bosses-native");
			Path file = dir.resolve("libjust_another_bosses_native.so");
			Files.copy(in, file);
			file.toFile().deleteOnExit();
			dir.toFile().deleteOnExit();
			System.load(file.toAbsolutePath().toString());
			loaded = true;
			init();
		} catch (Throwable t) {
			throw new RuntimeException("Failed to load Just Another Bosses native bridge", t);
		}
	}
}
