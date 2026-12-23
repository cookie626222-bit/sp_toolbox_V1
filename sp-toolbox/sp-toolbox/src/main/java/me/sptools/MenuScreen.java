package me.sptools;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"Finder", "Combat", "PvP"};
    private static int tab;

    public MenuScreen() {
        super(Component.literal("Toolbox"));
    }

    @Override
    protected void init() {
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            Button b = Button.builder(Component.literal(TABS[i]), x -> { tab = index; rebuildWidgets(); })
                    .bounds(width / 2 - 153 + i * 103, 30, 100, 20).build();
            b.active = i != tab;
            addRenderableWidget(b);
        }
        if (tab == 0) {
            toggle(0, "Finder", () -> Toolbox.finder, () -> Toolbox.finder = !Toolbox.finder);
            toggle(1, "X-ray (ore boxes)", () -> Toolbox.xray, () -> Toolbox.xray = !Toolbox.xray);
        } else if (tab == 1) {
            toggle(0, "Auto aim (mobs)", () -> Toolbox.aim, () -> Toolbox.aim = !Toolbox.aim);
            toggle(1, "Fast crystals and anchors", () -> Toolbox.fastPlace, () -> Toolbox.fastPlace = !Toolbox.fastPlace);
        } else {
            toggle(0, "Item and armour counters", () -> Toolbox.counters, () -> Toolbox.counters = !Toolbox.counters);
        }
    }

    private void toggle(int row, String name, BooleanSupplier state, Runnable flip) {
        addRenderableWidget(Button.builder(label(name, state), b -> {
            flip.run();
            b.setMessage(label(name, state));
        }).bounds(width / 2 - 100, 65 + row * 24, 200, 20).build());
    }

    private static Component label(String name, BooleanSupplier state) {
        return Component.literal(name + ": " + (state.getAsBoolean() ? "ON" : "OFF"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
