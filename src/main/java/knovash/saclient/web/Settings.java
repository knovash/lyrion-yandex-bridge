package knovash.saclient.web;

import lombok.extern.log4j.Log4j2;
import knovash.saclient.yandex.SchedulerPlayersUpdate;

import java.util.Arrays;
import java.util.List;

import static knovash.saclient.web.Settings.KeyValue.VALUE_PERIOD_UPDATE_DEVICES_TO_YANDEX;

@Log4j2
public class Settings extends SettingsBase {

    public static Settings settings = new Settings();
    // ---------- Булевы переключатели ----------
    public enum KeyToggle implements ToggleKey {
        TOGGLE_WAKE(true, "Ожидание пробуждения колонки перед воспроизведением (вкл)"),
        TOGGLE_EXPIRED_ALWAYS(false, "Всегда будить плеер, считать время просроченным (откл)"),
        // 01.12 (владелец): настройки пуша состояний СКРЫТЫ с веба — фича закрыта
        // 05.11 (облако не раздаёт dev-токен навыка). Код-заглушка остаётся;
        // НЕ включать без прямого указания владельца (CLINE.md). Яндекс
        // предупреждает: callback/state скоро станет обязательным — изучить
        // официальный путь (бэклог).
        TOGGLE_YANDEX_REFRESH(true, "Отправлять в Яндекс состояния устройств после каждого действия (вкл)", true, false),
        TOGGLE_SCHEDULER_YANDEX_UPDATE_DEVICES(true, "Периодически отправлять состояние устройств в Яндекс (вкл)", true, false),
        // 05.11: МАСТЕР-выключатель пуша состояний в Яндекс (callback/state, dev-токен навыка).
        // По умолчанию ОТКЛ: токен разработчика больше не раздаётся облаком. Для возврата
        // фичи: включить тумблер + вписать yandexSkillTokenDeveloper в config.json
        // (или вернуть раздачу в sa_server).
        TOGGLE_YANDEX_DEVICE_STATE_PUSH(false, "Пуш состояний устройств в Яндекс / приложение (callback/state)", true, false),
        TOGGLE_SCHEDULER_SPOTIFY_REFRESH_TOKEN(true, "Периодически обновлять токен Spotify (вкл)"),
        // 01.12: на практике мёртвая — единственный usage закомментирован
        // (LmsPlayers.playingPlayers). Веб: серая неактивная; владелец велел
        // код не трогать, доработать позже.
        TOGGLE_HLS_CHECK(false, "Проверять при синхронизации если ссылка на Apple HLS не синхронизировать (вкл если слушаете Apple радио)", false, true);

        public final String description;
        public volatile boolean value;
        public final boolean hidden;   // не показывать на веб-странице (закрытая фича)
        public final boolean disabled; // показывать серым неактивным (мёртвая настройка)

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
    public enum KeyValue implements ValueKey {
        // 01.12: скрыта с веба вместе с пушем состояний (заглушка в коде)
        VALUE_PERIOD_UPDATE_DEVICES_TO_YANDEX(5, "Период отправки состояний устройств в Яндекс, 5 мин", true, false),
        VALUE_LOG_RESET_DAYS(5, "Обнулять логи клиента (data/log.txt и client-stdout.log) раз в N дней, 0 — не обнулять");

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
        STRING_DEFAULT_CHANNEL("1", "Избранное по умолчанию для Включи музыку, если плейлист пуст"),
        STRING_DEFAULT_LINK("http://opml.radiotime.com/Tune.ashx?id=s291934&formats=aac,ogg,mp3,hls", "Ссылка по умолчанию для Включи музыку, если Избранного нет");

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
    public Settings() {
        // Имя файла, имя обработчика сохранения, URL редиректа (null — рендерить страницу после сохранения)
        super("data/settings.properties", "settings_save_all",  "/settings");
    }

    @Override
    protected void applySettings() {
        log.info("APPLY - RESTART SHEDULLERS");
        SchedulerPlayersUpdate.startPeriodicUpdate2(VALUE_PERIOD_UPDATE_DEVICES_TO_YANDEX.value); // Yandex периодическая отправка состояния плееров 5
        knovash.saclient.utils.SchedulerSpotifyRefreshToken.startPeriodicRefresh(10, 5); // Spotify периодическое обновление токена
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
        return "Настройки тестовые";
    }

    @Override
    protected String getPageHeader() {
        return "Настройки тестовые";
    }
}