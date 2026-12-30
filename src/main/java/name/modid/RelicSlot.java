package name.modid;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class RelicSlot implements Container {
    // зберігається разом із гравцем і не губиться після смерті
    public static final AttachmentType<ItemStack> DATA = AttachmentRegistry.create(
            My_Mod_26_4_1_N1.id("relic"),
            builder -> builder.persistent(ItemStack.OPTIONAL_CODEC).copyOnDeath());

    private final Player player;

    public RelicSlot(Player player) {
        this.player = player;
    }

    public static ItemStack get(Player player) {
        return player.getAttachedOrElse(DATA, ItemStack.EMPTY);
    }

    public static void register() {}

    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return get(player).isEmpty(); }
    @Override public ItemStack getItem(int slot) { return get(player); }
    @Override public void setItem(int slot, ItemStack stack) { player.setAttached(DATA, stack); }
    @Override public ItemStack removeItem(int slot, int amount) { return removeItemNoUpdate(slot); }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        ItemStack old = get(player);
        player.setAttached(DATA, ItemStack.EMPTY);
        return old;
    }
    @Override public void setChanged() {}
    @Override public boolean stillValid(Player user) { return true; }
    @Override public void clearContent() { player.setAttached(DATA, ItemStack.EMPTY); }
}