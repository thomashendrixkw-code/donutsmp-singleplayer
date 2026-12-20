package com.donutsp.client.mixin;

import com.donutsp.config.ConfigManager;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Why a mixin: vanilla never shows the tab list in singleplayer when you are alone
 * ({@code isLocalServer() && players <= 1}). There is no Fabric API hook for that check, so we make
 * {@code isLocalServer()} read as false inside {@code Gui#renderTabList} when the DonutSMP tab list
 * is enabled. Uses MixinExtras (bundled with Fabric Loader).
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@ModifyExpressionValue(method = "renderTabList",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isLocalServer()Z"))
	private boolean donutsp$showTabListInSingleplayer(boolean original) {
		return original && !ConfigManager.get().polish.tabList;
	}
}
