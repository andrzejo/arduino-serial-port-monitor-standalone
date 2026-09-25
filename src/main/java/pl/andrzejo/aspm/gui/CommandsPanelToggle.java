/*
 * Arduino Serial Port Monitor - Standalone (https://github.com/andrzejo/arduino-serial-port-monitor-standalone)
 * This is free software (GPL v.2).
 *
 * Copyright (c) Andrzej Oczkowicz 2026.
 */

package pl.andrzejo.aspm.gui;

import pl.andrzejo.aspm.settings.appsettings.items.viewer.CommandsPanelVisibleSetting;

import javax.swing.*;
import java.awt.*;

final class CommandsPanelToggle extends JToggleButton {
    private final JSplitPane splitPane;
    private final Component commandsPanel;
    private final int dividerSize;
    private int commandsWidth;

    CommandsPanelToggle(JSplitPane splitPane, CommandsPanelVisibleSetting setting) {
        super("Commands", setting.get());
        this.splitPane = splitPane;
        commandsPanel = splitPane.getRightComponent();
        dividerSize = splitPane.getDividerSize();
        setToolTipText("Hide command panel");
        if (!isSelected()) {
            updatePanelVisibility();
        }
        addActionListener(e -> {
            updatePanelVisibility();
            setting.set(isSelected());
        });
    }

    private void updatePanelVisibility() {
        if (isSelected()) {
            splitPane.setRightComponent(commandsPanel);
            splitPane.setDividerSize(dividerSize);
            int availableWidth = splitPane.getWidth() - splitPane.getInsets().right - dividerSize;
            int minimumLocation = splitPane.getInsets().left
                    + splitPane.getLeftComponent().getMinimumSize().width;
            splitPane.setDividerLocation(Math.max(minimumLocation, availableWidth - commandsWidth));
            setToolTipText("Hide command panel");
        } else {
            commandsWidth = commandsPanel.getWidth() > 0
                    ? commandsPanel.getWidth() : commandsPanel.getPreferredSize().width;
            splitPane.setRightComponent(null);
            splitPane.setDividerSize(0);
            setToolTipText("Show command panel");
        }
        splitPane.revalidate();
        splitPane.repaint();
    }
}
