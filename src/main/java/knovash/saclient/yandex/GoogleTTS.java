package knovash.saclient.yandex;

import lombok.extern.log4j.Log4j2;
import knovash.saclient.Main;
import knovash.saclient.lms.Player;
import knovash.saclient.http.HttpClientWrapper;
import knovash.saclient.http.HttpResponseResult;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import static knovash.saclient.web.SettingsVoice.KeyString.*;
import static knovash.saclient.web.SettingsVoice.KeyToggle.*;
import static knovash.saclient.web.SettingsVoice.KeyValue.*;


@Log4j2
public class GoogleTTS {

    private static final HttpClientWrapper httpClient = new HttpClientWrapper();

    public static double duration;

    public static String textToVoiceFile(String text) {
        log.info("Google TTS TEXT: " + text);
        String outputFile = "/home/music/speech_google.mp3";
        try {
            byte[] audioData = synthesize(text);
            saveToFile(audioData, outputFile);
            new File(outputFile).setReadable(true, false);
        } catch (Exception e) {
            log.error("❌ Ошибка при синтезе Google TTS или сохранении: {}", e.getMessage(), e);
            return null;
        }

        // Длительность по тексту (ffmpeg/ffprobe удалены): ~14 симв/сек, минимум 2 сек
        duration = YandexTTS.estimateDuration(text);
        log.info("********* DURATION " + duration);

        // 05.11 фикс: порт 8010 (legacy squeeze-alice) никто не слушал — см. YandexTTS
        String httpUrl = "http://" + Main.myIp + ":" + Main.config.localPort + "/music/speech_google.mp3";
        log.info("VOICE:" + httpUrl);
        return httpUrl;
    }

    public static byte[] synthesize(String text) throws IOException {
        log.info("VALUE_GOOGLE_TTS " + VOICE_VALUE_VOLUME_AMP_GOOGLE_TTS.value);
        String jsonPayload = String.format(
                "{" +
                        "\"input\":{\"text\":\"%s\"}," +
                        "\"voice\":{\"languageCode\":\"ru-RU\",\"name\":\"ru-RU-Standard-A\",\"ssmlGender\":\"FEMALE\"}," +
                        //"\"audioConfig\":{\"audioEncoding\":\"MP3\",\"volumeGainDb\":5.0}" +
                        "\"audioConfig\":{\"audioEncoding\":\"MP3\",\"volumeGainDb\":" +
                        VOICE_VALUE_VOLUME_AMP_GOOGLE_TTS.value
                        + "}" +
                        "}",
                escapeJson(text)
        );

        String apiKey = VOICE_STRING_GOOGLE_API_KEY.value;
        String urlString = "https://texttospeech.googleapis.com/v1/text:synthesize?key=" + apiKey;

        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json; charset=utf-8");

        byte[] body = jsonPayload.getBytes(StandardCharsets.UTF_8);
        HttpResponseResult result = httpClient.doPostBytes(urlString, body, headers);

        if (!result.isSuccess() || result.getBodyBytes() == null) {
            String errorMsg = "Google TTS request failed with code " + result.getStatusCode() +
                    ", body: " + result.getBody();
            log.error(errorMsg);
            throw new IOException(errorMsg);
        }

        String responseBody = new String(result.getBodyBytes(), StandardCharsets.UTF_8);
        String audioContent = extractAudioContent(responseBody);
        if (audioContent == null) {
            throw new IOException("Не удалось найти audioContent в ответе: " + responseBody);
        }

        return Base64.getDecoder().decode(audioContent);
    }

    /**
     * Извлекает значение поля "audioContent" из JSON-ответа.
     */
    private static String extractAudioContent(String json) {
        int keyIndex = json.indexOf("\"audioContent\"");
        if (keyIndex == -1) return null;
        int colonIndex = json.indexOf(":", keyIndex);
        if (colonIndex == -1) return null;
        int startQuote = json.indexOf("\"", colonIndex);
        if (startQuote == -1) return null;
        int endQuote = json.indexOf("\"", startQuote + 1);
        if (endQuote == -1) return null;
        return json.substring(startQuote + 1, endQuote);
    }

    /**
     * Экранирует кавычки и обратные слеши в тексте для JSON.
     */
    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public static void saveToFile(byte[] data, String fileName) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(fileName)) {
            fos.write(data);
        }
    }

    public static void waitForPlaybackCompletion(Player player, int timeoutMaxSeconds) {
        log.info("Ожидание завершения воспроизведения...");
        int attempts = timeoutMaxSeconds / 2;
        for (int i = 0; i < attempts; i++) {
            String mode = player.mode();
            if (mode == null) {
                log.warn("Не удалось получить статус плеера, прерываем ожидание");
                break;
            }
            if (!"play".equals(mode)) {
                log.info("Воспроизведение завершено");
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

    // Методы changeVolume и getDuration полностью скопированы из YandexTTS
}
