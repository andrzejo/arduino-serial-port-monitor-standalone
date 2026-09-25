/*
 * Arduino Serial Port Monitor - Standalone (https://github.com/andrzejo/arduino-serial-port-monitor-standalone)
 * This is free software (GPL v.2).
 *
 * Copyright (c) Andrzej Oczkowicz 2022.
 */

package pl.andrzejo.aspm.gui;

import org.apache.commons.lang.StringUtils;
import pl.andrzejo.aspm.eventbus.ApplicationEventBus;
import pl.andrzejo.aspm.eventbus.events.gui.ClearMonitorOutputEvent;
import pl.andrzejo.aspm.eventbus.events.gui.FontChangedEvent;
import pl.andrzejo.aspm.settings.appsettings.AppSettingsFactory;
import pl.andrzejo.aspm.settings.appsettings.items.viewer.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static pl.andrzejo.aspm.factory.BeanFactory.instance;
import static pl.andrzejo.aspm.gui.util.ComponentListenerHandler.handleAction;

public class MonitorSettingsPanel extends ContentPanel {

    private final FontRenderContext fontRenderContext = new FontRenderContext(null, RenderingHints.VALUE_TEXT_ANTIALIAS_DEFAULT, RenderingHints.VALUE_FRACTIONALMETRICS_DEFAULT);
    private Integer fontSize;
    private String fontName;

    public MonitorSettingsPanel() {
        setLayout(new BorderLayout(10, 4));
        setBorder(new EmptyBorder(4, 10, 4, 10));
        add(createViewOptions(), BorderLayout.NORTH);

        JPanel outputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        JButton clear = new JButton("Clear output");
        outputPanel.add(clear);
        JPanel outputContainer = new JPanel(new BorderLayout());
        outputContainer.add(outputPanel, BorderLayout.SOUTH);
        add(outputContainer, BorderLayout.WEST);
        clear.addActionListener(handleAction((e) -> instance(ApplicationEventBus.class).post(new ClearMonitorOutputEvent())));

        JPanel fontPanel = new JPanel();
        JComboBox<String> fontsCombo = new JComboBox<>();
        setPreferredWidthSize(fontsCombo);
        fillFonts(fontsCombo);

        fontPanel.add(createLabeled("Font", fontsCombo));
        SpinnerListModel fontSize = new SpinnerListModel(Arrays.asList(8, 9, 10, 11, 12, 14, 16, 18, 20, 22, 24, 26, 28, 36, 48));
        JSpinner fontSizeSpinner = new JSpinner(fontSize);
        setupFontSizeSpinner(fontSizeSpinner);
        fontPanel.add(Box.createHorizontalStrut(10));
        fontPanel.add(createLabeled("Size", fontSizeSpinner));
        fontPanel.setLayout(new BoxLayout(fontPanel, BoxLayout.X_AXIS));

        setupFontCombo(fontsCombo);

        add(fontPanel, BorderLayout.EAST);
    }

    private JPanel createViewOptions() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        JCheckBox autoScroll = new JCheckBox("Auto scroll");
        JCheckBox addTimestamp = new JCheckBox("Add timestamp");
        JCheckBox escapeText = new JCheckBox("Escape special chars");
        handleCheckboxSetting(autoScroll, AppSettingsFactory.create(AutoscrollSetting.class));
        handleCheckboxSetting(addTimestamp, AppSettingsFactory.create(AddTimestampSetting.class));
        handleCheckboxSetting(escapeText, AppSettingsFactory.create(EscapeCharsSetting.class));
        panel.add(autoScroll);
        panel.add(addTimestamp);
        panel.add(escapeText);
        JCheckBox saveToFile = new JCheckBox("Save log to file");
        handleCheckboxSetting(saveToFile, AppSettingsFactory.create(SaveLogToFile.class));
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.add(panel, BorderLayout.WEST);
        row.add(saveToFile, BorderLayout.EAST);
        return row;
    }

    private void setupFontSizeSpinner(JSpinner fontSizeSpinner) {
        FontSizeSetting setting = AppSettingsFactory.create(FontSizeSetting.class);
        fontSize = setting.get();
        fontSizeSpinner.setValue(fontSize);
        fontSizeSpinner.addChangeListener(e -> {
            fontSize = (Integer) fontSizeSpinner.getValue();
            setting.set(fontSize);
            eventBus.post(new FontChangedEvent(fontName, fontSize));
        });
    }

    private void setupFontCombo(JComboBox<String> fontsCombo) {
        FontNameSetting setting = AppSettingsFactory.create(FontNameSetting.class);
        fontsCombo.setSelectedItem(setting.get());
        fontName = setting.get();
        fontsCombo.addActionListener(handleAction((e) -> {
            fontName = (String) fontsCombo.getSelectedItem();
            if (!StringUtils.startsWith(fontName, "---")) {
                setting.set(fontName);
                eventBus.post(new FontChangedEvent(fontName, fontSize));
            }
        }));
    }

    private void fillFonts(JComboBox<String> fontsCombo) {
        fontsCombo.removeAllItems();
        appendFonts("--- nonospaced ---", true, fontsCombo);
        appendFonts("--- other ---", false, fontsCombo);
    }

    private void appendFonts(String label, boolean mono, JComboBox<String> fontsCombo) {
        List<Font> fonts = getFonts(mono);
        fontsCombo.addItem(label);
        fonts.forEach(f -> fontsCombo.addItem(f.getName()));
    }

    private List<Font> getFonts(boolean mono) {
        return Arrays
                .stream(GraphicsEnvironment.getLocalGraphicsEnvironment().getAllFonts())
                .filter(font -> {
                    if (mono && isMonospaced(font)) {
                        return true;
                    }
                    return !mono && !isMonospaced(font);
                })
                .collect(Collectors.toList());
    }

    private boolean isMonospaced(Font font) {
        Rectangle2D iBounds = font.getStringBounds("l", fontRenderContext);
        Rectangle2D mBounds = font.getStringBounds("m", fontRenderContext);
        return iBounds.getWidth() == mBounds.getWidth();
    }
}
