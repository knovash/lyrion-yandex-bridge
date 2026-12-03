# Active Context — что сейчас

## 03.12 (15:2x-15:5x) РЕЛИЗ v1.15 — ОПУБЛИКОВАН ПОЛНОСТЬЮ ✅
- GitHub Release v1.15 (владелец): asset lyrion-yandex-bridge-v1.15.zip —
  скачан и сверен БАЙТ-В-БИТ (sha1 e611ee24 = repo.xml, sha256 совпал);
  пуш main 13df653..ff4d064; raw repo.xml = 1.15 (CDN подхватил сразу).
- Состав v1.15 (всё с v1.14.5; 1.14.6 был локальным дев-билдом): /stations
  полный цикл (удалить пульт/фичи/станцию + «Установить» из payload ВНУТРИ
  jar + одна «Обновить» с условным репойнтом), bt-connect v6 / btkeys-grab
  v5.2 / bt-remove v3, local_commands v3 (IP-only + aliceid_by_serial),
  чистка веб-настроек, payload_airplay. jar 8.9МБ, zip 18 файлов.
- Прод .131: jar 1.15 + ClientProcess.pm + install.xml (версии ×3),
  старый 1.14.6.jar убран, kill java + рестарт LMS, :8888 = 200,
  ps подтверждает lyrion-yandex-bridge-1.15.jar. Локально функционально
  прод был на HEAD и раньше — метка версии выровнена.

## 03.12 (15:0x-15:4x) пульты: v5.2 карта (▲▼/Mute/OK-272) + ГРАБЛЯ «бонд без LTK»
- btkeys-grab v5.2 (задеплоено на 5 станций, md5 a85f6b80): ▲/▼ (103/280,
  108/281) = избранное ∓1 (prev_channel/next_channel — серверные экшены уже
  были); MUTE 113 = «выключи музыку везде» (stop_all); OK-вариант 272 (жмякался
  в «не маплено» — логи станций) добавлен к play_pause. Перезапуск слушателей:
  killall btkeys-grab/btrcv — супервизор «sh» выживает и сам поднимает новый
  скрипт за ~3с (НЕ убивать супервизор — иначе bt-listeners-start руками).
- ДИАГНОСТИКА «рефреш в Таскер не приходит» (запрос владельца): сервер шлёт
  рефреши исправно (лог TASKER REQUEST REFRESH → .116:1821), телефон отвечал
  HTTP 200; сбои NoHttpResponse были только ~12:58 (телефон спал). РЕАЛЬНАЯ
  причина: кнопки пульта не доходили — коннект поднялся после сна БЕЗ шифрования.
- ⚠ ГРАБЛЯ РЕВИЗИИ G20SPRO (взгляд в будущее): ПАРА «проходит», но бонд в
  /opt/var/lib/bluetooth/<адаптер>/<MAC>/info пишется БЕЗ секции [LongTermKey]
  (у рабочего G20S PRO она есть: Key=…, EncSize=16, EDiv=…). Симптом: коннект
  работает, пока ссылка жива; после ухода пульта в сон и автопереподключения
  (whitelist) линк поднимается без шифрования — HID-отчёты НЕ текут, кнопки
  «мертвы», в btkeys.log тишина (даже «не маплено» нет). ЛЕЧЕНИЕ: bluetoothctl
  remove + rm бонд-директории + bt-connect <MAC> заново (владелец перепарил —
  «пульты работают»). При рецидиве: сравнить info-файл с эталоном, смотреть
  наличие LTK. Хранилище бондов runtime-демона (Entware) = /opt/var/lib/bluetooth
  (НЕ /data/opt/bluetooth — шаги 5 bt-connect с копированием в /data/bluez_data
  — легаси-пустышки).
- Xiaomi-RC-хвост из прошлого не тронут; Tasker-сбои ~12:58 — телефон, не сервер.

## 03.12 (14:1x-14:4x) /stations: «Установить» фич + «удалить» станции — DONE
- «Установить» (station_service_install): payload фич теперь ВНУТРИ jar (pom
  <resources> → /payload/sq|wp|ap, +2МБ): sq — бинарь + S98squeeze (шаблон
  -s 192.168.1.137 → мой IP; в КОММЕНТАРИИ шаблона .137 остаётся — SQS в статусе
  показывает оба IP, косметика); wp — alice_ipc_mon + tcpcat + commandslistener
  (LMS/SAC — этот сервер, ROOM/SQP — данные станции, ALICEID резолвится НА
  станции через /cmd?action=aliceid_by_serial по серийнику) + S97cmdlistener;
  ap — BEST EFFORT (opkg dbus/avahi/shairport/nqptp, таймаут 240с; бинари →
  /data/opt/airplay/bin + conf c device_id=MAC станции + .asoundrc + S99;
  e2e НЕ гонялся — в стае нет станций с AirPlay; payload_airplay собран из
  cline/docs/lite-scripts + написан .asoundrc).
- Новый sshPut: байты на stdin → «cat > файл» (scp на dropbear не работает);
  sshExec получил параметр timeoutSec. Кнопка «Установить» — только в ячейках
  «—» (не установлено).
- «Удалить» станции (station_remove, 9-я колонка): экшен и deleteCell
  существовали — вернули рендер. Убирает из списка, станцию не трогает
  (для мёртвых: .118 офлайн).
- e2e (sq на .110, полный цикл): владелец удалил squeezelite «удалить»-кнопкой
  (бинарь исчез — SQ_INST=0) → «Установить» вернул (залит+запущен, SQ_INST=1
  SQ_RUN=1) → «Выкл» → исходное «● установлен». Деплой jar .131 (sha 2e70d266).
  Страница: 13 «Установить» (sq×6, ap×6, wp×1 — только офлайн .118),
  5 «удалить» фич, 6 «удалить» станций, 9 колонок, «Обновить»×1.

## 03.12 (12:5x-14:0x) НОВЫЙ ПУЛЬТ G20SPRO→ВЕРАНДА + bt-connect v6 + /stations UI v2
- Подключён НОВЫЙ пульт G20SPRO (ревизия ≠ гостиного G20S PRO): инспекция на
  ноуту (dual-mode, КЛАССИЧЕСКАЯ BR/EDR-реклама только ИМЕНЕМ, UUID в рекламе
  нет; GATT/HID ок, вендор-UUID ab5e0001 тот же) → потом к .105 Веранда.
  ГРАБЛИ ревизии: 1) v5 auto-detect ищет UUID 0x1812 — пульт его не шлёт;
  2) scan le не видит классику — не находился даже с явным MAC; 3) MAC МЕНЯЕТСЯ
  после полного сброса (68:1F:B4:2F:BA:D4 → DD:47:C4:A4:60:78 — матчить по
  имени, не MAC!). Кнопки работают (владелец подтвердил).
- bt-connect.sh v6 (репо + 5 станций, md5 837011cb): scan on (LE+классика),
  авто-матчинг ① MAC ② UUID 0x1812 ③ ИМЯ (G20*/Remote*/BPR*), BT_WAIT=60.
  Xiaomi RC в имя-матчинг НЕ включён (ядро 4.9 не парит его SMP — lite-bt.md).
- /stations UI v2: одна кнопка «Обновить» (station_update: статус всех +
  УСЛОВНЫЙ репойнт — только протухшие IP; заменила «Проверить ВСЕ» +
  «Обновить LMS ip ВСЕ» и кнопки в строках; таблица 8 колонок); «удалить»
  у фич sq/ap/wp (station_service_remove: процессы + init из /etc/init.d И
  /data/opt/disabled + файлы; хелперы-бинари wp оставлены — молчат без
  скриптов). Деплой jar .131 (sha 085953e2, kill java + рестарт LMS).
  e2e: «Обновить» ПОЧИНИЛ .115 (LMS 192.168.1.137→.131, протухший), остальные
  «привязка актуальна» — ничего лишнего не тронуто.
- Отдельные скрипты bt-connect-ble/hid/le ОТВЕРГНУТЫ: пульты различаются
  ТОЛЬКО discovery (LE-UUID vs имя-в-классике), поток один и тот же; кнопка
  веба одна — должна брать любой пульт.
- Хвосты: .118 офлайн (No route to host); .110 Душ без пульта + зомби
  «btrcv server» старой эпохи (BT_RUN=1 при 0 пультов — вычистить); Xiaomi
  RC ×2 = «пульты ноутбука» (ядро 4.9) — закрыто окончательно.

## 03.12 (10:3x-11:0x) /stations: КНОПКА «УДАЛИТЬ» У КАЖДОГО BT-ПУЛЬТА — DONE
- Владелец: на /stations у каждого подключённого пульта (G20S PRO, RemoterATV3,
  BPR2S…) кнопка «удалить» — отвязка от станции (бонд + bt.conf-строка + слушатель).
  Сделано (sa_client, деплой jar 1.14.6 на .131 sha 1d50aaea, kill java + рестарт LMS):
- scriptStatus: BT_NAMES заменён на BT_BONDS («MAC Имя», бонды читаются из
  /opt/var/lib/bluetooth — как и раньше); applyStatus хранит btBonds + btConf
  (uniq-строки = пульты-«призраки» без бонда — тоже видны и удаляемы). btCell:
  у каждого пульта форма station_bt_remove (ip+mac, confirm); экшен —
  САМОДОСТАТОЧНЫЙ скрипт scriptBtRemove: НЕ завязан на станционный bt-remove.sh,
  т.к. v2 на станциях ищет бонды в /data/opt/bluetooth (ПУСТО) — гасит бонд во
  всех 3 хранилищах, слушателя+супервизора, btmgmt-whitelist, heartbeat, bt.conf.
- bt-remove.sh → v3 (бонды из всех 3 хранилищ): задеплоен cat|ssh на .105/.110/
  .113/.115/.122 (md5 93cb8888, scp на dropbear не работает). .118 есть в
  stations.json, но :2222 не отвечает (пустой статус — хвост, за владельцем).
- ОТКРЫТИЕ: BPR2S (c4:2e:c3:e1:f9:c4) ТЕПЕРЬ сбонден на .105(Веранда)+
  .113(Гараж) — аудит 03.10 «бондов нет» устарел. e2e: BPR2S удалён с .105
  через кнопку — бонд/bt.conf/слушатели/heartbeat вычищены (проверено ssh),
  кнопка исчезла, станция .105 теперь БЕЗ BT-пульта (вернуть — «Подключить
  пульт»); .113 не тронут.
- Примечание: .113 (Гараж) в stations.json НЕ значится (вместо него .118 —
  видимо, переезд/замена Лайта; BPR2S на .113 всё ещё сбонден — за владельцем).

## 03.12 (10:0x) АУДИТ ВСЕЙ СИСТЕМЫ: найдено и починено
- ГЛАВНОЕ: cloud WS БЫЛ отвален (status.json connected=false; в
  client-stdout.log цикл «WebSocketHandshakeException» + «WS closed: 1006»)
  после ночного рестарта облака Amvera (instanceToken отвергнут в 00:2x).
  Облако живо (HTTP 200, sa-ws-server running), но клиент застревал в
  неудачном handshake-цикле. ПОЧИНЕНО рестартом клиента (kill java +
  systemctl restart lyrionmusicserver) → connected:true. БЭКЛОГ-ФИКС:
  CloudClient реконнект после отвергнутого instanceToken (сейчас может
  застревать до перезапуска). Диагностика рецидива: status.json
  cloud.connected=false + grep WebSocketHandshake client-stdout.log.
- Станции: .113 btkeys-grab v4→v5 (Search-озвучка теперь везде);
  .110 bt.conf нормализован (server-строка + ROOM-ONLY «default Душ» —
  был легаси «default HomePod2 Душ» без server).
- 03.10: squeeze-alice.service ВЫКЛЮЧЕН владельцем (systemctl disable
  --now): inactive+disabled, процессов нет; LMS/мост/облако не задеты
  (cloud=true, lms=true, 5 плееров). Легаси /opt/squeeze-alice-1.0 можно
  снести с диска при генералке. ОСТАЁТСЯ ХВОСТ: (2) BPR2S
  (c4:2e:c3:e1:f9:c4): строки в bt.conf .105(Веранда)+.113(Гараж),
  бондов НЕТ — слушатели ждут зря: спарить где нужно (bt-connect) или
  вычистить (bt-remove).
- Прочее зелёное: LMS active, плагин 1.14.6, УДЯ+Spotify loggedIn,
  5 плееров, 5 Лайтов (рут/OTA/сервисы), логи станций без ошибок.

## 02.12 (16:5x-17:0x) АУДИТ РУТ+OTA: ВСЕ 5 ЛАЙТОВ ЗАЩИЩЕНЫ
- nmap :2222 → Лайты: .105 (Веранда, LG…78b), .110 (LY…1bc4b),
  .113 (LP…a6da, включён владельцем позже — проверен: полная защита),
  .115 (Гостиная, LP…6f6f), .122 (Спальня, LN…7950). Рут (key-SSH) на всех.
- OTA-off (yandex-noupdate.sh): ota_script.pub подменён на чужой RSA-ключ
  (любой OTA-пакет провалит подпись), updatesd вырезан из launch.json,
  device_ota_update.sh заглушён. Состояние ВСЕХ: «убран/заглушён/подменён».
- Хвосты закрыты: .105 — updatesd дожил до ребута (применено, но процесс
  был жив) → ребут → 0 процессов, слушатели S97/S99 поднялись сами.
  .115 — защита была применена 11.11 (ранний визард), но статус-скрипта
  /data/opt/yandex-noupdate.sh не было → долит через cat|ssh (scp на
  этих dropbear НЕ работает — известная грабля).
- Проверка на будущее: `ssh -p 2222 root@<ip> "sh /data/opt/yandex-noupdate.sh status"`
  + `ps | grep -c "maind.*updates[d]"` (0 = ок). Восстановление обновлений —
  ТОЛЬКО руками: `yandex-noupdate.sh restore` (не запускать случайно).

## 02.12 (01:2x) ВЕБ-НАСТРОЙКИ: чистка мёртвых/закрытых + ПРАВИЛО ПУША
- ПРАВИЛО ВЛАДЕЛЬЦА (постоянное, продублировано в CLINE.md репо cline):
  вся отправка состояний устройств в Яндекс закрыта
  TOGGLE_YANDEX_DEVICE_STATE_PUSH=выкл (облако не раздаёт dev-токен навыка).
  НИКОГДА не включать/не реализовывать без ПРЯМОГО указания владельца.
  При вопросе «что доделать» — напоминать. Яндекс предупреждает: callback/state
  скоро станет ОБЯЗАТЕЛЬНЫМ — изучить официальный путь (бэклог).
- /settings: 4 пуш-настройки СКРЫТЫ с веба (заглушка в коде); TOGGLE_HLS_CHECK —
  серая неактивная (usage закомментирован — доработать позже, по владельцу);
  /settings_tasker: TASKER_SELECT_WIDGET — серая (кодом не читается);
  /settings_voice: VOICE_VALUE_VOLUME_AMP_LMS — серая (ffmpeg выпилен);
  TASKER_VALUE_LINES УДАЛЁН из кода (призрак: N строк плейлиста шлёт сам
  Tasker-виджет в get_refresh_json). Механика: SettingsBase isHidden/isDisabled
  (hidden — не рендерить; disabled — серым, не сабмитится → значение не меняется).
- Версия 1.14.6, прод .131 задеплоен (scp jar sha 85296479 + ClientProcess.pm +
  install.xml; kill старого java ДО рестарта — ГРАБЛЯ подтвердилась: watchdog в
  памяти старым jarName поднял 1.14.5 обратно, лечится рестартом LMS
  lyrionmusicserver — Perl-модуль перечитывается только с рестартом LMS).
  Клиент 1.14.6 жив (:8888), страницы сверены curl-ом. Релиз 1.14.6 НЕ публикован
  (решение за владельцем; откат автоапдейтом невозможен: 1.14.6 > repo 1.14.5).

## 01.12 (17:0x) РЕЛИЗ v1.14.5 ОПУБЛИКОВАН (DONE)
- 10 коммитов после v1.14.4 вошли в релиз: Player rooms v2 (плагин: метки
  (root)/remote:, кнопка Refresh LMS players, чекбокс Hide in Tasker;
  клиент: Player.taskerHide + фильтры Tasker-списков), чистка клиента
  (ffmpeg выпилен из зависимостей/настроек, страницы /settings_lms и
  /players2 убраны, Tasker IP/Port → инфо-строка, главная «Информация»),
  btkeys-grab v5 (Search «что играет» с озвучкой: 582 G20S + 408/418/217
  ATV3 → whats_playing_text → voice_say / tts_file→Piper+aplay; серверный
  whats_playing — пустышка if(false) с v1.5, не юзаем; станции .115/.122
  задеплоены, e2e подтверждён владельцем).
- Артефакты: jar 1.14.5 (mvn), zip 18 файлов, sha1 a6102447 (asset скачан
  с релиза — сверен байт-в-бит), repo.xml → 1.14.5 (raw main подтверждён),
  CHANGELOG: v1.14.5 + ЗАБЕКФИЛЛЕН пропущенный v1.14.4 (Amvera, WS
  heartbeat, CloudClient zombie, room-sync sed), alice-root-wizard.zip
  пересобран (79 файлов, btkeys-grab v5 внутри, sha сверен).
- Порядок публикации: GitHub Release (владелец, web) → пуш main
  (b071887..bab1394). Тег v1.14.5 создался на b071887 (коммит до релизного
  bab1394) — косметика: LMS читает repo.xml url, не тег.
- Prod .131 функционально уже на HEAD (коммиты деплоились инкрементально);
  метку версии 1.14.5 выровняет LMS-автообновление из репо (или scp jar +
  ClientProcess.pm; ГРАБЛИ: рестарт LMS не убивает detached java-клиент —
  проверять смену pid).

## 24.11 (13:1x) ALICE-ROOT-WIZARD САМОДОСТАТОЧЕН + ЭТАЛОН .115 СИНХРОНИЗИРОВАН
- По команде владельца: «прошивка и все файлы — в alice-root-wizard, скрипты из
  архива сразу рутуют и ставят фичи; save_to_payloads — запасной dev-инструмент».
- lite-kit/ (krevetkqqq) перенесён ЦЕЛИКОМ: equasar_server.py, certs, docs +
  ПРОШИВКА yandexmicro .46 (64МБ). Прошивка в git НЕ коммитится (gitignore по
  образцу апстрима), в zip — входит. stand.sh v2 берёт lite-kit ЛОКАЛЬНО.
