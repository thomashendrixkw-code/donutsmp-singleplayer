package com.donutsp.mixin;

import com.donutsp.common.Profile;
import com.donutsp.config.ConfigManager;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Why a mixin: Fabric API has no hook for a player's display name. Vanilla builds advancement,
 * death and join/leave messages from {@code Player#getDisplayName()}, which wraps
 * {@code getName()} with team colours and a hover card. We swap only that inner name, on the
 * server side, for the configured username, so every server message shows it and the rest of the
 * vanilla formatting stays. Your real account name, UUID and saves are untouched.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@ModifyExpressionValue(method = "getDisplayName",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getName()Lnet/minecraft/network/chat/Component;"))
	private Component donutsp$useConfiguredUsername(Component original) {
		if ((Object) this instanceof ServerPlayer player && ConfigManager.get().polish.chatUsesUsername) {
			String username = Profile.username(player);
			if (!username.equals(original.getString())) {
				return Component.literal(username);
			}
		}
		return original;
	}
}
