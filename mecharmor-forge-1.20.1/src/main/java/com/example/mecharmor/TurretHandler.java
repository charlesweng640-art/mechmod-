package com.example.mecharmor;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;

@Mod.EventBusSubscriber(modid = MechArmor.MODID)
public class TurretHandler {
    public static final String TARGET_TAG = "Target";
    private static final double RANGE = 16.0D;
    private static final float DAMAGE = 5.0F;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || !(player.level() instanceof ServerLevel level)) return;

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.is(MechArmor.CHESTPLATE.get()) || player.tickCount % 5 != 0) return;

        Mob target = null;
        if (player.isAlive() && !player.isSpectator()) {
            target = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RANGE),
                            mob -> isValidTarget(player, mob))
                    .stream()
                    .min(Comparator.comparingDouble(player::distanceToSqr))
                    .orElse(null);
        }

        // Only touch NBT when the target changes; clients read it to aim the model.
        CompoundTag tag = chest.getTag();
        boolean hasOld = tag != null && tag.contains(TARGET_TAG);
        if (target == null) {
            if (hasOld) chest.removeTagKey(TARGET_TAG);
            return;
        }
        if (!hasOld || tag.getInt(TARGET_TAG) != target.getId()) {
            chest.getOrCreateTag().putInt(TARGET_TAG, target.getId());
        }

        if (player.tickCount % 15 == 0 && useAmmo(player)) fire(level, player, target);
    }

    private static boolean isValidTarget(Player player, Mob mob) {
        if (!(mob instanceof Enemy) || !mob.isAlive() || mob.isAlliedTo(player)) return false;
        // Don't provoke endermen, zombified piglins, etc. unless they're already after you.
        if (mob instanceof NeutralMob && mob.getTarget() != player) return false;
        return mob.distanceToSqr(player) <= RANGE * RANGE && player.hasLineOfSight(mob);
    }

    private static boolean useAmmo(Player player) {
        if (player.getAbilities().instabuild) return true;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Items.IRON_NUGGET)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static void fire(ServerLevel level, Player player, Mob target) {
        // Approximate position of the right-shoulder muzzle.
        double yaw = Math.toRadians(player.yBodyRot);
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 muzzle = player.position()
                .add(right.scale(0.4D))
                .add(0, player.getBbHeight() * 0.95D, 0);
        Vec3 path = target.getBoundingBox().getCenter().subtract(muzzle);

        for (double d = 0.5D; d < path.length(); d += 0.5D) {
            Vec3 p = muzzle.add(path.normalize().scale(d));
            level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.8F, 1.6F);
        target.hurt(level.damageSources().playerAttack(player), DAMAGE);
    }
}
