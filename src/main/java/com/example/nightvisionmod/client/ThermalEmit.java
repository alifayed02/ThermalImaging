package com.example.nightvisionmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.ARGB;
import org.joml.Vector3fc;

/**
 * Per-cube thermal emission — moved out of Python because the per-vertex
 * inner loop is the dominant per-frame cost on mob renders.
 *
 * Each cube emits 6 polygons × 4 vertices = 24 VertexConsumer call
 * sequences (addVertex, setColor, setUv, setOverlay, setLight,
 * setNormal). In Python that was ~150 polyglot crossings per cube;
 * here it's a single Java call from Python (one crossing per cube)
 * plus pure-JVM execution of the loop. ~10× reduction at typical mob
 * counts.
 *
 * Python (humanoid_thermal.py / generic_thermal.py) still owns the
 * tree walk and per-part color/anchor selection — those are per-part
 * decisions where the per-mob crossing count is small and the table
 * lookups (_NAMED_HEATS, _HEAD/_BODY/_LIMB) belong with the rest of
 * the heat-tier domain knowledge.
 *
 * ANCHOR MODES (mirror thermal_emit.py — kept identical so the visual
 * output is unchanged):
 *   ANCHOR_CENTER — biased centroid; shifts along the longest axis
 *                   toward the pivot end of the cube to break the
 *                   face-symmetry that would otherwise produce
 *                   uniform-color faces.
 *   ANCHOR_PIVOT  — part-local origin (0,0,0). Heat enters at the
 *                   body-attachment joint and fades distally along
 *                   the limb.
 */
public final class ThermalEmit {
    public static final int ANCHOR_CENTER = 0;
    public static final int ANCHOR_PIVOT = 1;

    private ThermalEmit() {}

    public static void emitCubeUniform(
            ModelPart.Cube cube,
            PoseStack.Pose pose,
            VertexConsumer consumer,
            int light,
            int overlay,
            int color
    ) {
        cube.compile(pose, consumer, light, overlay, color);
    }

    public static void emitCubeGradient(
            ModelPart.Cube cube,
            PoseStack.Pose pose,
            VertexConsumer consumer,
            int light,
            int overlay,
            int hotArgb,
            int coolArgb,
            int anchorMode,
            float gamma
    ) {
        final float minX = cube.minX;
        final float minY = cube.minY;
        final float minZ = cube.minZ;
        final float maxX = cube.maxX;
        final float maxY = cube.maxY;
        final float maxZ = cube.maxZ;

        float ax;
        float ay;
        float az;
        if (anchorMode == ANCHOR_PIVOT) {
            ax = 0f;
            ay = 0f;
            az = 0f;
        } else {
            float cx = (minX + maxX) * 0.5f;
            float cy = (minY + maxY) * 0.5f;
            float cz = (minZ + maxZ) * 0.5f;
            float extX = maxX - minX;
            float extY = maxY - minY;
            float extZ = maxZ - minZ;
            float bias = 0.5f;
            if (extY >= extX && extY >= extZ) {
                float shift = bias * 0.5f * extY;
                cy = (Math.abs(minY) <= Math.abs(maxY)) ? cy - shift : cy + shift;
            } else if (extX >= extZ) {
                float shift = bias * 0.5f * extX;
                cx = (Math.abs(minX) <= Math.abs(maxX)) ? cx - shift : cx + shift;
            } else {
                float shift = bias * 0.5f * extZ;
                cz = (Math.abs(minZ) <= Math.abs(maxZ)) ? cz - shift : cz + shift;
            }
            ax = cx;
            ay = cy;
            az = cz;
        }

        final float rdx = Math.max(maxX - ax, ax - minX);
        final float rdy = Math.max(maxY - ay, ay - minY);
        final float rdz = Math.max(maxZ - az, az - minZ);
        final float radius = (float) Math.sqrt(rdx * rdx + rdy * rdy + rdz * rdz);
        if (radius <= 0.0001f) {
            // Degenerate cube — fall back to uniform hot, no falloff possible.
            cube.compile(pose, consumer, light, overlay, hotArgb);
            return;
        }
        final float invRadius = 1.0f / radius;

        for (ModelPart.Polygon polygon : cube.polygons) {
            Vector3fc normal = polygon.normal();
            for (ModelPart.Vertex vertex : polygon.vertices()) {
                float vx = vertex.x();
                float vy = vertex.y();
                float vz = vertex.z();
                float dx = vx - ax;
                float dy = vy - ay;
                float dz = vz - az;
                float t = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * invRadius;
                if (t > 1f) {
                    t = 1f;
                } else if (t < 0f) {
                    t = 0f;
                }
                t = (float) Math.pow(t, gamma);
                int color = ARGB.srgbLerp(t, hotArgb, coolArgb);

                consumer.addVertex(pose, vx / 16f, vy / 16f, vz / 16f);
                consumer.setColor(color);
                consumer.setUv(vertex.u(), vertex.v());
                consumer.setOverlay(overlay);
                consumer.setLight(light);
                consumer.setNormal(pose, normal);
            }
        }
    }
}
