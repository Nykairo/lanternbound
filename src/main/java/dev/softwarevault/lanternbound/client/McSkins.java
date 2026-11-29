package dev.softwarevault.lanternbound.client;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URI;
import java.util.UUID;
import java.util.function.BiConsumer;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import dev.softwarevault.lanternbound.game.look.SkinImage;

/**
 * Reads the signed-in player's skin, the same one Minecraft shows them in: their own skin from
 * the profile Minecraft fetched at startup (downloaded only when it changed since last time),
 * or the default skin Minecraft gives the account when it has none.
 */
final class McSkins {
	/** Skins are a few kilobytes; anything near this is not a skin. */
	private static final int MAX_BYTES = 1 << 20;
	private static final int TIMEOUT_MS = 8000;

	private McSkins() {
	}

	/** Reads on a short-lived background thread, so nothing waits on the network. Call on the client thread. */
	static void load(String known, BiConsumer<String, SkinImage> done) {
		Minecraft mc = Minecraft.getInstance();
		Thread thread = new Thread(() -> read(mc, known, done), "Lanternbound skin");
		thread.setDaemon(true);
		thread.start();
	}

	private static void read(Minecraft mc, String known, BiConsumer<String, SkinImage> done) {
		try {
			// waits for the profile Minecraft asked for at startup, which is usually long back
			MinecraftProfileTexture skin = skinOf(mc, mc.getGameProfile());
			if (skin != null) {
				String key = skin.getHash();
				if (!key.equals(known)) {
					done.accept(key, fetch(skin, mc.getProxy()));
				}
				return;
			}
		} catch (Exception e) {
			McPlatform.LOG.warn("Lanternbound could not read your skin this time", e);
			if (known != null) {
				// the colours from last time are still good
				return;
			}
		}
		readDefault(mc, known, done);
	}

	/** The skin texture a profile points to, or null for none. */
	static MinecraftProfileTexture skinOf(Minecraft mc, GameProfile profile) {
		return mc.services().sessionService().getTextures(profile).skin();
	}

	static SkinImage fetch(MinecraftProfileTexture skin, Proxy proxy) throws IOException {
		return decode(download(skin.getUrl(), proxy), "slim".equals(skin.getMetadata("model")));
	}

	/** Offline accounts and accounts without a skin of their own wear one of Minecraft's default skins. */
	private static void readDefault(Minecraft mc, String known, BiConsumer<String, SkinImage> done) {
		UUID id = mc.getUser().getProfileId();
		PlayerSkin skin = DefaultPlayerSkin.get(id);
		Identifier texture = skin.body().texturePath();
		String key = "default:" + texture;
		if (key.equals(known)) {
			return;
		}
		try (InputStream in = mc.getResourceManager().open(texture)) {
			done.accept(key, decode(in.readNBytes(MAX_BYTES), skin.model() == PlayerModelType.SLIM));
		} catch (Exception e) {
			McPlatform.LOG.warn("Lanternbound could not read the default skin " + texture, e);
		}
	}

	static SkinImage decode(byte[] png, boolean slim) throws IOException {
		try (NativeImage image = NativeImage.read(png)) {
			int w = image.getWidth();
			int h = image.getHeight();
			if (!SkinImage.fits(w, h)) {
				throw new IOException("not a skin: " + w + "x" + h);
			}
			return new SkinImage(w, h, image.getPixels(), slim);
		}
	}

	private static byte[] download(String url, Proxy proxy) throws IOException {
		URI uri = URI.create(url);
		// Mojang hands out plain http addresses; the same files are served over https
		if ("http".equals(uri.getScheme()) && "textures.minecraft.net".equals(uri.getHost())) {
			uri = URI.create("https" + url.substring(4));
		}
		if (!"https".equals(uri.getScheme())) {
			throw new IOException("not a skin address: " + url);
		}
		HttpURLConnection c = (HttpURLConnection) uri.toURL().openConnection(proxy);
		c.setConnectTimeout(TIMEOUT_MS);
		c.setReadTimeout(TIMEOUT_MS);
		c.setRequestProperty("User-Agent", "Lanternbound");
		try {
			if (c.getResponseCode() != 200) {
				throw new IOException("the skin server answered " + c.getResponseCode());
			}
			try (InputStream in = c.getInputStream()) {
				byte[] data = in.readNBytes(MAX_BYTES + 1);
				if (data.length > MAX_BYTES) {
					throw new IOException("that is too big for a skin");
				}
				return data;
			}
		} finally {
			c.disconnect();
		}
	}
}
