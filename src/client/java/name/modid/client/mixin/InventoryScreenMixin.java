package name.modid.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.InventoryMenu;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractRecipeBookScreen<InventoryMenu> {
    private InventoryScreenMixin() {
        super(null, null, null, null);
    }

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void drawRelicSlot(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) GuiGraphicsExtractor graphics) {
        int x = this.leftPos + 76;
        int y = this.topPos + 43;
        graphics.fill(x, y, x + 18, y + 18, 0xFF7A3FA0);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}