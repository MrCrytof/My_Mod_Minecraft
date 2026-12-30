package name.modid.mixin;

import name.modid.RelicSlot;
import name.modid.Relics;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractContainerMenu {
    @Unique private Slot relicSlot;

    private InventoryMenuMixin() {
        super(null, 0);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void addRelicSlot(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
        relicSlot = this.addSlot(new Slot(new RelicSlot(owner), 0, 77, 44, Slot.Section.EQUIPMENT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Relics.ALL.containsValue(stack.getItem());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
    }

    // Shift + клік одягає реліквію
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void equipRelic(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index < 9 || index >= 45 || relicSlot.hasItem()) return;
        Slot from = this.slots.get(index);
        ItemStack stack = from.getItem();
        if (!relicSlot.mayPlace(stack)) return;
        relicSlot.set(stack.copy());
        from.set(ItemStack.EMPTY);
        cir.setReturnValue(ItemStack.EMPTY);
    }
}