- Эталон = Гостиная .115 (G20S): whatplays переименован в commandslistener.sh
  (+S97cmdlistener) — визард перенял имена, содержимое было бит-в-бит; kill-loop
  расширен (само-дедуп), S97cmdlistener переписан (pgrep-гард + миграция без
  дублей). yse (Entware-инсталлер) — в payload_bt_remote; bt_remote.sh v3 сам
  делает yse bootstrap → bluez («из архива сразу», нужен лишь интернет на станции).
- ДЕПЛОЙ на .115: BT v3/v4 + commandslistener-патч + S97/S99 init + bt.conf
  `server` — всё живое (см. lite-bt.md 24.11). manual.txt: BT-этап 5а, make_zip.sh,
  новое дерево; чек-лист без save_to_payloads.
- РЕШЕНИЕ ВЛАДЕЛЬЦА (24.11, ФИНАЛ): РАЗДЕЛЕНИЕ. Прошивка .46 (64МБ) — ОТДЕЛЬНЫМ
  файлом в git (lite-kit/firmware/yandexmicro/<версия>.zip, свой raw-URL);
  alice-root-wizard.zip — МАЛЕНЫЙ (~4МБ: скрипты+payload+lite-kit, БЕЗ прошивки).
  Оба обновляются пушем, НЕ привязаны к релизам. make_zip.sh v3 — малый zip;
  stand.sh при отсутствии прошивки печатает raw-URL для скачивания.
- 24.11 (17:1x, режим «просто IP»): bt_remote.sh v4 — --player/--room НЕ обязательны:
  комната (флаг > commandslistener станции) и плеер по правилу владельца
  (LMS-плеер комнаты через status.json моста; иначе squeezelite станции).
  НОВЫЙ install_all.sh <IP> — все фичи одной командой (squeezelite +
  commandslistener при --room/--aliceid + bt-авто + airplay по --airplay).
  Пуш разделения bac5475 дошёл: firmware 63.7МБ на GitHub (warning >50МБ — ок).
- 24.11 (17:5x, ФИКС v4.1, ГРАБЛЯ): v4-блок записывался python-строкой, где
   / — ОКТАЛЫ → в bt_remote.sh попали байты 0x00/0x01 → remote-фолбэк падал
  «unterminated quoted string»; ПЛЮС ROOM-греп не знал легаси-имени whatplays.sh
  (.118!). Фикс: raw-строки + grep ОБОИХ имён + чистка btkeys-listener.sh на
  станции + байт-скан-гард. Dry-run .118: Спальня → HomePod3, фолбэк парсится.
  УРОК: бэкслеши в python-вставках — ТОЛЬКО r'''...'''.
- 24.11 (19:0x, v6/v6.1): Гараж .122 и Спальня .118 настроены «как Гостиная».
  Грабли: ROOM с #-комментарием (.122), bt.conf-мусор 16 строк (14 слушателей!),
  мульти-word плееры (JBL white), ETXTBSY (btrcv занят при заливке). Всё в v6.1:
  парсинг по кавычкам, дедуп awk, «последнее слово = комната», гашение слушателей
  до заливки. .122: JBL white/Гараж + 4 слушателя (осенние бонды). .118: HomePod3/
  Спальня, ждёт пульт (MiBox запасной или ATV3-сброс). Пары не FAIL-конфигами были,
  а старыми бондами пультов — см. записи v5.
- 24.11 (18:1x, ПАРА на .118 не шла → v5): bt_remote НЕ писал конфиги BlueZ — на .118
  дефолты (input.conf ПУСТ → LE HID-пары падают; TemporaryTimeout дефолт → «Device
  not available» после fail; нет ControllerMode=dual/Cache=off). v5: bt_remote шаг 5a
  пишет конфиги, bt-connect шаг 0a САМ лечит живую станцию + PAIR до 3 ретраев с
  выводом (/tmp/bt-pair.log) + чистка кэша/бонда между попытками. Подключает пульт —
  сам владелец (при необходимости сброс памяти пульта: ATV3 Back+Home 10-12с).
## 17.11 (13:3x, ИТОГ СЕССИИ БТ-ПУЛЬТА) G20S PRO: дошли до последнего звена, задача = откат bluez 5.78
- ФИНАЛЬНЫЙ ДИАГНОЗ: ядро РАБОТАЕТ (dmesg: input G20S PRO / uhid / hid-generic), вендор-hog
  не аттачится (initiator), Entware 5.87 аттачится (uhid_create, CCC written), НО отчёты
  (UHID_INPUT) в /dev/uhid НЕ пишет → event-узел 0 байт при потоке 0x1b в btmon.
  Совпадает со старым выводом владельца: фикс в bluez 5.78.
- СВЕЖАЯ ПАРА сделана повторно (13:18, Entware), бонд лежит в ОБОИХ персистентных хранилищах
  (/data/opt/bluetooth + /data/bluez_data/lib/bluetooth). Whitelist ядра заряжен.
- Станция .122 возвращена в ШТАТ (вендор bluetoothd -E -d + bluealsa). Автозапусков БТ-стенда нет.
- Полный лабораторный журнал: lite-bt.md (корень репо) (коммит) — пульты, стеки,
  грабли, хранилища, карта команд, план 5.78.
- СЛЕДУЮЩАЯ СЕССИЯ: 1) opkg list | grep bluez — есть ли 5.78; 2) иначе кросс-компил aarch64
  статик 5.78; 3) повтор «свежая пара → dd event-узла»; 4) при успехе: S99-автозапуск,
  фикс ROOM='Гараж' в btkeys.sh, интеграция в /stations.

- ДОСТИГНУТО: пульт G20S PRO (69:98:98:23:A7:1D) СПАРЕН и подключался: Entware bluez 5.87
  (-p input,hog) дал пару+скан, /dev/input/event2 «G20S PRO» создан, btmon видел HID-отчёты.
- ГЛАВНЫЕ ГРАБЛИ дня (все проверены живьём):
  1) Вендор bluetoothd 5.70: dbus StartDiscovery МЁРТВ (+28 байт RX за 10с), НО вендорский
     hcitool lescan РАБОТАЕТ (436 строк/8с) и вендор hog УМЕЕТ пересылать отчёты в uhid.
  2) Entware 5.87: скан/пара работают, НО hog НЕ пересылает: btmon видит ATT-нотификации
     (Handle 0x003c = keyboard report), а /dev/input/event2 = 0 байт. Тот самый «баг 5.87».
  3) ДВА mgmt-клиента (btmgmt find при живом discovery) УБИВАЮТ скан bluetoothd.
  4) Убийство bluetoothd ВО ВРЕМЯ скана оставляет контроллер в BUSY (status 0x0a) — лечится
     hciconfig hci0 down/up (power-cycle) перед новым демоном.
  5) dbus-send Connect ждёт ответа 25с — попытки раз в 28с мажут окна рекламы пульта (1-2с).
     Нужны async-выстрелы (&) или детект пробуждения через lescan → Connect в то же окно.
- ХРАНИЛИЩА: /var/lib/bluetooth → симлинк /data/opt/bluetooth (персистентно! ключи переживут
  ребут — «storage нет» из старых комментариев УЖЕ НЕ АКТУАЛЕН). Вендор-демон statedir =
  /data/bluez_data/lib/bluetooth (нашёл grep-ом по бинарнику). Бонд скопирован туда, вендор
  загрузил LTK (keys 1). Connect с вендором = Connection refused (пульт спит/окна мажутся).
- ТЕКУЩИЙ СТАНД на .122: вендор bluetoothd -E -p input (pid 19011, бонд загружен) +
  вечный g20wait.sh (/data/opt/bin, ловит узел → btkeys → бип) + автоохота /tmp/g20auto.sh
  (lescan-детект → Connect в окно; лог /tmp/g20auto.log, до ~13:16).
- btkeys.sh на .122: была битая первая строка «жпун#!/bin/sh» — исправлена sed.
  ROOM в btkeys.sh = 'Гостиная' (не Гараж!) — команды пойдут плееру Гостиной, поправить.
- СЛЕДУЮЩЕЕ: если охота поймает — бип+тест, затем S99-автозапуск стенда (вендор-демон+g20wait),
  фикс ROOM, фикс хранения бонда в /data/bluez_data (уже персистентно). Если нет —
  повторы g20auto.sh; глубже: разобраться, почему вендор-коннекты получают refused
  (возможно directed-adv к старой идентичности / арминг auto-reconnect).

## 17.11 (13:1x) СДЕЛАНО: v1.14.1 — zip рут-комплекта в гите + ссылка + упрощение ввода
- alice-root-wizard.zip в корне репо: 3 886 385 B, 30 записей, sha256
  9826f3d7970c4c2a426f282fd7bfd23c37c21c5089f562194086ca47160c685d. Raw-URL стабилен:
  raw.githubusercontent.com/knovash/lyrion-yandex-bridge/main/alice-root-wizard.zip
- /stations: ссылка «Скачать скрипты получения рут (zip)» + manual.txt; textarea убран;
  «удалить» per station (confirm, station_remove); ручное добавление одной строкой
  (station_add → scanAdd с extractIp-валидацией); пароль отдельной формой (save() без
  stations_list список не трогает — обратная совместимость сохранена).
- Фикс ROOM: scriptStatus режет `[[:space:]]*#.*$` до снятия кавычек (проверено:
  «Гараж' # комментарий…» → «Гараж», «Душ» → «Душ»). mvn package OK.
- Регенерация zip: cd alice-root-wizard && zip -rq ../alice-root-wizard.zip . (в CHANGELOG).
- Верификация raw-URL: main → 200, скачанный zip sha256 = 9826f3d7… (байт-в-байт).
  ГРАБЛЯ raw-CDN: сразу после пуша нового файла /main/-URL отдавал 404 ~5 минут
  (негативный кэш), по хэшу коммита — сразу 200. Не паниковать при повторении.
- Релиз 1.14.1 — по решению владельца (jar уже собран в target/, версии пока 1.14 —
  поднимем при релизе).
- 13:4x ДЕПЛОЙ НА ПРОД (разовое явное разрешение владельца, БЕЗ релиза): прод-бокс
  rk3318-box ОДИН с двумя IP (eth0 .131 + wlan0 .138 — вот почему nmap показал «два LMS»).
  Jar с кодом v1.14.1 (6 961 094 B, имя 1.14) залит в
  /var/lib/squeezeboxserver/cache/InstalledPlugins/Plugins/LyrionYandexBridge/Bin/
  (старый сохранён как .bak-20261117), chown squeezeboxserver:nogroup, kill java →
  beat плагина поднял новый pid. Проверено на ОБОИХ IP: /stations отдаёт новые элементы
  («Скачать скрипты получения рут», «Добавить вручную», блока «Нет рута»), старого
  textarea нет; главная 200. ГРАБЛЯ: pkill -f с паттерном, совпадающим с cmdline самого
  ssh-шелл-команды, убивает сессию до echo — kill доходит, просто вывод пропадает.

## 18.11 (19:5x) RELEASE v1.14.3 ОПУБЛИКОВАН (asset sha f9488483 сверен скачиванием, raw repo.xml=1.14.3)
- Страница «Настройки BT пульта» (/stations?bt=1) теперь в релизном zip —
  автообновление LMS больше её не откатит. Коммиты 1a0baa8 (релиз) + b9604b4.
- Полный круг дня: v1.14.2 (BT-пульты) → страница добавлена → v1.14.2-zip её
  снёс автообновлением → v1.14.3 с ней же внутри. Урок: не публиковать релиз
  до всех фич, либо сразу мини-релиз следом.

## 18.11 (19:35) v1.14.3 подготовлен + страница bt=1 снова живая на .131
- Диагноз пропажи страницы: LMS АВТООБНОВИЛСЯ с релизного zip v1.14.2 (без
  страницы — публиковали раньше добавления) и затёр ручной деплой.
- ГРАБЛЯ: LMS держит ClientProcess.pm В ПАМЯТИ — правка файла действует только
  после рестарта LMS; супервизор продолжал стартовать старое имя jar.
  Лечение: перезаписать jar И под старым именем (1.14.2), И под новым.
- v1.14.3: bump + zip (sha f9488483…) + repo.xml + CHANGELOG, коммит 1a0baa8.
  Живая проверка .131: bt=1 → контент есть, /stations → ссылка есть.
- Релиз опубликован и сверен (см. запись 19:5x выше).
- Побочное (другой трек): план Paseo+Ollama+Qwen на ноут отложен владельцем,
  сохранён в cline/docs/plans/2026-11-18-paseo-qwen-laptop.md (Node 22 и
  paseo CLI уже стоят на ноуте; Ollama-закачка остановлена и вычищена).

## 18.11 (14:20) Доделка после релиза: страница «Настройки BT пульта» (/stations?bt=1)
- Грабля: правки прошлой сессии (btSettingsPage/handle) в PageStations.java
  НЕ попали в файл — релиз v1.14.2 вышел без страницы. Добавлена заново
  через РЕАЛЬНУЮ точку входа action()+context.queryMap (HandlerAll →
  PageStations.action; switch только по path, query отдельно в queryMap).
- Грабля деплоя .131: супервизор стартует jar по имени из ClientProcess.pm —
  после установки 1.14.2.jar клиент продолжал бегать из 1.14.jar. Лечится
  обновлением ClientProcess.pm (+для надёжности перезаписать старое имя jar).
- Живая проверка: bt=1 → 200 с раскладкой; /stations → ссылка + 🔑 на месте.
- Страница войдёт в СЛЕДУЮЩИЙ релиз (zip v1.14.2 уже опубликован и не трогаем).

## 18.11 (11:50) RELEASE v1.14.2 ОПУБЛИКОВАН (asset sha 5144b666 сверен, repo.xml=1.14.2)
- Состав: BT-пульты на рутованных Лайтах (bt_remote.sh + payload_bt_remote:
  btrcv/btkeys-listener/bt-connect/bt-remove/bt-listeners-start/beep.wav) +
  /stations колонка «пульт» + кнопка 🔑 + переименование скриптов (whatplays→
  commandslistener, S97whatplays→S97cmdlistener, btkeys-grab→btkeys-listener
  на всех 3 станциях и в коде). Секрет решения: вендор-ядро отдаёт input
  только через EVIOCGRAB (btrcv). Грабля .115: bt-listeners-start v1 убивал
  вендорский D-Bus → умирали bluealsa и platformd → Алиса молчала; v2 не трогает.
- Дальше: тест на .115 после ребута (пульт + Алиса вместе), страница
  «Настройки BT пульта» (раскладка кнопок), S99-автозапуск BT-стека.


- Владелец создал GitHub Release v1.14; Cline скачал asset (6 329 977 B) и сверил sha1
  (fe2fb507b35ea737dd225edd8ade801c8bbc3894 — бит-в-бит = repo.xml). Пуш main
  e79f030..0d20dea; raw repo.xml на main = 1.14 (проверено fetch'ем). LMS пользователей сам предложит обновление.
- Состав v1.14 (с 1.13.1): /stations v2 (IP-only ввод, автопоиск рута /24 + ARP/MAC +
  автообучение OUI, статусы сервисов одним SSH, вкл/выкл старт/стоп установленного,
  «Проверить ВСЕ»), каталог alice-root-wizard в репо, README (рут + «лучше навыка
  Раз Два»). Никаких изменений логики клиента вне /stations.
- ДАЛЬШЕ: владелец сам обновляет плагин на своих LMS (правило 17.11) и тестирует
  /stations v2 вживую: «Найти станции с рутом» → «добавить все» → «Проверить ВСЕ» →
  вкл/выкл сервиса. Живой e2e-фидбек записать в банк (грабли, тайминги скана).
- Версии 1.14 синхронно в 3 местах: pom.xml / install.xml / ClientProcess.pm (jarName).
- mvn package OK: jar 6 960 114 B; dist-lms/lyrion-yandex-bridge-v1.14.zip 6 329 977 B,
  sha1 fe2fb507b35ea737dd225edd8ade801c8bbc3894, 18 записей, БЕЗ дублей jar —
  ГРАБЛЯ учтена: assembly включает lms-plugin/** целиком вместе с Bin/, поэтому старые
  jar из Bin/ вычищены ДО сборки (v1.13 страдал дублями), новый jar скопирован в Bin/ после.
- repo.xml: version=1.14, sha=fe2fb507…, url=asset v1.14. CHANGELOG: v1.14 датирован
  17.11 + пункт про alice-root-wizard в репо. Коммит+пуш main.
- Состав v1.14 (с 1.13.1): /stations v2 (запись ниже) + alice-root-wizard в репо + README.
- ОСТАЁТСЯ: владелец создаёт GitHub Release v1.14 (tag v1.14, asset
  dist-lms/lyrion-yandex-bridge-v1.14.zip) → Cline сверяет sha скачиванием → DONE.
  Далее владелец САМ обновляет плагин на своих LMS (правило 17.11) и тестирует /stations v2.

## 17.11 (СДЕЛАНО, ждёт деплоя владельцем) ЗАДАЧА: /stations v2 — IP-only ввод, автопоиск, статусы сервисов, вкл/выкл
- Утверждённый план выполнен полностью (владелец выбрал: вкл/выкл = ТОЛЬКО старт/стоп установленного):
  1) .clinerules: правило «плагины LMS локально не обновляет Cline» — коммит ebba730.
  2) PageStations.java переписан (~580 строк): render (таблица со статусами сервисов + скан-блок),
     save IP-only (extractIp, старый формат тоже ест), op(check=scriptStatus+applyStatus|repoint) по ip,
     service() вкл/выкл, scan() /24 64потока :2222/:5555 + readArp() `ip neigh` + isYandexMac/learnOui,
     scanAdd() (* = все с рутом), helpers.
  3) scriptStatus: MAC/SERIAL/ROOM/LMS/SAC/SQS + SQ/WP/AP INST/RUN; scriptService: off = stop+kill+
     mv init в /data/opt/disabled (remount rw/ro), on = cp обратно + start.
  4) ProcessForm: + station_scan, station_scan_add, station_service; check/repoint по station_ip.
  5) Валидация: mvn package OK (jar собран); sh -n на реальных Java-строках scriptStatus (извлечены
     python-скриптом) и обоих вариантов scriptService — OK. e2e на живых станциях НЕ делался —
     владелец обновит плагин сам (правило 17.11) и проверит.
  6) CHANGELOG: секция «v1.14 (в разработке)». Коммит и пуш в main (версия релиза не трогается).

## 17.11 СДЕЛАНО: alice-root-wizard влит в sa_client — правки скриптов + README
- ОТПУШЕНО В MAIN: коммит 4bd80fe (24 файла, 1924 вставок; e30e33a..4bd80fe) + memory-bank
  follow-up. Версия НЕ поднималась: pom/repo.xml не тронуты, raw repo.xml = 1.13.1,
  новые файлы доступны по raw-URL (проверено fetch'ем). Пользователям LMS обновление
  не придёт. ГРАБЛЯ .gitignore: правило bin/ (Eclipse) съедало payload_*/bin/ — добавлен
  negation !alice-root-wizard/**/bin/ (без него binary-комплект молча не попал бы в git).
- Владелец перенёс ~/IdeaProjects/alice-root-wizard → sa_client/alice-root-wizard (в git untracked,
  закоммитит владелец). Старая копия ~/IdeaProjects/alice-root-wizard НЕ удалялась (решение за владельцем).
- Правки по ревью 17.11 (Java-клиент НЕ менялся):
  1) save_to_payloads.sh: grab() — 0-байтный файл = обрыв SSH → rm + warn (payload не портится).
  2) root.sh: + command -v ssh; проверки payload -f → -s (пустые бинарники отсекаются).
  3) local_commands.sh: флаг --player "<имя LMS-плеера>" → sed announce() в whatplays.sh
     (замена хардкода "Yandex Lite 2 SL"), проверка подстановки grep -F; -s проверки; heredoc обновлён.
  4) squeezelite.sh: -s проверки. S97whatplays stop: + kill maind --cli. SHA256SUMS перегенерён, sha -c OK.
  5) manual.txt: убран manual_fast.txt (его не было), 7 путей → sa_client/alice-root-wizard,
     задокументирован --player (раздел 5, announce, чек-лист), версия 2026-11-17.
  6) README.md: новый раздел «🔓 Рут Яндекс Станции Лайт — alice-root-wizard/» перед «Локальными
     фразами» (таблица возможностей рута + конвейер + warning) и подраздел «Почему локальные фразы
     лучше голосового навыка Раз Два» (таблица: команда/скорость/интернет/приватность/доступность/
     ответ/арбитраж/управление/бонусы).
