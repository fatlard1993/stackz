package com.justfatlard.stackz.mixin;

import com.justfatlard.stackz.ClientView;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every item that crosses the network, both ways: ItemStack.createOptionalStreamCodec's codec,
 * which the trusted, untrusted and non-optional item codecs all go through. See ClientView.
 */
@Mixin(targets = "net.minecraft.world.item.ItemStack$1")
public abstract class ItemStackStreamCodecMixin {
	@SuppressWarnings("unchecked")
	private StreamCodec<RegistryFriendlyByteBuf, ItemStack> stackz$self() {
		return (StreamCodec<RegistryFriendlyByteBuf, ItemStack>) (Object) this;
	}

	@Inject(method = "encode(Lnet/minecraft/network/RegistryFriendlyByteBuf;Lnet/minecraft/world/item/ItemStack;)V",
		at = @At("HEAD"), cancellable = true)
	private void stackz$sendWhatTheClientCanRead(RegistryFriendlyByteBuf buf, ItemStack stack, CallbackInfo ci) {
		ItemStack view = ClientView.forClient(stack, buf, stackz$self());
		if (view == null) return;
		ci.cancel();
		stackz$self().encode(buf, view);
	}

	@Inject(method = "decode(Lnet/minecraft/network/RegistryFriendlyByteBuf;)Lnet/minecraft/world/item/ItemStack;",
		at = @At("RETURN"), cancellable = true)
	private void stackz$takeBackTheRealOne(RegistryFriendlyByteBuf buf, CallbackInfoReturnable<ItemStack> cir) {
		ItemStack real = ClientView.fromClient(cir.getReturnValue(), buf, stackz$self());
		if (real != null) cir.setReturnValue(real);
	}
}
