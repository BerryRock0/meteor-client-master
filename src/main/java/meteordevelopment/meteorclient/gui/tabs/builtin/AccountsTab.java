/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.tabs.builtin;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.screens.accounts.AccountsScreen;
import meteordevelopment.meteorclient.gui.screens.accounts.AddAlteningAccountScreen;
import meteordevelopment.meteorclient.gui.screens.accounts.AddCrackedAccountScreen;
import meteordevelopment.meteorclient.gui.screens.accounts.AddMicrosoftAccountScreen;
import meteordevelopment.meteorclient.gui.screens.accounts.AddSessionAccountScreen;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.WindowTabScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.WAccount;
import meteordevelopment.meteorclient.mc.Vanilla;
import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.systems.accounts.Accounts;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import net.minecraft.client.gui.screens.Screen;


public class AccountsTab extends Tab {
    public AccountsTab() {
        super("Accounts");
    }

    @Override
    public TabScreen createScreen(GuiTheme theme) {
        return new AccountsTabScreen(theme, this);
    }

    @Override
    public boolean isScreen(Screen screen) {
        return screen instanceof AccountsTabScreen;
    }

    public static class AccountsTabScreen extends WindowTabScreen {
        public AccountsTabScreen(GuiTheme theme, Tab tab) {
            super(theme, tab);
        }

        @Override
        public void initWidgets() {
            for (Account<?> account : Accounts.get()) {
                WAccount wAccount = add(theme.account(this, account)).expandX().widget();
                wAccount.refreshScreenAction = this::reload;
            }

            WHorizontalList l = add(theme.horizontalList()).expandX().widget();

            addButton(l, "Cracked", () -> Vanilla.setScreen(new AddCrackedAccountScreen(theme, new AccountsScreen(theme))));
            addButton(l, "Altening", () -> Vanilla.setScreen(new AddAlteningAccountScreen(theme, new AccountsScreen(theme))));
            addButton(l, "Session", () -> Vanilla.setScreen(new AddSessionAccountScreen(theme, new AccountsScreen(theme))));
            addButton(l, "Microsoft", () -> Vanilla.setScreen(new AddMicrosoftAccountScreen(theme, new AccountsScreen(theme))));
        }

        private void addButton(WContainer c, String text, Runnable action) {
            WButton button = c.add(theme.button(text)).expandX().widget();
            button.action = action;
        }

        @Override
        public boolean toClipboard() {
            return NbtUtils.toClipboard(Accounts.get());
        }

        @Override
        public boolean fromClipboard() {
            return NbtUtils.fromClipboard(Accounts.get());
        }
    }
}
