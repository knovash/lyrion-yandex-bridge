package knovash.saclient.web;

import knovash.saclient.Context;
import knovash.saclient.lms.Player;
import knovash.saclient.yandex.Yandex;
import knovash.saclient.yandex.YandexInfo;
import knovash.saclient.Main;
import knovash.saclient.utils.Utils;
import lombok.extern.log4j.Log4j2;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Страница /stations — «Рутованные станции»: список станций (ssh root@ip -p порт),
 * проверка их текущей привязки (какой сервер прописан в commandslistener/squeezelite)
 * и кнопка «Обновить LMS ip» — смена привязки станций при переезде сервера
 * LMS/sa_client на другой IP. Перенастройка выполняется ТОЛЬКО по нажатию
 * (решение владельца 12.11 — ничего автоматического).
 *
 * Рецепт обкатан вручную 12.11 (.120/.126): commandslistener = /data/opt/bin/commandslistener.sh
 * (writable), адрес squeezelite-сервера в /etc/init.d/S98squeeze (rootfs станций
 * RO — remount rw на время правки), sshd станций (S99zdropbear) на порту 2222.
 * Новый адрес = Main.myIp (этот сервер). Список и пароль — data/stations.json
 * (gitignored, как и все данные).
 */
@Log4j2
public class PageStations {

    private static final Path FILE = Paths.get("data", "stations.json");
    private static volatile String roomSyncResult = "";
    private static volatile String lastResult = "";
    /** Последний скан сети: строки таблицы, найденные рутованные ip, подпись когда. */
    private static volatile String lastScanRows = "";
    private static volatile List<String> lastScanRooted = new ArrayList<>();
    private static volatile String lastScanAt = "";

    private static final Pattern IP_RE = Pattern.compile("\\b(\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3})\\b");
    private static final Pattern NEIGH_RE = Pattern.compile("^(\\d+\\.\\d+\\.\\d+\\.\\d+).*lladdr\\s+([0-9a-fA-F:]{17})");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Дистрибутив рут-комплекта: zip в корне репо, raw-URL стабилен между релизами. */
    private static final String ROOT_ZIP_URL =
            "https://raw.githubusercontent.com/knovash/lyrion-yandex-bridge/main/alice-root-wizard.zip";
    private static final String ROOT_MANUAL_URL =
            "https://raw.githubusercontent.com/knovash/lyrion-yandex-bridge/main/alice-root-wizard/manual.txt";

    public static Context action(Context context) {
        // /stations?bt=1 — страница «Настройки BT пульта» (раскладка кнопок, поддерживаемые пульты)
        if (context.queryMap != null && "1".equals(context.queryMap.get("bt"))) {
            renderBtSettings(context);
        } else {
            render(context);
        }
        return context;
    }

    /** Страница «Настройки BT пульта»: стандартная раскладка + список поддерживаемых пультов. */
    private static void renderBtSettings(Context context) {
        String inner =
                "<fieldset><legend><b>Настройки BT пульта</b></legend>" +
                        "<h3>Стандартная раскладка кнопок BT-пульта</h3>" +
                        "<p>Раскладка одинакова для всех пультов, подключённых к рутованным станциям. " +
                        "Если на пульте реально нет какой-то кнопки — её команда просто недоступна.</p>" +
                        "<table border='1' cellpadding='4' cellspacing='0'>" +
                        "<tr><th>Кнопка пульта</th><th>Команда</th></tr>" +
                        "<tr><td><b>OK</b></td><td>Play / Pause</td></tr>" +
                        "<tr><td><b>VOL+ / VOL−</b></td><td>Громкость плеера LMS +/−</td></tr>" +
                        "<tr><td><b>◀ (влево)</b></td><td>Предыдущий трек/канал</td></tr>" +
                        "<tr><td><b>▶ (вправо)</b></td><td>Следующий трек/канал</td></tr>" +
                        "<tr><td><b>▲ (вверх)</b></td><td>Предыдущий канал (избранное)</td></tr>" +
                        "<tr><td><b>▼ (вниз)</b></td><td>Следующий канал (избранное)</td></tr>" +
                        "<tr><td><b>Home</b></td><td>«Переключи сюда» (музыку в эту комнату)</td></tr>" +
                        "<tr><td><b>Search</b></td><td>«Что играет» (голосовой ответ)</td></tr>" +
                        "<tr><td><b>1 … 9, 0</b></td><td>Каналы избранного LMS №1…№10</td></tr>" +
                        "</table><br>" +
                        "<p><b>Поддерживаемые пульты</b> (подключение кнопкой «Подключить пульт» в списке станций " +
                        "или bt-connect.sh на колонке):</p>" +
                        "<ul>" +
                        "<li><b>G20S PRO</b> — все кнопки</li>" +
                        "<li><b>ATV Remote r3</b> — все кнопки + Search</li>" +
                        "<li><b>Xiaomi RC</b> — OK, VOL±, ◀▶, Home, цифры</li>" +
                        "<li><b>BPR2S</b> — OK, VOL±, ◀▶, ▲▼</li>" +
                        "</ul>" +
                        "<p><b>Подключение нового пульта:</b> нажмите «Подключить пульт» напротив станции → " +
                        "зажмите комбо паринга на пульте (LED мигает) → колонка пикнет 3 раза = подключено.</p>" +
                        "<p>Комбо паринга: G20S = OK+Return · ATV3 = Back+Home · Xiaomi = Home+Menu · BPR2S = OK+Vol−</p>" +
                        "<p><a href='/stations'>← Назад к списку станций</a></p>" +
                        "</fieldset>";
        context.bodyResponse = PageIndex.pageOuter(inner, "Настройки BT пульта", "Настройки BT пульта");
        context.code = 200;
    }

    private static void render(Context context) {
        JSONObject root = read();
        JSONArray stations = root.optJSONArray("stations");
        String pass = root.optString("sshPassword", "");

        StringBuilder rows = new StringBuilder();
        for (int i = 0; stations != null && i < stations.length(); i++) {
            JSONObject st = stations.optJSONObject(i);
            if (st == null) continue;
            String ip = st.optString("ip", "");
            String name = st.optString("name", "");
            if (name.isEmpty() || "?".equals(name)) name = "станция " + ip;
            int port = st.optInt("port", 2222);
            String room = st.optString("room", "");
            String btPlayer = st.optString("btPlayer", "");
            rows.append("<tr><td>").append(escape(name))
                    .append("</td><td><code>").append(escape(ip)).append(':').append(port).append("</code></td>")
                    .append("<td>").append(room.isEmpty() ? "—" : escape(room)).append("</td>")
                    .append("<td>").append(btPlayer.isEmpty() ? "—" : escape(btPlayer)).append("</td>")
                    .append(svcCell(st.optJSONObject("services"), "sq", ip, "squeezelite"))
                    .append(svcCell(st.optJSONObject("services"), "ap", ip, "AirPlay"))
                    .append(svcCell(st.optJSONObject("services"), "wp", ip, "лок.команды"))
                    .append(btCell(st, ip))
                    .append(deleteCell(ip))
                    .append("</tr>");
        }
        if (rows.length() == 0) rows.append("<tr><td colspan='9'>станции не заданы — нажмите «Найти» или добавьте вручную ниже</td></tr>");

        String scanBlock = lastScanRows.isEmpty() ? "" :
                "<h3>Скан сети (" + escape(lastScanAt) + ")</h3>" +
                "<table border='1' cellpadding='4' cellspacing='0'>" +
                "<tr><th>IP</th><th>MAC</th><th>Устройство</th><th>:2222 ssh</th><th>:5555 adb</th><th></th></tr>" +
                lastScanRows + "</table>" +
                (lastScanRooted.isEmpty() ? "" :
                        "<form method='POST' action='/form'><input type='hidden' name='action' value='station_scan_add'>" +
                        "<input type='hidden' name='station_ip' value='*'>" +
                        "<button type='submit'>Добавить все станции с рутом (" + lastScanRooted.size() + ")</button></form>");

        String inner =
                "<fieldset><legend><b>Рутованные станции</b></legend>" +
                        "<p>Привязка станций к серверу: commandslistener шлёт локальные фразы на веб этого клиента, " +
                        "squeezelite станции подключается к LMS. Кнопка <b>«Обновить»</b> обновляет статус всех станций " +
                        "и, если IP сервера сменился, перепрописывает адреса на этот сервер и перезапускает сервисы " +
                        "(актуальная привязка — не трогается). Ничего автоматического не происходит.</p>" +
                        "<table border='1' cellpadding='4' cellspacing='0'>" +
                        "<tr><th>Станция</th><th>Адрес</th><th>Комната</th><th>Плеер (пульт)</th><th>squeezelite</th><th>AirPlay</th><th>лок.команды</th><th>пульт</th><th></th></tr>" + rows + "</table>" +
                        "<form method='POST' action='/form' style='display:inline'><input type='hidden' name='action' value='station_update'>" +
                        "<button type='submit'>Обновить</button></form>" +
                        (lastResult.isEmpty() ? "" :
                                "<h3>Результат последней операции</h3><pre>" + escape(lastResult) + "</pre>") +
                        "</fieldset>" +
                        "<fieldset><legend><b>Поиск и добавление станций</b></legend>" +
                        "<form method='POST' action='/form' style='display:inline'><input type='hidden' name='action' value='station_scan'>" +
                        "<button type='submit'>Найти станции с рутом в сети</button></form> " +
                        "<small>Скан подсети: :2222 открыт = рут (ssh), :5555 = adb; остальные живые хосты — по MAC.</small><br><br>" +
                        "<form method='POST' action='/form' style='display:inline'><input type='hidden' name='action' value='station_add'>" +
                        "Добавить вручную (скан не видит — другая подсеть): " +
                        "<input type='text' name='station_ip' size='16' placeholder='192.168.1.115'> " +
                        "<button type='submit'>Добавить</button></form>" +
                        scanBlock +
                        "<h3>Доступ</h3>" +
                        "<form method='POST' action='/form'>" +
                        "<input type='hidden' name='action' value='stations_save'>" +
                        "SSH-пароль root станций: <input type='text' name='ssh_password' value=\"" + escape(pass) + "\" size='20'> " +
                        "<small>(хранится в data/stations.json на этом сервере)</small> " +
                        "<button type='submit'>Сохранить</button></form>" +
                        "<p><b>Нет рута на станции?</b> Скачайте комплект для самостоятельной установки с ноутбука (Linux): " +
                        "<a href='" + ROOT_ZIP_URL + "'>Скачать скрипты получения рут (zip)</a> — " +
                        "распакуйте и действуйте по <a href='" + ROOT_MANUAL_URL + "'>manual.txt</a>.</p>" +
                        "</fieldset>";

        context.bodyResponse = PageIndex.pageOuter(inner, "Настройки root яндекс колонок", "Настройки root яндекс колонок");
        context.code = 200;
    }

