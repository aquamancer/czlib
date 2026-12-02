package com.aquamancer.czlib.mixin;

import com.aquamancer.czlib.api.ZenithApi;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="net.minecraft.client.world.ClientWorld$ClientEntityHandler")
class EntityTrackerMixin {
    @Inject(method = "startTracking(Lnet/minecraft/entity/Entity;)V",
            at=@At(value="INVOKE", shift=At.Shift.AFTER, target="Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private void onStartTracking(Entity entity, CallbackInfo ci) {
        if (entity instanceof AbstractClientPlayerEntity playerEntity) {
            ZenithApi.getInstance().getPartyManager().setEntity(playerEntity.getName().getString(), playerEntity);
        }
    }
}
