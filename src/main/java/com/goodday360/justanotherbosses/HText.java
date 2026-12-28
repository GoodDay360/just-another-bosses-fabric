package com.goodday360.justanotherbosses;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/** A decoded Horizon text component, convertible to a vanilla Component or text NBT. */
final class HText {
	static final class Node {
		String literal;
		String translate;
		String fallback;
		String keybind;
		String name;
		String objective;
		String path;
		boolean interpret;
		int nbtSourceKind;
		String nbtSource;
		String selectorPattern;
		String atlas;
		String sprite;
		// style
		String color;
		Integer shadowColor;
		Boolean bold;
		Boolean italic;
		Boolean underlined;
		Boolean strikethrough;
		Boolean obfuscated;
		String insertion;
		String font;
		final List<Node> children = new ArrayList<>();
		final List<Node> args = new ArrayList<>();
	}

	private final Node root;

	private HText(Node root) {
		this.root = root;
	}

	static HText decode(WireReader r) {
		int count = r.count();
		List<Node> nodes = new ArrayList<>(count);
		List<Integer> parents = new ArrayList<>(count);
		List<Integer> relations = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			parents.add(r.present() ? Integer.valueOf(r.i32()) : null);
			relations.add(r.i32());
			Node n = new Node();
			int content = r.i32();
			switch (content) {
				case 0 -> n.literal = r.string();
				case 1 -> {
					n.translate = r.string();
					n.fallback = r.present() ? r.string() : null;
				}
				case 2 -> n.keybind = r.string();
				case 3 -> n.selectorPattern = r.string();
				case 4 -> {
					n.name = r.string();
					n.objective = r.string();
				}
				case 5 -> {
					n.path = r.string();
					n.interpret = r.bool();
					n.nbtSourceKind = r.i32();
					n.nbtSource = r.string();
				}
				case 6 -> {
					// TextProfile: name, id, properties, metadata
					if (r.present()) r.string();
					if (r.present()) {
						r.i64();
						r.i64();
					}
					int props = r.count();
					for (int k = 0; k < props; k++) {
						r.string();
						r.string();
						if (r.present()) r.string();
						r.tag();
					}
					r.tag();
					n.literal = "[player head]";
					r.bool();
				}
				case 7 -> {
					n.atlas = r.string();
					n.sprite = r.string();
					n.literal = "[sprite]";
				}
				default -> throw new IllegalStateException("unknown text content " + content);
			}
			// style
			n.color = r.present() ? r.string() : null;
			n.shadowColor = r.present() ? (int) r.u32() : null;
			n.bold = r.present() ? r.bool() : null;
			n.italic = r.present() ? r.bool() : null;
			n.underlined = r.present() ? r.bool() : null;
			n.strikethrough = r.present() ? r.bool() : null;
			n.obfuscated = r.present() ? r.bool() : null;
			if (r.present()) {
				// click event
				int click = r.i32();
				switch (click) {
					case 0, 2, 3, 4 -> r.string();
					case 1 -> r.i32();
					case 5 -> r.tag();
					case 6 -> {
						r.string();
						if (r.present()) r.tag();
					}
					default -> throw new IllegalStateException("unknown text click " + click);
				}
			}
			if (r.present()) {
				int hover = r.i32();
				switch (hover) {
					case 0 -> {
					}
					case 1 -> {
						r.string();
						r.u32();
						if (r.present()) r.tag();
					}
					case 2 -> {
						r.string();
						r.i64();
						r.i64();
					}
					default -> throw new IllegalStateException("unknown text hover " + hover);
				}
			}
			n.insertion = r.present() ? r.string() : null;
			n.font = r.present() ? r.string() : null;
			r.tag(); // metadata
			nodes.add(n);
		}
		if (nodes.isEmpty()) return new HText(new Node());
		int rootIndex = 0;
		for (int i = 0; i < count; i++) {
			if (parents.get(i) == null) {
				rootIndex = i;
				break;
			}
		}
		for (int i = 0; i < count; i++) {
			Integer parent = parents.get(i);
			if (parent == null) continue;
			if (parent < 0 || parent >= count) continue;
			Node p = nodes.get(parent);
			int rel = relations.get(i);
			if (rel == 1) p.args.add(nodes.get(i));
			else if (rel == 0) p.children.add(nodes.get(i));
			else p.children.add(nodes.get(i));
		}
		return new HText(nodes.get(rootIndex));
	}

	private static Style applyStyle(Style style, Node n) {
		if (n.color != null) {
			if (n.color.startsWith("#") && n.color.length() == 7) {
				try {
					style = style.withColor(TextColor.fromRgb(Integer.parseInt(n.color.substring(1), 16)));
				} catch (NumberFormatException ignored) {
				}
			} else {
				try {
					style = style.withColor(ChatFormatting.valueOf(n.color.toUpperCase(java.util.Locale.ROOT)));
				} catch (IllegalArgumentException ignored) {
				}
			}
		}
		if (n.bold != null) style = style.withBold(n.bold);
		if (n.italic != null) style = style.withItalic(n.italic);
		if (n.underlined != null) style = style.withUnderlined(n.underlined);
		if (n.strikethrough != null) style = style.withStrikethrough(n.strikethrough);
		if (n.obfuscated != null) style = style.withObfuscated(n.obfuscated);
		if (n.insertion != null) style = style.withInsertion(n.insertion);
		return style;
	}

	private static MutableComponent toComponent(Node n) {
		MutableComponent c;
		if (n.translate != null) {
			Object[] args = new Object[n.args.size()];
			for (int i = 0; i < args.length; i++) args[i] = toComponent(n.args.get(i));
			if (n.fallback != null) c = Component.translatableWithFallback(n.translate, n.fallback, args);
			else c = Component.translatable(n.translate, args);
		} else if (n.keybind != null) {
			c = Component.keybind(n.keybind);
		} else {
			c = Component.literal(n.literal == null ? "" : n.literal);
		}
		c.setStyle(applyStyle(Style.EMPTY, n));
		for (Node child : n.children) c.append(toComponent(child));
		return c;
	}

	Component toComponent() {
		return toComponent(root);
	}

	private static void putStyle(CompoundTag tag, Node n) {
		if (n.color != null) tag.putString("color", n.color);
		if (n.bold != null) tag.putBoolean("bold", n.bold);
		if (n.italic != null) tag.putBoolean("italic", n.italic);
		if (n.underlined != null) tag.putBoolean("underlined", n.underlined);
		if (n.strikethrough != null) tag.putBoolean("strikethrough", n.strikethrough);
		if (n.obfuscated != null) tag.putBoolean("obfuscated", n.obfuscated);
		if (n.insertion != null) tag.putString("insertion", n.insertion);
	}

	private static Tag toNbt(Node n) {
		boolean plain = n.translate == null && n.keybind == null && n.children.isEmpty()
			&& n.color == null && n.bold == null && n.italic == null && n.underlined == null
			&& n.strikethrough == null && n.obfuscated == null && n.insertion == null;
		if (plain) return StringTag.valueOf(n.literal == null ? "" : n.literal);
		CompoundTag tag = new CompoundTag();
		if (n.translate != null) {
			tag.putString("translate", n.translate);
			if (n.fallback != null) tag.putString("fallback", n.fallback);
			if (!n.args.isEmpty()) {
				ListTag with = new ListTag();
				for (Node a : n.args) with.add(toNbt(a));
				tag.put("with", with);
			}
		} else if (n.keybind != null) {
			tag.putString("keybind", n.keybind);
		} else {
			tag.putString("text", n.literal == null ? "" : n.literal);
		}
		putStyle(tag, n);
		if (!n.children.isEmpty()) {
			ListTag extra = new ListTag();
			for (Node c : n.children) extra.add(toNbt(c));
			tag.put("extra", extra);
		}
		return tag;
	}

	Tag toNbt() {
		return toNbt(root);
	}

	static String plain(Node n) {
		StringBuilder b = new StringBuilder();
		appendPlain(b, n);
		return b.toString();
	}

	private static void appendPlain(StringBuilder b, Node n) {
		if (n.literal != null) b.append(n.literal);
		else if (n.translate != null) b.append(n.translate);
		else if (n.keybind != null) b.append(n.keybind);
		for (Node c : n.children) appendPlain(b, c);
	}
}