    // ==================== операции (из ProcessForm) ====================

    /** Сохранение: пароль всегда; список — только если пришёл stations_list (textarea убрана,
     *  форма пароля отдельная; старые клиенты с textarea тоже работают). */
    public static void save(Map<String, String> body) {
        String pass = body.getOrDefault("ssh_password", "");
        JSONObject root = read();
        String savedList = "";
        if (body.containsKey("stations_list")) {
            JSONArray old = root.optJSONArray("stations");
            JSONArray arr = new JSONArray();
            for (String line : body.get("stations_list").split("\\r?\\n")) {
                String ip = extractIp(line.trim());
                if (ip == null) continue;
                JSONObject st = findByIp(old, ip);
                if (st == null) {
                    st = new JSONObject().put("name", "станция " + ip).put("port", 2222);
                }
                st.put("ip", ip);
                st.put("port", st.optInt("port", 2222));
                String name = st.optString("name", "");
                if (name.isEmpty() || "?".equals(name)) st.put("name", "станция " + ip);
                arr.put(st);
            }
            root.put("stations", arr);
            savedList = " Список станций сохранён (" + arr.length() + " шт.).";
        }
        root.put("sshPassword", pass);
        write(root);
        lastResult = "SSH-пароль сохранён." + savedList + " Имена и статусы подтянутся после «Проверить».";
        log.info("STATIONS saved: password" + (savedList.isEmpty() ? "" : " + list"));
    }

    /** Проверка (check — теперь полный статус сервисов) или перенастройка (repoint). Ключ — ip. */
    public static Context op(Context context, String kind, String target) {
        JSONObject root = read();
        String pass = root.optString("sshPassword", "");
        JSONArray stations = root.optJSONArray("stations");
        boolean all = target == null || target.isBlank() || "ALL".equalsIgnoreCase(target);
        StringBuilder out = new StringBuilder();
        int done = 0;
        boolean changed = false;
        // свежие устройства/комнаты УДЯ (сопоставление станций по серийнику в applyStatus)
        if ("check".equals(kind)) {
            try { Yandex.devicesGetFromYandexInfo(); } catch (Exception e) { log.warn("yandexInfo refresh: " + e); }
        }
        for (int i = 0; stations != null && i < stations.length(); i++) {
            JSONObject st = stations.optJSONObject(i);
            if (st == null) continue;
            String ip = st.optString("ip", "");
            if (!all && !ip.equals(target) && !st.optString("name", "").equals(target)) continue;
            out.append("=== ").append(st.optString("name", ip)).append(" (").append(ip).append(") ===\n");
            if ("check".equals(kind)) {
                String res = sshExec(ip, st.optInt("port", 2222), pass, scriptStatus());
                out.append(res).append('\n');
                applyStatus(root, st, res);
                changed = true;
            } else {
                out.append(sshExec(ip, st.optInt("port", 2222), pass, scriptRepoint(Main.myIp))).append('\n');
            }
            done++;
        }
        if (done == 0) out.append("станция не найдена: ").append(target);
        if (changed) write(root);
        lastResult = out.toString() + roomSyncResult;
        roomSyncResult = "";
        log.info("STATIONS " + kind + " " + target + ":\n" + lastResult);
        render(context);
        return context;
    }

    /** Запустить bt-connect.sh на станции (автопоиск + подключение пульта, фон). */
    public static Context btConnect(Context context, String ip) {
        JSONObject root = read();
        String pass = root.optString("sshPassword", "");
        JSONObject st = findByIp(root.optJSONArray("stations"), ip);
        if (ip == null || ip.isBlank() || st == null) {
            lastResult = "станция не найдена: " + ip;
        } else {
            String res = sshExec(ip, st.optInt("port", 2222), pass,
                    "setsid sh -c 'setsid /bin/sh /data/opt/bin/bt-connect.sh </dev/null >/tmp/btc-page.log 2>&1 &' >/dev/null 2>&1; sleep 1; echo ЗАПУЩЕНО");
            lastResult = "=== " + st.optString("name", ip) + " (" + ip + "): подключение пульта ===\n"
                    + res + "\n"
                    + "Зажмите комбо паринга на пульте (LED мигает) и жмите кнопки!\n"
                    + "Результат: колонка пикнет 3 раза, статус обновится после «Проверить».\n"
                    + "Лог станции: /tmp/btc-page.log";
            log.info("STATIONS bt-connect launched: " + ip);
        }
        render(context);
        return context;
    }

    /** Кнопка «удалить» у пульта: отвязать от станции (бонд + слушатель + bt.conf),
     *  затем свежий статус станции. mac — любой регистр (бонды — верхний, bt.conf — нижний). */
    public static Context btRemove(Context context, String ip, String mac) {
        JSONObject root = read();
        String pass = root.optString("sshPassword", "");
        JSONObject st = findByIp(root.optJSONArray("stations"), ip);
        if (ip == null || ip.isBlank() || st == null
                || mac == null || !mac.matches("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}")) {
            lastResult = "станция или пульт не найдены: " + ip + " / " + mac;
            log.warn("STATIONS bt-remove bad request: " + ip + " / " + mac);
        } else {
            String res = sshExec(ip, st.optInt("port", 2222), pass,
                    scriptBtRemove(mac) + "\n" + scriptStatus());
            applyStatus(root, st, res);
            write(root);
            lastResult = "=== " + st.optString("name", ip) + " (" + ip + "): пульт "
                    + mac.toUpperCase() + " отвязан (бонд + слушатель + bt.conf) ===\n" + res;
            log.info("STATIONS bt-remove " + ip + " " + mac);
        }
        render(context);
        return context;
    }

    /** Кнопка «Обновить»: по всем станциям — свежий статус + УСЛОВНЫЙ репойнт
     *  (адреса перепрописываются на этот сервер ТОЛЬКО если протухли, актуальная
     *  привязка не трогается). Заменяет «Проверить ВСЕ» и «Обновить LMS ip ВСЕ». */
    public static Context update(Context context) {
        JSONObject root = read();
        String pass = root.optString("sshPassword", "");
        JSONArray stations = root.optJSONArray("stations");
        StringBuilder out = new StringBuilder();
        int done = 0;
        for (int i = 0; stations != null && i < stations.length(); i++) {
            JSONObject st = stations.optJSONObject(i);
            if (st == null) continue;
            String ip = st.optString("ip", "");
            if (ip.isEmpty()) continue;
            String res = sshExec(ip, st.optInt("port", 2222), pass,
                    scriptStatus() + "\n" + scriptUpdate(Main.myIp));
            out.append("=== ").append(st.optString("name", ip)).append(" (").append(ip).append(") ===\n")
                    .append(res).append('\n');
            applyStatus(root, st, res);
            done++;
        }
        if (done == 0) out.append("станции не заданы — добавьте ниже");
        write(root);
        lastResult = out.toString() + roomSyncResult;
        roomSyncResult = "";
        log.info("STATIONS update ALL:\n" + lastResult);
        render(context);
        return context;
    }

