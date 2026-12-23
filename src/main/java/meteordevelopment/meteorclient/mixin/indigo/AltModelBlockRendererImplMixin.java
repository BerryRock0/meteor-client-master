/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.mixin.indigo;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@SuppressWarnings("UnstableApiUsage")
@Mixin(AltModelBlockRendererImpl.class)
public abstract class AltModelBlockRendererImplMixin {
    @Shadow
    private BlockState blockState;

    @Shadow
    private BlockPos pos;

    @Shadow
    private BlockAndTintGetter level;

    @ModifyReturnValue(method = "shouldCullFace", at = @At("RETURN"))
    private boolean shouldCullFace$xray(boolean original, Direction direction) {
        return original;
    }

    @Inject(method = "transform", at = @At("RETURN"), cancellable = true)
    private void transform$xray(MutableQuadView quad, CallbackInfoReturnable<Boolean> cir) {
    }
}
