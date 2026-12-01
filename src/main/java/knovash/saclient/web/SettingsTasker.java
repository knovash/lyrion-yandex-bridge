package knovash.saclient.web;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SettingsTasker extends SettingsBase {
    // создать
    // public static SettingsTasker settingsTasker = new SettingsTasker();
    // HandlerAll
    // case "/settings_tasker":
    //                return settingsTasker.action(context);
    // PageIndex
    // "<p><a href=\\settings_tasker>Настройки Tasker</a></p>" +
    // Process Form
    // case "settings_tasker_save":
    //                    settingsTasker.handleSaveAll(context);
    //                    break;
    // super("data/settings_tasker.properties", "settings_tasker_save",  "/settings_tasker");
    public static SettingsTasker settingsTasker = new SettingsTasker();

    // ---------- Булевы переключатели ----------
    public enum KeyToggle implements ToggleKey {
        TASKER_TOGGLE_REFRESH(true, "Отправлять запрос в Tasker для обновления виджетов после каждого действия"),
        TASKER_ADD_PLAYER_NAME(false, "Добавлять имя плеера к комнате (Гостиная - HomePod)"),
        // 01.12: мёртвая — в коде не читается нигде (греп по всему src).
        // Веб: серая неактивная; удалить при следующей чистке кода.
        TASKER_TOGGLE_SELECT_WIDGET(true, "При обновлении выбирать плеер на который была последняя команда", false, true);

        public final String description;
        public volatile boolean value;
        public final boolean hidden;
        public final boolean disabled;

        KeyToggle(boolean value, String description) {
            this(value, description, false, false);
        }

        KeyToggle(boolean value, String description, boolean hidden, boolean disabled) {
            this.description = description;
            this.value = value;
            this.hidden = hidden;
            this.disabled = disabled;
        }

        @Override
        public boolean isHidden() { return hidden; }

        @Override
        public boolean isDisabled() { return disabled; }

        @Override
        public boolean getValue() {
            return value;
        }

        @Override
        public void setValue(boolean value) {
            this.value = value;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    // ---------- Числовые настройки ----------
    // 01.12: enum KeyValue с TASKER_VALUE_LINES УДАЛЁН по указанию владельца —
    // настройка-призрак: количеством строк виджета плейлиста управляет сам
    // Tasker-виджет (шлёт N в каждом /cmd?action=get_refresh_json&value=N),
    // значение никогда не читалось кодом. Строка TASKER_VALUE_LINES в
    // data/settings_tasker.properties станций останется — она игнорируется.

    // ---------- Строковые настройки ----------
    public enum KeyString implements StringKey {
        TASKER_STRING_IP( "192.168.1.126", "IP устройства где установлен Tasker"),
        TASKER_STRING_PORT("1821", "Port в настройках Tasker");

        public final String description;
        public volatile String value;

        KeyString(String value, String description) {
            this.description = description;
            this.value = value;
        }

        @Override
        public String getValue() {
            return value;
        }

        @Override
        public void setValue(String value) {
            this.value = value;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    // ---------- Конструктор ----------
    public SettingsTasker() {
        // Имя файла, имя обработчика сохранения, URL редиректа (null — рендерить страницу после сохранения)
        super("data/settings_tasker.properties", "settings_tasker_save",  "/settings_tasker");
    }

    @Override
    protected void applySettings() {

    }

    // ---------- Переопределение методов для получения списков ключей ----------
    @Override
    protected List<? extends ToggleKey> getToggleKeys() {
        return Arrays.asList(KeyToggle.values());
    }


    @Override
    protected List<? extends StringKey> getStringKeys() {
        return Arrays.asList(KeyString.values());
    }

    // IP и Port НЕ редактируются с веба: их присылает сам Tasker при каждом
    // обновлении виджетов (POST /cmd action=tasker_ip {"ip":...,"port":...}),
    // taskerIpSet() сохраняет их в конфиг. В форме — только инфо-строка.
    @Override
    protected List<? extends StringKey> getFormStringKeys() {
        return new ArrayList<>();
    }

    @Override
    protected String getExtraFieldsHtml() {
        String ip = KeyString.TASKER_STRING_IP.value;
        String port = KeyString.TASKER_STRING_PORT.value;
        String info = (ip == null || ip.isEmpty()) ? "ещё не сообщал (ожидание первого обновления виджетов)"
                : ip + ":" + port + " (сообщается автоматически при каждом обновлении виджетов)";
        return "<fieldset><legend><b>Tasker (IP:Port)</b></legend>"
                + escapeHtmlStatic(info)
                + "<br><span style=\"font-size:0.8em;color:gray;\">Tasker сам присылает адрес через action=tasker_ip при каждом запросе рефреша виджетов</span>"
                + "</fieldset><br>";
    }

    private static String escapeHtmlStatic(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("\"", "&quot;")
                .replace("<", "&lt;").replace(">", "&gt;");
    }

    // ---------- Заголовки страницы ----------
    @Override
    protected String getPageTitle() {
        return "Настройки Tasker";
    }

    @Override
    protected String getPageHeader() {
        return "Настройки Tasker";
    }
}