package com.backdoored.client;

import net.minecraft.client.gui.GuiScreen;

abstract class ModuleMenu extends GuiScreen {
    final GuiScreen parent;

    ModuleMenu(GuiScreen parent) {
        this.parent = parent;
    }
}