    /** Включить/выключить сервис на станции (только старт/стоп установленного). service: sq|ap|wp|bt. */
    public static Context service(Context context, String ip, String service, String state) {
        JSONObject root = read();
        String pass = root.optString("sshPassword", "");
        JSONObject st = findByIp(root.optJSONArray("stations"), ip);
        if (ip == null || ip.isBlank() || st == null) {
            lastResult = "станция не найдена: " + ip;
        } else {
            boolean on = "on".equalsIgnoreCase(state);
            String title = "sq".equals(service) ? "squeezelite" : "ap".equals(service) ? "AirPlay" : "лок.команды";
            String res = sshExec(st.optString("ip"), st.optInt("port", 2222), pass,
                    scriptService(service, on) + "\n" + scriptStatus());
            applyStatus(root, st, res);
            write(root);
            lastResult = "=== " + st.optString("name", ip) + " (" + ip + "): " + title
                    + " → " + (on ? "ВКЛ" : "ВЫКЛ") + " ===\n" + res;
            log.info("STATIONS service " + ip + " " + service + " " + state);
        }
        render(context);
        return context;
    }

    /** Кнопка «удалить» у фичи (squeezelite/AirPlay/лок.команды): ПОЛНОЕ удаление
     *  со станции — процессы + init-скрипты (/etc/init.d и /data/opt/disabled) +
     *  файлы фичи, затем свежий статус. */
    public static Context serviceRemove(Context context, String ip, String service) {
        JSONObject root = read();
        String pass = root.optString("sshPassword", "");
        JSONObject st = findByIp(root.optJSONArray("stations"), ip);
        if (ip == null || ip.isBlank() || st == null) {
            lastResult = "станция не найдена: " + ip;
        } else {
            String title = "sq".equals(service) ? "squeezelite" : "ap".equals(service) ? "AirPlay" : "лок.команды";
            String res = sshExec(ip, st.optInt("port", 2222), pass,
                    scriptServiceRemove(service) + "\n" + scriptStatus());
            applyStatus(root, st, res);
            write(root);
            lastResult = "=== " + st.optString("name", ip) + " (" + ip + "): " + title + " — ФИЧА УДАЛЕНА ===\n" + res;
            log.info("STATIONS service-remove " + ip + " " + service);
        }
        render(context);
        return context;
    }

    /** Кнопка «Установить» у фичи (squeezelite/AirPlay/лок.команды): развернуть
     *  фичу на станции из payload (ресурсы jar: /payload/sq|wp|ap) и запустить.
     *  sq: бинарь + S98squeeze (IP этого сервера, имя «Yandex Lite 2 SL»).
     *  wp: alice_ipc_mon + tcpcat + commandslistener (LMS/SAC — этот сервер,
     *  ROOM/SQP — данные станции; ALICEID резолвится на станции по серийнику
     *  через /cmd?action=aliceid_by_serial) + S97cmdlistener.
     *  ap: opkg-пакеты Entware (длинный таймаут) + бинари в /data/opt/airplay/bin
     *  + conf (airplay_device_id = MAC станции) + .asoundrc + S99zairplay-lite1.
     *  ВАЖНО: ap — best effort (в стае нет станций с AirPlay, e2e не гонялся). */
    public static Context serviceInstall(Context context, String ip, String service) {
        JSONObject root = read();
        String pass = root.optString("sshPassword", "");
        JSONObject st = findByIp(root.optJSONArray("stations"), ip);
        if (ip == null || ip.isBlank() || st == null) {
            lastResult = "станция не найдена: " + ip;
            log.warn("STATIONS service-install bad request: " + ip + " / " + service);
            render(context);
            return context;
        }
        int port = st.optInt("port", 2222);
        String title = "sq".equals(service) ? "squeezelite" : "ap".equals(service) ? "AirPlay" : "лок.команды";
        StringBuilder out = new StringBuilder("=== " + st.optString("name", ip) + " (" + ip
                + "): установка " + title + " ===\n");
        switch (service == null ? "wp" : service) {
            case "sq":
                installSq(ip, port, pass, out);
                break;
            case "ap":
                installAp(ip, port, pass, st, out);
                break;
            default:
                installWp(ip, port, pass, st, out);
        }
        String status = sshExec(ip, port, pass, scriptStatus());
        applyStatus(root, st, status);
        write(root);
        out.append('\n').append(status);
        lastResult = out.toString();
        log.info("STATIONS service-install " + ip + " " + service);
        render(context);
        return context;
    }

    private static void installSq(String ip, int port, String pass, StringBuilder out) {
        byte[] bin = payloadRes("sq/squeezelite");
        String tpl = payloadText("sq/S98squeeze");
        if (bin == null || tpl == null) {
            out.append("ошибка: payload sq не найден в jar\n");
            return;
        }
        out.append(sshPut(ip, port, pass, "/data/opt/bin/squeezelite", bin, true)).append('\n');
        String init = tpl.replace("-s 192.168.1.137", "-s " + Main.myIp);
        out.append(sshExec(ip, port, pass, "mount -o remount,rw /")).append('\n');
        out.append(sshPut(ip, port, pass, "/etc/init.d/S98squeeze", init.getBytes(StandardCharsets.UTF_8), true)).append('\n');
        out.append(sshExec(ip, port, pass,
                "sync; mount -o remount,ro /\n"
                        + "killall squeezelite 2>/dev/null; sleep 1\n"
                        + "/etc/init.d/S98squeeze start; sleep 3\n"
                        + "pidof squeezelite >/dev/null && echo 'squeezelite ЗАПУЩЕН' || echo 'squeezelite НЕ поднялся (лог: /tmp/squeezelite.log)'")).append('\n');
    }

    private static void installWp(String ip, int port, String pass, JSONObject st, StringBuilder out) {
        byte[] mon = payloadRes("wp/alice_ipc_mon");
        byte[] tcp = payloadRes("wp/tcpcat");
        String tpl = payloadText("wp/commandslistener.sh");
        String init = payloadText("wp/S97cmdlistener");
        if (mon == null || tcp == null || tpl == null || init == null) {
            out.append("ошибка: payload wp не найден в jar\n");
            return;
        }
        String cl = tpl
                .replaceAll("(?m)^LMS=.*$", "LMS=" + Main.myIp + ":9000")
                .replaceAll("(?m)^SAC=.*$", "SAC=http://" + Main.myIp + ":8888")
                .replaceAll("(?m)^ROOM=.*$", "ROOM='" + st.optString("room", "") + "'")
                .replaceAll("(?m)^SQP=.*$", "SQP='" + st.optString("mac", "") + "'");
        out.append(sshPut(ip, port, pass, "/data/opt/bin/alice_ipc_mon", mon, true)).append('\n');
        out.append(sshPut(ip, port, pass, "/data/opt/bin/tcpcat", tcp, true)).append('\n');
        out.append(sshPut(ip, port, pass, "/data/opt/bin/commandslistener.sh", cl.getBytes(StandardCharsets.UTF_8), true)).append('\n');
        out.append(sshExec(ip, port, pass, "mount -o remount,rw /")).append('\n');
        out.append(sshPut(ip, port, pass, "/etc/init.d/S97cmdlistener", init.getBytes(StandardCharsets.UTF_8), true)).append('\n');
        out.append(sshExec(ip, port, pass,
                "chmod 755 /etc/init.d/S97cmdlistener\n"
                        + "SERIAL=$(tr ' ' '\\n' </proc/cmdline | grep androidboot.serialno | cut -d= -f2)\n"
                        + "A=$(busybox wget -q -O - -T 10 'http://" + Main.myIp + ":8888/cmd?action=aliceid_by_serial&value='$SERIAL 2>/dev/null | grep -oE '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}')\n"
                        + "if [ -n \"$A\" ]; then sed -i \"s#^ALICEID=.*#ALICEID='$A'#\" /data/opt/bin/commandslistener.sh; echo \"ALICEID: $A\"; else echo 'ALICEID не резолвился (озвучка whats_say не будет; фразы работают)'; fi\n"
                        + "sh -n /data/opt/bin/commandslistener.sh && echo 'синтаксис commandslistener ок'\n"
                        + "sync; mount -o remount,ro /\n"
                        + "/etc/init.d/S97cmdlistener start; sleep 2\n"
                        + "ps | grep -q 'commandslistene[r]' && echo 'commandslistener работает' || echo 'commandslistener НЕ поднялся (/tmp/commandslistener.err)'")).append('\n');
    }

