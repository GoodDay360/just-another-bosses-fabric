package com.goodday360.justanotherbosses;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** Reads the Horizon wire encoding used by the mod's host calls. */
final class WireReader {
	private final byte[] data;
	private int pos;

	WireReader(byte[] data) {
		this.data = data;
	}

	int remaining() {
		return data.length - pos;
	}

	private void need(int n) {
		if (n < 0 || pos + n > data.length) {
			throw new IllegalStateException("wire reader out of bounds at " + pos + " need " + n + " of " + data.length);
		}
	}

	byte i8() {
		need(1);
		return data[pos++];
	}

	int u8() {
		return i8() & 0xff;
	}

	short i16() {
		need(2);
		int v = (data[pos] & 0xff) | ((data[pos + 1] & 0xff) << 8);
		pos += 2;
		return (short) v;
	}

	int u16() {
		return i16() & 0xffff;
	}

	int i32() {
		need(4);
		int v = (data[pos] & 0xff) | ((data[pos + 1] & 0xff) << 8)
			| ((data[pos + 2] & 0xff) << 16) | ((data[pos + 3] & 0xff) << 24);
		pos += 4;
		return v;
	}

	long u32() {
		return i32() & 0xffffffffL;
	}

	int count() {
		long n = u32();
		if (n > Integer.MAX_VALUE) throw new IllegalStateException("wire count too large");
		return (int) n;
	}

	long i64() {
		need(8);
		long v = 0;
		for (int i = 0; i < 8; i++) {
			v |= (long) (data[pos + i] & 0xff) << (8 * i);
		}
		pos += 8;
		return v;
	}

	float f32() {
		return Float.intBitsToFloat(i32());
	}

	double f64() {
		return Double.longBitsToDouble(i64());
	}

	boolean bool() {
		int v = u8();
		if (v > 1) throw new IllegalStateException("wire bool tag " + v);
		return v == 1;
	}

	boolean present() {
		return bool();
	}

	String string() {
		int len = count();
		need(len);
		String s = new String(data, pos, len, StandardCharsets.UTF_8);
		pos += len;
		return s;
	}

	String javaString() {
		int n = count();
		char[] chars = new char[n];
		for (int i = 0; i < n; i++) chars[i] = (char) u16();
		return new String(chars);
	}

	UUID uuid() {
		long lsb = i64();
		long msb = i64();
		return new UUID(msb, lsb);
	}

	long[] u128() {
		long lo = i64();
		long hi = i64();
		return new long[] {hi, lo};
	}

	byte[] fixedBytes(int n) {
		need(n);
		byte[] out = new byte[n];
		System.arraycopy(data, pos, out, 0, n);
		pos += n;
		return out;
	}

	Tag tag() {
		int code = count();
		return switch (code) {
			case 0 -> null;
			case 1 -> ByteTag.valueOf(i8());
			case 2 -> ShortTag.valueOf(i16());
			case 3 -> IntTag.valueOf(i32());
			case 4 -> LongTag.valueOf(i64());
			case 5 -> FloatTag.valueOf(f32());
			case 6 -> DoubleTag.valueOf(f64());
			case 7 -> new ByteArrayTag(fixedBytes(count()));
			case 8 -> StringTag.valueOf(javaString());
			case 9 -> {
				int n = count();
				ListTag list = new ListTag();
				for (int i = 0; i < n; i++) {
					Tag t = tag();
					if (t != null) list.add(t);
				}
				yield list;
			}
			case 10 -> {
				int n = count();
				CompoundTag c = new CompoundTag();
				for (int i = 0; i < n; i++) {
					String key = javaString();
					Tag t = tag();
					if (t != null) c.put(key, t);
				}
				yield c;
			}
			case 11 -> {
				int n = count();
				int[] a = new int[n];
				for (int i = 0; i < n; i++) a[i] = i32();
				yield new IntArrayTag(a);
			}
			case 12 -> {
				int n = count();
				long[] a = new long[n];
				for (int i = 0; i < n; i++) a[i] = i64();
				yield new LongArrayTag(a);
			}
			default -> throw new IllegalStateException("unknown NBT wire tag " + code);
		};
	}

	CompoundTag compound() {
		Tag t = tag();
		if (t instanceof CompoundTag c) return c;
		if (t == null) return new CompoundTag();
		throw new IllegalStateException("expected compound tag, got " + (t == null ? "null" : t.getType().getName()));
	}

	<T> List<T> list(java.util.function.Supplier<T> item) {
		int n = count();
		List<T> out = new ArrayList<>(Math.min(n, 4096));
		for (int i = 0; i < n; i++) out.add(item.get());
		return out;
	}

	<K, V> Map<K, V> map(java.util.function.Supplier<K> key, java.util.function.Supplier<V> value) {
		int n = count();
		Map<K, V> out = new LinkedHashMap<>();
		for (int i = 0; i < n; i++) out.put(key.get(), value.get());
		return out;
	}

	CompoundTag tagMap() {
		int n = count();
		CompoundTag out = new CompoundTag();
		for (int i = 0; i < n; i++) {
			String key = javaString();
			Tag value = tag();
			if (value != null) out.put(key, value);
		}
		return out;
	}

	int[] i32Array3() {
		return new int[] {i32(), i32(), i32()};
	}

	double[] f64Array3() {
		return new double[] {f64(), f64(), f64()};
	}

	float[] f32Array3() {
		return new float[] {f32(), f32(), f32()};
	}

	float[] f32Array4() {
		return new float[] {f32(), f32(), f32(), f32()};
	}

	boolean optPresent() {
		return present();
	}
}
