package com.donutsp.client.mixin;

import com.donutsp.common.Profile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Why a mixin: Fabric API has no hook for the name drawn in the tab list. This replaces the name of
 * YOUR entry (matched by UUID) with the configured username; other entries are untouched.
 */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
	@Inject(method = "getNameForDisplay", at = @At("HEAD"), cancellable = true)
	private void donutsp$useConfiguredName(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.hasSingleplayerServer() && info.getProfile().id().equals(mc.player.getUUID())) {
			cir.setReturnValue(Component.literal(Profile.username(info.getProfile().name())));
		}
	}
}
