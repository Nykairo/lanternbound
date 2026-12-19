package dev.softwarevault.lanternbound.client;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.client.Minecraft;

/**
 * Small downloads for the game: at the moment only the SkyBlock election, from the public
 * Hypixel API. Only addresses on that one host are ever asked for, over https, on a
 * short-lived background thread so nothing waits on the network.
 */
final class McFetch {
	private static final Set<String> HOSTS = Set.of("api.hypixel.net");
	/** The election reply is a few kilobytes; anything near this is not it. */
	private static final int MAX_BYTES = 512 * 1024;
	private static final int TIMEOUT_MS = 8000;

	private McFetch() {
	}

	static void fetch(String url, Consumer<String> done) {
		Proxy proxy = Minecraft.getInstance().getProxy();
		Thread thread = new Thread(() -> {
			try {
				done.accept(download(url, proxy));
			} catch (IOException | RuntimeException e) {
				McPlatform.LOG.info("Lanternbound could not reach {} this time: {}", url, e.toString());
			}
		}, "Lanternbound fetch");
		thread.setDaemon(true);
		thread.start();
	}

	private static String download(String url, Proxy proxy) throws IOException {
		URI uri = URI.create(url);
		if (!"https".equals(uri.getScheme()) || !HOSTS.contains(uri.getHost())) {
			throw new IOException("not an address Lanternbound asks for: " + url);
		}
		HttpURLConnection c = (HttpURLConnection) uri.toURL().openConnection(proxy == null ? Proxy.NO_PROXY : proxy);
		c.setConnectTimeout(TIMEOUT_MS);
		c.setReadTimeout(TIMEOUT_MS);
		c.setRequestProperty("User-Agent", "Lanternbound");
		c.setRequestProperty("Accept", "application/json");
		try {
			if (c.getResponseCode() != 200) {
				throw new IOException("the server answered " + c.getResponseCode());
			}
			try (InputStream in = c.getInputStream()) {
				byte[] data = in.readNBytes(MAX_BYTES + 1);
				if (data.length > MAX_BYTES) {
					throw new IOException("that reply is far too big");
				}
				return new String(data, StandardCharsets.UTF_8);
			}
		} finally {
			c.disconnect();
		}
	}
}
