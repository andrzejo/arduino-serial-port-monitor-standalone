/*
 * Arduino Serial Port Monitor - Standalone (https://github.com/andrzejo/arduino-serial-port-monitor-standalone)
 * This is free software (GPL v.2).
 *
 * Copyright (c) Andrzej Oczkowicz 2026.
 */

package pl.andrzejo.aspm.gui;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.andrzejo.aspm.eventbus.ApplicationEventBus;
import pl.andrzejo.aspm.factory.BeanFactory;
import pl.andrzejo.aspm.settings.appsettings.AppSettingsFactory;
import pl.andrzejo.aspm.settings.appsettings.items.viewer.CommandsPanelVisibleSetting;
import pl.andrzejo.aspm.settings.repository.SettingsRepository;

import javax.swing.*;
import java.awt.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CommandsPanelToggleTest {
    private SettingsRepository repository;
    private CommandsPanelVisibleSetting setting;

    @BeforeEach
    void setUp() {
        BeanFactory.reset();
        repository = mock(SettingsRepository.class);
        BeanFactory.overrideInstance(SettingsRepository.class, repository);
        BeanFactory.overrideInstance(ApplicationEventBus.class, mock(ApplicationEventBus.class));
        setting = AppSettingsFactory.create(CommandsPanelVisibleSetting.class);
    }

    @AfterEach
    void tearDown() {
        BeanFactory.reset();
    }

    @Test
    void shouldGiveTheMonitorFullWidthAndRestoreCommandsAfterResizing() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            //given
            JPanel monitor = new JPanel();
            monitor.setMinimumSize(new Dimension(250, 150));
            JPanel commands = new JPanel();
            JTextField draft = new JTextField("unsent command");
            commands.add(draft);
            JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, monitor, commands);
            splitPane.setBorder(null);
            splitPane.setSize(1000, 500);
            splitPane.setDividerLocation(650);
            splitPane.doLayout();
            int commandsWidth = commands.getWidth();
            int dividerSize = splitPane.getDividerSize();
            CommandsPanelToggle toggle = new CommandsPanelToggle(splitPane, setting);
            assertThat(toggle.isSelected()).isTrue();
            assertThat(splitPane.getDividerLocation()).isEqualTo(650);

            //when
            toggle.doClick();
            splitPane.setSize(1200, 500);
            splitPane.doLayout();

            //then
            assertThat(toggle.isSelected()).isFalse();
            assertThat(splitPane.getRightComponent()).isNull();
            assertThat(splitPane.getDividerSize()).isZero();
            assertThat(monitor.getWidth()).isEqualTo(1200);
            verify(repository).saveString("viewer.commandsPanelVisible", "false");

            //when
            toggle.doClick();
            splitPane.doLayout();

            //then
            assertThat(toggle.isSelected()).isTrue();
            assertThat(splitPane.getRightComponent()).isSameAs(commands);
            assertThat(splitPane.getDividerSize()).isEqualTo(dividerSize);
            assertThat(commands.getWidth()).isEqualTo(commandsWidth);
            assertThat(draft.getText()).isEqualTo("unsent command");
            verify(repository).saveString("viewer.commandsPanelVisible", "true");
        });
    }

    @Test
    void shouldRestoreHiddenSettingBeforeLayoutAndAllowShowingThePanel() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            //given
            when(repository.getString("viewer.commandsPanelVisible", null)).thenReturn("false");
            JPanel commands = new JPanel();
            commands.setPreferredSize(new Dimension(300, 400));
            JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JPanel(), commands);
            splitPane.setBorder(null);

            //when
            CommandsPanelToggle toggle = new CommandsPanelToggle(splitPane, setting);
            splitPane.setSize(1000, 500);
            splitPane.doLayout();

            //then
            assertThat(toggle.isSelected()).isFalse();
            assertThat(splitPane.getRightComponent()).isNull();
            assertThat(splitPane.getDividerSize()).isZero();
            verify(repository, never()).saveString(anyString(), anyString());

            //when
            toggle.doClick();
            splitPane.doLayout();

            //then
            assertThat(splitPane.getRightComponent()).isSameAs(commands);
            assertThat(commands.getWidth()).isEqualTo(300);
            verify(repository).saveString("viewer.commandsPanelVisible", "true");
        });
    }
}