- Валидация: bash -n все *.sh + sh -n S97whatplays OK; симуляция --player: announce() заменился,
  синтаксис whatplays после sed валиден; без --player дефолт не трогается (обратная совместимость).


## 12.11 (21:0x) RELEASE v1.13.1 ОПУБЛИКОВАН (asset sha сверен, пуш main, repo.xml=1.13.1)
- Владелец создал GitHub Release v1.13.1; Cline скачал asset и сверил sha1
  (921e0f6e… = repo.xml бит-в-бит); пуш main 8bb7988..4f65c7b; raw repo.xml
  на main = 1.13.1 (API). LMS пользователей предложит обновление сам.
- Состав v1.13.1 (с v1.13): страница «Рутованные станции» /stations (кнопка
  перенастройки станций при смене IP сервера — обкатана на живом переезде
  .133→.135); фикс voice_say 403 (GET без csrf, браузерный UA+Origin/Referer,
  ретраи, csrf-паттерн); умный приём cookies (вставка любым форматом);
  piper-фолбэк за тумблером VOICE_TOGGLE_TTS_PIPER. Прод: .135, всё работает,
  голос Алисы подтверждён владельцем.
- СЛЕДУЮЩЕЕ (v1.14 бэклог в CHANGELOG): cookies-валидация+QR-логин,
  Reinstall Piper, проверка путей, пути/права в datadir, тест-кнопки голоса,
  развитие страницы станций (статус-матрица/heartbeat). Плюс keepalive WS.

## 12.11 (17:5x) СТРАНИЦА «РУТОВАННЫЕ СТАНЦИИ» РАБОТАЕТ; прод теперь .135; v1.13.1 готов к релизу
- **Проблема смены IP РЕШЕНА**: новая страница /stations в sa_client (v1.13.1,
  задеплоена, обкатана вживую): список станций (имя;ip;порт;ssh-пароль —
  data/stations.json) + «Проверить» (адреса whatplays/S98squeeze + процессы) +
  «Перенацелить сюда»/«ВСЕ» (sed старого→нового IP в whatplays и S98squeeze
  через remount rw/ro + рестарт S97/S98). E2E: переезд сервера .133→.135,
  кнопкой обе станции (.120/.126) перенацелены за ~25с, оба Lite SL плеера
  подключились к LMS .135. Пароль станций в data/stations.json (gitignored).
- **ГРАБЛИ реализации (записано в CHANGELOG)**: JSch (и форк mwiede+eddsa) НЕ
  коннектится к zdropbear станций (ed25519-only host key) → SSH делаем
  системным ssh+sshpass от клиента (на сервере: apt install sshpass
  openssh-client — уже стоит на .135); скрипт подаётся на stdin («sh -s») —
  без экранирования. Слабый orangepizero: apt в state-D класть бокс в I/O-кому
  (sshd banner timeout) — ждать, не дёргать.
- **Прод .135** (DHCP гуляет — владелец сознательно тестирует рандомный IP).
  Клиент v1.13.1 (со страницей станций) работает; станции на .135; stale-плеер
  «Yandex Lite SL» (старое имя .120) остался в LMS — удалить кнопкой Remove
  при желании (реальные: «Yandex Lite 2 SL»=.120, «yandexmicro-LN…»=.126).
- **v1.13.1 РЕЛИЗ ГОТОВ** (кроме GitHub Release): jar задеплоен, dist-zip
  18 записей без дублей, sha 921e0f6e, repo.xml → 1.13.1, CHANGELOG (Новое:
  /stations; Фиксы: voice_say 403, умный приём cookies, piper-фолбэк за
  тумблером). Голос Алисы: владелец подтвердил «работает» после вставки
  полного Cookie. Остаётся: владелец создаёт GitHub Release v1.13.1 (asset
  dist-lms/lyrion-yandex-bridge-v1.13.1.zip) → Cline пушит main → DONE.

## 12.11 (17:0x) СТАНЦИИ ПЕРЕНАСТРОЕНЫ НА .133 (владелец разрешил всё менять)
- **Готово по команде «сделай всё чтоб работало»**: обе станции (.120 Гостиная,
  .126 Гараж) перенацелены: whatplays (LMS=.133:9000, SAC=.133:8888) +
  S98squeeze (remount rw → sed → ro) + рестарт сервисов. Скрипт-рецепт:
  /tmp/repoint.sh (заливать на станцию через `ssh -p 2222 'cat > f'` — scp на
  станциях НЕТ; пароль как у сервера).
- **Плееры**: оба Lite SL подключились к LMS .133: «Yandex Lite SL» (.120) и
  «yandexmicro-LN…126…» (.126). КОМНАТЫ ДЕРЖАТ ГЛАВНЫЕ ПЛЕЕРЫ (схема .131):
  HomePod1=Гостиная, JBL white=Гараж; Lite-плееры БЕЗ комнат (синк-архитектура,
  one-player-per-room: назначение комнаты Лайту СТИРАЕТ её у главного плеера —
  грабли one-per-room, учтено). whatplays .120 стартовал чисто (v5, без ошибок).
- **Алиса-голос**: мутации m/-API всё ещё 403; ДОКАЗАНО: кука yandex_login
  участвует в авторизации мутаций (неверное значение → 401 вместо 403; верное
  есть только в браузере владельца). ЖДЁМ: владелец вставит ПОЛНЫЙ Cookie на
  /ya_cookies (v1.13.1 инструкция) → e2e voice_say → Release v1.13.1.
  Фразы-действия («дальше»/спотифай/…) работают и без голоса; озвучиваемые
  ответы («что играет», announce) молчат до полного Cookie.

## 12.11 (16:4x) СТАНЦИИ СМОТРЯТ НА МЁРТВЫЙ .131 — перенастройка ТОЛЬКО владельцем через веб (решение владельца; затем владелец разрешил — см. запись выше)
- **Прод .133, станции НЕ перенастроены** (обе живы: .120 ping ок, .126 wifi
  ~1с): whatplays на каждой шлёт фразы на http://192.168.1.131:8888 (мёртв),
  squeezelite — на .131:9000 (init-скрипт). Значит: **локальные фразы и музыка
  Lite SL на станциях сейчас НЕ работают** до перенастройки. Веб-интерфейс
  клиента .133 работает, voice_say с .133 подтверждён (до 403-мутаций).
- **РЕШЕНИЕ ВЛАДЕЛЬЦА 12.11**: станции автоматически/агентом НЕ перенастраивать;
  нужна **веб-настройка ручной перепривязки** — страница показывает адреса
  (SAC/LMS) каждой станции + кнопка «перенацелить». Записано в CHANGELOG
  (блок 6 «Рутованные станции» v1.14).
- ФАКТЫ станций (.120): sshd = S99zdropbear **порт 2222**; **rootfs RO**
  (/etc/init.d/S98squeeze с адресом LMS не пишется без remount rw — sed
  упёрся 12.11); whatplays = /data/opt/bin/whatplays.sh (writable; мой
  тестовый sed .133 откачен обратно на .131, сервисы не трогал);
  per-host vars: LMS, SAC, ROOM, ALICEID, SQP (MAC плеера).
- v1.13.1 статус см. записью выше (16:2x): ждём полный Cookie от владельца →
  e2e voice_say → Release v1.13.1 → пуш main.
## 12.11 (16:2x) v1.13.1 ГОТОВ К РЕЛИЗУ: фикс voice_say 403; прод переехал на .133
- **Прод теперь .133** (бывший .130, orangepizero 256МБ RAM; LMS+sa_client,
  клиент v1.13→1.13.1). Смену IP пережил (LMS по 127.0.0.1). .131 выключен.
- **Piper на .133 ЗАПРЕЩЁН владельцем** (RAM 238МБ: piper-процессы = OOM-kill
  java/LMS; соло-синтез 9.7с/слово). VOICE_TOGGLE_TTS_PIPER=false на боксе;
  в коде v1.13.1 фолбэк piper гейтится этим тумблером. Голос = Алиса.
- **Диагноз 403 m/-API** (12.11): cookies валидны (GET 200 даже из curl),
  csrf валиден; Яндекс отдаёт 403 на ВСЕ мутации (PUT/POST scenarios) при
  наборе только Session_id+yandexuid. Официальный УДЯ-API tts не существует
  (404). Лечение: ПОЛНЫЙ заголовок Cookie браузера (F12→Network→Cookie) —
  инструкция на /ya_cookies переписана в v1.13.1.
- **v1.13.1** (собран/задеплоен на .133, jar 1.13.1 работает): GET без csrf,
  браузерный UA + Origin/Referer на мутациях, 403→3 ретрая 1.5с с refresh
  csrf, csrf-паттерн терпим к escape, piper-фолбэк за тумблером, страница
  cookies = полный Cookie. zip v1.13.1 sha bebcd590…, repo.xml → 1.13.1,
  CHANGELOG запись готова. ЖДЁМ: владелец вставит полный Cookie на
  /ya_cookies → e2e voice_say → GitHub Release v1.13.1 → пуш main.
- ГРАБЛИ деплоя на .133: pkill-паттерн с именем jar в cmdline убивает свою
  ssh-сессию (exit 255) — команды разносить; рестарт клиента pkill-ом ок
  (beat поднимает за ~30-60с на слабом CPU); perl .pm требует рестарта LMS.

## 12.11 (15:48) ТЕСТ v1.13 НА ЧИСТОМ LMS (.130) — НАЙДЕНЫ ПРОБЛЕМЫ ГОЛОСА; БЭКЛОГ v1.14 (7 блоков) записан в CHANGELOG

- **Установка v1.13 на чистый бокс .130 (orangepizero, LMS 9.1.1 armhf,
  Java 11.0.32) — чистая**: все файлы squeezeboxserver:nogroup (грабля 07.10
  не сработала), jar 1.13 + setup-piper.sh на месте. 10 рестартов клиента —
  все ручные (сохранения настроек/движок/LMS-рестарт 11:22), «crashed» = 0.
  OAuth/облако/Spotify/5 плееров (HomePod1/2/3, Radiotechnika, JBL white)/
  УДЯ-устройства — ок. Доступ: root@192.168.1.130 (пароль у владельца).
- **Проблемы чистой установки (ГОЛОС)**:
  1. `setup-piper.sh` умер вместе с рестартом LMS (запущен фоном от плагина
     в 11:19, LMS рестартовал 11:22) НА САМОПРОВЕРКЕ: piper-install.log
     обрывается на «самопроверка: синтез…», финальные шаги (прописать пути,
     авто-рестарт) НЕ выполнены → в settings_voice.properties
     VOICE_STRING_PIPER_BIN=piper (голое имя, в PATH squeezeboxserver нет) и
     VOICE_STRING_PIPER_VOICE= (пусто). Файлы при этом скачаны корректно:
     <datadir>/piper/piper/piper (755) + ru_RU-irina-medium.onnx (63МБ).
  2. Выходной каталог TTS `/home/music` на чистой системе НЕ существует;
     владелец создал руками от root (нужно chown squeezeboxserver:nogroup —
     известная грабля «piper молча exit 0 при отказе записи»).
  3. `settings_voice.properties` права 644, там ЛОКАЛЬНО cookies Яндекса
     (полная сессия аккаунта) → рекомендовано chmod 600.
  4. «Голос Алисы не говорит» на .130 = НЕ ПРИШЛО ни одного voice_say-запроса
     (движок VOICE_TOGGLE_SAY_ALICE переключён корректно, cookies считаны);
     станции с локальными фразами смотрят на .131 (офлайн) — их запросы
     уходят мимо .130. Ручной тест: /cmd?action=voice_say&alice=<quasar_id>&
     value=<urlencode>. ALICEID хранится в per-host конфиге whatplays станций.
  5. Косметика: TZ бокса UTC (логи -3ч от МСК; LMS внутри показывает Москву;
     рекомендация timedatectl set-timezone Europe/Moscow); в момент настройки
     IPv6 «Network is unreachable» к api.iot.yandex.net (нет v6-маршрута,
     прошло само); разовая гонка «переключение движка → рестарт → форма
     (fail)×6» — не баг.
- **Ручные инструкции владельцу выданы** (12.11): chown /home/music, пути
  Piper через веб /settings_voice (bin = <datadir>/piper/piper/piper, voice =
  <datadir>/piper/ru_RU-irina-medium.onnx), тесты: piper напрямую su-ом от
  squeezeboxserver, /cmd tts_file, /cmd speak (room urlencode), /cmd
  voice_say с ALICEID. СТАТУС ручных правок НЕ ПРОВЕРЕН: бокс .130 выключен
  (No route to host на 15:48). Проверить при следующем включении.
- **БЭКЛОГ v1.14 (7 блоков) ЗАПИСАН в CHANGELOG** (раздел «v1.14 (бэклог)»):
  cookies валидация+QR-логин; Reinstall Piper (setsid+pid); проверка путей в
  Voice-блоке; пути/права (дефолт вывода TTS в datadir); кнопки теста голоса;
  страница «Рутованные станции» (статусы/управление/смена IP/диагностика;
  агент+heartbeat — целевая архитектура, SSH — быстрый шаг). Старт v1.14 — по
  решению владельца. Кандидаты в той же очереди: keepalive WS (перенесён из
  v1.13), QR-логин.

## 12.11 (14:0x) RELEASE v1.13 ОПУБЛИКОВАН (Release + пуш main e9852e3..00f7aa1, проверки пройдены)
- **Что в v1.13 (всё в релизе)** — кратко: voice_say (голос настоящей
  Алисы: m/-API cookies+csrf, сценарий «SA voice <id>», фолбэк Piper), tts_file,
  switch_room, whats_playing_text, страницы /local_commands и /ya_cookies,
  voice-блок на странице плагина (тумблер Алиса/Piper + Install Piper +
  статус java/ffmpeg/cookies/piper), синхронные /cmd spotify_*/favorite_name,
  per-player чекбокс Create buttons; фиксы: гонка static-полей Levenstein
  (synchronized), TTS-URL :8010→:8888 (c8731f7), Reset не трогает
  settings_voice.properties, ASCII в basic.html. ПОЛНЫЙ список — CHANGELOG.md
  «v1.13 (2026-11-12)».
- **Сделано (12.11 13:5x)**: версии 1.13 ×3 синхронно (pom.xml /
  install.xml / ClientProcess.pm jarName); mvn -DskipTests package после
  rm -rf target; fat-jar 1.13 → lms-plugin/…/Bin/ (+ правило в .gitignore:
  бинарь в git не идёт); assembly-zip → dist-lms/lyrion-yandex-bridge-v1.13.zip
  (структура = v1.12 + Bin/setup-piper.sh; install.xml внутри = 1.13 —
  проверено распаковкой); sha1 681a965641976b4c8c5917148fdd964c115a5a63 →
  repo.xml (version/sha/url → v1.13); CHANGELOG: дата релиза, keepalive
  перенесён в v1.14; скан секретов git grep — чисто; commit.
- **E2E на .131 ПРОПУЩЕН по решению владельца** (12.11: «131 нам не нужен,
  релиз только в гит делаем, на 131 обновлю сам»). Функциональность подтверждена
  владельцем на живом коде того же source (деплои 10–11.11 + «всё работает,
  протестировано»). Обновление .131 (владелец): LMS сам предложит после пуша
  repo.xml, либо zip вручную; jar станет 1.13 — ClientProcess.pm ждёт ровно это
  имя, старый 1.12-jar из Bin/ удалить; после root-scp → chown (грабля 07.10).
- **РЕШЕНО**: (1) keepalive-пинги WS — НЕ в v1.13 (не реализан), TODO v1.14
  (инцидент зомби-WS 08.11, activeContext ниже); (2) голосовые тесты
  ПОДТВЕРЖДЕНЫ владельцем 12.11 — switch_room и «что играет» работают (планы
  cline 2026-11-11-switch-music-phrase / -web-local-commands шаг 6 закрыты).
- **Деплой-рецепты (проверены 11.11)**: рестарт моста — pkill -f 'bridg[e]'
  отдельной чистой командой (шаблон с [e], иначе ssh-сессия самоубивается —
  имя jar в cmdline); после root-scp → chown -R squeezeboxserver:nogroup +
  find -user root пусто (грабля 07.10 — автообновление плагина); LMS-плагин
  респаунит клиента сам.
