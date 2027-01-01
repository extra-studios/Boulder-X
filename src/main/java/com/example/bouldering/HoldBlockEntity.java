package com.example.bouldering;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockPos;

public class HoldBlockEntity extends BlockEntity {
    /** u is across the wall, v is up, both 0 to 1. turn is in steps of 45 degrees. */
    public record Hold(HoldType type, DyeColor color, float u, float v, int turn) {}

    public final List<Hold> holds = new ArrayList<>();

    public HoldBlockEntity(BlockPos pos, BlockState state) {
        super(Bouldering.PANEL_ENTITY, pos, state);
    }

    public int nearest(float u, float v) {
        int best = -1;
        float distance = Float.MAX_VALUE;
        for (int i = 0; i < holds.size(); i++) {
            float du = holds.get(i).u() - u, dv = holds.get(i).v() - v;
            if (du * du + dv * dv < distance) { distance = du * du + dv * dv; best = i; }
        }
        return best;
    }

    public void sync() {
        markDirty();
        if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        holds.clear();
        NbtList list = nbt.getList("holds", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound tag = list.getCompound(i);
            holds.add(new Hold(HoldType.values()[tag.getInt("type")], DyeColor.byId(tag.getInt("color")),
                    tag.getFloat("u"), tag.getFloat("v"), tag.getInt("turn")));
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (Hold hold : holds) {
            NbtCompound tag = new NbtCompound();
            tag.putInt("type", hold.type().ordinal());
            tag.putInt("color", hold.color().getId());
            tag.putFloat("u", hold.u());
            tag.putFloat("v", hold.v());
            tag.putInt("turn", hold.turn());
            list.add(tag);
        }
        nbt.put("holds", list);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() { return createNbt(); }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
