package com.example.coinbow;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class TargetMenu extends ChestMenu {
    private final Map<Integer, Runnable> actions;

    private TargetMenu(int id, Inventory inventory, Container container, Map<Integer, Runnable> actions) {
        super(MenuType.GENERIC_9x3, id, inventory, container, 3);
        this.actions = actions;
    }

    public static void openMain(ServerPlayer player) {
        CoinSettings.Entry current = CoinSettings.get(player.getUUID());
        SimpleContainer container = new SimpleContainer(27);
        Map<Integer, Runnable> actions = new HashMap<>();

        container.setItem(11, button(Items.ZOMBIE_HEAD, "Ближайший моб",
                current.mode == CoinSettings.Mode.NEAREST_MOB));
        actions.put(11, () -> {
            current.mode = CoinSettings.Mode.NEAREST_MOB;
            player.closeContainer();
            player.sendSystemMessage(Component.literal("Цель монетки: ближайший моб"), true);
        });

        container.setItem(13, button(Items.PLAYER_HEAD, "Ближайший игрок",
                current.mode == CoinSettings.Mode.NEAREST_PLAYER));
        actions.put(13, () -> {
            current.mode = CoinSettings.Mode.NEAREST_PLAYER;
            player.closeContainer();
            player.sendSystemMessage(Component.literal("Цель монетки: ближайший игрок"), true);
        });

        String name = current.targetName.isEmpty() ? "не выбран" : current.targetName;
        container.setItem(15, button(Items.NAME_TAG, "Конкретный игрок (" + name + ")",
                current.mode == CoinSettings.Mode.SPECIFIC_PLAYER));
        actions.put(15, () -> openPlayers(player));

        open(player, "Цель монетки", container, actions);
    }

    public static void openPlayers(ServerPlayer player) {
        CoinSettings.Entry current = CoinSettings.get(player.getUUID());
        SimpleContainer container = new SimpleContainer(27);
        Map<Integer, Runnable> actions = new HashMap<>();

        int slot = 0;
        for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) {
            if (other == player || slot >= 27) continue;
            final int s = slot++;
            final String otherName = other.getGameProfile().name();
            container.setItem(s, button(Items.NAME_TAG, otherName, false));
            actions.put(s, () -> {
                current.mode = CoinSettings.Mode.SPECIFIC_PLAYER;
                current.target = other.getUUID();
                current.targetName = otherName;
                player.closeContainer();
                player.sendSystemMessage(Component.literal("Цель монетки: игрок " + otherName), true);
            });
        }

        open(player, "Выберите игрока", container, actions);
    }

    private static ItemStack button(Item item, String text, boolean selected) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.ITEM_NAME, Component.literal(selected ? text + "  [выбрано]" : text));
        return stack;
    }

    private static void open(ServerPlayer player, String title, SimpleContainer container,
                             Map<Integer, Runnable> actions) {
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, p) -> new TargetMenu(id, inventory, container, actions),
                Component.literal(title)));
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        Runnable action = actions.get(slotId);
        if (action != null && player instanceof ServerPlayer) {
            action.run();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
