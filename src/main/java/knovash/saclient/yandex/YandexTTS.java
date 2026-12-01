package knovash.saclient.yandex;

import lombok.extern.log4j.Log4j2;
import knovash.saclient.Main;
import knovash.saclient.lms.Player;
import knovash.saclient.http.HttpClientWrapper;
import knovash.saclient.http.HttpResponseResult;

import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

import static knovash.saclient.Main.*;
import static knovash.saclient.web.SettingsVoice.KeyToggle.*;
import static knovash.saclient.web.SettingsVoice.KeyValue.*;
import static knovash.saclient.web.SettingsVoice.KeyString.*;

@Log4j2
public class YandexTTS {

    private static final HttpClientWrapper httpClient = new HttpClientWrapper();

    public static double duration;

    public static String textToVoiceFile(String text) {
        log.info("TEXT: " + text);
        String outputFile = "/home/music/speech.mp3";
        try {
            byte[] audioData = synthesize(text);
            saveToFile(audioData, outputFile);
            new File(outputFile).setReadable(true, false);
        } catch (Exception e) {
            log.error("❌ Ошибка при синтезе или сохранении: {}", e.getMessage(), e);
            return null;
        }

        // Длительность оцениваем по тексту (ffmpeg/ffprobe удалены из зависимостей):
        // русская речь ~14 символов/сек, минимум 2 сек
        duration = estimateDuration(text);
        log.info("********* DURATION " + duration);

        // 05.11 фикс: порт 8010 (legacy squeeze-alice) никто не слушал после перехода
        // на плагин — LMS не мог скачать файл, уведомления молчали. Отдаём с себя (:localPort).
        String httpUrl = "http://" + Main.myIp + ":" + config.localPort + "/music/speech.mp3";
        log.info("VOICE:" + httpUrl);
        return httpUrl;
    }

    /* Оценка длительности речи по тексту (ffmpeg/ffprobe удалены): русская речь
     * ~14 символов/сек, минимум 2 сек — используется только для ожидания завершения
     * уведомления перед возвратом музыки, точность не критична. */
    public static double estimateDuration(String text) {
        if (text == null || text.isEmpty()) return 2;
        return Math.max(2, text.length() / 14.0);
    }

    public static byte[] synthesize(String text) throws IOException {
        String urlString = "https://tts.api.cloud.yandex.net/speech/v1/tts:synthesize";
        String params = "text=" + URLEncoder.encode(text, "UTF-8")
                + "&lang=ru-RU"
                + "&voice=oksana"
                + "&emotion=neutral"
                + "&format=mp3"
                + "&sampleRateHertz=48000";

        // 05.11: ключ больше НЕ приходит с облака. Источники (по приоритету):
        // 1) свой ключ пользователя из настроек («Настройки голоса»);
        // 2) legacy-значение из config.json (ранее раздавалось облаком — остаётся
        //    работать у тех, кто его уже получил, пока не заменят своим).
        String apiKey = VOICE_STRING_YANDEX_API_KEY.value;
        if (apiKey == null || apiKey.isEmpty() || "---".equals(apiKey)) {
            apiKey = config.yandexSstTttsApiKey;
        }
        if (apiKey == null || apiKey.isEmpty() || "---".equals(apiKey)) {
            throw new IOException("Yandex TTS API key не задан: Настройки голоса -> Yandex TTS API key "
                    + "(или включите локальный TTS Piper)");
        }

        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Api-Key " + apiKey);
        headers.put("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");

        byte[] body = params.getBytes(StandardCharsets.UTF_8);
        HttpResponseResult result = httpClient.doPostBytes(urlString, body, headers);

        if (result.isSuccess() && result.getBodyBytes() != null) {
            return result.getBodyBytes();
        } else {
            String errorMsg = "TTS request failed with code " + result.getStatusCode() + ", body: " + result.getBody();
            log.error(errorMsg);
            throw new IOException(errorMsg);
        }
    }

    public static void saveToFile(byte[] data, String fileName) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(fileName)) {
            fos.write(data);
        }
    }

    public static void waitForPlaybackCompletion(Player player, int timeoutMaxSeconds) {
        log.info(start);
        int attempts = timeoutMaxSeconds / 2;
        for (int i = 0; i < attempts; i++) {
            String mode = player.mode();
            if (mode == null) {
                log.warn("Не удалось получить статус плеера, прерываем ожидание");
                break;
            }
            if (!"play".equals(mode)) {
                log.info(finish);
                return;
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        log.warn("Таймаут ожидания завершения уведомления ({} сек)", timeoutMaxSeconds);
    }
}
