package com.example.bouldering;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** Right-click a hold to make it bigger, sneak to make it smaller. */
public class ResizeWandItem extends Item {
    public ResizeWandItem() {
        super(new Item.Settings().maxCount(1));
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        if (!(world.getBlockEntity(pos) instanceof HoldBlockEntity panel)) return ActionResult.PASS;
        if (world.isClient) return ActionResult.SUCCESS;

        float u = HoldPanelBlock.across(panel.getCachedState().get(HoldPanelBlock.FACING), pos, context.getHitPos());
        int i = panel.nearest(u, (float) (context.getHitPos().y - pos.getY()));
        if (i < 0) return ActionResult.PASS;

        PlayerEntity player = context.getPlayer();
        float step = player != null && player.isSneaking() ? -.25f : .25f;
        HoldBlockEntity.Hold old = panel.holds.get(i);
        float size = MathHelper.clamp(old.size() + step, .5f, 2.5f);
        panel.holds.set(i, new HoldBlockEntity.Hold(old.type(), old.color(), old.u(), old.v(), old.turn(), size));
        panel.sync();
        if (player != null) player.sendMessage(Text.literal("Size " + Math.round(size * 100) + "%"), true);
        return ActionResult.SUCCESS;
    }
}