- **README**: разделы v1.13 (локальные фразы, TTS, страницы) дописаны ранее;
  дата релиза в CHANGELOG проставлена.
- **ПУБЛИКАЦИЯ (14:0x)**: владелец создал GitHub Release v1.13 (asset
  lyrion-yandex-bridge-v1.13.zip); Cline проверил asset скачиванием — sha1
  совпал с repo.xml (681a9656…); пуш main (13 коммитов, tip 00f7aa1); raw
  repo.xml на main = version 1.13 / sha / url v1.13 (проверено GitHub API +
  cache-buster; чистый raw-CDN обновится в пределах ~5 мин кэша — ПРОВЕРЕНО
  14:0x, у LMS пользователей обновление предложится само). .131 владелец
  обновит сам (см. буллет E2E выше). РЕЛИЗ ЗАКРЫТ; следующий кандидат v1.14:
  keepalive WS, QR-логин (план на /ya_cookies).


## 08.11 (10:40) РЕШЕНО: устройства пропали из УДЯ — «зомби-WS» после рестарта облака
- Симптом (владелец ~10:15): устройства «музыка» недоступны в УДЯ; перепривязка навыка /
  поиск устройств — пусто. В логах Zeabur только health-check'и.
- Причина (доказана): Zeabur где-то после 07.11 ~11:35 (последний реальный трафик) перезапустил
  сервис → серверная WS-сессия умерла. CloudClient клиента БЕЗ keepalive-пингов держал
  полуоткрытый TCP с 05.11 22:45:58 (isConnected()=true, status.json connected:true) → облако
  на /v1.0-запросы не имело сессии → 504 client timeout → «устройств нет». Процесс клиента
  жил, токены живы (callback/state 202 в 09:47–09:48 08.11), локальный список цел —
  40 устройств (5 «музыка» + 35 кнопок) в data/devices.json. Отвязка владельцем ~10:00
  снесла устройства на стороне Яндекса («No device ID for room» с 10:11) — но discovery
  отдаёт ЛОКАЛЬНЫЙ список (ProviderUserDevices: LOCAL DEVICES), так что вернётся всё.
- Фикс (08.11 10:36): kill java → плагин поднял за 30с → коннект 10:37:04 (попытка
  instanceToken → WS closed 1008 invalid token → fallback yandexToken → CONNECTED).
  E2E-пруф: GET https://alice-lms.zeabur.app/v1.0/user/devices с Bearer yandexToken из
  config.json (токен не покидал бокс) → HTTP 200, 40 устройств, RX зафиксирован в логе.
- ВЛАДЕЛЬЦУ: перепривязать навык в УДЯ (OAuth) — устройства появятся; если привязка уже
  стоит — «Обновить список устройств» в приложении Яндекса.
- ГРАБЛИ диагностики: CloudClient пишет в System.out → client-stdout.log (в data/log.txt
  облачных событий НЕТ!); все строки логов без дат (HH:mm:ss) — датировать по баннерам
  «LYRION YANDEX BRIDGE START» и номерам строк.
- TODO v1.13: (1) keepalive-PING в CloudClient (ws.sendPing каждые ~25с) + реконнект при
  тишине N мин — лечит зомби-сессии навсегда; (2) sa_server: maxSessionIdleTimeout +
  лог WS connect/disconnect; (3) flaky «Connection reset» от бокса к api.iot.yandex.net
  (3× за 09:45–09:47 08.11) — наблюдать; (4) добавить дату в паттерн логов клиента.




## 05.11 (22:25) НАЙДЕН И ИСПРАВЛЕН СТАРЫЙ БАГ: уведомления не звучали (порт 8010)
- Пока составлял карту эндпоинтов, вскрылось: TTS-URL (Yandex/Google/Piper) указывали на
  http://ip:8010/music/… — файловый сервер СТАРОГО squeeze-alice. В sa_client порт 8010
  никто не поднимает → LMS не мог скачать speech-файл (server.log: «Can't connect …:8010»,
  ошибка прямо в момент моего «успешного» piper-e2e 01:55!) → голосовые уведомления на
  LMS-плеерах НЕ работали ни у владельца, ни у пользователей с перехода на плагин.
- ФИКС (c8731f7, деплой на .131, e2e ок): HandlerAll.serveSoundFile раздаёт /music/*
  с диска /home/music (там пишут TTS-движки) + fallback classpath /sounds; TTS-URL →
  :localPort (8888). E2e: GET :8888/music/speech_piper.wav = 200 (126КБ), speak →
  VOICE:…:8888/…, в server.log ошибок скачивания НЕТ — прозвучало.
- Фикс в main ЛОКАЛЬНО (не в релизе v1.12!). Вопрос владельцу: выпустить v1.12.1
  (уведомления у пользователей заработают только с ним) или копить в v1.13.
- Карта эндпоинтов sa_client :8888 — см. ответ 05.11 (страницы /, /players, /settings*,
  /lms, /requests, /status.json, /log, /music/*, /form; API: /v1.0* УДЯ, /alice/ навык,
  /cmd Tasker+пульт ~40 action, /spotify; /auth, /auth_spotify).

## 05.11 (02:45) RELEASE v1.12 ОПУБЛИКОВАН
- GitHub Release v1.12 создан владельцем (asset lyrion-yandex-bridge-v1.12.zip),
  пуш main выполнен (43da9f3..6181d23, 18 коммитов). Проверено: raw repo.xml на main
  отдаёт version 1.12 / sha 3f9ec36e…, asset URL → 302 на signed URL (файл на месте).
  LMS установивших сам предложит обновление. Бокс .131 уже на этом коде.
- ОТКРЫТЫЕ ПУНКТЫ: (1) sa_server — git push origin master (5 коммитов только локально);
  (2) миграция с Zeabur до 01.12 — выбор платформы за владельцем (Amvera/Fly.io/VPS);
  (3) свой домен ~300₽/год — рекомендация к миграции.

## 05.11 (02:30) RELEASE v1.12 ПОДГОТОВЛЕН (ждёт GitHub Release от владельца → потом пуш)
- Коммит a66ac61 ЛОКАЛЬНО (пуш ПОСЛЕ создания Release — правило!): версии 1.12
  (pom/install.xml/ClientProcess.pm), README + раздел «Голосовые уведомления (TTS)»
  (установка piper + BYOK + примечание про выключенный пуш состояний), dist-lms
  v1.12.zip (sha 3f9ec36e98ec56f693a3d1022055175c4b818e91, старый v1.10 удалён),
  repo.xml → v1.12.
- В РЕЛИЗЕ с v1.11: (1) TTS дефолт — локальный Piper (без облака/ключей), Яндекс/Google
  опционально со СВОИМ ключом (поля в «Настройках голоса»), legacy-ключ из config.json
  продолжает работать; (2) пуш состояний устройств в УДЯ закрыт тумблером
  TOGGLE_YANDEX_DEVICE_STATE_PUSH (default OFF) — в приложении Яндекса состояния не
  автообновляются; (3) фиксы 03.11: log-rotate (Stream Closed), честный Spotify-статус,
  retry NoHttpResponse ×3 + validateAfterInactivity; (4) кнопки «Удалить плеер» (27.10);
  (5) блок Client log + ротация лога (24.10); (6) удалённые плееры не воскрешаются (19.10).
- ВЛАДЕЛЬЦУ: (1) GitHub → Releases → Draft new release → tag v1.12 → attach
  dist-lms/lyrion-yandex-bridge-v1.12.zip (имя файла asset НЕ менять); (2) сказать мне —
  запушу master:main (стек коммитов с 43da9f3). LMS пользователей сам предложит update.
- Бокс .131 уже работает на коде v1.12 (деплой 05.11 ранее, jar под именем 1.11);
  после релиза можно переименовать/обновиться штатно через LMS — не обязательно.

## 05.11 (02:30) ZEABUR: ОБЪЯВЛЕНИЕ О ЗАКРЫТИИ ПОДТВЕРЖДЕНО + Variables почищены владельцем
- Официально: с 01.12.2026 shared-кластеры на паузе, 31.12.2026 всё выключается.
  Миграция обязательна до конца ноября. План — MIGRATION.md в sa_server (Amvera 290₽ 🥇 /
  Fly.io $3.69 / VPS; чеклист фаз, 5 мест правки при смене домена; рекомендация: свой
  домен ~300₽/год, чтобы будущие переезды = смена одной DNS-записи). ВЫБОР ПЛАТФОРМЫ —
  за владельцем (вопрос задан 05.11, ответа пока нет).
- 02:12 ОБЛАКО УЖЕ НА НОВОМ ОБРАЗЕ (владелец redeploy): статус-страница = 6 строк OK
  (DOMAIN восстановлен после моего предупреждения, YANDEX×2, SPOTIFY×2, SKILL_ID),
  строк SKILL_DEV_TOKEN/TTS_API_KEY нет вовсе = код d1d465a в проде. Пробы 02:16:
  /info и /v1.0 без токена → 401. Клиент .131 переподключился сам 02:12:23
  (CONNECTED TO wss), ошибок 0. Раздача секретов владельца через облако ПОЛНОСТЬЮ
  прекращена (только публичный skillId).
- ⚠️ ДОЛГ: 5 коммитов sa_server НЕ запушены в GitHub (03e6829…d1d465a живут только на
  машине! Docker-образ на Hub уже свежий — собран локально скриптом). Владельцу:
  `cd ~/IdeaProjects/sa_server && git push origin master` (бэкап исходников).
- PASSWORD в Variables не используется кодом (можно удалить; DOMAIN вернули).

## 05.11 (02:10) ПУШ СОСТОЯНИЙ В ЯНДЕКС ЗАКРЫТ, SKILL_DEV_TOKEN УБРАН ИЗ РАЗДАЧИ (e2e ок)
- РЕШЕНИЕ владельца: фичу пуша состояний (callback/state) выключить, код сохранить,
  раздачу/хранение dev-токена навыка убрать. Сделано:
- sa_client (480ff2c, задеплоено на .131 02:07): мастер-тумблер
  TOGGLE_YANDEX_DEVICE_STATE_PUSH (default OFF, страница /settings) гейтит ВСЕ 4 места:
  Yandex.sendDevicesStatesAsync / sendDeviceState / sendDeviceOtherState (return true) /
  DeviceStateUpdate.sendBatchStateUpdates. InfoClient больше НЕ принимает
  yandextSkillTokenDeveloper. config.yandexSkillTokenDeveloper ОСТАВЛЕН в config.json
  боксов как локальное хранилище (для возврата фичи). e2e 02:09: volume_up отработал
  (17→20, LMS 200), callback/state после рестарта = 0, ошибок 0.
- sa_server (d1d465a, ЖДЁТ пуш+docker+redeploy): SKILL_DEV_TOKEN удалён из /info,
  env-проверки, статус-страницы; /info раздаёт ТОЛЬКО skillId (публичный).
- КАК ВЕРНУТЬ ФИЧУ ПУША (запрос владельца — сохранить): (1) включить тумблер
  TOGGLE_YANDEX_DEVICE_STATE_PUSH на :8888/settings; (2) dev-токен: файл
  ~/.sa_secrets/yandex_skill_dev_token.txt на машине konstant (chmod 600, ВНЕ git!)
  и/или config.json бокса поле yandexSkillTokenDeveloper (там живой), или перевыпуск
  в dialogs.yandex.ru; (3) вписать токен в config.json каждого бокса (или вернуть
  раздачу: в sa_server по коммитам 2eb9aea/d1d465a видно, что восстановить).
  Пуш был нужен только для отображения вкл/выкл/громкости/канала в приложении Яндекса;
  управление навыком работает без него.
- ВАЖНО: до редеплоя sa_server старый образ ПРОДОЛЖАЕТ раздавать SKILL_DEV_TOKEN и
  (если задан) TTS_API_KEY старым клиентам. После редеплоя Variables Zeabur можно
  почистить: удалить SKILL_DEV_TOKEN и TTS_API_KEY (остаются нужными: DOMAIN,
  YANDEX_CLIENT_ID/SECRET, SPOTIFY_CLIENT_ID/SECRET, SKILL_ID).
- ТЕПЕРЬ ЧЕРЕЗ /info РАЗДАЁТСЯ ТОЛЬКО skillId — секретов владельца в раздаче НЕТ ВООБЩЕ.

## 05.11 (01:58) TTS: УБРАНА РАЗДАЧА КЛЮЧА, ДЕФОЛТ — ЛОКАЛЬНЫЙ PIPER (деплой на .131, e2e ок)
- РЕШЕНИЕ владельца: ключ синтеза НЕ хранить на облаке и НЕ раздавать; дефолтный
  синтез — локальный; облачные ключи — только свои (BYOK, как Google).
- sa_client (коммит 798ddfb, задеплоен на .131): новый PiperTTS (офлайн, MIT, вызов
  бинарника ProcessBuilder'ом по образцу ffmpeg, таймаут 60с); тумблер
  VOICE_TOGGLE_TTS_PIPER дефолт ON, TTS_YANDEX дефолт OFF; в «Настройках голоса» новые
  поля: Yandex TTS API key (свой), Piper bin, Piper voice .onnx; YandexTTS берёт ключ из
  настроек с legacy-fallback на config.json (старые боксы не сломаются); InfoClient
  больше НЕ принимает yandexSstTttsApiKey.
- sa_server (коммит 2eb9aea, ЖДЁТ пуш+docker+redeploy владельца): TTS_API_KEY удалён из
  /info, env-проверки и статус-страницы. ДО редеплоя старый образ ПРОДОЛЖАЕТ раздавать
  ключ старым клиентам. TTS_API_KEY из Variables Zeabur можно удалить совсем.
- .131: piper 2023.11.14-2 (aarch64) + голос ru_RU-irina-medium.onnx (63МБ) в /opt/piper/;
  settings_voice.properties: пути к бинарнику и голосу. ГРАБЛЯ: /home/music был root-only
  → piper молча печатает путь и exit 0 БЕЗ файла (не проверяет ошибку записи!); вылечено
  chown squeezeboxserver:nogroup /home/music. Ещё found: speech.mp3 был root-owned с
  09.09 (вероятно и Яндекс-TTS не мог перезаписывать; сейчас каталог доступен).
  Скорость на rk3318: фраза 3с ≈ 8-9с (загрузка модели 4с + RTF 1.4) — терпимо для
  уведомлений. e2e: speak на HomePod1 → piper → wav → playlist play → проиграно.
- КАКИЕ КЛЮЧИ ВЛАДЕЛЬЦА ВСЁ ЕЩЁ РАЗДАЮТСЯ через /info (плейнтекст в config.json
  пользователей): yandexSkillTokenDeveloper (dev-токен навыка — опаснее всего: Dialogs API
  от имени навыка, фейковые callback/state, лимиты; ротация в dialogs.yandex.ru → все
  клиенты заберут новый при старте) и skillId (публичный, не секрет). НЕ раздаются:
  YANDEX_CLIENT_ID/SECRET, SPOTIFY_CLIENT_ID/SECRET (только внутри sa_server), DOMAIN
  (публичный). instanceToken — персональный токен каждого клиента, не владельца.
- TODO: владелец — push sa_server + ./mvn_package_app_docker_hub_build_push.sh + Zeabur
  Redeploy; удалить TTS_API_KEY из Variables. Релиз v1.12 — по чек-листу (piper в релизе
  потребует от пользователей установки бинарника+голоса — описать в README/strings).

## 05.11 (00:15) HEALTH-CHECK 03.11 17:25 → 05.11 00:15: система ЗДОРОВА
- Владелец восстановил env на Zeabur ~03.11 21:35 (было 7 MISSING): сейчас 7 OK,
  TTS_API_KEY — всё ещё MISSING (единственный красный на главной облака).
- Spotify ЖИВ с 03.11 21:35: refresh 502 прекратились, /status.json loggedIn=true,
  токен обновляется шедулером. Запросы 04.11 «включи …» через Spotify — все успешные.
- Клиент .131: один процесс с 03.11 17:25 (деплой фиксов), падений 0. WS к облаку
  непрерывен с 03.11 21:35 (~27ч). Stream Closed 0 (фикс log-rotate работает).
  NoHttpResponseException к LMS ×1 за 28ч (было ×8391) — retry-фикс работает.
- Ошибки за окно (все транзиентные/несущественные): PLAYER NOT FOUND ×6 только на
  старте 03.11 17:25 (JBL black, GGMM_E2_2650(-2) — сохранённые комнаты несуществующих
  плееров); ConnectTimeout к 192.168.1.135:1821 ×3 (03.11 вечер, устройство GGMM
  оффлайн); NoRouteToHost ×6 (после успешных операций, не влияет); WS handshake ×1
  (03.11 18:08 — редеплой облака, авто-реконнект ок).
- Пользователи: ВСЕ запросы за 28ч (66 RX: навык /alice/ + УДЯ /v1.0/...action) —
  ОДИН access_token = аккаунт владельца (Константин Н.). Чужих НИ ОДНОГО до клиента
  не дошло; пробы без токена/с мусорным → 401 (security-фикс 03e6829 в бою).
  Точные логи чужих попыток — только в Zeabur Runtime logs (CLI нет).
- Активность 04.11: 5 «включи …» (12:43–13:38, все успешные), УДЯ-действия вечером
  (громкости HomePod1, канал, on/off 20:34), Tasker get_refresh_json регулярно,
  toggle_music 09:48.
- LMS: жив с 03.11, server.log (/opt/lms_logs!) чистый за 04.11 (последняя запись
  03.11 21:41 rescan). 6 плееров connected, Vimu on Smart TV Pro offline (ожидаемо).
- ГРАБЛЯ: лог LMS реально в /opt/lms_logs (параметр --logdir), /var/log/squeezeboxserver
  мёртвые пустые файлы. Логи клиента: /var/lib/squeezeboxserver/cache/LyrionYandexBridge/
  {client-stdout.log, data/log.txt} (старый /opt/squeeze-alice-1.0 — мёртв с 28.09).
- ОБСУЖДЕНИЕ (05.11): зачем TTS_API_KEY и бесплатная альтернатива. Яндекс SpeechKit — платный
  (по символам, постоянного free tier нет). Google Cloud TTS Standard-голоса (ru-RU-Standard-A) —
  4 млн симв/мес БЕСПЛАТНО постоянно, и этот движок УЖЕ в клиенте (SettingsVoice:
  VOICE_TOGGLE_TTS_GOOGLE + VOICE_STRING_GOOGLE_API_KEY, по умолчанию выкл) → бесплатный путь
  без кода: тумблеры + ключ GCP. Локальный офлайн-вариант — Piper TTS (MIT, ru-голоса
  irina/dmitri/ruslan, создан для RPi, тянет rk3318; интеграция по образцу ffmpeg-вызовов
  в YandexTTS). RHVoice — легче, но качество ниже. Silero — некоммерческая лицензия, не для
  релиза. translate_tts (неофиц. Google) — не для публикуемого плагина. Решение за владельцем.
- РИСКИ РАЗДАЧИ КЛЮЧА (05.11): Яндекс-ключ через /info уезжает плейнтекстом в config.json
  КАЖДОГО пользователя → скомпрометирован по определению (масс-синтез за счёт владельца,
  общие квоты на ключ). Google-ключ НЕ раздаётся (локальная настройка, BYOK). Варианты
  убрать риск: (1) TTS-брокер на sa_server (ключ не покидает сервер, mp3 маленькие,
  пер-юзер лимиты); (2) BYOK для всех движков; (3) Piper локально как дефолт релиза —
  без ключей/денег. Важно: skillId/dev-токен из /info — та же природа (креды владельца,
  нужны всем по архитектуре навыка).
- ДОЛГ владельцу: добавить TTS_API_KEY в Variables Zeabur (последний из 8). КРИТИЧНОСТИ
  НЕТ: InfoClient.setInfo пустыми значениями локальный config НЕ затирает — на .131
  TTS работает с локального ключа. Страдают только НОВЫЕ установки плагина: /info отдаст
  пустой yandexSstTttsApiKey → Яндекс-TTS (озвучка уведомлений) не заработает из коробки.
  TTS_API_KEY = API-ключ Yandex SpeechKit (tts.api.cloud.yandex.net, поле
  yandexSstTttsApiKey в config.json).

## 03.11 (18:10) sa_server: НОВЫЙ ОБРАЗ УЖЕ В ПРОДУ (владелец запушил docker + redeploy на Zeabur)
- Логи Zeabur подтверждают: Pulling docker.io/knovash/sa_ws_server → новый код стартовал →
  сразу ERROR «MISSING ENV VARIABLES: YANDEX_CLIENT_ID … TTS_API_KEY» (7 шт; DOMAIN задан).
  Значит деплой Zeabur идёт ИЗ DOCKER HUB (GitHub-пуш — только синхронизация исходников).
- WS клиента .131 моментально переподключился: «instanceToken unknown, resolved by yandex
  access_token → uid=409821939, WS CONNECTED» (fallback b59ec49 работает).
- Главная https://alice-lms.zeabur.app/ отдаёт блок Variables: DOMAIN OK, 7 красных MISSING.
  /authorize_spotify всё ещё client_id= (пусто). spotify на боксе: loggedIn=false + 502.
- ОСТАЛОСЬ (владелец): Zeabur → alice-lms → Variables добавить 7 переменных (Zeabur сам
  сделает redeploy; иначе — Redeploy вручную). SKILL_ID/SKILL_DEV_TOKEN/TTS_API_KEY владелец
  берёт из config.json бокса (поля skillId / yandexSkillTokenDeveloper / yandexSstTttsApiKey).
- После этого: главная → все OK; Spotify на .131 зазеленеет сам ≤10 мин (шедулер refresh),
  БЕЗ перелогина. Проверю по команде владельца.

## 03.11 (18:07) sa_server ПОДГОТОВЛЕН К ПУШУ (владелец пушит и редеплоит Zeabur сам)
- Ревью 2 незапушенных коммитов sa_server: `03e6829` SECURITY (обязательная авторизация
  /alice и /v1.0: без токена 401, чужой валидный аккаунт без клиента 403; удалены дыры ?uid=
  и fallback anyUid — ЭКСПЛУАТИРОВАЛОСЬ 29.10 чужими командами!) и `4941e36` (deploy-скрипт →
  боевой docker.io/knovash/sa_ws_server). Оба обязательны к деплою.
- Добавлен мой коммит: главная облака показывает статус 8 env (OK/MISSING, без значений) +
  ERROR «MISSING ENV VARIABLES» в логе при старте (генерит именно тот случай, что был 29.10);
  + MIGRATION.md в репо (переезд с Zeabur, дедлайн ~1.12.2026, кандидаты Amvera 290₽ / Fly.io).
- Сборка mvn package (JDK ~/.jdks/corretto-18.0.2 из deploy-скрипта) ОК; smoke локально без env:
  страница отдаёт MISSING×7 + DOMAIN OK, в логе ERROR со списком.
- ВЛАДЕЛЬЦУ: (1) `cd ~/IdeaProjects/sa_server && git push origin master`; (2) если Zeabur тянет
  Docker — `./mvn_package_app_docker_hub_build_push.sh`; (3) Variables восстановить (8 шт,
  значения: Spotify из дашборда, Яндекс из oauth.yandex.ru, SKILL_*/TTS из config.json бокса)
  → Redeploy. Потом мне сказать — проверю пробы и Spotify-статус на .131 (зазеленеет сам, ≤10 мин).

