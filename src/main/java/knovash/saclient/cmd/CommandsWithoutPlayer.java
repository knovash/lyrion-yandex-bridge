package knovash.saclient.cmd;

import lombok.extern.log4j.Log4j2;
import knovash.saclient.Tasker;
import knovash.saclient.player.ActionsAsync;
import knovash.saclient.yandex.Yandex;
import knovash.saclient.yandex.YandexInfo;

import static knovash.saclient.Main.finish;
import static knovash.saclient.Main.start;
import static knovash.saclient.web.SettingsTasker.settingsTasker;

@Log4j2
public class CommandsWithoutPlayer {

    public static String run(String action, String value, String body) {
        log.info(start);
        String response = action + "OK";
        switch (action) {
            case "stop_all":
                ActionsAsync.stopAll();
                break;
            case "remote_switch":
                ActionsAsync.remoteSwitchToNextPlayer(); // переключить пульт на следущий плеер
                break;
            case "ready": // Таскер ответ когда можно делать апдейт после завершения действий плееров
                response = Tasker.ready();
                break;
            //case "update_players":
            //    lmsPlayers.updatePlayers(); // ручное обновление
            //    break;
            //case "spotify_me":
            //    Spotify.me();
            //    break;
            case "its_alive":
                log.info("ITS ALIVE"); // для теста
                break;
            case "settings_get": // Tasker получает настройки
                settingsTasker.saveToFile();
                response = settingsTasker.settingsGet();
                break;
            case "settings_post": // Tasker присылает измененные настройки
                settingsTasker.settingsPost(body);
                break;
            case "tasker_ip": // Tasker присылает свой ip
                Tasker.taskerIpSet(body);
                break;
            case "aliceid_by_serial": // wizard-скрипты с ноута: UUID УДЯ-устройства по серийнику станции
                response = aliceIdBySerial(value);
                break;
            default:
                response =null;
                break;
        }
        log.info(finish);
        return response;
    }

    /** UUID УДЯ-устройства (поле id) по серийнику станции (quasar_info.device_id).
     * Для local_commands.sh: скрипт читает серийник с колонки по SSH и спрашивает здесь. */
    private static String aliceIdBySerial(String serial) {
        if (serial == null || serial.isBlank()) return "ERROR пустой серийник";
        if (Yandex.yandexInfo == null || Yandex.yandexInfo.devices == null)
            return "ERROR yandexInfo не загружен (перезапустить/подождать)";
        for (YandexInfo.Device dv : Yandex.yandexInfo.devices) {
            if (dv == null || dv.quasar_info == null || !serial.equals(dv.quasar_info.device_id)) continue;
            if (dv.id == null || dv.id.isBlank()) return "ERROR у устройства нет id";
            log.info("ALICEID BY SERIAL " + serial + " -> " + dv.id + " (" + dv.name + ")");
            return dv.id;
        }
        return "ERROR устройство с серийником " + serial + " не найдено в УДЯ";
    }
}