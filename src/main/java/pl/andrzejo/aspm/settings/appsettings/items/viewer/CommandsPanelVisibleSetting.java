package pl.andrzejo.aspm.settings.appsettings.items.viewer;

import pl.andrzejo.aspm.settings.types.BoolSetting;

public class CommandsPanelVisibleSetting extends GroupViewerSetting<Boolean> {
    protected CommandsPanelVisibleSetting() {
        super(BoolSetting.class, "commandsPanelVisible", true);
    }
}
