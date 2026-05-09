package com.example.nightvisionmod.client;

import com.example.nightvisionmod.mixin.ModelPartAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.ARGB;

public final class ThermalModelRenderer {
    private static final int HEAD_HOT = ARGB.color(0xFF, 0xFF, 0x10, 0x10);
    private static final int HEAD_COOL = ARGB.color(0xFF, 0xFF, 0x90, 0x30);
    private static final int BODY_HOT = ARGB.color(0xFF, 0xFF, 0x00, 0x00);
    private static final int BODY_COOL = ARGB.color(0xFF, 0xFF, 0x80, 0x20);
    private static final int LIMB_HOT = ARGB.color(0xFF, 0xFF, 0x60, 0x20);
    private static final int LIMB_COOL = ARGB.color(0xFF, 0x80, 0x80, 0x90);
    private static final int HAT_COOL = ARGB.color(0xFF, 0x60, 0x80, 0xB0);

    private static final Heat BODY = new Heat(BODY_HOT, BODY_COOL, ThermalEmit.ANCHOR_CENTER);
    private static final Heat HEAD = new Heat(HEAD_HOT, HEAD_COOL, ThermalEmit.ANCHOR_CENTER);
    private static final Heat LIMB = new Heat(LIMB_HOT, LIMB_COOL, ThermalEmit.ANCHOR_PIVOT);

    private static final Map<String, Heat> NAMED_HEATS = Map.ofEntries(
            Map.entry("head", HEAD),
            Map.entry("head_parts", HEAD),
            Map.entry("center_head", HEAD),
            Map.entry("left_head", HEAD),
            Map.entry("right_head", HEAD),
            Map.entry("neck", HEAD),
            Map.entry("body", BODY),
            Map.entry("body0", BODY),
            Map.entry("body1", BODY),
            Map.entry("upper_body", BODY),
            Map.entry("lower_body", BODY),
            Map.entry("inside_cube", BODY),
            Map.entry("wind_body", BODY),
            Map.entry("bone", BODY),
            Map.entry("ribcage", BODY),
            Map.entry("shoulders", BODY),
            Map.entry("lid", BODY),
            Map.entry("cube", BODY),
            Map.entry("right_hind_leg", LIMB),
            Map.entry("left_hind_leg", LIMB),
            Map.entry("right_front_leg", LIMB),
            Map.entry("left_front_leg", LIMB),
            Map.entry("right_leg", LIMB),
            Map.entry("left_leg", LIMB),
            Map.entry("right_arm", LIMB),
            Map.entry("left_arm", LIMB),
            Map.entry("right_wing", LIMB),
            Map.entry("left_wing", LIMB),
            Map.entry("right_middle_hind_leg", LIMB),
            Map.entry("left_middle_hind_leg", LIMB),
            Map.entry("right_middle_front_leg", LIMB),
            Map.entry("left_middle_front_leg", LIMB),
            Map.entry("tail", LIMB),
            Map.entry("backlegs", LIMB)
    );

    private ThermalModelRenderer() {}

