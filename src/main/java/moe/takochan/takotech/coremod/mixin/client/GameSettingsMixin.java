package moe.takochan.takotech.coremod.mixin.client;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import moe.takochan.takotech.utils.I18nUtils;

@Mixin(GameSettings.class)
public abstract class GameSettingsMixin {

    @Inject(method = "getKeyDisplayString", at = @At("RETURN"), cancellable = true)
    private static void takotech$formatMouseButton(int keyCode, CallbackInfoReturnable<String> cir) {
        if (keyCode >= 0) return;
        if (!I18n.format("key.mouseButton", keyCode + 101)
            .equals(cir.getReturnValue())) return;

        cir.setReturnValue(I18nUtils.keyDisplayName(keyCode));
    }
}