## 03.11 (вечер) ЛОГИН SPOTIFY — ПРИЧИНА НАЙДЕНА: облако Zeabur потеряло ВСЕ секретные env
- Пробы: GET /authorize_spotify → 302 на accounts.spotify.com с **client_id= (ПУСТО)**; то же
  для /authorize (Яндекс, client_id= пусто). DOMAIN на месте (redirect_uri корректный), сервис жив.
  Значит на деплое alice-lms.zeabur.app пустые: SPOTIFY_CLIENT_ID/SECRET, YANDEX_CLIENT_ID/SECRET
  (и вероятно SKILL_ID/SKILL_DEV_TOKEN/TTS_API_KEY — /info требует bearer, не проверить).
- Это объясняет ВСЁ одной причиной: refresh 502 «refresh failed» с 29.10 ~19:45 (тогда был
  редеплой облака — вероятно деплой sa_server b59ec49, Variables не перенеслись) И «не работает
  логин» (Spotify отвечает invalid client на пустой client_id). Refresh_token на боксе НЕ протух
  (dashboard: lifetime 180 дней) — «7 дней dev-режима» тут ни при чём.
- ЧТО ДЕЛАЕТ ВЛАДЕЛЕЦ (Zeabur console → сервис alice-lms → Variables → Redeploy):
  SPOTIFY_CLIENT_ID=f45a18e2bcfe456dbd9e7b73e74514af; SPOTIFY_CLIENT_SECRET — из дашборда SpotyAlice
  (Settings → View client secret); YANDEX_CLIENT_ID/SECRET — приложение в oauth.yandex.ru;
  SKILL_ID/SKILL_DEV_TOKEN/TTS_API_KEY — значения есть в config.json бокса (владельцу, не в банк!).
- ПОСЛЕ восстановления env: перелогин Spotify НЕ обязателен — refresh_token в config.json бокса
  валиден, шедулер ≤10 мин сам обновит access_token, фикс 03.11 очистит spotifyRefreshError →
  статус позеленеет сам. Проверка удалённо: curl /authorize_spotify → client_id непустой.
- Zeabur CLI на машине НЕТ — восстановление только руками владельца в консоли Zeabur.

## 03.11 (17:30) ФИКСЫ ПО ИТОГАМ HEALTH-CHECK — ГОТОВО, ДЕПЛОЙ НА .131, E2E ПРОЙДЕН
- (1) LogReset: обнуляет data/log.txt И client-stdout.log; переоткрытие через LoggerContext.
  reconfigure() (appender.start() после stop() поток НЕ переоткрывает — грабля 03.11 15:45).
- (2) Spotify честный статус: SpotifyApi.refresh → boolean; config.spotifyRefreshError (обрезка
  200 симв.); /status.json loggedIn=false + «error» при сломанном refresh; LocalAuthSpotify
  сбрасывает ошибку при новом логине; Scheduler/SpotifyRequests пишут FAILED честно; запрос с
  заведомо истёкшим токеном не отправляется (ensureToken/executeRequest).
- (3) HttpClientFactory: retryHandler NoHttpResponseException ×3 (вкл. POST — наши jsonrpc
  идемпотентны) + PoolingHttpClientConnectionManager.setValidateAfterInactivity(2000).
- (4) Settings.pm: в строке Spotify при not authorized выводится причина из /status.json.
- ДЕПЛОЙ 17:25: бэкапы Settings.pm.bak-0311 + lyrion…jar.bak-0311; scp jar+Settings.pm; chown -R
  (1 root-файл долечили, find -user root = 0); truncate client-stdout.log 161МБ→0;
  systemctl restart lyrionmusicserver (jar+perl одним рестартом; systemctl блокирует >30с —
  таймаут команды НЕ означает провал рестарта).
- E2E 17:27: клиент pid 2021059, все 6 плееров connected (HomePod1/2 вернулись сами; GGMM×2 и
  JBL black исчезли после рестарта LMS), облако connected, log.txt 0→23КБ растёт,
  «Stream Closed» 0, spotify: loggedIn=false + error «502 refresh failed», страница плагина
  рендерится (perl ок), новых ошибок в server.log нет.
- ВЛАДЕЛЬЦУ: перелогин Spotify — кнопка Login to Spotify на странице плагина или :8888/auth_spotify.
- Коммит в локальный main; пуш/релиз v1.12 — по решению владельца (поедет вместе с dalgN-фиксом,
  воскрешением плееров, log-rotate, кнопками Remove).

## 03.11 health-check .131 (ГОТОВО, диагностика без правок кода) — найдено 4 реальные проблемы:
- 1) **ЖИВОЙ БАГ log-rotate**: после обнуления 03.11 15:45 appender File не переоткрылся →
  data/log.txt МЁРТВ (0 байт), ERROR «Unable to write to stream … Stream Closed» каждые 5 мин
  (триггер SchedulerPlayersUpdate). Причина: LogReset.stop→truncate→start — нелегальный для
  log4j2 способ рестарта appender (29.10 прокатило, 03.11 нет). Фикс-кандидат: ctx.reconfigure()
  или новый appender; временно — рестарт клиента (не делал, жду решения владельца).
- 2) **Spotify сломан с 29.10 ~19:45 МСК**: все refresh через облако → 502 «refresh failed»
  (696 попыток к 03.11), токен истёк, поиск Spotify → 401 → «BEST: none». Вероятно refresh_token
  отозван/протух (dev-режим Spotify 7 дней?) → владельцу перелогин :8888/auth_spotify.
  Клиентский баг: SpotifyApi.refresh при 502 молчит (return), вызывающие логи «Token refreshed
  successfully» врут, status.json вечно loggedIn=true. Кандидат: проверять исход refresh.
- 3) **client-stdout.log БЕЗ ротации**: 161МБ с 28.09 (весь INFO + JSON-дампы состояний в Яндекс
  каждые 5 мин + 30-строчные стектрейсы). LogReset чистит только data/log.txt.
- 4) **NoHttpResponseException:9000 ×8391 с 28.09**: гонка keep-alive пула (LMS закрывает
  соединение при переиспользовании, POST не ретраится). Кандидат: retryHandler в HttpClientWrapper.
- LMS-лог (/opt/lms_logs/server.log, НЕ /var/log!): 31.10 8× «currentTrackForUrl on undefined»
  HTTP.pm:1096 при playlistsTracksQuery (баг LMS 9.1.1, сосед dalgN, триггер Tasker-плейлист);
  01.11 17:31–21:49 11× «Unable to get players: Timed out»; 03.11 «File missing /mnt/dietpi_usb2/
  music/Breath*.mp3» — мёртвые пути из БД (usb2 удалён 25.10) реально стреляют.
- ЗДОРОВОЕ: клиент pid 470315 с 27.10 14:44 (7 дней, 0 падений — «бесшумные смерти» не
  воспроизводятся), облако connected, Я.Музыка/УДЯ ок (202 на callback), RAM java 204МБ, диск 47%,
  dalgN-спама нет. 4 offline-плеера (GGMM×2, JBL black) + SoundSystem_A3FC-2 (без комнаты) —
  ждут удаления кнопками Remove (владелец).

## Статус: v1.11 опубликован; dalgN-фикс + фикс Tasker-виджета + фикс воскрешения плееров + log-rotate + кнопки удаления плееров на странице плагина в main (поедут в v1.12); мультирежим облака закрыт

- **27.10 ПРАВИЛО СЕССИЙ (владелец, действует всегда)**: перед ЛЮБОЙ задачей фиксировать план
  и весь контекст здесь (activeContext.md), по ходу работы — обновлять; после зависания сессии
  всё восстанавливаем из банка. SSH на боксы (.131, .124): root; пароль в банк НЕ пишем
  (публичный git, правило секретов) — сообщён владельцем 27.10, при утере спросить снова.

- **27.10 (ГОТОВО, e2e ПРОЙДЕН) КНОПКИ «УДАЛИТЬ ПЛЕЕР» НА СТРАНИЦЕ ПЛАГИНА**: кнопка Remove
  напротив каждого плеера в блоке Player rooms. Изменения только в плагине: basic.html —
  submit name="lybdel_[% rs.name %]" с confirm; strings.txt +PLAYERREMOVE/…_CONFIRM (RU/EN);
  Settings.pm — в saveSettings (unless restart/reset) ДО lybroom_-блока: ключи lybdel_<player>
  → POST клиенту /form action=player_remove (player_name_value байтами UTF-8:
  Encode::is_utf8?encode:as-is), %deleted скипается в lybroom_-цикле. Java-клиент НЕ менялся
  (action=player_remove уже был, ProcessForm→LmsPlayers.playerRemove+write). Деплой 27.10:
  бэкапы *.bak-preDelBtn → scp 3 файлов в InstalledPlugins/Plugins/LyrionYandexBridge →
  chown -R squeezeboxserver:nogroup → systemctl restart lyrionmusicserver. E2E: удаление
  «Vimu on Smart TV Pro» кнопкой → в /status.json исчез, в логе клиента PLAYER REMOVE,
  кнопки у всех 8 плееров (вкл. рус. «Гостиная» и имена с пробелами), новых TT-варнингов
  нет, bind 0.0.0.0 цел, клиент из LAN доступен. «Гостиная» и «SoundSystem_A3FC-2»
  оставлены — владелец удалит новыми кнопками сам.
  ГРАБЛИ 27.10: (1) `restartserver` через jsonrpc БЕЗ авторизации — ТИХИЙ NO-OP (пустой
  ответ, LMS не перезапустился; выдало номера строк старого Settings.pm в логе) — рестарт
  LMS только `systemctl restart lyrionmusicserver` (~60-90с до открытия порта 9000);
  (2) curl-POST формы настроек БЕЗ pref_autorun=1 → perl сохраняет autorun=0 и
  ОСТАНАВЛИВАЕТ клиента (ловили 14:41, поднял 14:42 pid 469570) — в тестовых POST всегда
  pref_autorun=1; (3) TT-шаблон переваривается без рестарта LMS (кэш сбрасывается по mtime),
  но perl-МОДУЛЬ (.pm) перегружается ТОЛЬКО рестартом LMS — после правок Settings.pm
  рестарт обязателен, иначе страница рендерит новое, а логика работает старая.

- **25.10 dietpi (.124 = 192.168.1.124, ssh root — креды те же, что у .131, у владельца): удалена
  /mnt/usb2/Music (1.4Г, 72 файла — дубликат usb1/Music; сверка «размер+отн.путь»: 71/72 совпали,
  единственный уникальный balenaEtcher-1.18.11 AppImage перенесён в /mnt/usb2/)**. Секция
  [usb2 Music] вырезана из /etc/samba/smb.conf (бэкап smb.conf.bak-261025), smbd перезапущен,
  итоговый список шар проверен с .131: usb2 Music исчезла, usb1 Music жива (гостевой доступ).
  Контекст: бокс .131 шар .124 НЕ монтирует (нет fstab/autofs/cifs/systemd-mount, ссылок на
  192.168.1.124 в конфигах нет) — переименование music→Music на .131 НЕ влияет. mediadirs LMS:
  /home/music (7 систем. звуков), /mnt/music (пусто), /mnt/dietpi_usb2/music (пусто, не смонтировано)
  → в БД LMS 68 треков, из них ~61 с мёртвыми путями file:///mnt/dietpi_usb2/music/* («включи файл»
  по ним не сыграет); физические копии живы на //124/usb1 Music. Кандидат: поднять монтирование
  usb1 Music в /mnt/dietpi_usb2/music (или чистить БД), по решению владельца.

- **24.10 (14:15) LOG-ROTATE: обнуление лога клиента + блок на странице плагина (d1a1351, ДЕПЛОЙ НА БОКСЕ 14:08, e2e ПРОЙДЕН, ВЛАДЕЛЕЦ ПОДТВЕРДИЛ «все ок» — ЗАДАЧА ЗАКРЫТА)**:
  1) Логи бокса очищены (log.txt 116МБ→0, server.log 177МБ→0, truncate на живых fd — безопасно).
  2) Клиент: `LogReset` — обнуление data/log.txt раз в VALUE_LOG_RESET_DAYS дн (дефолт 5; 0=откл;
  маркер data/log_reset.properties lastResetAt; при первом запуске без маркера — создать, НЕ обнулять;
  механика: stop appender File (log4j2) → truncate → start; проверка на старте + раз в час).
  3) Страница плагина, блок Client status, строка Client log: размер (из /status.json log.size),
  кнопка «Открыть лог» → клиент :8888/log (хвост 512КБ, text/plain), поле clientlogdays (дни, 0..365)
  → perl POST /form action=log_days_set → Settings+saveToFile, применяется без рестарта.
  Деплой: jar 1.11 поверх (бэкапы *.bak-preLogRotate у jar/Settings.pm/basic.html/strings.txt), chown,
  рестарт LMS. E2E: маркер −6д → kill → рестарт → «LOG RESET … (прошло 6 дн)» первой строкой, файл
  89878б → 16КБ; страница: «16.0 KB», поле=5, ссылка работает; /log отдаёт хвост.
  ГРАБЛЯ (не повторять): НЕ отправлять форму настроек плагина curl-ом БЕЗ pref_bind — perl подставляет
  'localhost', рестартует клиента с --bind=localhost и СОХРАНЯЕТ 'localhost' в prefs (ловили 24.10:
  Tasker/LAN отваливались; лечится полной формой pref_bind=0.0.0.0 + restart=1). Обычный Save из
  браузера шлёт все поля — не затрагивается.

