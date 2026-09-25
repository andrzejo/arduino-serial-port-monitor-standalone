package pl.andrzejo.aspm.gui.cmd;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pl.andrzejo.aspm.eventbus.ApplicationEventBus;
import pl.andrzejo.aspm.eventbus.events.command.ExecuteCommandEvent;
import pl.andrzejo.aspm.eventbus.events.device.DeviceOpenEvent;
import pl.andrzejo.aspm.factory.BeanFactory;
import pl.andrzejo.aspm.settings.appsettings.items.monitor.LineEndingSetting;
import pl.andrzejo.aspm.settings.types.DeviceConfig;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Matchers.isA;
import static org.mockito.Mockito.*;

class SendCommandPanelTest {
    @TempDir
    Path directory;
    private ApplicationEventBus bus;
    private SendCommandPanel panel;
    private JList<?> list;
    private JComboBox<?> editor;
    private JButton saveButton;

    @BeforeEach
    void setUp() throws Exception {
        BeanFactory.reset();
        bus = mock(ApplicationEventBus.class);
        LineEndingSetting ending = mock(LineEndingSetting.class);
        when(ending.get()).thenReturn("\n");
        BeanFactory.overrideInstance(ApplicationEventBus.class, bus);
        BeanFactory.overrideInstance(LineEndingSetting.class, ending);
        SwingUtilities.invokeAndWait(() -> {
            panel = new SendCommandPanel(directory.toFile());
            list = components(panel, JList.class).get(0);
            editor = components(panel, JComboBox.class).stream()
                    .filter(JComboBox::isEditable).findFirst().get();
            saveButton = button("✔");
        });
    }

    @AfterEach
    void tearDown() {
        BeanFactory.reset();
    }

    @Test
    void shouldEditWithF2AndSaveTheSelectedCommand() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            //given
            panel.addCmd(new CommandItem("old", "description"));
            list.setSelectedIndex(0);

            //when
            pressKey(list, JComponent.WHEN_FOCUSED, KeyEvent.VK_F2);
            editor.getEditor().setItem("updated");
            saveButton.doClick();

            //then
            assertThat(panel.getCommands().get(0).getCommand()).isEqualTo("updated");
            assertThat(panel.getCommands().get(0).getDescription()).isEqualTo("description");
            assertThat(saveButton.isEnabled()).isFalse();
        });
        assertThat(new String(Files.readAllBytes(directory.resolve("commands.json")),
                java.nio.charset.StandardCharsets.UTF_8)).contains("updated");
    }

    @Test
    void shouldCancelEditingWithoutChangingTheSavedCommand() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            //given
            panel.addCmd(new CommandItem("original", "description"));
            list.setSelectedIndex(0);
            button("✎").doClick();
            editor.getEditor().setItem("unsaved");
            assertThat(saveButton.isEnabled()).isTrue();

            //when
            pressKey(panel, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyEvent.VK_ESCAPE);

            //then
            assertThat(saveButton.isEnabled()).isFalse();
            assertThat(panel.getCommands().get(0).getCommand()).isEqualTo("original");
        });
        assertThat(new String(Files.readAllBytes(directory.resolve("commands.json")),
                java.nio.charset.StandardCharsets.UTF_8)).doesNotContain("unsaved");
    }

    @Test
    void shouldIgnoreEmptySelectionAndDoubleClickBelowTheLastCommand() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            //given
            panel.addCmd(new CommandItem("command", "description"));
            panel.handleEvent(new DeviceOpenEvent(DeviceConfig.defaultConfig()));
            list.setSize(280, 300);
            list.clearSelection();

            //when
            pressKey(list, JComponent.WHEN_FOCUSED, KeyEvent.VK_ENTER);
            pressKey(list, JComponent.WHEN_FOCUSED, KeyEvent.VK_F2);
            MouseEvent click = new MouseEvent(list, MouseEvent.MOUSE_CLICKED,
                    0, 0, 100, 290, 2, false, MouseEvent.BUTTON1);
            list.dispatchEvent(click);

            //then
            assertThat(saveButton.isEnabled()).isFalse();
            verify(bus, never()).post(isA(ExecuteCommandEvent.class));
        });
    }

    private JButton button(String text) {
        return components(panel, JButton.class).stream()
                .filter(button -> text.equals(button.getText())).findFirst().get();
    }

    private static void pressKey(JComponent component, int condition, int keyCode) {
        Object action = component.getInputMap(condition).get(KeyStroke.getKeyStroke(keyCode, 0));
        component.getActionMap().get(action).actionPerformed(new ActionEvent(component, 0, ""));
    }

    private static <T> List<T> components(Container parent, Class<T> type) {
        List<T> result = new ArrayList<>();
        for (Component component : parent.getComponents()) {
            if (type.isInstance(component)) {
                result.add(type.cast(component));
            }
            if (component instanceof Container) {
                result.addAll(components((Container) component, type));
            }
        }
        return result;
    }
}
