package knovash.saclient.web;

import java.util.Arrays;
import java.util.List;

public class SettingsVoice extends SettingsBase {
    // создать
    // public static SettingsVoice settingsVoice = new SettingsVoice();
    // HandlerAll
    // case "/settings_voice":
    //                return settingsVoice.action(context);
    // PageIndex
    // "<p><a href=\\settings_voice>Настройки Voice</a></p>" +
    // Process Form
    // case "settings_voice_save":
    //                    settingsVoice.handleSaveAll(context);
    //                    break;
    // super("data/settings_voice.properties", "settings_voice_save",  "/settings_voice");
    public static SettingsVoice settingsVoice = new SettingsVoice();
    
    // ---------- Булевы переключатели ----------
    public enum KeyToggle implements ToggleKey {

        // v1.16: по умолчанию ВЫКЛ — уведомления идут через Алису (voice_say,
        // переключатель alice/piper на странице плагина); LMS-плееры озвучивают
        // ответы только при явном включении здесь.
        VOICE_TOGGLE_VOICE_TO_LMS(false, "Голосовые уведомления через плеер в LMS"),
        VOICE_TOGGLE_LMS_SAY_CHANNEL_NAME(false, "Говорить включаю канал <название канала>"),
        // 10.11: озвучка ответов фраз нативным голосом Алисы через облачный
        // сценарий УДЯ (devices.capabilities.quasar/tts); выкл — локальный Piper.
        // v1.16: СКРЫТО со страницы (дубль) — режим alice/piper выбирается на
        // странице LMS-плагина (Settings.pm пишет этот же ключ и рестартит).
        VOICE_TOGGLE_SAY_ALICE(true, "Голос уведомлений: Алиса через облако (выкл = локальный Piper)", true, false);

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

        @Override
        public boolean isHidden() {
            return hidden;
        }

        @Override
        public boolean isDisabled() {
            return disabled;
        }
    }

    // ---------- Числовые настройки ----------
    public enum KeyValue implements ValueKey {
        VOICE_VALUE_DELAY_AFTER_NOTIFICATION(2000, "Добавлять задержку после голосового уведомления, 2000 мс"),
        VOICE_VALUE_WAIT_FOR_NOTIFICATION_COMPLITED(15, "Ожидание завершения голосовых уведомлений, 15 c");

        public final String description;
        public volatile Integer value;
        public final boolean hidden;
        public final boolean disabled;

        KeyValue(Integer value, String description) {
            this(value, description, false, false);
        }

        KeyValue(Integer value, String description, boolean hidden, boolean disabled) {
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
        public int getValue() {
            return value;
        }

        @Override
        public void setValue(int value) {
            this.value = value;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    // ---------- Строковые настройки ----------
    public enum KeyString implements StringKey {
        // v1.16: СКРЫТО — путь пишется установщиком плагина (setup-piper.sh),
        // читается PiperTTS; на странице не показываем.
        VOICE_STRING_PIPER_BIN("piper", "Piper: команда или путь к бинарнику piper", true),
        VOICE_STRING_PIPER_VOICE("", "Piper: путь к голосу .onnx (напр. ru_RU-irina-medium.onnx)", true),
        // cookies аккаунта Яндекса для облачного TTS-сценария (Session_id=...; yandexuid=...)
        // v1.16: СКРЫТО — управляется на отдельной странице /ya_cookies
        // («Настройки cookies для голосовых уведомлений»: вставка/парсер/вход
        // по коду с телефона) — тут не дублируем.
        VOICE_STRING_YA_COOKIES("---", "Яндекс cookies для голоса Алисы (Session_id=...; yandexuid=...)", true),
        // v1.16(2): режим голоса уведомлений — 4 варианта (страница плагина):
        // alice_to_alice | piper_to_alice | alice_to_lms | piper_to_lms.
        // «» = legacy: derives от VOICE_TOGGLE_SAY_ALICE (совместимость).
        VOICE_STRING_VOICE_ENGINE("", "Режим голоса: alice_to_alice|piper_to_alice|alice_to_lms|piper_to_lms", true),
        // v1.16(2): SpeechKit API-ключ для режима alice_to_lms (восстановлен
        // после утренней чистки — режим «Alice to LMS» платный TTS)
        VOICE_STRING_YANDEX_API_KEY("---", "Yandex TTS API key (SpeechKit, свой)", true);

        public final String description;
        public volatile String value;
        public final boolean hidden;

        KeyString(String value, String description) {
            this(value, description, false);
        }

        KeyString(String value, String description, boolean hidden) {
            this.description = description;
            this.value = value;
            this.hidden = hidden;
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

        @Override
        public boolean isHidden() {
            return hidden;
        }
    }

    // ---------- Конструктор ----------
    public SettingsVoice() {
        // Имя файла, имя обработчика сохранения, URL редиректа (null — рендерить страницу после сохранения)
        super("data/settings_voice.properties", "settings_voice_save",  "/settings_voice");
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
    protected List<? extends ValueKey> getValueKeys() {
        return Arrays.asList(KeyValue.values());
    }

    @Override
    protected List<? extends StringKey> getStringKeys() {
        return Arrays.asList(KeyString.values());
    }

    // ---------- Заголовки страницы ----------
    @Override
    protected String getPageTitle() {
        return "Настройки голосовых уведомлений через плееры LMS";
    }

    @Override
    protected String getPageHeader() {
        return "Настройки голосовых уведомлений через плееры LMS";
    }
}