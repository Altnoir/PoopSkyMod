package com.altnoir.poopsky.content;

import com.altnoir.poopsky.PoopSky;
import com.google.common.collect.ImmutableList;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.resource.ListenerKey;

import java.io.Reader;
import java.util.*;

public class FlyTypeManager extends SimplePreparableReloadListener<Map<Identifier, JsonElement>> {

    public static final FlyTypeManager INSTANCE = new FlyTypeManager();
    public static final ListenerKey<FlyTypeManager> LISTENER_KEY = ListenerKey.create(PoopSky.loc("fly_types"));

    private List<FlyTypeDefinition> dataPackFlyTypes = defaultDefinitions(FlyType.FLY_TYPES);
    private List<FlyTypeDefinition> kubeJsFlyTypes = List.of();
    private volatile Snapshot snapshot = buildSnapshot();

    public FlyTypeManager() {
    }

    @Override
    protected Map<Identifier, JsonElement> prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<Identifier, JsonElement> resultMap = new HashMap<>();

        // 查找所有数据包中 poopsky_data/ 目录下的 fly_types.json
        Map<Identifier, Resource> allResources = resourceManager.listResources("poopsky_data",
                location -> location.getPath().endsWith("fly_types.json"));

        for (Map.Entry<Identifier, Resource> entry : allResources.entrySet()) {
            Identifier location = entry.getKey();

            // 获取同一路径下所有数据包版本的列表（从低优先级到高优先级）
            List<Resource> resourceStack = resourceManager.getResourceStack(location);

            // 按优先级顺序合并
            JsonArray mergedArray = new JsonArray();

            for (Resource resource : resourceStack) {
                try (Reader reader = resource.openAsReader()) {
                    JsonElement element = JsonParser.parseReader(reader);

                    boolean replace;
                    JsonArray values = null;

                    if (element.isJsonObject()) {
                        JsonObject obj = element.getAsJsonObject();
                        // replace 字段可选，默认为 false（追加模式）
                        replace = obj.has("replace") && obj.get("replace").getAsBoolean();
                        if (obj.has("values") && obj.get("values").isJsonArray()) {
                            values = obj.get("values").getAsJsonArray();
                        }
                    } else if (element.isJsonArray()) {
                        // 向后兼容：纯数组格式视为 replace=true（完全替换）
                        replace = true;
                        values = element.getAsJsonArray();
                    } else {
                        continue;
                    }

                    if (values != null) {
                        if (replace) {
                            mergedArray = new JsonArray();
                        }
                        for (JsonElement val : values) {
                            if (val.isJsonPrimitive()) {
                                mergedArray.add(val.getAsString());
                            }
                        }
                    }
                } catch (Exception e) {
                    PoopSky.LOGGER.error("Error loading fly_types from resource {}: {}", location, e.getMessage());
                }
            }

            // 构造结果 key：去掉目录前缀和 .json 后缀
            String path = location.getPath();
            String key = path.substring("poopsky_data/".length(), path.length() - ".json".length());
            resultMap.put(Identifier.fromNamespaceAndPath(location.getNamespace(), key), mergedArray);
        }

        return resultMap;
    }

    @Override
    protected synchronized void apply(Map<Identifier, JsonElement> resources, ResourceManager resourceManager, ProfilerFiller profiler) {
        ImmutableList.Builder<String> builder = ImmutableList.builder();
        for (var entry : resources.entrySet()) {
            if ("fly_types".equals(entry.getKey().getPath())) {
                JsonElement value = entry.getValue();
                if (value != null && value.isJsonArray()) {
                    for (JsonElement element : value.getAsJsonArray()) {
                        if (element.isJsonPrimitive()) {
                            builder.add(element.getAsString());
                        }
                    }
                }
                break;
            }
        }
        List<String> loaded = builder.build();
        if (loaded.isEmpty()) {
            loaded = FlyType.FLY_TYPES;
        }
        this.dataPackFlyTypes = defaultDefinitions(loaded);
        snapshot = buildSnapshot();
        PoopSky.LOGGER.info("Loaded {} fly types from data pack", loaded.size());
    }

    public List<String> getFlyTypes() {
        return snapshot.ids();
    }

    public List<FlyTypeDefinition> getDefinitions() {
        return snapshot.definitions();
    }

    Map<String, FlyType.Type> types() {
        return snapshot.types();
    }

    // Publish all views together so readers never observe a partially rebuilt registry.
    private record Snapshot(List<String> ids, List<FlyTypeDefinition> definitions,
                            Map<String, FlyTypeDefinition> byId, Map<String, Integer> indices,
                            Map<String, FlyType.Type> types) {}

    private Snapshot buildSnapshot() {
        Map<String, FlyTypeDefinition> combined = new LinkedHashMap<>();
        for (FlyTypeDefinition definition : dataPackFlyTypes) {
            combined.putIfAbsent(definition.id(), definition);
        }
        for (FlyTypeDefinition definition : kubeJsFlyTypes) {
            combined.put(definition.id(), definition);
        }
        Map<String, Integer> indices = new HashMap<>();
        Map<String, FlyType.Type> types = new LinkedHashMap<>();
        for (String id : combined.keySet()) {
            indices.put(id, indices.size());
            types.put(id, new FlyType.Type(id));
        }
        return new Snapshot(List.copyOf(combined.keySet()), List.copyOf(combined.values()),
                Map.copyOf(combined), Map.copyOf(indices), Collections.unmodifiableMap(types));
    }

    public int size() {
        return getFlyTypes().size();
    }

    public int getIndex(String id) {
        return id == null ? 0 : snapshot.indices().getOrDefault(id, 0);
    }

    public synchronized void replaceKubeJsDefinitions(Collection<FlyTypeDefinition> definitions) {
        this.kubeJsFlyTypes = List.copyOf(definitions);
        snapshot = buildSnapshot();
    }

    public FlyTypeDefinition getDefinition(String id) {
        return id == null ? null : snapshot.byId().get(id);
    }

    public boolean isValid(String id) {
        return getDefinition(id) != null;
    }

    private static List<FlyTypeDefinition> defaultDefinitions(List<String> ids) {
        return ids.stream().map(FlyTypeDefinition::defaultOf).toList();
    }
}
