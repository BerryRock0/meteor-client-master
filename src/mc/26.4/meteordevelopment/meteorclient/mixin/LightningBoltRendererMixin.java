/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.LightningBoltRenderer;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The arguments of LightningBoltRenderer#quad are not the same in every version, so this
 * injection lives in the version tree instead of the shared sources.
 *
 * @author Walaryne
 */
@Mixin(LightningBoltRenderer.class)
public abstract class LightningBoltRendererMixin {
    @Inject(method = "quad", at = @At(value = "HEAD"), cancellable = true)
    private static void onSetLightningVertex(Matrix4fc pose, VertexConsumer buffer, float xo0, float zo0, float xo1, float zo1, int h, float rr1, float rr2, boolean px1, boolean pz1, boolean px2, boolean pz2, CallbackInfo ci) {
    }
}
