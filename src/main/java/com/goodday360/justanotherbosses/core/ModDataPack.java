package com.goodday360.justanotherbosses.core;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.flag.FeatureFlagSet;

/**
 * Built-in data pack source for the mod's shipped resources (advancement JSON). It is injected
 * into every server data-pack repository so fresh and existing worlds load the tab immediately
 * with no world folder writes and no /datapack enable.
 */
public final class ModDataPack implements PackResources {
	public static final String PACK_ID = "just_another_bosses";
	private static final String NAMESPACE = ConfigManager.MOD_ID;
	private static final Component TITLE = Component.literal("Just Another Bosses");

	public static final RepositorySource SOURCE = ModDataPack::load;
	private static final PackSelectionConfig SELECTION =
		new PackSelectionConfig(true, Pack.Position.TOP, false);
	private static final Pack.Metadata METADATA = new Pack.Metadata(
		Component.literal("Just Another Bosses advancements"),
		PackCompatibility.COMPATIBLE,
		FeatureFlagSet.of(),
		List.of());

	private final PackLocationInfo location;

	private ModDataPack(PackLocationInfo location) {
		this.location = location;
	}

	private static void load(Consumer<Pack> output) {
		PackLocationInfo location = new PackLocationInfo(PACK_ID, TITLE, PackSource.BUILT_IN, Optional.empty());
		Pack.ResourcesSupplier resources = new Pack.ResourcesSupplier() {
			@Override
			public ModDataPack openMetadata(PackLocationInfo info) {
				return new ModDataPack(info);
			}

			@Override
			public Stream<PackResources> openResources(PackLocationInfo info, Pack.Metadata metadata) {
				return Stream.of(new ModDataPack(info));
			}
		};
		output.accept(new Pack(location, resources, METADATA, SELECTION));
	}

	private static List<String> advancementFiles() {
		List<String> names = new ArrayList<>();
		names.add(Advancements.ROOT);
		names.add(Advancements.SOULS_POWER);
		for (Advancements.BossAdvancement boss : Advancements.all()) names.add(boss.key);
		return names;
	}

	private static IoSupplier<InputStream> classpathResource(String path) {
		URL url = ModDataPack.class.getClassLoader().getResource(path);
		if (url == null) return null;
		return () -> url.openStream();
	}

	@Override
	public PackLocationInfo location() {
		return location;
	}

	@Override
	public IoSupplier<InputStream> getRootResource(String... paths) {
		return null;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> T getMetadataSection(MetadataSectionType<T> type) throws IOException {
		if (type == PackMetadataSection.SERVER_TYPE || type == PackMetadataSection.CLIENT_TYPE
				|| type == PackMetadataSection.FALLBACK_TYPE) {
			try {
				PackFormat format = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA);
				return (T) new PackMetadataSection(TITLE, new InclusiveRange<>(format));
			} catch (Throwable ignored) {
				return null;
			}
		}
		return null;
	}

	@Override
	public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
		if (type != PackType.SERVER_DATA || !NAMESPACE.equals(id.getNamespace())) return null;
		return classpathResource("data/" + id.getNamespace() + "/" + id.getPath());
	}

	@Override
	public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
		if (type != PackType.SERVER_DATA || !NAMESPACE.equals(namespace)) return;
		if (path == null) path = "";
		if (!path.isEmpty() && !"advancement".equals(path) && !"advancement/".equals(path)) return;
		for (String name : advancementFiles()) {
			String idPath = "advancement/" + name + ".json";
			Identifier id = Identifier.fromNamespaceAndPath(NAMESPACE, idPath);
			IoSupplier<InputStream> resource = classpathResource("data/" + NAMESPACE + "/" + idPath);
			if (resource != null) output.accept(id, resource);
		}
	}

	@Override
	public Set<String> getNamespaces(PackType type) {
		return type == PackType.SERVER_DATA ? Set.of(NAMESPACE) : Set.of();
	}

	@Override
	public void close() {
	}
}
