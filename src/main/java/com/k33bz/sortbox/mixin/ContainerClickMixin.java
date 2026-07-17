package com.k33bz.sortbox.mixin;

import com.k33bz.sortbox.SortAction;
import com.k33bz.sortbox.Sortbox;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The sort gesture: two plain left-clicks (empty cursor) on the same EMPTY slot within the
 * configured window. Each such click is a vanilla no-op, so hijacking the pair is safe; any
 * other click resets the tracker. State lives on the menu instance, which is per-player and
 * per-open-screen by construction.
 */
@Mixin(AbstractContainerMenu.class)
public class ContainerClickMixin {

    @Unique
    private int sortbox$lastSlot = -1;
    @Unique
    private long sortbox$lastTime;

    @Inject(
            method = "clicked(IILnet/minecraft/world/inventory/ContainerInput;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void sortbox$detectSortGesture(int slotId, int button, ContainerInput input, Player player,
                                           CallbackInfo ci) {
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        boolean eligible = input == ContainerInput.PICKUP && button == 0
                && slotId >= 0 && slotId < menu.slots.size()
                && menu.getCarried().isEmpty()
                && !menu.getSlot(slotId).hasItem();
        if (!eligible) {
            sortbox$lastSlot = -1;
            return;
        }
        long now = System.currentTimeMillis();
        boolean doubled = slotId == sortbox$lastSlot
                && (now - sortbox$lastTime) <= Sortbox.CONFIG.doubleClickWindowMs;
        sortbox$lastSlot = doubled ? -1 : slotId;
        sortbox$lastTime = now;
        if (doubled && SortAction.trigger(sp, menu, menu.getSlot(slotId))) {
            ci.cancel();
        }
    }
}
