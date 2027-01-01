package com.example.bouldering.mixin;

import com.example.bouldering.HoldPanelBlock;
import com.example.bouldering.HoldBlockEntity;
import com.example.bouldering.OverhangBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "isClimbing", at = @At("RETURN"), cancellable = true)
    private void bouldering$reachForHolds(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        if (!((Object) this instanceof PlayerEntity player) || player.isSpectator()) return;

        // Reach: a little to each side, and half a block above the head.
        Box box = player.getBoundingBox();
        BlockPos min = new BlockPos(MathHelper.floor(box.minX - 0.4), MathHelper.floor(box.minY),
                MathHelper.floor(box.minZ - 0.4));
        BlockPos max = new BlockPos(MathHelper.floor(box.maxX + 0.4), MathHelper.floor(box.maxY + 0.5),
                MathHelper.floor(box.maxZ + 0.4));

        for (BlockPos pos : BlockPos.iterate(min, max)) {
            var block = player.getWorld().getBlockState(pos).getBlock();
            if ((block instanceof HoldPanelBlock || block instanceof OverhangBlock)
                    && player.getWorld().getBlockEntity(pos) instanceof HoldBlockEntity panel && !panel.holds.isEmpty()) {
                cir.setReturnValue(true);
                return;
            }
        }
    }
}