    private static void installAp(String ip, int port, String pass, JSONObject st, StringBuilder out) {
        String init = payloadText("ap/S99zairplay-lite1");
        String confTpl = payloadText("ap/shairport-sync.conf");
        String asound = payloadText("ap/.asoundrc");
        if (init == null || confTpl == null || asound == null) {
            out.append("ошибка: payload ap не найден в jar\n");
            return;
        }
        String conf = confTpl.replace("0xB8876EE54E6CL",
                "0x" + st.optString("mac", "").replace(":", "").toUpperCase() + "L");
        out.append(sshExec(ip, port, pass,
                "if [ -x /opt/bin/opkg ]; then echo 'Entware ок'; else echo 'НЕТ Entware (opkg) — установка невозможна, нужен root-кит'; fi\n"
                        + "test -x /opt/bin/opkg || exit 0\n"
                        + "/opt/bin/opkg update\n"
                        + "/opt/bin/opkg install dbus avahi shairport-sync nqptp\n", 240)).append('\n');
        out.append(sshExec(ip, port, pass,
                "mkdir -p /data/opt/airplay/bin\n"
                        + "cp /opt/bin/shairport-sync /data/opt/airplay/bin/ 2>/dev/null || echo 'нет /opt/bin/shairport-sync — opkg не поставил'\n"
                        + "cp /opt/bin/nqptp /data/opt/airplay/bin/ 2>/dev/null\n"
                        + "ls /data/opt/airplay/bin/")).append('\n');
        out.append(sshPut(ip, port, pass, "/data/opt/airplay/shairport-sync.conf", conf.getBytes(StandardCharsets.UTF_8), false)).append('\n');
        out.append(sshPut(ip, port, pass, "/data/opt/airplay/.asoundrc", asound.getBytes(StandardCharsets.UTF_8), false)).append('\n');
        out.append(sshExec(ip, port, pass, "mount -o remount,rw /")).append('\n');
        out.append(sshPut(ip, port, pass, "/etc/init.d/S99zairplay-lite1", init.getBytes(StandardCharsets.UTF_8), true)).append('\n');
        out.append(sshExec(ip, port, pass,
                "chmod 755 /etc/init.d/S99zairplay-lite1; sync; mount -o remount,ro /\n"
                        + "/etc/init.d/S99zairplay-lite1 start; sleep 5\n"
                        + "ps | grep -qE 'shairpo[r]t|nqpt[p]' && echo 'AirPlay-процессы подняты' || echo 'AirPlay-процессы НЕ поднялись (/tmp/shairport.log)'\n"
                        + "echo 'ap-install: best effort (e2e не гонялся — нет станций с AirPlay)'")).append('\n');
    }

    // ==================== SSH (системный ssh+sshpass; скрипт подаётся на stdin) ====================
    // ssh-клиент сервера совместим с любыми алгоритмами станций (JSch не осилил
    // ed25519-only dropbear Лайтов). Скрипт уходит через "sh -s" — без экранирования.
    private static String sshExec(String ip, int port, String pass, String cmd) {
        return sshExec(ip, port, pass, cmd, 35);
    }

    /** timeoutSec — для длинных операций (AirPlay: opkg update/install занимает минуты). */
    private static String sshExec(String ip, int port, String pass, String cmd, int timeoutSec) {
        if (ip == null || ip.isBlank()) return "ошибка: не задан ip";
        if (pass == null || pass.isBlank()) return "ошибка: не задан ssh-пароль (см. форму ниже)";
        Process p = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "sshpass", "-p", pass, "ssh", "-p", String.valueOf(port),
                    "-o", "StrictHostKeyChecking=no",
                    "-o", "UserKnownHostsFile=/dev/null",
                    "-o", "ConnectTimeout=10",
                    "root@" + ip, "sh -s");
            pb.redirectErrorStream(true);
            p = pb.start();
            p.getOutputStream().write(cmd.getBytes(StandardCharsets.UTF_8));
            p.getOutputStream().close();
            if (!p.waitFor(timeoutSec, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                return "таймаут ssh (" + timeoutSec + "с)";
            }
            return new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (Exception e) {
            String m = e.getMessage() == null ? e.toString() : e.getMessage();
            if (m.contains("Cannot run program"))
                return "ошибка: на сервере нет sshpass/ssh — apt install sshpass openssh-client";
            return "SSH ERROR: " + m;
        } finally {
            if (p != null && p.isAlive()) p.destroyForcibly();
        }
    }

