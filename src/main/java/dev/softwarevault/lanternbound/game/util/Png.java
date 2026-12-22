package dev.softwarevault.lanternbound.game.util;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/**
 * Just enough PNG for postcards: reads the game's own atlas pages a row at a time and writes a
 * finished picture, both without ever holding more than they need. Plain Java, so it works the
 * same wherever Minecraft runs.
 */
public final class Png {
	private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
	private static final int IHDR = 0x49484452;
	private static final int IDAT = 0x49444154;
	private static final int IEND = 0x49454E44;

	/** Is handed the picture one row after the other, four bytes (red, green, blue, alpha) a pixel. */
	public interface Rows {
		void row(int y, byte[] rgba);
	}

	private Png() {
	}

	/** Reads an 8-bit RGBA picture without interlacing, which is how the atlas is saved. */
	public static void read(InputStream raw, Rows sink) throws IOException {
		DataInputStream in = new DataInputStream(raw);
		byte[] sig = new byte[8];
		in.readFully(sig);
		if (!java.util.Arrays.equals(sig, SIGNATURE)) {
			throw new IOException("not a PNG");
		}
		int w = 0;
		int h = 0;
		while (true) {
			int len = in.readInt();
			int type = in.readInt();
			if (type == IHDR) {
				w = in.readInt();
				h = in.readInt();
				int depth = in.readUnsignedByte();
				int color = in.readUnsignedByte();
				in.readUnsignedShort();
				int interlace = in.readUnsignedByte();
				if (depth != 8 || color != 6 || interlace != 0 || w <= 0 || h <= 0 || w > 8192 || h > 8192) {
					throw new IOException("a PNG this reader isn't made for");
				}
				in.readInt();
			} else if (type == IDAT) {
				try (InputStream z = new InflaterInputStream(new Chunks(in, len))) {
					rows(z, w, h, sink);
				}
				return;
			} else if (type == IEND) {
				throw new IOException("a PNG without a picture");
			} else {
				in.skipNBytes(len + 4L);
			}
		}
	}

	private static void rows(InputStream in, int w, int h, Rows sink) throws IOException {
		int stride = w * 4;
		byte[] row = new byte[stride];
		byte[] up = new byte[stride];
		for (int y = 0; y < h; y++) {
			int filter = in.read();
			if (in.readNBytes(row, 0, stride) != stride || filter < 0) {
				throw new IOException("the picture ends early");
			}
			for (int i = 0; i < stride; i++) {
				int a = i >= 4 ? row[i - 4] & 255 : 0;
				int b = up[i] & 255;
				int add = switch (filter) {
					case 0 -> 0;
					case 1 -> a;
					case 2 -> b;
					case 3 -> (a + b) / 2;
					case 4 -> paeth(a, b, i >= 4 ? up[i - 4] & 255 : 0);
					default -> throw new IOException("unknown filter " + filter);
				};
				row[i] = (byte) (row[i] + add);
			}
			sink.row(y, row);
			byte[] t = up;
			up = row;
			row = t;
		}
	}

	private static int paeth(int a, int b, int c) {
		int p = a + b - c;
		int pa = Math.abs(p - a);
		int pb = Math.abs(p - b);
		int pc = Math.abs(p - c);
		return pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
	}

	/** Joins the picture data of one PNG chunk after the other into a single stream. */
	private static final class Chunks extends InputStream {
		private final DataInputStream in;
		private int left;
		private boolean ended;

		Chunks(DataInputStream in, int first) {
			this.in = in;
			this.left = first;
		}

		private boolean more() throws IOException {
			while (left == 0 && !ended) {
				in.readInt();
				left = in.readInt();
				if (in.readInt() != IDAT) {
					ended = true;
				}
			}
			return !ended;
		}

		@Override
		public int read() throws IOException {
			if (!more()) {
				return -1;
			}
			left--;
			return in.readUnsignedByte();
		}

		@Override
		public int read(byte[] b, int off, int len) throws IOException {
			if (len == 0) {
				return 0;
			}
			if (!more()) {
				return -1;
			}
			int n = in.read(b, off, Math.min(len, left));
			if (n > 0) {
				left -= n;
			}
			return n;
		}
	}

	/** Writes an opaque picture with every pixel {@code scale} times as big, so it stays crisp. */
	public static void write(OutputStream out, int[] argb, int w, int h, int scale) throws IOException {
		out.write(SIGNATURE);
		ByteArrayOutputStream head = new ByteArrayOutputStream();
		DataOutputStream d = new DataOutputStream(head);
		d.writeInt(w * scale);
		d.writeInt(h * scale);
		d.write(new byte[] {8, 2, 0, 0, 0});
		chunk(out, IHDR, head.toByteArray(), head.size());

		ByteArrayOutputStream body = new ByteArrayOutputStream(1 << 16);
		Deflater deflater = new Deflater(6);
		try (DeflaterOutputStream z = new DeflaterOutputStream(body, deflater, 1 << 14)) {
			byte[] line = new byte[w * scale * 3 + 1];
			// a row that repeats the one above it is nothing but zeros after the "up" filter
			byte[] same = new byte[line.length];
			same[0] = 2;
			for (int y = 0; y < h; y++) {
				int i = 1;
				for (int x = 0; x < w; x++) {
					int c = argb[y * w + x];
					for (int k = 0; k < scale; k++) {
						line[i++] = (byte) (c >> 16);
						line[i++] = (byte) (c >> 8);
						line[i++] = (byte) c;
					}
				}
				z.write(line);
				for (int k = 1; k < scale; k++) {
					z.write(same);
				}
			}
		} finally {
			deflater.end();
		}
		chunk(out, IDAT, body.toByteArray(), body.size());
		chunk(out, IEND, new byte[0], 0);
	}

	private static void chunk(OutputStream out, int type, byte[] data, int len) throws IOException {
		byte[] t = {(byte) (type >> 24), (byte) (type >> 16), (byte) (type >> 8), (byte) type};
		CRC32 crc = new CRC32();
		crc.update(t);
		crc.update(data, 0, len);
		DataOutputStream d = new DataOutputStream(out);
		d.writeInt(len);
		d.write(t);
		d.write(data, 0, len);
		d.writeInt((int) crc.getValue());
		d.flush();
	}
}
