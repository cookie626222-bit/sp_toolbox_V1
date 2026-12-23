package me.sptools.mixin;

import me.sptools.Toolbox;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Shadow private int rightClickDelay;

    @Inject(method = "tick", at = @At("TAIL"))
    private void sptoolbox$tick(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        Toolbox.tick(mc);
        if (!Toolbox.fastPlace || !Toolbox.allowed(mc) || mc.player == null) return;
        var held = mc.player.getMainHandItem();
        if (held.is(Items.END_CRYSTAL) || held.is(Items.RESPAWN_ANCHOR) || held.is(Items.GLOWSTONE)) {
            rightClickDelay = 0;
        }
    }
}
