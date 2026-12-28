package com.goodday360.justanotherbosses;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** Writes the Horizon wire encoding used by the mod's host call replies. */
final class WireWriter {
	private final ByteArrayOutputStream out = new ByteArrayOutputStream();

	byte[] bytes() {
		return out.toByteArray();
	}

	void u8(int v) {
		out.write(v & 0xff);
	}

	void i8(int v) {
		u8(v);
	}

	void u16(int v) {
		u8(v);
		u8(v >>> 8);
	}

	void i16(int v) {
		u16(v);
	}

	void i32(int v) {
		out.write(v & 0xff);
		out.write((v >>> 8) & 0xff);
		out.write((v >>> 16) & 0xff);
		out.write((v >>> 24) & 0xff);
	}

	void u32(long v) {
		i32((int) v);
	}

	void i64(long v) {
		for (int i = 0; i < 8; i++) out.write((int) ((v >>> (8 * i)) & 0xff));
	}

	void bool(boolean v) {
		u8(v ? 1 : 0);
	}

	void f32(float v) {
		i32(Float.floatToRawIntBits(v));
	}

	void f64(double v) {
		i64(Double.doubleToRawLongBits(v));
	}

	void string(String s) {
		byte[] b = s.getBytes(StandardCharsets.UTF_8);
		u32(b.length);
		out.write(b, 0, b.length);
	}

	void javaString(String s) {
		u32(s.length());
		for (int i = 0; i < s.length(); i++) u16(s.charAt(i));
	}

	void uuid(UUID u) {
		i64(u.getLeastSignificantBits());
		i64(u.getMostSignificantBits());
	}

	void u128(long[] parts) {
		i64(parts.length > 1 ? parts[1] : 0L);
		i64(parts.length > 0 ? parts[0] : 0L);
	}

	void tag(Tag t) {
		if (t == null) {
			u32(0);
			return;
		}
		if (t instanceof ByteTag v) {
			u32(1);
			i8(v.value());
		} else if (t instanceof ShortTag v) {
			u32(2);
			i16(v.value());
		} else if (t instanceof IntTag v) {
			u32(3);
			i32(v.value());
		} else if (t instanceof LongTag v) {
			u32(4);
			i64(v.value());
		} else if (t instanceof FloatTag v) {
			u32(5);
			f32(v.value());
		} else if (t instanceof DoubleTag v) {
			u32(6);
			f64(v.value());
		} else if (t instanceof ByteArrayTag v) {
			u32(7);
			byte[] a = v.getAsByteArray();
			u32(a.length);
			out.write(a, 0, a.length);
		} else if (t instanceof StringTag v) {
			u32(8);
			javaString(v.value());
		} else if (t instanceof ListTag v) {
			u32(9);
			u32(v.size());
			for (Tag item : v) tag(item);
		} else if (t instanceof CompoundTag v) {
			u32(10);
			u32(v.size());
			for (Map.Entry<String, Tag> e : v.entrySet()) {
				javaString(e.getKey());
				tag(e.getValue());
			}
		} else if (t instanceof IntArrayTag v) {
			u32(11);
			int[] a = v.getAsIntArray();
			u32(a.length);
			for (int x : a) i32(x);
		} else if (t instanceof LongArrayTag v) {
			u32(12);
			long[] a = v.getAsLongArray();
			u32(a.length);
			for (long x : a) i64(x);
		} else if (t instanceof CollectionTag c) {
			u32(9);
			u32(c.size());
			for (Tag item : c) tag(item);
		} else if (t instanceof NumericTag n) {
			u32(3);
			i32(n.intValue());
		} else {
			u32(0);
		}
	}

	void opt(boolean present) {
		bool(present);
	}

	void optString(String s) {
		if (s == null) {
			bool(false);
		} else {
			bool(true);
			string(s);
		}
	}

	void optI32(Integer v) {
		if (v == null) {
			bool(false);
		} else {
			bool(true);
			i32(v);
		}
	}

	void optU32(Long v) {
		if (v == null) {
			bool(false);
		} else {
			bool(true);
			u32(v);
		}
	}

	void optUuid(UUID v) {
		if (v == null) {
			bool(false);
		} else {
			bool(true);
			uuid(v);
		}
	}

	void optTag(Tag t) {
		if (t == null) {
			bool(false);
		} else {
			bool(true);
			tag(t);
		}
	}

	void tagMap(CompoundTag c) {
		if (c == null) {
			u32(0);
			return;
		}
		u32(c.size());
		for (Map.Entry<String, Tag> e : c.entrySet()) {
			javaString(e.getKey());
			tag(e.getValue());
		}
	}

	void i32Array(int[] a) {
		for (int v : a) i32(v);
	}

	void f64Array(double[] a) {
		for (double v : a) f64(v);
	}

	void f32Array(float[] a) {
		for (float v : a) f32(v);
	}

	void list(List<?> items, java.util.function.Consumer<Object> writer) {
		u32(items.size());
		for (Object o : items) writer.accept(o);
	}

	byte[] toByteArray() {
		return bytes();
	}
}