- **24.10 (13:15) HEALTH-CHECK бокса .131 за 5 дней (19–24.10, только чтение)**: система ЗДОРОВА.
  Бокс: ребут 23.10 ~15:08 (дрейф часов +51м — нет RTC, fake-hwclock), всё поднялось само
  (LMS 14:17:59 поднял клиента pid 1289). Нагрузка: load 0.5–0.8/4 ядер, RAM 822М/2Г (avail 1149М),
  swap 0, диск 42%, 59°C, dmesg чистый. Клиент 1.11: за 5 дней 2 рестарта (19.10 23:40 деплой-kill,
  23.10 ребут бокса), крэшей/«бесшумных смертей» НЕТ; ошибок всего 15: 5× Яндекс-колбэк 429
  limited/500 (20.10 утро), 10× NoHttpResponse LMS на 1 сек (~21.10, самовосстановилось).
  WS-облако: 0 реконнектов, connected. dalgN: 0 строк с 09.10 (фикс работает в проде).
  SKIP OFFLINE-фикс подтверждён: воскресшие удалены 19.10 23:42, Radiotechnika вернулся 20.10
  09:21 сам (connected==1), Smart/Behringer/Vimu не возвращались. AirPlay: 3 bridge.py живы,
  состояния свежие; 3 транзиентных обрыва AirPlay (20/21/23.10) с автореконнектом 3с.
  Наблюдения: клиентский log.txt 116МБ/1.55М строк БЕЗ ротации и БЕЗ дат в строках (только
  HH:mm:ss) — кандидат в v1.12; server.log LMS 177МБ с июня; /var/log на zram 60%.

- **19.10 (23:40) ФИКС ВОСКРЕШЕНИЯ УДАЛЁННЫХ ПЛЕЕРОВ (ffbc95b, ДЕПЛОЙ НА БОКСЕ, чистка выполнена)**:
  симптом — плееры, удалённые кнопкой «Удалить» (страница /players), возвращались сами через минуты.
  Причина: LMS держит отключённые плееры в `serverstatus`→`players_loop`, а ветка добавления в
  `LmsPlayers.updatePlayers()` не проверяла `connected` → плановый updatePlayers пере-добавлял
  (лог бокса: PLAYER REMOVE Smart/Behringer 23:21:13–20 → ADD NEW PLAYER 23:21:42). Правило владельца:
  оффлайн-плееры в клиенте ОСТАЮТСЯ (могут вернуться), кнопкой удаляются и тогда не возвращаются.
  ФИКС: добавлять новых только при `pl.connected == 1`, иначе лог `SKIP OFFLINE PLAYER <name>`.
  Чистка воскресших (все ранее удалялись кнопкой — подтверждено логом PLAYER REMOVE): Smart, Behringer,
  Radiotechnika (комната Веранда), Vimu on Smart TV Pro. ГРАБЛЯ: форма удаления живёт на **/form**
  (POST action=player_remove&player_name_value=…), POST на /form → 302; POST на /players просто
  рендерит страницу (200) и НИЧЕГО не делает. Деплой: чистая сборка, jar 1.11+ поверх (бэкап
  .bak-preSkipOffline, chown squeezeboxserver, kill → beat поднял pid 46595). Поедет в v1.12.

- **13.10 (17:00) ФИКС ВИДЖЕТА ПЛЕЙЛИСТА TASKER (планшет/телефон) — регрессия dalgN-фикса,
  ДЕПЛОЙ НА БОКС ВЫПОЛНЕН И ПРОВЕРЕН (коммит 02c0e1f)**: симптом — виджет плейлиста пустой
  («PLAYLIST»: «empty») у ИГРАЮЩЕГО плеера, остальные поля (NOWPLAYING и пр.) приходят.
  Причина: forTaskerWidgetsRefreshJson делает p.status() (status 0 50 → кэш playerStatus
  С playlist_loop), затем p.title() ВСЕХ плееров → statusFast() = «status 0 0» ЗАТИРАЕТ
  playerStatus ответом БЕЗ playlist_loop → forTaskerPlaylist(…, false) читает пустой кэш →
  TRACKS: 0 → «empty». Проявилось с момента активации dalgN-фикса (рестарт LMS 13.10 00:33;
  сам dalgN-деплой 09.10 18:30 был без рестарта — старый jar не содержал statusFast в title()).
  ФИКС в Tasker.forTaskerPlaylist: при tracks==0 и playerStatus.result.playlist_tracks>0 →
  дозапрос player.playlistTracksCurrent(0, 50) (обновляет кэш и playlist_loop). e2e на боксе:
  до — «empty» при играющем Summer Jazz; после — 45 треков с «>» на текущем. Деплой: jar
  поверх Bin/…-1.11.jar (бэкап .bak-preTaskerFix), kill клиента → beat поднял pid 449476.
  Задача считается закрытой после подтверждения владельцем виджета на планшете (обновление
  придёт само — профиль refresh every 2 min).
- **09.10 (вечер) ФИКС «dalgN»-спама в лог LMS — ДЕПЛОЙ НА БОКС ВЫПОЛНЕН И ПОДТВЕРЖДЁН (18:30)**:
  каждые 2 мин Tasker-виджеты телефона (профиль «refresh every 2 min», lyrion-tasker-widgets.xml)
  дёргают /cmd get_refresh_json → Tasker.forTaskerWidgetsRefreshJson → p.title() ВСЕХ плееров →
  «playlist name ?» + «playlist album ?» на плеере с ПУСТЫМ плейлистом (JBL white, Гараж) → баг
  LMS 9.1.1 сыплет "_songData ... invalid object or path: dalgN!" (2 пары строк, каденс ровно 120с;
  диагностика 09.10 — команды воспроизведены руками по ИМЕНИ плеера, по MAC не воспроизводится).
  Корень бага LMS + репродьюс — progress.md «БАГ LMS 9.1.1 dalgN» (кандидат на репорт в
  LMS-Community/slimserver). ФИКС в Player.title(): сначала statusFast(); при playlist_tracks==0
  НЕ слать playlist name/artist/album (имя трека — из remoteMeta того же status); trackName(Result)
  — перегрузка без повторного запроса. Для играющих плееров поведение не менялось. Сборка чистая
  (rm -rf target, jar+zip 1.11). **Деплой 09.10 18:30**: scp jar (6915489 б) поверх
  Bin/lyrion-yandex-bridge-1.11.jar (бэкап .bak-preDalgNFix, chown squeezeboxserver, БЕЗ рестарта
  LMS — kill -TERM клиента pid 386199, beat поднял нового pid 387982 через ~15с, инициализация ок,
  6 плееров connected, облако/Яндекс/Spotify true). **Проверка**: e2e get_refresh_json руками —
  счётчик dalgN 46→46; боевые слоты поллера 18:30:55 и 18:32:55 — чистые (последняя пара dalgN
  18:30:01, до рестарта). ВНИМАНИЕ: релиз v1.11 вышел БЕЗ этого фикса — фикс в main поедет в
  v1.12; на боксе jar = 1.11+fix (имя файла то же, автообновление до 1.12 пройдёт штатно).
- **AirPlay2Bridge — ОТДЕЛЬНЫЙ ПРОЕКТ `/home/konstantin/IdeaProjects/airplay2` (GitHub
  knovash/airplay, имя БЕЗ «2»)**: с 09.10 (вечер, решение владельца) в сессиях sa_client
  его НЕ трогаем и НИЧЕГО в нём не делаем. Если владелец просит про AirPlay/HomePod/мост —
  попросить его переключить Cline на тот проект. Банк того проекта: airplay2/cline_docs/
  (локальный, в git не идёт). История: плагин родился тут (lms-plugin/, удалён 0577af7),
  v1.1 опубликован 09.10 (Release+asset, raw-URL/icon/download=200); v1.2 (кривая громкости
  — pyatv маппит % линейно в -30..0 dBFS) и далее — там; клиентские лимиты громкости
  HomePod-плееров на боксе подняты 70→100 (сделано из sa_client-сессии 09.10).
- **LMS-перезапуск на боксе (новое)**: убивается kill -TERM <pid squeezeboxserver>,
  запуск `su -s /bin/bash squeezeboxserver -c 'setsid nohup /usr/bin/perl
  /usr/sbin/squeezeboxserver --prefsdir /var/lib/squeezeboxserver/prefs --logdir
  /opt/lms_logs --cachedir /var/lib/squeezeboxserver/cache --charset utf8 &'`;
  restartserver-JSONRPC не перечитывает правки prefs-файлов с диска (память затирает).
  Prefs плагинов: /var/lib/squeezeboxserver/prefs/plugin/<name>.prefs (YAML-подобный),
  вкл/выкл плагинов: …/plugin/state.prefs. Качественные скачиваемые плагины живут в
  /var/lib/squeezeboxserver/cache/InstalledPlugins/Plugins/.
- **v1.11 ОПУБЛИКОВАН (09.10)**: Release v1.11 + asset (sha1 10869243… совпадает побайтно),
  repo.xml → v1.11 запушен (5eeca28), raw-URL проверен (отдаёт 1.11). Состав: УДЯ-дубли фиксы,
  deterministic ids (+yandexUid в seed), convergeMusicIdsByExternalId, spotify_link,
  artist-fallback, spoty-share.xml; + мультирежим: переживание рестарта облака (WS close 1008 →
  переподключение Яндекс-токеном, /info 401 → ретрай); версия 1.11 в pom/install.xml/ClientProcess.pm.
  + AirPlay2Bridge v1.0. Бокс .131 ещё на старой сборке — обновить (см. Следующие шаги 3).
- **09.10 (вечер) TASKER-ФАЙЛЫ ПЕРЕИМЕНОВАНЫ владельцем** (закоммичено): `lyrion-tasker-tv.xml`
  (бывш. squeeze_tv2.prj.xml), `lyrion-tasker-widgets.xml` (бывш. squeeze_v40.prj.xml, версия
  владельца-экспорта с планшета как эталон), `spoty-share.xml` (бывш. share.xml); старый
  `lyrion-tasker.prj.xml` удалён. README-ссылки обновлены.

## Статус: v1.10 — ОПУБЛИКОВАН (07.10)

- **v1.10 (07.10, поздним утром)**: Release+asset (zip sha 1a723df8), push e20a1d4..ce6e019 в main,
  repo.xml → 1.10. Состав: фикс УДЯ-actions NPE (неизвестный id → DEVICE_UNREACHABLE), guard
  пустого config.silence, история запросов «включи …» (data/search_requests.txt + страница
  /requests + ссылка «Запросы» в вебе + строка Voice requests history на странице плагина),
  умный поиск Spotify (склеенные слова + тай-брейк близости, раньше не был закоммичен),
  «не нашла» вместо «включаю null». Бокс владельца обновлён вручную до 1.10 (jar+ClientProcess.pm
  +install.xml scp, LMS restartserver 11:20, pid 317504) — всё зелёное, история запросов работает
  («включи aphex twin» → Aphex Twin, 11:12).
  **ИНЦИДЕНТ ПОСЛЕ РЕЛИЗА (закрыт 07.10 11:31)**: автообновление v1.10 на боксе упало
  (root-owned файлы от ручных scp → Permission denied), плагин выпарошен, клиент лежал.
  Релиз при этом исправен (asset sha совпадает, структура ок). Лечение: чистый rm -rf +
  распаковка релизного zip от squeezeboxserver + restartserver; теперь плагин стоит
  «по-честному» из релиза v1.10, всё зелёное. Урок — в techContext «грабли».
- **07.10 ДУБЛИ УСТРОЙСТВ В УДЯ — КОРЕНЬ НАЙДЕН И ИСПРАВЛЕН (master+бокс, ждёт v1.11)**:
  `SmartHome.create()` при синхронизации перезаписывал локальный id ВНУТРЕННИМ id Яндекса
  (код противоречил собственному комментарию «external_id сохранять в id»!). Мы отдавали
  внутренний id Яндекса как id провайдера → Яндекс не находил совпадение по external_id →
  реимпортировал устройство как НОВОЕ → дубли в УДЯ при каждом обновлении списка (подтверждено:
  user/info отдаёт 10 муз.устройств = 2 поколения). ФИКСЫ: 1) id больше не перезаписывается
  (дописываем только пустой, из externalId); 2) создание — детерминированный
  `UUID.nameUUIDFromBytes("музыка|<комната>")` вместо randomUUID (Reset/переустановка дают
  тот же id). Проверено на боксе: 0 UPDATE-строк, id devices.json не изменились, e2e action
  по текущему id → DONE+комната. Владельцу: удалить в УДЯ ВСЕ устройства «музыка» (оба
  поколения) и обновить список — создадутся ровно 5 под актуальные id, дальше стабильно.
  **Чистка выполнена владельцем 07.10 ~11:50**: в user/info ровно 5 устройств,
  externalId Яндекса == наши id (полная сходимость), action из приложения работает
  (DEVICE LOCAL 11:55:46), дубли исчезли. **Усиления для v1.11 (07.10 12:01, бокс .131)**:
  1) `SmartHome.convergeMusicIdsByExternalId` — самосходимость к external_id при ОДНОЗНАЧНОМ
  соответствии (одна комната = одно устройство в Яндексе); при дублях — skip+warn (ручная
  чистка); при совпадении — no-op (у владельца проверено: 0 строк). Защищает обновляющихся
  пользователей с историческим дрейфом id от реимпорта/дублей.
  2) seed детерминированного id включает `config.yandexUid` — id уникальны и МЕЖДУ
  пользователями облака (мультирежим: маршрутизация по токену → своему клиенту, но и
  глобальная уникальность провайдера соблюдена).
  **Мультирежим/другие пользователи**: sa_server и CloudClient сегодня НЕ менялись —
  маршрутизация токен→uid→свой клиент не затронута; в v1.10 id-механика не менялась
  (нет регрессии), фиксы id уходят в v1.11.
