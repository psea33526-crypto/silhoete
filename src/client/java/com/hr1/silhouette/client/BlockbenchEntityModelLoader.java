package com.hr1.silhouette.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

final class BlockbenchEntityModelLoader {
    private BlockbenchEntityModelLoader() {
    }

    static LayerDefinition load(String resourcePath, int fallbackTextureWidth, int fallbackTextureHeight) throws IOException {
        InputStream stream = BlockbenchEntityModelLoader.class.getResourceAsStream(resourcePath);
        if (stream == null) {
            throw new IOException("Missing Blockbench resource: " + resourcePath);
        }

        try (InputStream input = stream; InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            int textureWidth = readInt(root, "texture_width", readNestedInt(root, "resolution", "width", fallbackTextureWidth), fallbackTextureWidth);
            int textureHeight = readInt(root, "texture_height", readNestedInt(root, "resolution", "height", fallbackTextureHeight), fallbackTextureHeight);

            MeshDefinition mesh = new MeshDefinition();
            PartDefinition rootPart = mesh.getRoot();

            JsonArray elements = getArray(root, "elements");
            if (elements != null) {
                int index = 0;
                for (JsonElement elementValue : elements) {
                    if (!elementValue.isJsonObject()) {
                        continue;
                    }

                    JsonObject element = elementValue.getAsJsonObject();
                    JsonArray from = getArray(element, "from");
                    JsonArray to = getArray(element, "to");
                    if (from == null || to == null || from.size() < 3 || to.size() < 3) {
                        continue;
                    }

                    float fromX = from.get(0).getAsFloat();
                    float fromY = from.get(1).getAsFloat();
                    float fromZ = from.get(2).getAsFloat();
                    float toX = to.get(0).getAsFloat();
                    float toY = to.get(1).getAsFloat();
                    float toZ = to.get(2).getAsFloat();

                    float originX = 0.0F;
                    float originY = 0.0F;
                    float originZ = 0.0F;
                    JsonArray origin = getArray(element, "origin");
                    if (origin != null && origin.size() >= 3) {
                        originX = origin.get(0).getAsFloat();
                        originY = origin.get(1).getAsFloat();
                        originZ = origin.get(2).getAsFloat();
                    }

                    float rotationX = 0.0F;
                    float rotationY = 0.0F;
                    float rotationZ = 0.0F;
                    JsonElement rotationValue = element.get("rotation");
                    if (rotationValue != null && rotationValue.isJsonArray()) {
                        JsonArray rotation = rotationValue.getAsJsonArray();
                        if (rotation.size() >= 3) {
                            rotationX = rotation.get(0).getAsFloat();
                            rotationY = rotation.get(1).getAsFloat();
                            rotationZ = rotation.get(2).getAsFloat();
                        }
                    } else if (rotationValue != null && rotationValue.isJsonObject()) {
                        JsonObject rotation = rotationValue.getAsJsonObject();
                        rotationX = readFloat(rotation, "x", 0.0F);
                        rotationY = readFloat(rotation, "y", 0.0F);
                        rotationZ = readFloat(rotation, "z", 0.0F);
                        if (rotation.has("angle") && rotation.has("axis")) {
                            float angle = rotation.get("angle").getAsFloat();
                            String axis = rotation.get("axis").getAsString();
                            rotationX = "x".equalsIgnoreCase(axis) ? angle : 0.0F;
                            rotationY = "y".equalsIgnoreCase(axis) ? angle : 0.0F;
                            rotationZ = "z".equalsIgnoreCase(axis) ? angle : 0.0F;
                        }
                    }

                    float boxX = Math.min(fromX, toX) - originX;
                    float boxY = Math.min(fromY, toY) - originY;
                    float boxZ = Math.min(fromZ, toZ) - originZ;
                    float sizeX = Math.abs(toX - fromX);
                    float sizeY = Math.abs(toY - fromY);
                    float sizeZ = Math.abs(toZ - fromZ);

                    CubeListBuilder cube = CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(boxX, boxY, boxZ, sizeX, sizeY, sizeZ);

                    String partName = "bbcube_" + index++;
                    PartPose pose = rotationX == 0.0F && rotationY == 0.0F && rotationZ == 0.0F
                        ? PartPose.offset(originX, originY, originZ)
                        : PartPose.offsetAndRotation(originX, originY, originZ, degToRad(rotationX), degToRad(rotationY), degToRad(rotationZ));
                    rootPart.addOrReplaceChild(partName, cube, pose);
                }
            }

            return LayerDefinition.create(mesh, textureWidth, textureHeight);
        }
    }

    private static JsonArray getArray(JsonObject object, String key) {
        JsonElement element = object.get(key);
        return element != null && element.isJsonArray() ? element.getAsJsonArray() : null;
    }

    private static int readInt(JsonObject object, String key, int value, int fallback) {
        return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsInt() : value != 0 ? value : fallback;
    }

    private static int readNestedInt(JsonObject object, String parentKey, String childKey, int fallback) {
        JsonElement parent = object.get(parentKey);
        if (parent != null && parent.isJsonObject()) {
            JsonObject nested = parent.getAsJsonObject();
            if (nested.has(childKey) && nested.get(childKey).isJsonPrimitive()) {
                return nested.get(childKey).getAsInt();
            }
        }

        return fallback;
    }

    private static float readFloat(JsonObject object, String key, float fallback) {
        return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsFloat() : fallback;
    }

    private static float degToRad(float degrees) {
        return degrees * 0.017453292F;
    }
}