    /** Залить файл на станцию по SSH: байты уходит на stdin → cat > remotePath
     *  (+chmod 755). Бинарь-безопасно (scp на dropbear Лайтов не работает). */
    private static String sshPut(String ip, int port, String pass, String remotePath, byte[] data, boolean executable) {
        if (ip == null || ip.isBlank()) return "ошибка: не задан ip";
        if (pass == null || pass.isBlank()) return "ошибка: не задан ssh-пароль (см. форму ниже)";
        Process p = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "sshpass", "-p", pass, "ssh", "-p", String.valueOf(port),
                    "-o", "StrictHostKeyChecking=no",
                    "-o", "UserKnownHostsFile=/dev/null",
                    "-o", "ConnectTimeout=10",
                    "root@" + ip, "cat > " + remotePath + (executable ? " && chmod 755 " + remotePath : ""));
            pb.redirectErrorStream(true);
            p = pb.start();
            p.getOutputStream().write(data);
            p.getOutputStream().close();
            if (!p.waitFor(35, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                return "таймаут ssh (35с): " + remotePath;
            }
            String res = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            return res.isEmpty() ? "залит: " + remotePath : remotePath + ": " + res;
        } catch (Exception e) {
            String m = e.getMessage() == null ? e.toString() : e.getMessage();
            if (m.contains("Cannot run program"))
                return "ошибка: на сервере нет sshpass/ssh — apt install sshpass openssh-client";
            return "SSH PUT ERROR (" + remotePath + "): " + m;
        } finally {
            if (p != null && p.isAlive()) p.destroyForcibly();
        }
    }

    /** Байты payload-файла из ресурсов jar (/payload/sq|wp|ap/…). null = нет ресурса. */
    private static byte[] payloadRes(String name) {
        try (InputStream is = PageStations.class.getResourceAsStream("/payload/" + name)) {
            return is == null ? null : is.readAllBytes();
        } catch (Exception e) {
            log.warn("payload resource " + name + ": " + e.getMessage());
            return null;
        }
    }

    private static String payloadText(String name) {
        byte[] b = payloadRes(name);
        return b == null ? null : new String(b, StandardCharsets.UTF_8);
    }

    /**
     * Полный статус станции одним вызовом: MAC/серийник/ROOM из commandslistener, адреса LMS/SAC,
     * установленность и живость squeezelite / лок.команд / AirPlay. Ключи парсятся applyStatus().
     */
    static String scriptStatus() {
        return "MAC=$(cat /sys/class/net/wlan0/address 2>/dev/null)\n"
                + "SERIAL=$(tr ' ' '\\n' </proc/cmdline | grep androidboot.serialno | cut -d= -f2)\n"
                + "ROOM=$(sed -n \"s/^ROOM=//p\" /data/opt/bin/commandslistener.sh /data/opt/bin/whatplays.sh 2>/dev/null | head -1 | sed \"s/[[:space:]]*#.*$//; s/^['\\\"]//; s/['\\\"]$//\")\n"
                + "echo \"MAC=$MAC\"\n"
                + "echo \"SERIAL=$SERIAL\"\n"
                + "echo \"ROOM=$ROOM\"\n"
                + "echo \"LMS=$(grep '^LMS=' /data/opt/bin/commandslistener.sh 2>/dev/null | head -1 | cut -d= -f2-)\"\n"
                + "echo \"SAC=$(grep '^SAC=' /data/opt/bin/commandslistener.sh 2>/dev/null | head -1 | cut -d= -f2-)\"\n"
                + "echo \"SQS=$(grep -oE '[0-9]+\\.[0-9]+\\.[0-9]+\\.[0-9]+' /etc/init.d/S98squeeze 2>/dev/null | sort -u | tr '\\n' ' ')\"\n"
                + "echo \"SQ_INST=$([ -x /data/opt/bin/squeezelite ] && echo 1 || echo 0)\"\n"
                + "echo \"SQ_RUN=$(pidof squeezelite >/dev/null 2>&1 && echo 1 || echo 0)\"\n"
                + "echo \"WP_INST=$([ -f /data/opt/bin/commandslistener.sh ] || [ -f /data/opt/bin/whatplays.sh ] && echo 1 || echo 0)\"\n"
                + "echo \"WP_RUN=$(ps | grep -q 'commandslistene[r]' && echo 1 || echo 0)\"\n"
                + "echo \"AP_INST=$([ -f /etc/init.d/S99zairplay-lite1 ] || [ -d /data/opt/airplay ] && echo 1 || echo 0)\"\n"
                + "echo \"AP_RUN=$(ps | grep -qE 'shairpo[r]t|avah[i]|nqpt[p]' && echo 1 || echo 0)\"\n"
                + "echo \"BT_INST=$([ -x /data/opt/bin/btrcv ] && echo 1 || echo 0)\"\n"
                + "echo \"BT_RUN=$(ps | grep -q 'btrc[v]' && echo 1 || echo 0)\"\n"
                + "echo \"BT_REMOTES=$(grep -vcE '^#|^$|server|default' /data/opt/bt.conf 2>/dev/null || echo 0)\"\n"
                + "echo \"BT_CONF=$(grep -vE '^#|^$' /data/opt/bt.conf 2>/dev/null | tr '\n' '|')\"\n"
                + "BONDS=$(for D in /opt/var/lib/bluetooth/*/; do for M in $(ls \"$D\" 2>/dev/null | grep -E ^[0-9A-F:]{17}$); do N=$(grep -h ^Name= \"$D$M/info\" 2>/dev/null | cut -d= -f2); echo \"$M ${N:-?}\"; done; done | sort -u | paste -sd,)\n"
                + "echo \"BT_BONDS=$BONDS\"\n"
                + "echo \"PROCS=$(ps | grep -cE 'commandslistene[r]|squeezelite')\"\n";
    }

    /**
     * Отвязка BT-пульта от станции (кнопка «удалить»): самодостаточный аналог bt-remove.sh v3.
     * ВАЖНО: живые бонды лежат в /opt/var/lib/bluetooth (вендор bluez), а bt-remove.sh v2
     * на станциях ищет их в /data/opt/bluetooth и «не находит» — поэтому не завязываемся
     * на станционный скрипт. Гасит: бонд (все хранилища), слушателя + супервизор,
     * btmgmt-whitelist, heartbeat, строку bt.conf (пульт-«призрак» без бонда тоже вычищается).
     */
    static String scriptBtRemove(String mac) {
        return "M=" + mac.toUpperCase() + "\n"
                + "U=" + mac.toLowerCase() + "\n"
                + "echo \"отвязываю $M (бонд + слушатель + bt.conf)...\"\n"
                + "/opt/bin/bluetoothctl disconnect \"$M\" >/dev/null 2>&1\n"
                + "/opt/bin/bluetoothctl remove \"$M\" >/dev/null 2>&1\n"
                + "for D in /opt/var/lib/bluetooth/*/ /data/opt/bluetooth/*/ /data/bluez_data/lib/bluetooth/*/; do rm -rf \"$D$M\" 2>/dev/null; done\n"
                + "for p in $(ps | grep -E \"btke[y]s-(grab|listener)[.]sh $U|btrc[v] $U\" | awk '{print $1}'); do kill -9 $p 2>/dev/null; done\n"
                + "if [ -x /opt/bin/btmgmt ]; then printf 'del-device %s\\n' \"$M\" | /opt/bin/btmgmt >/dev/null 2>&1 & BP=$!; i=0; while [ $i -lt 5 ] && kill -0 $BP 2>/dev/null; do sleep 1; i=$((i+1)); done; kill -9 $BP 2>/dev/null; fi\n"
                + "rm -f \"/tmp/bt.status.$(echo $U | tr ':' '.')\" 2>/dev/null\n"
                + "[ -f /data/opt/bt.conf ] && { grep -v \"^$U \" /data/opt/bt.conf >/tmp/bt.conf.x 2>/dev/null; cp /tmp/bt.conf.x /data/opt/bt.conf; }\n"
                + "echo '--- bt.conf теперь:'\n"
                + "grep -vE '^#|^$' /data/opt/bt.conf 2>/dev/null\n";
    }

    /**
     * «Обновить» (условный репойнт): собрать IP из LMS=/SAC= commandslistener и
     * S98squeeze; каждый НЕ совпадающий с текущим IP сервера — перепрописать
     * (sed) и перезапустить сервисы. Всё актуально — станцию не трогаем.
     */
    static String scriptUpdate(String newIp) {
        return "WP=/data/opt/bin/commandslistener.sh\n"
                + "NEW=" + newIp + "\n"
                + "IPS=$( { grep -hE '^(LMS|SAC)=' \"$WP\" 2>/dev/null; cat /etc/init.d/S98squeeze 2>/dev/null; } | grep -oE '[0-9]+\\.[0-9]+\\.[0-9]+\\.[0-9]+' | sort -u)\n"
                + "STALE=$(echo \"$IPS\" | grep -vx \"$NEW\" | tr '\\n' ' ')\n"
                + "if [ -n \"$STALE\" ]; then\n"
                + "  echo \"репойнт: $STALE-> $NEW\"\n"
                + "  for o in $STALE; do\n"
                + "    sed -i \"s/$o/$NEW/g\" \"$WP\"\n"
                + "    mount -o remount,rw / 2>/dev/null\n"
                + "    sed -i \"s/$o/$NEW/g\" /etc/init.d/S98squeeze 2>/dev/null\n"
                + "    mount -o remount,ro / 2>/dev/null\n"
                + "  done\n"
                + "  /etc/init.d/S98squeeze stop 2>/dev/null; sleep 1; /etc/init.d/S98squeeze start 2>/dev/null\n"
                + "  ps | grep 'commandslistene[r]' | awk '{print $1}' | xargs kill 2>/dev/null; sleep 1\n"
                + "  /etc/init.d/S97cmdlistener start 2>/dev/null; sleep 2\n"
                + "  echo 'адреса заменены, сервисы перезапущены'\n"
                + "  echo '--- теперь:'; grep -E '^LMS=|^SAC=' \"$WP\" 2>/dev/null\n"
                + "else\n"
                + "  echo \"привязка актуальна ($NEW)\"\n"
                + "fi\n";
    }

    /**
     * Вкл/выкл сервиса на станции (только старт/стоп установленного):
     * off = stop + kill + перенос init-скрипта в /data/opt/disabled (автостарт снят, rootfs RO);
     * on = возврат init-скрипта в /etc/init.d + start. service: sq | ap | wp.
     */
    static String scriptService(String service, boolean on) {
        String init;
        String extraKill;
        switch (service == null ? "wp" : service) {
            case "sq":
                init = "S98squeeze";
                extraKill = "killall squeezelite 2>/dev/null";
                break;
            case "ap":
                init = "S99zairplay-lite1";
                extraKill = "killall shairport-sync 2>/dev/null; killall nqptp 2>/dev/null; "
                        + "killall avahi-daemon 2>/dev/null; killall avahi 2>/dev/null";
                break;
            case "bt":
                init = "S99btkeys";  // может не существовать — просто скрипт
                extraKill = "for p in $(ps | grep -E 'btke[y]s-grab|btrc[v]' | awk '{print $1}'); do kill -9 $p 2>/dev/null; done; "
                        + "killall -9 bluetoothd bluetoothctl tail 2>/dev/null; "
                        + "setsid sh -c 'setsid /usr/libexec/bluetooth/bluetoothd -E -d </dev/null >/dev/null 2>&1 &' >/dev/null 2>&1; echo 'вендор bluetoothd возвращён'";
                break;
            default:
                init = "S97cmdlistener";
                extraKill = "ps | grep 'commandslistene[r]' | awk '{print $1}' | xargs -r kill 2>/dev/null; "
                        + "killall alice_ipc_mon tcpcat 2>/dev/null; "
                        + "ps | grep 'main[d] --cli' | awk '{print $1}' | xargs -r kill 2>/dev/null";
        }
        if (on) {
            if ("bt".equals(service)) {
                return "sh /data/opt/bin/bt-listeners-start.sh 2>&1; sleep 2\n";
            }
            return "D=/data/opt/disabled\n"
                    + "if [ -f $D/" + init + " ]; then\n"
                    + "  mount -o remount,rw /\n"
                    + "  cp $D/" + init + " /etc/init.d/" + init + "\n"
                    + "  chmod 755 /etc/init.d/" + init + "\n"
                    + "  mount -o remount,ro /\n"
                    + "  echo 'автостарт возвращён'\n"
                    + "fi\n"
                    + "if [ -f /etc/init.d/" + init + " ]; then /etc/init.d/" + init + " start && echo 'start ок'; else echo 'init-скрипта нет — сервис не установлен'; fi\n"
                    + "sleep 2\n";
        }
        return "I=/etc/init.d/" + init + "\n"
                + "D=/data/opt/disabled\n"
                + "mkdir -p $D\n"
                + "[ -f $I ] && $I stop 2>/dev/null\n"
                + extraKill + "\n"
                + "sleep 1\n"
                + "if [ -f $I ]; then\n"
                + "  mount -o remount,rw /\n"
                + "  mv $I $D/" + init + "\n"
                + "  mount -o remount,ro /\n"
                + "  echo 'автостарт снят'\n"
                + "else\n"
                + "  echo 'init-скрипта в /etc/init.d нет'\n"
                + "fi\n";
    }

    /**
     * ПОЛНОЕ удаление фичи со станции: stop init + процессы + init-скрипты
     * (/etc/init.d и /data/opt/disabled, rootfs RO — remount rw на время) +
     * файлы фичи. service: sq | ap | wp (бинари-хелперы alice_ipc_mon/tcpcat у wp
     * оставляем — без скриптов ничего не делают, уходят вместе с payload).
     */
    static String scriptServiceRemove(String service) {
        String init;
        String extraKill;
        String rmFiles;
        switch (service == null ? "wp" : service) {
            case "sq":
                init = "S98squeeze";
                extraKill = "killall squeezelite 2>/dev/null";
                rmFiles = "rm -f /data/opt/bin/squeezelite";
                break;
            case "ap":
                init = "S99zairplay-lite1";
                extraKill = "killall shairport-sync 2>/dev/null; killall nqptp 2>/dev/null; "
                        + "killall avahi-daemon 2>/dev/null; killall avahi 2>/dev/null";
                rmFiles = "rm -rf /data/opt/airplay";
                break;
            default:
                init = "S97cmdlistener";
                extraKill = "ps | grep -E 'commandslistene[r]|whatplay[s]' | awk '{print $1}' | xargs -r kill 2>/dev/null; "
                        + "killall alice_ipc_mon tcpcat 2>/dev/null";
                rmFiles = "rm -f /data/opt/bin/commandslistener.sh /data/opt/bin/whatplays.sh";
        }
        return "I=/etc/init.d/" + init + "\n"
                + "D=/data/opt/disabled\n"
                + "[ -f \"$I\" ] && $I stop 2>/dev/null\n"
                + extraKill + "\n"
                + "sleep 1\n"
                + "mount -o remount,rw / 2>/dev/null\n"
                + "rm -f $I $D/" + init + " 2>/dev/null\n"
                + "mount -o remount,ro / 2>/dev/null\n"
                + rmFiles + "\n"
                + "echo 'удалено: init " + init + " + файлы фичи'\n";
    }

    /**
     * Перенастройка на новый IP (обкатано вручную 12.11): старый IP берём из SAC
     * whatplays, заменяем в commandslistener и S98squeeze (remount rw/ro), рестартуем
     * S98squeeze и S97cmdlistener. При совпадении IP — только рестарт.
     */
    static String scriptRepoint(String newIp) {
        return "WP=/data/opt/bin/commandslistener.sh\n"
                + "NEW=" + newIp + "\n"
                + "OLD=$(grep -oE 'https?://[0-9]+\\.[0-9]+\\.[0-9]+\\.[0-9]+' $WP 2>/dev/null | head -1 | grep -oE '[0-9]+\\.[0-9]+\\.[0-9]+\\.[0-9]+')\n"
                + "echo \"было: ${OLD:-не найдено} -> стало: $NEW\"\n"
                + "if [ -n \"$OLD\" ] && [ \"$OLD\" != \"$NEW\" ]; then\n"
                + "  sed -i \"s/$OLD/$NEW/g\" $WP\n"
                + "  mount -o remount,rw / 2>/dev/null\n"
                + "  sed -i \"s/$OLD/$NEW/g\" /etc/init.d/S98squeeze 2>/dev/null\n"
                + "  mount -o remount,ro / 2>/dev/null\n"
                + "  echo 'адреса заменены'\n"
                + "else\n"
                + "  echo 'IP уже этот — только рестарт сервисов'\n"
                + "fi\n"
                + "/etc/init.d/S98squeeze stop 2>/dev/null; sleep 1; /etc/init.d/S98squeeze start 2>/dev/null\n"
                + "ps | grep 'commandslistene[r]' | awk '{print $1}' | xargs kill 2>/dev/null; sleep 1\n"
                + "/etc/init.d/S97cmdlistener start 2>/dev/null; sleep 2\n"
                + "echo '--- теперь:'; grep -E '^LMS=|^SAC=' $WP\n"
                + "echo '--- squeeze:'; grep -oE '[0-9]+\\.[0-9]+\\.[0-9]+\\.[0-9]+' /etc/init.d/S98squeeze | sort -u\n"
                + "echo '--- процессов:'; ps | grep -cE 'commandslistene[r]|squeezelite'";
    }

    /** Автопоиск в своей /24: :2222 (рут ssh) и :5555 (adb), затем ARP → MAC/вендор. */
    public static Context scan(Context context) {
        String base = (Main.myIp != null && !Main.myIp.isBlank()) ? Main.myIp : Utils.getMyIpAddress();
        String prefix = base.replaceAll("\\.\\d+$", "");
        long t0 = System.currentTimeMillis();
        ExecutorService ex = Executors.newFixedThreadPool(64);
        List<Future<String[]>> futures = new ArrayList<>();
        for (int i = 1; i <= 254; i++) {
            final String ip = prefix + "." + i;
            futures.add(ex.submit(() -> new String[]{ip, portOpen(ip, 2222) ? "1" : "0", portOpen(ip, 5555) ? "1" : "0"}));
        }
        ex.shutdown();
        try {
            ex.awaitTermination(90, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        Map<String, String> arp = readArp(); // ПОСЛЕ скана: попытки connect наполняют ARP-таблицу
        JSONArray oui = read().optJSONArray("yandexOui");

        StringBuilder rows = new StringBuilder();
        StringBuilder out = new StringBuilder();
        List<String> rooted = new ArrayList<>();
        try {
            for (Future<String[]> f : futures) {
                String[] h = f.get();
                String ip = h[0];
                if (ip.equals(base)) continue;
                boolean p2 = "1".equals(h[1]), p5 = "1".equals(h[2]);
                String mac = arp.getOrDefault(ip, "");
                if (!p2 && !p5 && mac.isEmpty()) continue; // хост не отвечает — не показываем
                boolean yandex = isYandexMac(mac, oui);
                String dev = p2 ? "<b>рут (ssh :2222)</b>"
                        : p5 ? "adb (:5555) без ssh"
                        : yandex ? "похоже, станция (MAC)"
                        : "прочее устройство";
                rows.append("<tr><td><code>").append(ip).append("</code></td>")
                        .append("<td><small>").append(mac.isEmpty() ? "—" : mac).append("</small></td>")
                        .append("<td>").append(dev).append("</td>")
                        .append("<td>").append(p2 ? "✔" : "—").append("</td>")
                        .append("<td>").append(p5 ? "✔" : "—").append("</td>")
                        .append("<td>").append(p2 ? actionCell("station_scan_add", ip, "добавить") : "").append("</td></tr>");
                out.append(ip).append("  mac=").append(mac.isEmpty() ? "-" : mac)
                        .append(p2 ? "  ROOT" : "").append(p5 ? "  ADB" : "").append(yandex ? "  YANDEX?" : "").append('\n');
                if (p2) rooted.add(ip);
            }
        } catch (Exception e) {
            log.warn("scan join error: " + e.getMessage());
        }
        lastScanRows = rows.toString();
        lastScanRooted = rooted;
        long sec = (System.currentTimeMillis() - t0) / 1000;
        lastScanAt = prefix + ".0/24, " + sec + " с";
        lastResult = "Скан " + prefix + ".0/24 завершён за " + sec + " с\n"
                + "с рутом (:2222): " + rooted.size() + ", устройств в ARP: " + arp.size() + "\n\n" + out;
        log.info("STATIONS scan: rooted=" + rooted + " arp=" + arp.size());
        render(context);
        return context;
    }

    /** Добавить ip из результатов скана или вручную ("*" = все найденные с рутом). */
    public static Context scanAdd(Context context, String ipOrAll) {
        JSONObject root = read();
        JSONArray stations = root.optJSONArray("stations");
        if (stations == null) {
            stations = new JSONArray();
            root.put("stations", stations);
        }
        List<String> add = ("*".equals(ipOrAll) || "ALL".equalsIgnoreCase(ipOrAll))
                ? new ArrayList<>(lastScanRooted) : List.of(ipOrAll == null ? "" : ipOrAll);
        StringBuilder out = new StringBuilder();
        int added = 0;
        for (String raw : add) {
            String ip = extractIp(raw == null ? "" : raw.trim());
            if (ip == null || findByIp(stations, ip) != null) continue;
            stations.put(new JSONObject().put("name", "станция " + ip).put("ip", ip).put("port", 2222));
            out.append("добавлена ").append(ip).append(" (имя подтянется после «Проверить»)\n");
            added++;
        }
        write(root);
        lastResult = "Добавлено станций: " + added + "\n" + out;
        log.info("STATIONS scanAdd: +" + added);
        render(context);
        return context;
    }

    /** Убрать станцию из списка (на самой станции ничего не делается). */
    public static Context remove(Context context, String ip) {
        JSONObject root = read();
        JSONArray stations = root.optJSONArray("stations");
        JSONArray arr = new JSONArray();
        int removed = 0;
        for (int i = 0; stations != null && i < stations.length(); i++) {
            JSONObject st = stations.optJSONObject(i);
            if (st == null) continue;
            if (ip != null && ip.equals(st.optString("ip"))) {
                removed++;
                continue;
            }
            arr.put(st);
        }
        root.put("stations", arr);
        write(root);
        lastResult = removed > 0
                ? "Станция " + ip + " убрана из списка (на самой станции ничего не удалено)"
                : "станция не найдена: " + ip;
        log.info("STATIONS remove " + ip + ": " + removed);
        render(context);
        return context;
    }

    /** Разбор вывода scriptStatus и обновление записи станции (имя/ROOM, mac, serial, сервисы, OUI). */
    private static void applyStatus(JSONObject root, JSONObject st, String res) {
        Map<String, String> kv = parseKv(res);
        String mac = kv.getOrDefault("MAC", "");
        String serial = kv.getOrDefault("SERIAL", "");
        String room = kv.getOrDefault("ROOM", "");
        if (!mac.isEmpty()) {
            st.put("mac", mac);
            learnOui(root, mac); // рутованная станция = источник OUI-префикса Яндекса
        }
        if (!serial.isEmpty()) st.put("serial", serial);
        if (!room.isEmpty()) st.put("room", room);
        String name = st.optString("name", "");
        if (!room.isEmpty() && (name.isEmpty() || "?".equals(name) || name.startsWith("станция "))) st.put("name", room);
        // УДЯ: НАСТОЯЩЕЕ имя станции и её ТЕКУЩАЯ комната — по серийнику
        // (SERIAL с cmdline = quasar_info.device_id; переименование/переопределение
        // комнаты в УДЯ подхватится при «Проверить» — yandexInfo обновляется в op())
        if (!serial.isEmpty() && Yandex.yandexInfo != null && Yandex.yandexInfo.devices != null) {
            Map<String, String> roomNameById = new HashMap<>();
            if (Yandex.yandexInfo.rooms != null) {
                for (YandexInfo.Room r : Yandex.yandexInfo.rooms) {
                    if (r != null && r.id != null) roomNameById.put(r.id, r.name == null ? "" : r.name);
                }
            }
            for (YandexInfo.Device dv : Yandex.yandexInfo.devices) {
                if (dv == null || dv.quasar_info == null || !serial.equals(dv.quasar_info.device_id)) continue;
                if (dv.name != null && !dv.name.isEmpty()) st.put("name", dv.name);
                String yRoom = roomNameById.getOrDefault(dv.room, "");
                if (!yRoom.isEmpty()) st.put("room", yRoom);
                // СИНХРОНИЗАЦИЯ ROOM-ONLY: колонка переехала в УДЯ — обновить комнату
                // на станции (ROOM= в whatplays/commandslistener + bt.conf uniq-строки),
                // чтобы лок.команды и BT-пульт рулили плеером НОВОЙ комнаты.
                if (!yRoom.isEmpty() && !yRoom.equals(room)) st.put("roomSync", yRoom);
                break;
            }
        }
        String roomSync = st.optString("roomSync", "");
        if (!roomSync.isEmpty()) {
            String syncOut = sshExec(st.optString("ip"), st.optInt("port", 2222),
                    root.optString("sshPassword", ""), scriptRoomSync(roomSync));
            roomSyncResult = "room-sync: " + room + " -> " + roomSync + " | " + syncOut + "\n";
            st.remove("roomSync");
            log.info("STATIONS room-sync " + st.optString("ip") + " " + roomSync);
        }
        JSONObject svc = new JSONObject()
                .put("sq", new JSONObject().put("inst", "1".equals(kv.get("SQ_INST"))).put("run", "1".equals(kv.get("SQ_RUN"))))
                .put("ap", new JSONObject().put("inst", "1".equals(kv.get("AP_INST"))).put("run", "1".equals(kv.get("AP_RUN"))))
                .put("bt", new JSONObject().put("inst", "1".equals(kv.get("BT_INST"))).put("run", "1".equals(kv.get("BT_RUN"))))
                .put("wp", new JSONObject().put("inst", "1".equals(kv.get("WP_INST"))).put("run", "1".equals(kv.get("WP_RUN"))));
        st.put("services", svc);
        st.put("btRemotes", kv.getOrDefault("BT_REMOTES", "0"));
        st.put("btBonds", kv.getOrDefault("BT_BONDS", "")); // «MAC Имя» через запятую — кнопки «удалить» у пультов
        st.put("btConf", kv.getOrDefault("BT_CONF", ""));   // uniq-строки: пульты-«призраки» bt.conf без бонда
        String btPlayer = parseBtPlayer(kv.getOrDefault("BT_CONF", ""));
        if (!btPlayer.isEmpty()) st.put("btPlayer", btPlayer);
        // ПРАВИЛО ВЛАДЕЛЬЦА: пульт лайта рулит LMS-плеером его КОМНАТЫ (привязка
        // комнаты к плееру — страница /players). Лайт может переехать — плеер
        // меняется вместе с комнатой УДЯ, а не «прицепом» из bt.conf.
        String yRoom = st.optString("room", "");
        String roomPlayer = playerOfRoom(yRoom);
        if (!roomPlayer.isEmpty()) st.put("btPlayer", roomPlayer);
        st.put("statusAt", LocalDateTime.now().format(TS));
    }

    /** Плеер(ы), которыми рулят пульты станции: строки bt.conf «uniq|default <плеер…> <комната>»
     *  (последнее слово строки — комната, середина — имя плеера; uniq-строки приоритетнее default). */
    private static String parseBtPlayer(String conf) {
        if (conf == null || conf.isBlank()) return "";
        StringBuilder out = new StringBuilder();
        String def = "";
        for (String line : conf.split("\\|")) {
            String[] w = line.trim().split("\\s+");
            if (w.length < 2) continue;
            boolean uniq = w[0].matches("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}");
            boolean isDef = "default".equals(w[0]);
            if (!uniq && !isDef) continue;
            String player = w.length >= 3 ? String.join(" ", Arrays.copyOfRange(w, 1, w.length - 1)) : w[1];
            if (uniq) {
                if (out.length() == 0) out.append(player);
                else if (!out.toString().contains(player)) out.append(", ").append(player);
            } else if (def.isEmpty()) {
                def = player;
            }
        }
        return out.length() > 0 ? out.toString() : def;
    }

    /** Обновить комнату на станции: ROOM= в whatplays/commandslistener (remount rw/ro)
     *  + перезапись uniq-строк bt.conf на «uniq <room>» + рестарт слушателей. */
    static String scriptRoomSync(String room) {
        return "WP1=/data/opt/bin/whatplays.sh\n"
                + "WP2=/data/opt/bin/commandslistener.sh\n"
                + "NEW='" + room + "'\n"
                + "OLD=$(grep -hE '^ROOM=' $WP1 $WP2 2>/dev/null | head -1 | sed -e \"s/^ROOM=//\" -e \"s/^['\\\"]//\" -e \"s/['\\\"].*$//\")\n"
                + "echo \"room: ${OLD:-?} -> $NEW\"\n"
                + "if [ \"$OLD\" != \"$NEW\" ]; then\n"
                + "  mount -o remount,rw / 2>/dev/null\n"
                + "  for F in $WP1 $WP2; do\n"
                + "    [ -f \"$F\" ] && sed -i \"s/^ROOM=.*/ROOM=$NEW/\" \"$F\"\n"
                + "  done\n"
                + "  sync; mount -o remount,ro / 2>/dev/null\n"
                + "  echo ROOM_updated\n"
                + "fi\n"
                + "BC=/data/opt/bt.conf\n"
                + "if [ -f \"$BC\" ] && [ -n \"$OLD\" ] && [ \"$OLD\" != \"$NEW\" ]; then\n"
                + "  grep -E '^server ' \"$BC\" > /tmp/bt.conf.n\n"
                + "  awk -v r=\"$NEW\" '!/^(server|#)/ && NF>=2 {print $1, r}' \"$BC\" >> /tmp/bt.conf.n\n"
                + "  cp /tmp/bt.conf.n \"$BC\" && cat \"$BC\"\n"
                + "fi\n"
                + "sh /data/opt/bin/bt-listeners-start.sh 2>&1 | tail -3\n";
    }

    /** LMS-плеер, закреплённый за комнатой (страница /players): в комнате может
     *  стоять любой Лайт — пульт всегда рулит плеером КОМНАТЫ. Пусто = в комнате
     *  нет плеера (покажется плеер из bt.conf станции, если есть). */
    private static String playerOfRoom(String room) {
        if (room == null || room.isEmpty()
                || Main.lmsPlayers == null || Main.lmsPlayers.players == null) return "";
        String best = "";
        for (Player p : Main.lmsPlayers.players) {
            if (p == null || p.room == null || !p.room.equals(room) || p.name == null || p.name.isEmpty()) continue;
            if (p.connected) return p.name; // подключённый плеер комнаты — приоритет
            if (best.isEmpty()) best = p.name;
        }
        return best;
    }

    // ==================== UI-помощники ====================

    /** Ячейка таблицы сервисов: ▶ работает [Выкл] [удалить] / ● установлен [Вкл] [удалить] / — / ? (статус не запрашивался). */
    private static String svcCell(JSONObject services, String key, String ip, String title) {
        if (services == null || !services.has(key))
            return "<td title='" + title + "'><span style='color:#888'>?</span></td>";
        JSONObject s = services.optJSONObject(key);
        boolean inst = s != null && s.optBoolean("inst", false);
        boolean run = s != null && s.optBoolean("run", false);
        if (run)
            return "<td title='" + title + "'><span style='color:green'>▶ работает</span><br>"
                    + svcForm(ip, key, "off", "Выкл") + " " + svcRemoveForm(ip, key, title) + "</td>";
        if (inst)
            return "<td title='" + title + "'><span style='color:#b8860b'>● установлен</span><br>"
                    + svcForm(ip, key, "on", "Вкл") + " " + svcRemoveForm(ip, key, title) + "</td>";
        return "<td title='" + title + "'><span style='color:#888'>—</span><br>"
                + svcInstallForm(ip, key, title) + "</td>";
    }

    /** Кнопка «Установить» у фичи: развернуть фичу на станции из payload (jar), с подтверждением. */
    private static String svcInstallForm(String ip, String service, String title) {
        return "<form method='POST' action='/form' style='display:inline'>"
                + "<input type='hidden' name='action' value='station_service_install'>"
                + "<input type='hidden' name='station_ip' value='" + escape(ip) + "'>"
                + "<input type='hidden' name='station_service' value='" + service + "'>"
                + "<button type='submit' style='font-size:x-small'"
                + " onclick=\"return confirm('Установить " + escape(title) + " на станцию? (файлы + автозапуск + старт)')\">"
                + "Установить</button></form>";
    }

    /** Кнопка «удалить» у фичи: ПОЛНОЕ удаление со станции (процессы + init + файлы), с подтверждением. */
    private static String svcRemoveForm(String ip, String service, String title) {
        return "<form method='POST' action='/form' style='display:inline'>"
                + "<input type='hidden' name='action' value='station_service_remove'>"
                + "<input type='hidden' name='station_ip' value='" + escape(ip) + "'>"
                + "<input type='hidden' name='station_service' value='" + service + "'>"
                + "<button type='submit' style='font-size:x-small'"
                + " onclick=\"return confirm('Удалить " + escape(title) + " со станции ПОЛНОСТЬЮ? (файлы + автозапуск; вернуть — только переустановкой)')\">"
                + "удалить</button></form>";
    }

    /** Ячейка пульта: статус (▶ работает/● установлен/—), список пультов с кнопкой
     *  «удалить» у каждого (бонды + «призраки» bt.conf) и «Подключить пульт» (bt-connect). */
    private static String btCell(JSONObject st, String ip) {
        JSONObject services = st.optJSONObject("services");
        StringBuilder sb = new StringBuilder("<td title='BT-пульт'>");
        if (services == null || !services.has("bt")) {
            sb.append("<span style='color:#888'>?</span>");
        } else {
            JSONObject s = services.optJSONObject("bt");
            boolean inst = s != null && s.optBoolean("inst", false);
            boolean run = s != null && s.optBoolean("run", false);
            if (run)
                sb.append("<span style='color:green'>▶ работает</span><br>").append(svcForm(ip, "bt", "off", "Выкл"));
            else if (inst)
                sb.append("<span style='color:#b8860b'>● установлен</span><br>").append(svcForm(ip, "bt", "on", "Вкл"));
            else
                sb.append("<span style='color:#888'>—</span>");
        }
        for (Map.Entry<String, String> e : remotesOf(st).entrySet()) {
            String mac = e.getKey();
            String name = e.getValue();
            sb.append("<br>")
                    .append(name.isEmpty() || "?".equals(name) ? "<code>" + escape(mac) + "</code>" : escape(name))
                    .append(' ').append(btRemoveForm(ip, mac, name));
        }
        sb.append("<br>")
          .append("<form method='POST' action='/form' style='display:inline'>")
          .append("<input type='hidden' name='action' value='station_bt_connect'>")
          .append("<input type='hidden' name='station_ip' value='").append(escape(ip)).append("'>")
          .append("<button type='submit' style='font-size:x-small'>Подключить пульт</button></form>");
        sb.append("</td>");
        return sb.toString();
    }

    /** Пульты станции для кнопок «удалить»: MAC (нижний регистр) → имя.
     *  Бонды (живые пульты, имя из info) + uniq-строки bt.conf (могут быть «призраками»
     *  без бонда — их тоже можно вычистить). Пусто = статус не запрашивался или пультов нет. */
    private static Map<String, String> remotesOf(JSONObject st) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String e : st.optString("btBonds", "").split(",")) {
            String t = e.trim();
            int sp = t.indexOf(' ');
            String mac = sp < 0 ? t : t.substring(0, sp);
            if (!mac.matches("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}")) continue;
            out.put(mac.toLowerCase(), sp < 0 ? "" : t.substring(sp + 1).trim());
        }
        for (String line : st.optString("btConf", "").split("\\|")) {
            String[] w = line.trim().split("\\s+");
            if (w.length >= 1 && w[0].matches("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}"))
                out.putIfAbsent(w[0].toLowerCase(), "");
        }
        return out;
    }

    /** Кнопка «удалить» у пульта: action station_bt_remove (ip+mac), с подтверждением. */
    private static String btRemoveForm(String ip, String mac, String name) {
        String label = name == null || name.isEmpty() || "?".equals(name) ? mac : name;
        return "<form method='POST' action='/form' style='display:inline'>"
                + "<input type='hidden' name='action' value='station_bt_remove'>"
                + "<input type='hidden' name='station_ip' value='" + escape(ip) + "'>"
                + "<input type='hidden' name='station_mac' value='" + escape(mac) + "'>"
                + "<button type='submit' style='font-size:x-small'"
                + " onclick=\"return confirm('Отвязать " + escape(label) + " от станции? (бонд + bt.conf + слушатель)')\">"
                + "удалить</button></form>";
    }

    private static String svcForm(String ip, String service, String state, String label) {
        return "<form method='POST' action='/form' style='display:inline'>" +
                "<input type='hidden' name='action' value='station_service'>" +
                "<input type='hidden' name='station_ip' value='" + escape(ip) + "'>" +
                "<input type='hidden' name='station_service' value='" + service + "'>" +
                "<input type='hidden' name='station_state' value='" + state + "'>" +
                "<button type='submit' style='font-size:x-small'>" + label + "</button></form>";
    }

    private static String actionCell(String action, String ip, String label) {
        return "<td><form method='POST' action='/form' style='display:inline'>" +
                "<input type='hidden' name='action' value='" + action + "'>" +
                "<input type='hidden' name='station_ip' value='" + escape(ip) + "'>" +
                "<button type='submit'>" + label + "</button></form></td>";
    }

    /** Кнопка удаления станции из списка (только из stations.json, с подтверждением). */
    private static String deleteCell(String ip) {
        return "<td><form method='POST' action='/form' style='display:inline'>" +
                "<input type='hidden' name='action' value='station_remove'>" +
                "<input type='hidden' name='station_ip' value='" + escape(ip) + "'>" +
                "<button type='submit' style='font-size:x-small'" +
                " onclick=\"return confirm('Убрать " + escape(ip) + " из списка? (на станции ничего не удаляется)')\">" +
                "удалить</button></form></td>";
    }

    // ==================== разное ====================

    private static JSONObject findByIp(JSONArray stations, String ip) {
        if (stations == null || ip == null) return null;
        for (int i = 0; i < stations.length(); i++) {
            JSONObject st = stations.optJSONObject(i);
            if (st != null && ip.equals(st.optString("ip"))) return st;
        }
        return null;
    }

    /** Первый IP-подобный токен строки (принимает и старый формат «имя;ip;порт»). */
    private static String extractIp(String line) {
        Matcher m = IP_RE.matcher(line);
        if (!m.find()) return null;
        String ip = m.group(1);
        for (String part : ip.split("\\.")) {
            try {
                if (Integer.parseInt(part) > 255) return null;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return ip;
    }

    /** Строки вида КЛЮЧ=значение с коротким ключом из [A-Z_]. */
    private static Map<String, String> parseKv(String res) {
        Map<String, String> map = new LinkedHashMap<>();
        for (String line : res.split("\\n")) {
            int i = line.indexOf('=');
            if (i > 0 && i <= 16) {
                String k = line.substring(0, i).trim();
                if (k.matches("[A-Z_]+")) map.put(k, line.substring(i + 1).trim());
            }
        }
        return map;
    }

    private static void learnOui(JSONObject root, String mac) {
        if (mac == null || mac.length() < 8) return;
        String oui = mac.substring(0, 8).toUpperCase();
        JSONArray arr = root.optJSONArray("yandexOui");
        if (arr == null) {
            arr = new JSONArray();
            root.put("yandexOui", arr);
        }
        for (int i = 0; i < arr.length(); i++) {
            if (oui.equals(arr.optString(i))) return;
        }
        arr.put(oui);
    }

    private static boolean isYandexMac(String mac, JSONArray oui) {
        if (mac == null || mac.length() < 8 || oui == null) return false;
        String p = mac.substring(0, 8).toUpperCase();
        for (int i = 0; i < oui.length(); i++) {
            if (p.equals(oui.optString(i))) return true;
        }
        return false;
    }

    /** ARP-таблица хоста: ip -> mac (после скана там живые хосты подсети). */
    private static Map<String, String> readArp() {
        Map<String, String> map = new LinkedHashMap<>();
        try {
            Process p = new ProcessBuilder("ip", "neigh").start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            p.waitFor(5, TimeUnit.SECONDS);
            for (String line : out.split("\n")) {
                Matcher m = NEIGH_RE.matcher(line.trim());
                if (m.find()) map.put(m.group(1), m.group(2).toLowerCase());
            }
        } catch (Exception e) {
            log.warn("ip neigh error: " + e.getMessage());
        }
        return map;
    }

    private static boolean portOpen(String ip, int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(ip, port), 700);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== data/stations.json ====================
    private static JSONObject read() {
        try {
            if (Files.exists(FILE)) return new JSONObject(Files.readString(FILE, StandardCharsets.UTF_8));
        } catch (Exception e) {
            log.warn("stations.json read error: " + e.getMessage());
        }
        return new JSONObject().put("stations", new JSONArray()).put("sshPassword", "");
    }

    private static synchronized void write(JSONObject root) {
        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, root.toString(2).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            log.error("stations.json write error: " + e.getMessage());
        }
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