- **07.10 TASKER-ПРОЕКТЫ ПЕРЕРАБОТАНЫ (tasker/*.prj.xml, ждут импорта владельцем в Tasker)**:
  1) **порт 8010 → выбираемый %PORT (default 8888)** во ВСЕХ трёх (tv2, v40, телефон):
     `Set IP SA` собирает `http://%SERVER2_IP:%PORT`; в tv2/v40 добавлены задача `Set PORT SA`
     (клон с телефона, task241/242) + пункт меню `PORT %PORT` + ветка (goto .*PORT. *).
  2) **единая инициализация глобалов в `Settings default`** (первый старт — guard
     `If %DEF isn't set` в Settings/act0 уже был): в 389-пакет добавлены %PORT=8888 (tv2/v40),
     %FAVCOUNT=30 (все), отдельными действиями %BREAK='\\n' и %SERVERS-дефолт (354, If unset);
     убраны дубли-сеттеры: %break в 3 Minimalistic-задачах (→глобальный %BREAK), %FAVCOUNT в
     Favorites, 354-дефолт из Set IP select from saved.
  3) **tv2 (ТВ без виджетов)**: удалены 11 задач (Action Settings get — все тогглы виджетные,
     Action post my IP, 2× Minimalistic update*, Server wdg/minimalistic, Widget menu, Refresh,
     Settings tv mode, Say, Wats playing? — голосовые); Settings-меню = LMS/SA/PORT/Player/Defaults
     (ветки tv и toggls вырезаны); `Settings select player` → `%WIDGET=%ld_selected` + toast;
     `Refresh volume` переработан = Wait→HTTP→toast «%PLAYER volume %volume» (без Minimalistic);
     `Action playlist jump to index` без ->Refresh; из дефолтов убраны %MY_PORT/%TVMODE.
     Осталось 29 задач.
  4) **v40 (планшет)**: из Settings убран пункт TV + ветка + задача `Settings tv mode`;
     виджеты/профили/ресивер 1821 — не тронуты. 57 задач.
  ГРАБЛИ Tasker-XML: (а) действия в файле идут в ЛЕКСИЧЕСКОМ порядке act-ид (act1,act10,act11,act2!),
  «соседнее действие» искать по содержимому, не по индексу; (б) уникальность act-sr внутри задачи
  обязательна (renum с общего счётчика); (в) новые <Task> вставлять ВНУТРЬ </TaskerData>;
  **(г) ГЛАВНАЯ: <Project><tids> — список id задач — ОБЯЗАТЕЛЬНО синхронизировать при
  добавлении/удалении задач, иначе импорт в Tasker падает «bad data» (07.10 поймали)**;
  (д) значения-переносы в <Str> писать как `&#10;`, не raw-newline;
  **(е) перенос инициализации глобалов в «Settings default при первом старте» ЛОМАЕТ уже
  настроенные устройства (%DEF=set → пакет 389 никогда не выполнится → переменные пустые;
  07.10 сломался Favorites: пустой %FAVCOUNT → LMS favorites items 0 «» → пустой список).
  ПАТТЕРН: у каждого потребителя первым действием guarded-филлер `Variable Set If <var>
  isn't set` (op 13): Favorites/%FAVCOUNT=30, Set IP SA и Set PORT SA/%PORT=8888,
  Minimalistic-задачи и Action Settings get/%BREAK=&#10;. На свежей установке их опережает
  Settings default, на существующей — самозалечиваются.**
  **ИТОГ 07.10 (вечер): ВСЯ переработка tasker-проектов ОТКАЧЕНА на оригиналы** — удаление
  сеттеров глобалов и хирургия веток Settings-меню сломали работу на устройствах (Favorites,
  меню настроек). В файлах оставлен ТОЛЬКО фикс порта: `:8010` → `:8888` (2 строки на файл,
  diff с оригиналом — только они). ПРАВИЛО НА БУДУЩЕЕ: правки Tasker-XML — инкрементально,
  один шаг → импорт на устройство → проверка владельцем → следующий шаг; структурную хирургию
  (ветки меню, сеттеры переменных) не делать вслепую, семантика goto/label в Tasker-экспортах
  не до конца понятна. Оригиналы-бэкапы: /tmp/tasker-backup/.
- **07.10 (вечер) tv2: список плееров — НАПРЯМУЮ ИЗ LMS** (решение владельца): `Settings select
  player` = HTTP POST `%SERVER/jsonrpc.js` `["players","0","99"]` (клон паттерна Favorites:
  %HTTPD → %playerslist → regex → `%titles()` в меню) + guarded-филлер %SERVER + `%WIDGET=%ld_selected`.
  Зависимость от клиента/%SERVER2/%WIDGET/%PLAYLISTLINES ушла. Задача `Action get all from server`
  в tv2 осталась неиспользуемой. **ДИАГНОЗ «400 Bad Request»**: Tasker подставляет буквальные
  `%VAR`-имена пустых глобалов в URL → невалидный percent-escape → HttpServer отбивает 400
  ДО обработчика (в логе клиента следов нет!).
- **ФАКТ (запомнить): проект ТВ (tv2) тестируется НА ПЛАНШЕТЕ; одновременно установлен ТОЛЬКО
  ОДИН проект — v40 ИЛИ tv** (не вместе). Но глобалы Tasker переживают удаление/импорт — при
  переключении проектов старые значения остаются (потенциальный источник «странных» данных).
  tv2 полностью на `%PLAYER` (отказ от %WIDGET, 07.10): выбор плеера и все команды.
- **08.10 УТРО «LMS играет — звука нет» — ДИАГНОЗ И ФИКС (бокс .131)**: избранное содержало
  .pls-ссылки (DI.fm/JazzRadio `api.audioaddict.com/…premium_high/….pls`, SomaFM) — LMS 9.1.1
  для bridge-плееров (UPnP/Raop/Cast) не может собрать командную строку для **pls-контейнера**
  (`Couldn't create command line for pls playback`) → плеер формально play, поток не открыт,
  тишина (титул при этом показывается из pls!). ФИКС: в `prefs/favorites.opml` все 23 .pls-URL
  заменены на прямые потоки (File1 из каждого pls: `prem2.di.fm/<канал>_hi?key`,
  `ice6.somafm.com/*-128-mp3`), порядок/иконки/названия сохранены, бэкап
  `favorites.opml.bak-cline-1008`; LMS перезапущен; проверено: favorite → play → прямой URL,
  ошибок в логе нет. Заодно установлен faad+lame (для транскода на будущее; мосты тянут AAC
  напрямую). НЮАНС: id избранного меняются при каждом старте LMS (Tasker играет по индексам —
  не важно). **Правило: новые радиоканалы добавлять прямой ссылкой на поток, не .pls!**
  **ОТКАТ 08.10 (владелец): замена .pls на прямые ссылки ЗВУК НЕ ВЕРНУЛА — favorites.opml
  восстановлен из бэкапа (все 19 audioaddict .pls на месте), LMS перезапущен. Ошибку
  «Couldn't create command line for pls» лог фиксирует, но она НЕ причина тишины —
  вопрос «играет но звука нет» ОТКРЫТ** (кандидаты дальше: рендереры/мосты Raop/UPnP —
  громкость/соединение на стороне устройств, канал/выход Audio-приёмника). faad+lame
  оставлены установлены (безвредны).
- **08.10 ФИНАЛ «HomePod без звука из LMS»: причина — баг Apple HomePodOS 27** (issue
  philippe44/LMS-Raop #57): OS 27 принимает легаси-RAOP (ANNOUNCE/SETUP/RECORD 200, RTP идёт,
  timing/громкость ок) но не рендерит звук; AirTunes/980.77.2; на 26.6 работает, iPhone работает.
  Фикс 1.8.12 (User-Agent, установлен на боксе вручную из репо — бинарник aarch64 + install.xml,
  бэкап .bak-187) — НЕ помогает (подтверждено и нами, и в треде). Philippe внедрять AirPlay 2
  отказался → штатного фикса нет. РАБОЧИЕ ОБХОДЫ: cayco-squeezelite-airplay2-bridge (squeezelite
  → pyatv/AP2, имена/MAC плееров сохраняются — LMS/Tasker не замечают); рецепт toralt из треда;
  Music Assistant + cliairplay. План: развернуть cayco-мост на боксе для HomePod1/2/3 по решению
  владельца. Диагностика дня: ручной запуск squeeze2raop с -d all=debug -f /tmp/*.log — полный
  след сессии (важно: плагинный лог молчит, syslog хранит только banner).
- **РЕШЕНИЕ ВЛАДЕЛЬЦА (08.10): ЖДАТЬ фикса** по issue philippe44/LMS-Raop #57 — обходы (cayco-мост/
  pyatv/Music Assistant) НЕ разворачиваем. Отслеживание: новые версии >1.8.12 в репо LMS-Raop +
  комментарии в issue. Мост на боксе обновлён до 1.8.12 (оставлен), старый бинарник — .bak-187.
  ПОКА ТИКЕТ ОТКРЫТ: мост держать ЗАПУЩЕННЫМ (Start the Bridge) — иначе HomePod-плееры пропадают
  из LMS и комнаты Гостиная/Спальня/Душ в УДЯ/навыке становятся недоступны (структура важнее
  отсутствия звука). Когда выйдет фикс: обновить мост/бинарник и перезапустить.
- **08.10 НОВОЕ: «Поделиться ссылкой Spotify» на планшете → колонка** (клиент + v40): в клиенте
  новый `/cmd` action **`spotify_link`** (ActionsAsync.spotifyLink: парсит open.spotify.com/
  track|album|playlist|artist|episode|show[/intl-XX]/ID, хвост ?si отбрасывается; или spotify:
  URI; будит плеер, playPath, refresh Tasker/Яндекс; ответ «включаю трек/… на <плеер>»/«не понял
  ссылку»; e2e проверено на боксе). В v40 задача **`Spotify share`** (task243, действия 0-2,
  у каждого условие `%CLIP ~ .*open\.spotify\.com/.*`): %slink=%CLIP → HTTP GET
  `%SERVER2/cmd?action=spotify_link&player=%WIDGET&value=%slink` → тост %http_data.
  **ПРОФИЛЬ создаёт владелец руками в Tasker UI** (коды событий в XML офлайн не верифицируемы):
  Profile+ → Event → UI → **Clipboard Changed** → задача `Spotify share`.
  UX: Spotify ⋮ → Поделиться → Копировать ссылку → играет на текущем %WIDGET.
  **ГРАБЛЯ+ФИКС (08.10, cd3358b): `HandlePathCmd` глобально делал `value.toLowerCase()` —
  Spotify-ID base62 РЕГИСТРОЗАВИСИМЫ → Spotty API 404 → тишина («действие есть, не играет»).
  Убран; e2e: плейлист играет, 404 в LMS-логе исчезли. Урок: проверять e2e не только подстановку
  пути, но и факт ВОСПРОИЗВЕДЕНИЯ (mode=play + отсутствие ошибок Spotty в LMS).** Владелец
  обновил v40 с планшета (свой экспорт с профилем) — версия владельца ВЗЯТА КАК ЭТАЛОН и
  закоммичена (09.10, tasker-файлы переименованы владельцем: squeeze_v40.prj.xml →
  lyrion-tasker-widgets.xml, squeeze_tv2.prj.xml → lyrion-tasker-tv.xml, share.xml →
  spoty-share.xml, старый lyrion-tasker.prj.xml удалён; README-ссылки обновлены).
- **08.10 «Переключи сюда» из Spotify — fallback на артиста (утв. владельцем)**: проблема
  известна владельцу ЕЩЁ со старого проекта — Spotify API отдаёт `context=null` (Spotify Connect,
  очередь, «Любимые треки»), а `spotify:user:…:collection` Spotty не играет → раньше переносился
  ТОЛЬКО ОДИН трек. Теперь цепочка: context (playlist/album/artist) → **artist-радио из популярных**
  (артист играющего трека) → один трек; прыжок на играющий трек по названию работает для всех
  вариантов. **Тема context=null может вернуться — помнить!** Лог-маркер: «Context NULL/collection
  -> artist fallback».
- **08.10 tasker/share.xml — НОВЫЙ МИНИ-ПРОЕКТ «share»** (по запросу владельца, на основе tv2/v40,
  всего 2 задачи): `Select player` (task250 — прямой запрос списка плееров к LMS jsonrpc
  `players 0 99` + меню → `%PLAYER`; филлер %SERVER) и `Spotify share` (task251 — буфер
  open.spotify.com → GET `%SERVER2/cmd?action=spotify_link&player=%PLAYER`; филлер %SERVER2
  дефолт http://192.168.1.131:8888). Профиль Clipboard Changed владелец создаёт руками.
  Единая переменная текущего плеера в проекте — `%PLAYER`.
- **ГЛАВНАЯ ГРАБЛЯ Tasker-XML (07.10, финальная разгадка): id действий — строго 0..N-1 БЕЗ
  пропусков; Tasker обрывает задачу на первом пропущенном id** (нет act0 → задача «пустая»;
  дырка в середине → хвост задачи отбрасывается). Из-за этого были: пустая Settings select
  player, сломанные меню Settings (обрезанные ветки), недостижимые %BREAK/%DEFV сеттеры.
  ЛЮБОЕ удаление/вставку действия сопровождать перенумерацией задачи подряд; контроль:
  sorted(ids)==range(len). Все 3 проекта прогнаны renumber-проходкой (act-скрипт в истории
  коммитов).
  Бэкапы: /tmp/tasker-backup/. Валидация: minidom + инвентарь + колл-граф + grep-контроли — ок.
- **v1.7 ОПУБЛИКОВАНА полностью** (Release 02.10 + repo.xml на main) — старая запись «в процессе»
  была неактуальна.
- **v1.8: master==dev==085db9c**, версия 1.8 в pom/install.xml/ClientProcess.pm, сборка чистая,
  dist-lms/lyrion-yandex-bridge-v1.8.zip (sha 96b7a902369d679bcdb2d2a341fe157067064d71),
  repo.xml → 1.8 (+новое имя/описание плагина). Release v1.8 создан владельцем, asset залит,
  push master:main и dev выполнены (78e79fb..88c0a4c) — v1.8 в релизе.
- **v1.8.1 (antistorm-фикс) ОПУБЛИКОВАН через час после v1.8** (Release + asset,
  sha 312c5207, push 2af8d0d..2be8aaf).
- **v1.9 ОПУБЛИКОВАН (06.10, поздно вечером)**: Release + asset (sha d8070143, push
  778da86..b93d5b8). Инвариант устройств, дедуп, пункт 'no', иконка в списке плагинов,
  оптимизация задержек (страница ~0.5с, async yandexInit/Spotify, без скана сети),
  строка LMS убрана. Бокс владельца обновлён вручную до 1.9 — всё зелёное.
- **sa_server задеплоен на Zeabur (владелец, 03.10)** и опубликован:
  https://github.com/knovash/lyrion-yandex-bridge-server (секреты вычищены, env-only).
  Мультипользовательская маршрутизация по access_token — в проде.
- README обновлён под v1.7 (новые команды навыка, TODO поизбранному убран).

## Что в работе

- **07.10 УТРО «команды не проходят» — РАССЛЕДОВАНО И ИСПРАВЛЕНО (master + бокс .131)**:
  все 5 УДЯ-actions утра (08:58–09:24) шли на СТАРЫЙ id «музыка Гостиная» `3f4cd481…` из кэша
  УДЯ (актуальный `798d99d6…` — id сменился 06.10 20:40 при ресинке после крашей, тогда же
  в логе `UPDATE LOCAL DEVICE ID BY YANDEX`) → ProviderAction NPE «deviceLocal is null» →
  ответ Яндексу НЕ уходил → sa_server через 10с отдавал `client timeout` → УДЯ «не удалось».
  Голос навыка при этом РАБОТАЛ («включи depeche mode» 09:12:59 → заиграло). Фиксы (бокс
  обновлён 09:46, jar sha 08619fbb, старый сохранён как `*.jar.bak-0710`):
  1) ProviderAction: null-check deviceLocal — неизвестный id → WARN + валидный ответ
     ERROR/DEVICE_UNREACHABLE (e2e: 200 за 1.6с вместо таймаута); добавлен потерянный
     `return` на «LMS NULL».
  2) Player.playSilence: guard — не слать `playlist play ""` при пустом config.silence.
  3) На боксе восстановлен `config.silence=loop://natural/rain_outside.mp3` (терялся при
     ресетах 06.10; бэкап `config.json.bak-silence-0710`).
  ЗА НОЧЬ 06→07.10 (после 23:12) клиент стабилен: 0 падений, WS-сессия с облаком непрерывна.
  Владельцу: обновить список устройств в приложении УДЯ (переоткрыть/refresh) и пересоздать
  виджеты/сценарии, где зашит старый id — actions заработают на актуальных id. Кандидат на
  будущее: детерминированные id music-устройств (UUID от имени комнаты), чтобы ресеты/рестарты
  не меняли id и не рассинхронизировали кэш УДЯ.
- **07.10 ИСТОРИЯ ЗАПРОСОВ НАВЫКА (новое, master + бокс .131, e2e ок)**: команды «включи …»
  (Spotify/избранное/файлы) пишут в `data/search_requests.txt` пары строк
  `[dd.MM.yyyy HH:mm:ss] ЗАПРОС: <команда>` и следующей `РЕЗУЛЬТАТ: <найдено|не нашла|ошибка>`
  (`utils/SearchRequests`, хуки в `ActionsAsync`: spotifyPlayCommand — успех/таймаут/ошибка,
  channelPlayByName, filePlayByName). Страница `/requests` (`web/PageRequests`) показывает файл,
  ссылка «Запросы» внизу главной :8888 (target=_blank). Бонус-фикс: Spotify «не найдено»
  (uri/name=null) теперь отвечает «не нашла, скажите точнее» и НЕ зовёт playPath(null)
  (раньше было «включаю null»). НАБЛЮДЕНИЕ из e2e: мусорный запрос «zzzqqqxxx тествый»
  заматчился в «V $ X V PRiNCE» — общий cap score для поиска по-прежнему кандидат на фикс.
- **07.10 СТРАНИЦА ПЛАГИНА: строка «Voice requests history» (перед Help)**: basic.html +
  strings.txt (PLUGIN_LYRION_YANDEX_BRIDGE_REQUESTS/…_DESC/…_OPEN, RU/EN) + Settings.pm
  (`requestsurl` = weburl + /requests). Ссылка открывает /requests клиента в новом окне
  (target=lybreq). На боксе: файлы scp-нуты в InstalledPlugins, LMS перезапущен штатной
  CLI-командой `restartserver` через jsonrpc (юнита systemd у LMS нет), проверено рендером.
  В релизный zip уйдёт при следующем выпуске.
- **~~РАССЛЕДОВАНИЕ ЛОГОВ 06.10 21:16–23:18~~ — ЗАКРЫТО 07.10**: п.2 (NPE) и п.3 (пустой URL
  тишины) исправлены (см. выше), п.1 (бесшумные смерти) за ночь не воспроизвёлся. Детали были:
  пользователь ОДИН —
  Константин Н. (один Bearer в облаке, одна станция application_id B232…=Гостиная, Tasker
  192.168.1.116, 5 голосовых «включи …» + групповое off из УДЯ). Проблемы:
  1) клиент ДВАЖДЫ бесшумно погиб (23:06:48→23:09:02 и 23:10:20→23:12:02) — ни стека, ни
     hs_err, ни OOM в kernel, ни System.exit в коде; LMS beat(30с, alive=kill 0) поднимал
     сам; ранее 20:38/20:40 после 401-шторма Яндекса 20:27–20:33. Кандидат-фикс: добавить
     -XX:+HeapDumpOnOutOfMemoryError/OnOutOfMemoryError в ClientProcess.pm + shutdown-hook лог.
  2) NPE в v1.9 при ГРУППОВОМ выключении из УДЯ: ProviderAction «deviceLocal is null»
     (яндекс-id нет в локальном map) — действие не отрабатывает. Нужен фикс (null-check/ignore).
  3) LMS «Scanner: No path or URL was requested!» после каждой «включи …» (клиент кладёт
     трек с пустым URL). 4) Яндекс callback/state: 429×4, 504×6, 500×3 за окно.
  Логи: клиент data/log.txt и client-stdout.log на боксе (мультидневные, хронологичный хвост;
  stdout — полный append). sa_server на Zeabur отсюда недоступен (Runtime logs только у владельца).
  → Чек-лист проверок при следующих тестах: **cline_docs/testChecks.md**.
- **Умный поиск Spotify (06.10, 88cefd9, e2e: виктория бекхэм -> Victoria Beckham!)**:
  searchBest(): транслит+нормализация, запрос + слова в обратном порядке, выбор ЛУЧШЕГО
  результата по скорингу имени (точное 100 / contains>=60% длины 90 / все слова fuzzy 80-85 /
  половина 60). ГРАБЛИ: contains-90 без проверки длины давал артисту Viktoria 90 за одно
  слово из двух. Действует для artist/track/album/playlist. 1с-таймаут ответа навыка может
  ответить Включаю Spotify — музыка включается фоном, название скажет голосом.
- **ОПТИМИЗАЦИЯ ЗАДЕРЖЕК (06.10, 348156e, измерено: страница 0.53с вместо 8-15с)**:
  yandexInit асинхронно (CompletableFuture: старт клиента + после авторизации) — :8888 готов
  сразу; Spotify /me фон; searchForLmsIp упрощён до проверки 127.0.0.1 (скан сети удалён —
  клиент ТОЛЬКО как плагин на одной машине с LMS, решение владельца); плагин после
  Restart/Reset не ждёт статус/refresh (unless-блок); _clientStatus timeout 3с.
- **ИНВАРИАНТ «устройство музыка ⇔ комната с плеером» (06.10, e60aacf, проверено)**:
  снятие комнаты (—) удаляет устройство комнаты, если плееров в ней не осталось;
  yandexInit делает реконсиляцию (removeMusicDevicesWithoutPlayers) — зачистила 2 осиротевших
  (Душ/Спальня при живых только Веранда+Гостиная). Яндекс при привязке теперь видит только
  устройства комнат с плеерами.
- **Player rooms: пункт «—» = снять комнату (06.10, 2c9a403, e2e проверено)**: селект
  всегда с пустым пунктом 'no' (ASCII! литералы шаблонов — только латиница, тире «—»

  playerRoomSet при пустой комнате делает player.room=null. ГРАБЛИ: Parser.splitByEqual
  без лимита выбрасывал пустой хвост → bodyToMap валился на ЛЮБОМ пустом параметре —
  фикс split(...,2) (заодно корректны «=» внутри значений). e2e: Гостиная→''→Гостиная ок.
- **Дубли Music devices почищены + иконка со страницы настроек убрана (06.10, e456b08)**:
  КОРЕНЬ дублей: create() дедуплицировал только по device.id, а локально созданное
  устройство имело UUID-id ≠ яндексовский → каждый цикл синхронизации добавлял копию.
  Фикс: поиск и по id, И по комнате + перепривязка id к яндексовскому (исходное намерение
  кода); dedupeMusicDevicesByRoom(yandexIds) разово зачистил 12→4. Иконка на странице
  настроек убрана (в СПИСКЕ плагинов осталась). ГРАБЛИ: LMS кэширует TT-шаблоны — после
  деплоя basic.html обязателен рестарт LMS, не только клиента.
- **Иконка плагина — В СПИСКЕ плагинов LMS и на странице настроек (06.10, c6e0b0c, проверено)**:
  html/images/icon.png 128x128 (из img/udy.webp) + <icon>plugins/LyrionYandexBridge/html/
  images/icon.png</icon> в install.xml (формат MaterialSkin — единственный рабочий способ;
  просто файл в каталоге НЕ подхватывается). Рендер списка: /plugins/.../icon_50x50.png
  (LMS сам ресайзит). repo.xml — icon=URL (raw main) для ещё не установивших. Страница
  настроек — та же картинка справа сверху блока Client status. У пользователей — со след. релизом.
- **v1.8 post-release: шторм запросов ломал страницу плагина (06.10, 7b7c18a, на боксе)**:
  live-чек в StatusJson + refresh на каждый saveSettings (вкладка настроек LMS шлёт форму
  повторно) грузили однопоточный HTTP LMS → флаг плясал, status.json >3с → блок Client status
  пропадал. Фикс: live-чек убран (флаг самолечится шедулером), refresh анти-шторм ≥10с,
  _clientStatus timeout 6с. Исправлено и выпущено в v1.8.1 (в тот же день).
- **Player rooms: бейдж присутствия устройства в Яндексе (06.10, a1a53f2, проверено)**:
  рядом с селектом — зелёный 'in Yandex' / красный 'not connected - update devices in
  Yandex Smart Home' (если комната назначена,
  но её нет в musicYandex); без комнаты — ничего. Обновляется при открытии страницы/Apply.
- **LMS disconnected 192.168.1.111 — ГРАБЛИ+фикс (06.10, 4d7c988)**: при старте клиента во
  время рестарта LMS автопоиск находил ЧУЖОЙ LMS в сети (.111) и перезаписывал конфиг.
  Фикс: Config.lmsIpForced (static, ставится --lms.ip из applyArgs) → searchForLmsIp не
  сканирует/не подменяет, НО проверку isLmsServer делает обязательно (18c4358): она
  выставляет lmsServerOnline — без неё updatePlayers NPE (Boolean null) и одноразовый
  60s-ретрай не спасал (клиент навсегда offline после старта при неготовом LMS).
  LOG теперь: FORCED BY ARGS (127.0.0.1) - OK / NOT READY YET.
  + b0389cc: флаг lmsServerOnline «протухал» от разового таймаута HEAD-проверки → updatePlayers
  вечно выходил по LMS OFF LINE (плагин показывал disconnect при живом LMS). Теперь при
  !=true updatePlayers сам перепроверяет isLmsServer (шедулер дёргает периодически →
  самолечение); Boolean.TRUE.equals заодно закрыл NPE на null.
  + 0905441 (финал): КОРЕНЬ — isLmsServer имел read-timeout 1с; под нагрузкой (rescan,
  Apply-рефреш) LMS не отвечал за 1с → флаг ложно false. Теперь 3с + StatusJson при
  false/null делает живую проверку (лечит и флаг, и отображение заодно).

 На боксе вернул
  lmsIp=127.0.0.1 (при ОСТАНОВЛЕННОМ клиенте). Также всплыл известный NPE lmsServerOnline
  при раннем старте — лечится штатным 60s-ретраем (подтверждено: players подхватились).
- **Music devices in Yandex не обновлялся по Apply — ГРАБЛИ+фикс (06.10, 87c52fd)**:
  yandexInfoDevices кэшировался с момента старта; Apply теперь шлёт клиенту POST /form
  action=statusbar_refresh ПЕРЕД чтением /status.json → блок Client status свежий на той же
  отрисовке (Apply может занять до ~8с — ждёт user/info). ГЛУБЖЕ: SmartHome не умел ЧИТАТЬ
  devices.json — устройства жили в памяти и терялись при рестарте с недоступным Яндексом;
  теперь smartHome.read() на старте + yandexInit НЕ затирает локальные при сбое user/info.
  e2e: после фикса musicLocal=musicYandex=[Душ,Гостиная,Улица] и в status.json, и на странице.
- **Комнаты Яндекса после авторизации — ГРАБЛИ+фикс (06.10, f679b27)**: user/info дёргался ТОЛЬКО
  при старте процесса → после веб-авторизации комнаты оставались пустыми до рестарта. Плюс в 11:17
  Яндекс дал разовую 500 → NPE в devicesGetFromYandexInfo (не было null-check). Фикс: Main.yandexInit()
  (выделен из main) вызывается из LocalAuthYandex.applyToken сразу после получения токена; при ошибке
  Яндекса комнаты НЕ затираются (KEEP CURRENT ROOMS). Кнопка «обновить» на Home тоже подтягивает.
  ГРАБЛИ ДЕПЛОЯ: рестарт LMS НЕ убивает detached java-клиент (systemd) — после scp jar проверять
  смену pid и при необходимости kill <pid> + рестарт. Проверено: 14 комнат загрузились.
- **Плагин: секция Help внизу страницы настроек (06.10, деплой+проверено)** — ссылка на
  README blob/main/README.md, текст 'README.md' (strings HELP/HELP_DESC RU/EN).
- **strings плагина (06.10, деплой+проверено)**: имя 'Lyrion Yandex Smart Home Bridge'
  (было 'Lyrion Yandex Bridge (Yandex Smart Home)'), описание EN 'Integrate LMS players into
  Yandex Smart Home' / RU 'Интеграция плееров в умный дом'.
- **Плагин: секция Player rooms — выбор комнаты для каждого плеера (06.10, деплой+проверено)**:
  селекты lybroom_<player> (текущая комната selected; пустая опция = не назначена, POST не шлётся).
  При Save страницы плагин отправляет ТОЛЬКО изменившиеся комнаты клиенту: POST /form
  action=player_room_set (новый лёгкий экшен клиента: ActionsSync.selectNewPlayerInRoom + write,
  БЕЗ delay/volume_max/schedule — их меняет только /players клиента).
  ГРАБЛИ (исправлено d9f272e, 06.10): (1) перл — \$1 из блока grep не живёт снаружи → игрок уходил
  пустым; матчить надо в теле цикла. (2) JSON::XS даёт Unicode-строки, LWP->post(\%form) молча
  теряет wide-char значения → Encode::encode('UTF-8') обязателен. (3) 302 от клиента = ok.
  e2e: HomePod3→Кухня→Спальня через POST страницы плагина, оба (ok), status.json подтвердил.
- **Плагин: bind по умолчанию All interfaces + кнопка Reset (06.10, деплой на .131)**:
  Plugin.pm prefs->init bind='0.0.0.0' (для новых установок; сохранённое значение не трогается).
  Reset = ПОЛНЫЙ вайп (решение владельца 06.10): все *.json/*.properties из data/ уходят в
  *.bak-reset-<ts> (кроме логов, client.pid, старых бэкапов) — токены, комнаты плееров, привязки
  ГРАБЛИ (исправлено f71c2fd, 06.10): состояние лежит в ДВУХ местах — config.json в корне
  dataDir и *.json/*.properties в dataDir/data/; первый вариант вайпа обходил только корень
  → комнаты выживали Reset. Теперь glob по обоим уровням (dry-run проверен на боксе: 7 файлов).
  навыка, devices, tasker-настройки. Кнопка с confirm; на боксе НЕ нажимали.
  Cloud при отключении показывает 'not authorized' + кнопка 'Login to Yandex' (единообразно со
  Spotify 'not authorized' + 'Login to Spotify').
- **Страница плагина LMS, блок Client status (06.10)**: СТРОКА LMS УДАЛЕНА (65d8f5d) — LMS
  всегда localhost вместе с клиентом, статус только путал переходными 'disconnected'.
  Остальное:
  Cloud — только connected/not authorized (URL и дубль Connected убраны, кнопка Login
  осталась при отключении); LMS — состояние ПЕРЕД адресом; строка Yandex rooms убрана;
  Music devices — двумя отдельными строками 'Music devices in plugin'/'Music devices in Yandex'; Spotify — connected + имя пользователя из
  api /v1/me (StatusJson: spotify.user, кэш 10 мин, fallback id); при not authorized — кнопка
  'Login to Spotify' → /auth_spotify клиента (strings: LOGINSPOTIFY RU/EN). /status.json поле
  minutesLeft оставлено. Проверка рендера: /settings/plugins/LyrionYandexBridge/settings/basic.html.
- **Шум при пробуждении плееров — ВОССТАНОВЛЕНО 05.10**: при миграции squeeze-alice(systemd,
  /opt/squeeze-alice-1.0) → плагин потерялся config.silence (был пустой → PLAY SILENCE играл '').
  Вернул `silence=loop://natural/rain_outside.mp3` (встроенный звук LMS «Rain Outside», delay=3).
  ГРАБЛИ: клиент ПЕРЕЗАПИСЫВАЕТ config.json при остановке — править ТОЛЬКО при остановленном
  сервисе (stop → правка → start). Проверено: URL играет после wipecache. Бэкак конфига на боксе:
  config.json.bak-20261005. TODO-кандидат: поля «silence» нет в веб-настройках плагина.
- **Tasker-проект перенесён в репо (05.10, коммит с tasker/ + README)**: `tasker/lyrion-tasker.prj.xml`
  + пресеты `tasker/MinimalisticTextPreferences/*.mtpref` (побайтово из squeeze-alice). ГРАБЛИ с отступом
  в виджетах (нашёл владелец): глобальная %break задавалась в задаче 'Variable Set %break' со значением-
  многострочным литералом XML → в значение попадали табы отступа файла → каждая строка виджета с отступом.
  ФИКС: во всех 3 местах значение = `&#10;` (чистый перенос строки). На телефоне: ре-импорт проекта или
  руками поправить %break (только перенос строки). README: TODO про перенос виджетов убраны (3 места).
- **05.10 «найди файл» включал Spotify — РЕШЕНО НАСТРОЙКОЙ LMS, код НЕ меняли (решение владельца)**:
  причина — LMS Online Music Library Integration (Spotty/Я.Музыка) импортирует стриминг-каталог
  в общую БД (было: 574 трека = 72 локальных + 502 spotify-призрака). Дампы artists/albums/titles
  0 99999 отдают и призраков, db:contributor.id/album.id тянут спотифай-хвост (пример: артист id=44
  Electrypnose = 7 spt + 1 локальный файл). Владелец отключил интеграцию в настройках LMS
  («Online Music Library Integration»: Spotty/Я.Музыка — Do not integrate). Настройка стопит
  импорт НОВОГО, но СТАРЫЕ записи обычный `rescan` НЕ чистит (проверено: 502 остались) —
  вычистил `wipecache` = Clear cache and rescan (CLI, 05.10). ИТОГ: БД чистая — 68 треков
  (все file:), 19 альбомов, 48 артистов, spotify-призраков 0; albums search:Klungsum → 0;
  Electrypnose теперь id=304 (1 локальный файл Perce Oreille). На будущее: чистка призраков —
  только wipecache, НЕ обычный rescan.
- **Матчер «найди файл»: для запроса >5 симв. НЕТ абсолютного порога score** — берётся лучший из плохих
  (e2e 05.10: «клунгсум» → альбом wap.kengu.ru, score 4 — хотя «в файлах не нашла» ожидалось). Кандидат
  на будущий фикс: общий cap score (~2) для всех запросов, не только коротких.
- **dev: «найди файл <название>» — ГОТОВО, e2e на живом LMS (01.10)**: приоритет альбом → артист
  (все файлы артиста, db:contributor.id) → файл/трек (db:track.id). Берём ВСЮ медиатеку
  (артисты+альбомы+треки, 3 запроса) и матчим нечётко на клиенте — подстрочный поиск LMS
  не понимает транслит («смэк»~Smack). Кириллические имена файлов — тоже работают
  (нормализация сводит кириллицу и транслит к одному виду). Проверено: «костяника»→файл,
  «меззанин»→альбом, «дипеш мод»→всё от артиста, «смэк май бич ап»→файл, мусор→«не нашла».
- **«найди <название>» УДАЛЕНА 05.10** (dev, commit 0faa8e6, решение владельца; e2e ок: «найди костяника»
  → «Я не поняла команду»). Осталась единственная команда поиска — с 05.10 фраза «включи файл <название>»
  (переименована из «найди файл»; работает также «включить файл» и мн.ч. «включи файлы»; старая фраза
  больше НЕ распознаётся)
  (дамп artists/albums/titles 0 99999 + нечёткий матч, альбом→артист→файл). Удалено: libraryPlayByName,
  searchLibraryCandidates, searchWords, Player.librarySearch*, RequestParameters.search*, 2-арг findBest.
  Новый jar задеплоен себе на .131 (v1.7, имя то же), кандидатов в пуле теперь 135 (после чистки БД).
- **dev: «включи избранное <название>»** — готово, e2e ранее.
- **ГРАБЛИ (исправлено в dev)**: `JsonUtils.jsonToPojo` делал `json.replace("\\","")` ДО парсинга —
  валидный JSON с эскейпами (название трека `7\" Version`) ломался и ВЕСЬ список треков
  терялся (234 кандидата вместо 808). Теперь: сначала честный парс, fallback с чисткой только при ошибке.
- **Матчинг**: wordThreshold для 2-симв. слов = 1 («ап»~up); редукция слов запроса — только
  score<=1 и длина >=5; короткий запрос (<=5 симв.) — допуск score<=1 (иначе «зюзя»~SZA).
- **РЕШЕНИЕ: все три фичи живут только в dev, в релиз не идут**, пока владелец не решит иначе.
  При выпуске: merge dev→master + чек-лист релиза + убрать TODO из README.
- **sa_server: мультипользовательская маршрутизация (ЗАДЕПЛОЕНА владельцем 03.10, в проде)**:
  `YandexUserResolver` (access_token → login.yandex.ru/info → числовой uid, кэш 6ч) +
  `YandexController`: приоритет `?uid=` → токен запроса (заголовок Authorization или
  session.user.access_token) → свой клиент; fallback anyUid только при одном клиенте.
  Сборка: `JAVA_HOME=~/.jdks/corretto-18.0.2 mvn package` → target/cloud-server-1.0.jar
  (app.jar — старая ручная копия, игнорировать). Деплой на Zeabur — вручную владельцем.
  **09.10 ФИКС РЕСТАРТОВ (b59ec49, ЗАДЕПЛОЕН ВЛАДЕЛЬЦЕМ на Zeabur 09.10, подтверждён снаружи:
  WS-проба с мусорным токеном закрывается через ~460мс = fallback успевает сходить в
  login.yandex.ru; старая сборка закрыла бы мгновенно)**: TokenRegistry in-memory — рестарт
  сервера терял все instanceToken → клиенты навсегда 1008 до ручной переавторизации. Теперь
  WS (/ws) и /info принимают также Яндекс access_token (fallback через YandexUserResolver,
  uid тот же); клиент v1.11 после close 1008 сам переподключается Яндекс-токеном, /info 401 →
  ретрай. Smoke-тест: старт 3.4с, GET / 200, /info без токена 401.
- Рабочий инстанс владельца и тестовый стенд: LMS 192.168.1.131 (root/ssh). Пароль в банк
  НЕ пишем (секреты запрещены) — если потерян, СПРОСИТЬ У ВЛАДЕЛЬЦА. Плагин в
  cache/InstalledPlugins, НЕТ unzip — jar обновлять scp-ом прямо в Bin/ + рестарт LMS
  (поднятие ~60-90с, проверка http://localhost:8888/ с бокса). E2E: POST /alice/ с
  application_id из rooms_and_alice_ids.json. Логи клиента на боксе: /var/lib/squeezeboxserver/
  cache/LyrionYandexBridge/data/log.txt (+ client-stdout.log). CLI LMS открыт через HTTP
  http://192.168.1.131:9000/jsonrpc.js (без авторизации), лог сервера — http://…:9000/log.txt.

## Следующие шаги (мультирежим — финал)
1. ~~ВЛАДЕЛЕЦ: задеплоить sa_server b59ec49 на Zeabur~~ — СДЕЛАНО 09.10, подтверждено WS-пробой.
2. ~~ВЛАДЕЛЕЦ: GitHub Release v1.11 + asset~~ — СДЕЛАНО 09.10: asset sha совпадает, repo.xml
   запушен (5eeca28), raw-URL отдаёт 1.11.
3. Обновить бокс .131 до релизной v1.11 (scp jar+ClientProcess.pm+install.xml, chown!, rm старый
   jar, рестарт LMS по процедуре банка) и проверить, что WS поднялся (лог клиента), УДЯ/навык.
   **ПЕРЕД вторым пользователем: проверить в Runtime logs Zeabur свой `WS CONNECTED: uid=` —
   если там `user-1` (захардкоженный тестовый токен TokenRegistry из старой сборки!), то запросы
   владельца ходят только по anyUid-fallback и ОТВАЛЯТСЯ при подключении второго клиента →
   нужна разовая переавторизация («Подключиться через Яндекс») или обновление бокса до v1.11.**
4. Второй пользователь: плагин из репо (README-инструкция), «Подключиться через Яндекс»,
   провайдер УДЯ; в Runtime logs Zeabur ждать два `WS CONNECTED: uid=…` и
   `ROUTE: by access_token -> uid=…`.
5. Разобрать открытые TODO (список в progress.md).

## Окружение
- Рабочая машина: linux, JDK 14 (target 11), Maven; LMS в локальной сети.
- Облако: sa_server на Zeabur, сервис `service-6a98566721fc3e07432ef076`, логи — Runtime logs.
- Ветки: работаем в `dev` (эксперименты, установка себе вручную zip-ом), релизы — только
  из `master` → `main` по чек-листу.
