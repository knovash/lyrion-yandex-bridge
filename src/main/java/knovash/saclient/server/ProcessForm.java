package knovash.saclient.server;

import lombok.extern.log4j.Log4j2;
import knovash.saclient.Context;
import knovash.saclient.utils.Parser;
import knovash.saclient.web.PageIndex;
import knovash.saclient.web.PageStations;
import knovash.saclient.web.PagePlayers;
import knovash.saclient.web.PageYaCookies;

import java.util.HashMap;
import java.util.Map;

import static knovash.saclient.Main.*;
import static knovash.saclient.web.PagePlayers.*;
import static knovash.saclient.web.Settings.settings;
import static knovash.saclient.web.SettingsButtons.settingsButtons;
import static knovash.saclient.web.SettingsTasker.settingsTasker;
import static knovash.saclient.web.SettingsVoice.settingsVoice;

@Log4j2
public class ProcessForm {

    public static void processFormContext(Context context) {
        Map<String, String> bodyMap = Parser.bodyToMap(context.body);
        context.code = 200;
        if (bodyMap.containsKey("action")) {
            String action = bodyMap.get("action");

            log.info("SWITCH CASE action: " + action);
            switch (action) {
                case "settings_save_all":
                    settings.handleSaveAll(context);

                    break;
                case "settings_buttons_save":
                    settingsButtons.handleSaveAll(context);
                    break;
                case "settings_tasker_save":
                    settingsTasker.handleSaveAll(context);
                    break;
                case "settings_voice_save":
                    settingsVoice.handleSaveAll(context);
                    break;
                case "ya_cookies_save": // страница «Настройка cookies»: ключ из cookie Яндекса
                    PageYaCookies.save(bodyMap);
                    context.setRedirect("/ya_cookies");
                    break;
                case "ya_qr_start": // «Настройка cookies»: вход по коду с телефона — отправить запрос
                    PageYaCookies.qrStart(bodyMap);
                    context.setRedirect("/ya_cookies");
                    break;
                case "ya_qr_code": // «Настройка cookies»: вход по коду с телефона — ввод кода
                    PageYaCookies.qrSubmit(bodyMap);
                    context.setRedirect("/ya_cookies");
                    break;
                case "stations_save": // «Рутованные станции»: список + ssh-пароль
                    PageStations.save(bodyMap);
                    context.setRedirect("/stations");
                    break;
                case "station_check": // проверить станцию: полный статус сервисов + привязка
                    PageStations.op(context, "check", bodyMap.getOrDefault("station_ip", bodyMap.get("station_name")));
                    break;
                case "station_repoint": // перенацелить станцию(и) на этот сервер
                    PageStations.op(context, "repoint", bodyMap.getOrDefault("station_ip", bodyMap.get("station_name")));
                    break;
                case "station_scan": // автопоиск станций с рутом в подсети
                    PageStations.scan(context);
                    break;
                case "station_scan_add": // добавить найденный сканом ip ("*" = все с рутом)
                    PageStations.scanAdd(context, bodyMap.get("station_ip"));
                    break;
                case "station_add": // добавить ip вручную (однострочная форма, другая подсеть)
                    PageStations.scanAdd(context, bodyMap.get("station_ip"));
                    break;
                case "station_remove": // убрать станцию из списка (на станции ничего не делается)
                    PageStations.remove(context, bodyMap.get("station_ip"));
                    break;
                case "station_service": // вкл/выкл сервиса на станции (sq|ap|wp|bt)
                    PageStations.service(context, bodyMap.get("station_ip"), bodyMap.get("station_service"), bodyMap.get("station_state"));
                    break;
                case "station_bt_connect": // подключить пульт (bt-connect.sh в фоне)
                    PageStations.btConnect(context, bodyMap.get("station_ip"));
                    break;
                case "station_bt_remove": // отвязать BT-пульт от станции (бонд + bt.conf + слушатель)
                    PageStations.btRemove(context, bodyMap.get("station_ip"), bodyMap.get("station_mac"));
                    break;
                case "station_update": // «Обновить»: статус всех станций + условный репойнт (только протухших)
                    PageStations.update(context);
                    break;
                case "station_service_remove": // полное удаление фичи (sq|ap|wp) со станции
                    PageStations.serviceRemove(context, bodyMap.get("station_ip"), bodyMap.get("station_service"));
                    break;
                case "station_service_install": // установка фичи (sq|ap|wp) на станцию из payload jar
                    PageStations.serviceInstall(context, bodyMap.get("station_ip"), bodyMap.get("station_service"));
                    break;
                case statusbar_refresh:
                    PageIndex.refresh((HashMap<String, String>) bodyMap);
                    context.setRedirect("/");
                    break;
                case delay_expire_save:
                    lmsPlayers.delayExpireSave((HashMap<String, String>) bodyMap);
                    context.bodyResponse = PagePlayers.page();
                    break;
                case player_room_set:
                    lmsPlayers.playerRoomSet((HashMap<String, String>) bodyMap);
                    context.setRedirect("/players");
                    break;
                case player_buttons_set:
                    lmsPlayers.playerButtonsSet((HashMap<String, String>) bodyMap);
                    context.setRedirect("/players");
                    break;
                case "player_taskerhide_set":
                    lmsPlayers.playerTaskerHideSet((HashMap<String, String>) bodyMap);
                    context.setRedirect("/players");
                    break;
                case "players_refresh":
                    // «Refresh LMS players» со страницы плагина LMS: перечитать
                    // список плееров из LMS прямо сейчас (не ждать таймера)
                    lmsPlayers.updatePlayers();
                    context.setRedirect("/players");
                    break;
                case player_save:
                    lmsPlayers.playerSave((HashMap<String, String>) bodyMap);
                    context.setRedirect("/players");
                    break;
                case player_remove:
                    lmsPlayers.playerRemove((HashMap<String, String>) bodyMap);
                    context.setRedirect("/players");
                    break;
                case "log_days_set":
                    setLogResetDays(bodyMap.get("log_days_value"));
                    context.setRedirect("/");
                    break;
                case lms_save:
                    lmsPlayers.lmsSave((HashMap<String, String>) bodyMap);
                    context.setRedirect("/lms");
                    break;
                default:
                    log.info("ACTION ERROR " + action);
                    break;
            }
        }
    }

    /** Период обнуления лога (дни) со страницы плагина: 0..365, 0 = не обнулять. */
    private static void setLogResetDays(String value) {
        try {
            int days = Integer.parseInt(value == null ? "" : value.trim());
            if (days < 0) days = 0;
            if (days > 365) days = 365;
            knovash.saclient.web.Settings.KeyValue.VALUE_LOG_RESET_DAYS.setValue(days);
            settings.saveToFile();
            log.info("LOG RESET DAYS SET: " + days);
        } catch (NumberFormatException e) {
            log.warn("LOG RESET DAYS INVALID: " + value);
        }
    }
}
