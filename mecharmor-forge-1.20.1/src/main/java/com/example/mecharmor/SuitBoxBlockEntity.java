package com.example.mecharmor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public class SuitBoxBlockEntity extends BlockEntity {
    private static final EquipmentSlot[] ORDER =
            {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

    private UUID owner;
    private int stage;
    private int timer;

    public SuitBoxBlockEntity(BlockPos pos, BlockState state) {
        super(MechArmor.SUIT_BOX_BE.get(), pos, state);
    }

    public void activate(Player player) {
        owner = player.getUUID();
        timer = 0;
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.7F);
    }

    private static Item pieceFor(EquipmentSlot slot) {
        return switch (slot) {
            case FEET -> MechArmor.BOOTS.get();
            case LEGS -> MechArmor.LEGGINGS.get();
            case CHEST -> MechArmor.CHESTPLATE.get();
            default -> MechArmor.HELMET.get();
        };
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SuitBoxBlockEntity box) {
        if (!state.getValue(SuitBoxBlock.ACTIVE) || box.owner == null) return;
        if (++box.timer < 12) return;
        box.timer = 0;

        Player player = level.getPlayerByUUID(box.owner);
        // Owner left, died or walked off: eject the rest of the suit.
        if (player == null || !player.isAlive() || player.isSpectator()
                || player.distanceToSqr(pos.getCenter()) > 36.0D) {
            level.removeBlock(pos, false);
            return;
        }

        EquipmentSlot slot = ORDER[box.stage];
        ItemStack old = player.getItemBySlot(slot);
        ItemStack piece = new ItemStack(pieceFor(slot));
        if (!old.isEmpty() && EnchantmentHelper.hasBindingCurse(old)) {
            // Never strip cursed armour; hand the piece over instead.
            give(player, piece);
        } else {
            player.setItemSlot(slot, piece);
            if (!old.isEmpty()) give(player, old);
        }

        ServerLevel server = (ServerLevel) level;
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                player.getX(), player.getY() + 0.25D + box.stage * 0.5D, player.getZ(),
                20, 0.35D, 0.15D, 0.35D, 0.05D);
        level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.6F, 1.4F);

        box.stage++;
        box.setChanged();
        if (box.stage >= ORDER.length) level.removeBlock(pos, false);
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    public void dropRemaining() {
        // An unused box drops as a box through its loot table instead.
        if (level == null || level.isClientSide || !getBlockState().getValue(SuitBoxBlock.ACTIVE)) return;
        while (stage < ORDER.length) {
            Block.popResource(level, worldPosition, new ItemStack(pieceFor(ORDER[stage++])));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("Stage", stage);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        stage = tag.getInt("Stage");
    }
}
