package com.example.mecharmor.client;

import com.example.mecharmor.TurretHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

public class MechArmorModel extends HumanoidModel<LivingEntity> {
    private static final Map<EquipmentSlot, MechArmorModel> CACHE = new EnumMap<>(EquipmentSlot.class);

    private final ModelPart mount;
    private final ModelPart gun;

    private MechArmorModel(ModelPart root, EquipmentSlot slot) {
        super(root);
        mount = slot == EquipmentSlot.CHEST ? body.getChild("turret") : null;
        gun = mount != null ? mount.getChild("gun") : null;
    }

    public static ModelLayerLocation layer(EquipmentSlot slot) {
        return new ModelLayerLocation(new ResourceLocation("mecharmor", "mech_" + slot.getName()), "main");
    }

    public static MechArmorModel get(LivingEntity wearer, ItemStack stack, EquipmentSlot slot) {
        MechArmorModel model = CACHE.computeIfAbsent(slot,
                s -> new MechArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(layer(s)), s));
        if (model.mount != null) model.aim(wearer, stack);
        return model;
    }

    private void aim(LivingEntity wearer, ItemStack stack) {
        mount.yRot = 0;
        gun.xRot = 0;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TurretHandler.TARGET_TAG)) return;
        Entity target = wearer.level().getEntity(tag.getInt(TurretHandler.TARGET_TAG));
        if (target == null || !target.isAlive()) return;

        Vec3 d = target.getBoundingBox().getCenter()
                .subtract(wearer.position().add(0, wearer.getBbHeight() * 0.95D, 0));
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        mount.yRot = Mth.wrapDegrees(yaw - wearer.yBodyRot) * Mth.DEG_TO_RAD;
        gun.xRot = (float) -Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z));
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z,
                                       float w, float h, float d, float inflate) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d, new CubeDeformation(inflate));
    }

    public static LayerDefinition create(EquipmentSlot slot) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        // Start with every standard part empty, then fill in only what this slot shows.
        PartDefinition head = part(root, "head", CubeListBuilder.create(), 0, 0, 0);
        part(root, "hat", CubeListBuilder.create(), 0, 0, 0);
        PartDefinition body = part(root, "body", CubeListBuilder.create(), 0, 0, 0);
        PartDefinition rightArm = part(root, "right_arm", CubeListBuilder.create(), -5, 2, 0);
        PartDefinition leftArm = part(root, "left_arm", CubeListBuilder.create(), 5, 2, 0);
        PartDefinition rightLeg = part(root, "right_leg", CubeListBuilder.create(), -1.9F, 12, 0);
        PartDefinition leftLeg = part(root, "left_leg", CubeListBuilder.create(), 1.9F, 12, 0);

        switch (slot) {
            case HEAD -> {
                head = part(root, "head", box(0, 0, -4, -8, -4, 8, 8, 8, 1.0F), 0, 0, 0);
                head.addOrReplaceChild("crest", box(0, 42, -1, -10, -4, 2, 1, 8, 0), PartPose.ZERO);
            }
            case CHEST -> {
                body = part(root, "body", box(16, 16, -4, 0, -2, 8, 12, 4, 1.01F), 0, 0, 0);
                body.addOrReplaceChild("plate", box(0, 32, -4, 1, -4, 8, 6, 1, 0), PartPose.ZERO);
                body.addOrReplaceChild("pack", box(20, 32, -3, 1, 3, 6, 7, 2, 0), PartPose.ZERO);
                PartDefinition turret = body.addOrReplaceChild("turret",
                        box(22, 42, -1.5F, -0.5F, -1.5F, 3, 2, 3, 0), PartPose.offset(-6.5F, -3, 0));
                PartDefinition gun = turret.addOrReplaceChild("gun",
                        box(36, 42, -1.5F, -1.5F, -2, 3, 3, 4, 0), PartPose.offset(0, -2, 0));
                gun.addOrReplaceChild("barrel", box(0, 52, -0.5F, -0.5F, -8, 1, 1, 6, 0), PartPose.ZERO);
                gun.addOrReplaceChild("sensor", box(16, 52, -0.5F, -2.5F, -1, 1, 1, 1, 0), PartPose.ZERO);

                rightArm = part(root, "right_arm", box(40, 16, -3, -2, -2, 4, 12, 4, 0.75F), -5, 2, 0);
                leftArm = root.addOrReplaceChild("left_arm",
                        CubeListBuilder.create().texOffs(40, 16).mirror()
                                .addBox(-1, -2, -2, 4, 12, 4, new CubeDeformation(0.75F)),
                        PartPose.offset(5, 2, 0));
                rightArm.addOrReplaceChild("pauldron", box(38, 32, -3.5F, -3.5F, -3, 5, 3, 6, 0), PartPose.ZERO);
                leftArm.addOrReplaceChild("pauldron", box(38, 32, -1.5F, -3.5F, -3, 5, 3, 6, 0), PartPose.ZERO);
            }
            case LEGS -> {
                part(root, "body", box(16, 16, -4, 0, -2, 8, 12, 4, 0.5F), 0, 0, 0);
                rightLeg = part(root, "right_leg", box(0, 16, -2, 0, -2, 4, 12, 4, 0.49F), -1.9F, 12, 0);
                leftLeg = part(root, "left_leg", box(0, 16, -2, 0, -2, 4, 12, 4, 0.48F), 1.9F, 12, 0);
                rightLeg.addOrReplaceChild("knee", box(22, 52, -1.5F, 4, -3.5F, 3, 3, 1, 0), PartPose.ZERO);
                leftLeg.addOrReplaceChild("knee", box(22, 52, -1.5F, 4, -3.5F, 3, 3, 1, 0), PartPose.ZERO);
            }
            case FEET -> {
                rightLeg = part(root, "right_leg", box(0, 16, -2, 7, -2, 4, 5, 4, 1.0F), -1.9F, 12, 0);
                leftLeg = part(root, "left_leg", box(0, 16, -2, 7, -2, 4, 5, 4, 0.99F), 1.9F, 12, 0);
                rightLeg.addOrReplaceChild("toe", box(32, 52, -2, 11, -4, 4, 2, 1, 0), PartPose.ZERO);
                leftLeg.addOrReplaceChild("toe", box(32, 52, -2, 11, -4, 4, 2, 1, 0), PartPose.ZERO);
            }
            default -> { }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static PartDefinition part(PartDefinition root, String name, CubeListBuilder cubes,
                                       float x, float y, float z) {
        return root.addOrReplaceChild(name, cubes, PartPose.offset(x, y, z));
    }
}
