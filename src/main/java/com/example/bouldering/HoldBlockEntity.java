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
    public record Hold(HoldType type, DyeColor color, float u, float v, int turn, float size) {}

    /** Where a hold has been unbolted. */
    public record Hole(float u, float v) {}

    public final List<Hole> holes = new ArrayList<>();

    /** Takes a hold off the wall and leaves its bolt hole behind. */
    public Hold unbolt(int i) {
        Hold hold = holds.remove(i);
        holes.removeIf(h -> Math.hypot(h.u() - hold.u(), h.v() - hold.v()) < .06);
        holes.add(new Hole(hold.u(), hold.v()));
        if (holes.size() > 24) holes.remove(0);
        return hold;
    }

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
        holes.clear();
        NbtList drilled = nbt.getList("holes", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < drilled.size(); i++) {
            holes.add(new Hole(drilled.getCompound(i).getFloat("u"), drilled.getCompound(i).getFloat("v")));
        }
        NbtList list = nbt.getList("holds", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound tag = list.getCompound(i);
            holds.add(new Hold(HoldType.values()[tag.getInt("type")], DyeColor.byId(tag.getInt("color")),
                    tag.getFloat("u"), tag.getFloat("v"), tag.getInt("turn"),
                    tag.contains("size") ? tag.getFloat("size") : 1f));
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
            tag.putFloat("size", hold.size());
            list.add(tag);
        }
        nbt.put("holds", list);
        NbtList drilled = new NbtList();
        for (Hole hole : holes) {
            NbtCompound tag = new NbtCompound();
            tag.putFloat("u", hole.u());
            tag.putFloat("v", hole.v());
            drilled.add(tag);
        }
        nbt.put("holes", drilled);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() { return createNbt(); }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