    public static boolean render(Model<?> model, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {
        if (!ThermalState.hasNightVision() || color != ThermalState.THERMAL_MOB_TINT) {
            return false;
        }
        if (model instanceof HumanoidModel<?> humanoid) {
            renderHumanoid(humanoid, poseStack, buffer, light, overlay);
        } else {
            walkGradient(model.root(), "", poseStack, buffer, light, overlay, BODY, 1.8f);
        }
        return true;
    }

    private static void renderHumanoid(HumanoidModel<?> model, PoseStack poseStack, VertexConsumer buffer, int light, int overlay) {
        boolean metalHead = false;
        boolean metalChest = false;
        boolean metalLegs = false;
        boolean metalFeet = false;
        LivingEntityRenderState state = ThermalRenderState.get();
        if (state instanceof HumanoidRenderState humanoidState) {
            metalHead = ThermalArmor.isMetalArmor(humanoidState.headEquipment);
            metalChest = ThermalArmor.isMetalArmor(humanoidState.chestEquipment);
            metalLegs = ThermalArmor.isMetalArmor(humanoidState.legsEquipment);
            metalFeet = ThermalArmor.isMetalArmor(humanoidState.feetEquipment);
        }

        boolean blockedHead = metalHead;
        boolean blockedBody = metalChest || metalLegs;
        boolean blockedArms = metalChest;
        boolean blockedLegs = metalLegs || metalFeet;

        renderHeadAndHat(model, poseStack, buffer, light, overlay, blockedHead);
        renderPart(model.body, poseStack, buffer, light, overlay, BODY_HOT, BODY_COOL, ThermalEmit.ANCHOR_CENTER, 2.0f, blockedBody, null);
        renderPart(model.rightArm, poseStack, buffer, light, overlay, LIMB_HOT, LIMB_COOL, ThermalEmit.ANCHOR_PIVOT, 1.6f, blockedArms, null);
        renderPart(model.leftArm, poseStack, buffer, light, overlay, LIMB_HOT, LIMB_COOL, ThermalEmit.ANCHOR_PIVOT, 1.6f, blockedArms, null);
        renderPart(model.rightLeg, poseStack, buffer, light, overlay, LIMB_HOT, LIMB_COOL, ThermalEmit.ANCHOR_PIVOT, 1.6f, blockedLegs, null);
        renderPart(model.leftLeg, poseStack, buffer, light, overlay, LIMB_HOT, LIMB_COOL, ThermalEmit.ANCHOR_PIVOT, 1.6f, blockedLegs, null);
    }

    private static void renderHeadAndHat(HumanoidModel<?> model, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, boolean blocked) {
        renderPart(model.head, poseStack, buffer, light, overlay, HEAD_HOT, HEAD_COOL, ThermalEmit.ANCHOR_CENTER, 2.0f, blocked, "hat");
        poseStack.pushPose();
        model.head.translateAndRotate(poseStack);
        walkUniform(model.hat, poseStack, buffer, light, overlay, HAT_COOL);
        poseStack.popPose();
    }

    private static void renderPart(ModelPart part, PoseStack poseStack, VertexConsumer buffer, int light, int overlay,
            int hot, int cool, int anchor, float gamma, boolean blocked, String skipChild) {
        if (blocked) {
            walkUniform(part, poseStack, buffer, light, overlay, HAT_COOL, skipChild);
        } else {
            walkGradient(part, poseStack, buffer, light, overlay, new Heat(hot, cool, anchor), gamma, skipChild);
        }
    }

    private static void walkGradient(ModelPart part, String name, PoseStack poseStack, VertexConsumer buffer, int light,
            int overlay, Heat inherited, float gamma) {
        Heat heat = NAMED_HEATS.getOrDefault(name, inherited);
        walkGradient(part, poseStack, buffer, light, overlay, heat, gamma, null);
    }

    private static void walkGradient(ModelPart part, PoseStack poseStack, VertexConsumer buffer, int light,
            int overlay, Heat heat, float gamma, String skipChild) {
        if (!part.visible) {
            return;
        }
        ModelPartAccessor accessor = (ModelPartAccessor) (Object) part;
        if (accessor.nightvisionmod$cubes().isEmpty() && accessor.nightvisionmod$children().isEmpty()) {
            return;
        }
        poseStack.pushPose();
        part.translateAndRotate(poseStack);
        if (!part.skipDraw) {
            PoseStack.Pose pose = poseStack.last();
            for (ModelPart.Cube cube : accessor.nightvisionmod$cubes()) {
                ThermalEmit.emitCubeGradient(cube, pose, buffer, light, overlay, heat.hot, heat.cool, heat.anchor, gamma);
            }
        }
        for (Map.Entry<String, ModelPart> child : accessor.nightvisionmod$children().entrySet()) {
            if (!child.getKey().equals(skipChild)) {
                Heat childHeat = NAMED_HEATS.getOrDefault(child.getKey(), heat);
                walkGradient(child.getValue(), poseStack, buffer, light, overlay, childHeat, gamma, null);
            }
        }
        poseStack.popPose();
    }

    private static void walkUniform(ModelPart part, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {
        walkUniform(part, poseStack, buffer, light, overlay, color, null);
    }

    private static void walkUniform(ModelPart part, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color, String skipChild) {
        if (!part.visible) {
            return;
        }
        ModelPartAccessor accessor = (ModelPartAccessor) (Object) part;
        poseStack.pushPose();
        part.translateAndRotate(poseStack);
        if (!part.skipDraw) {
            PoseStack.Pose pose = poseStack.last();
            for (ModelPart.Cube cube : accessor.nightvisionmod$cubes()) {
                ThermalEmit.emitCubeUniform(cube, pose, buffer, light, overlay, color);
            }
        }
        for (Map.Entry<String, ModelPart> child : accessor.nightvisionmod$children().entrySet()) {
            if (!child.getKey().equals(skipChild)) {
                walkUniform(child.getValue(), poseStack, buffer, light, overlay, color, null);
            }
        }
        poseStack.popPose();
    }

    private record Heat(int hot, int cool, int anchor) {}
}
