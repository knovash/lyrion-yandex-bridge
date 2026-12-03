package knovash.saclient.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.log4j.Log4j2;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * v1.16: вход в Яндекс БЕЗ ручного копирования кук — «код с телефона»
 * (passport push/number-challenge, «Yandex ID — Confirmation code»).
 *
 * Конвейер (снят реверсом с живого passport.yandex.ru/pwl-yandex 03.12,
 * шаги 1-6 проверены вживую curl'ом до check-push-code):
 *  1) GET  /auth                                → куки сессии + CSRF__ из html
 *  2) POST /pwl-yandex/api/passport/track/create         → track_id
 *  3) POST /pwl-yandex/api/passport/auth/multistep_start {track_id, login} → НОВЫЙ track_id
 *  4) POST /pwl-yandex/api/passport/js_fingerprint {track_id, js_fingerprint}
 *  5) POST /pwl-yandex/api/passport/auth/challenge_send_push {track_id}
 *     → телефон (приложение Яндекс/Yandex ID) показывает Confirmation code
 *  6) POST /pwl-yandex/api/passport/auth/check-push-code {track_id, code}   → {} = код верный
 *  7) POST /pwl-yandex/api/passport/auth/multi-step-commit-push-code {track_id, code}
 *     → авторизация; куки сессии прилетают в Set-Cookie (и в CookieManager).
 *
 * Состояние флоу — один статический экземпляр (клиент однопользовательский).
 */
@Log4j2
public class YandexQrLogin {

    private static final String PASSPORT = "https://passport.yandex.ru";
    private static final String API = PASSPORT + "/pwl-yandex/api/passport";
    private static final String UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    /** Ключи кук аккаунта (тот же набор, что в PageYaCookies.NEEDED). */
    private static final String[] NEEDED = {
            "Session_id", "sessionid2", "yandex_login", "yandexuid",
            "i", "yp", "sessar", "L", "yuidss", "ymex"};

    /** Живой флоу (null = не начат). */
    public static volatile YandexQrLogin flow;

    public final CookieManager cookies = new CookieManager();
    private final HttpClient http = HttpClient.newBuilder()
            .cookieHandler(cookies)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final ObjectMapper mapper = new ObjectMapper();

    public volatile String login = "";
    public volatile String trackId = "";
    public volatile String csrf = "";
    public volatile long startedAt = 0;
    /** Сообщение для страницы (результат последнего шага). */
    public volatile String lastStatus = "не запускался";
    public volatile boolean cookiesSaved = false;

    // ------------------------------------------------------------------ start

    /** Шаги 1-5: fresh-сессия паспорта + трек + пуш кода на телефон. */
    public static synchronized void start(String login) {
        YandexQrLogin f = new YandexQrLogin();
        try {
            f.login = login == null ? "" : login.trim();
            if (f.login.isEmpty()) {
                f.lastStatus = "укажите логин Яндекса";
                flow = f;
                return;
            }
            // 1) страница логина: куки + CSRF__
            HttpRequest req = HttpRequest.newBuilder(URI.create(PASSPORT + "/auth"))
                    .header("User-Agent", UA)
                    .GET().build();
            HttpResponse<String> page = f.http.send(req, HttpResponse.BodyHandlers.ofString());
            f.csrf = extract(page.body(), "CSRF__ = \"", "\"");
            if (f.csrf.isEmpty()) {
                f.lastStatus = "passport не отдал CSRF (капча?) — попробуйте позже";
                flow = f;
                return;
            }
            // 2) трек
            JsonNode t = f.post(API + "/track/create",
                    "display_language", "ru", "language", "ru", "country", "ru",
                    "retpath", PASSPORT);
            f.trackId = t.path("id").asText("");
            // 3) начало входа с логином (трек подменяется новым id)
            JsonNode ms = f.post(API + "/auth/multistep_start",
                    "track_id", f.trackId, "login", enc(f.login));
            f.trackId = ms.path("track_id").asText(f.trackId);
            // 4) анти-бот фингерпринт (произвольный хэш)
            f.post(API + "/js_fingerprint",
                    "track_id", f.trackId,
                    "js_fingerprint", "8f14e45fceea167a5a36dedd4bea2543");
            // 5) пуш на телефон
            JsonNode push = f.post(API + "/auth/challenge_send_push",
                    "track_id", f.trackId);
            f.startedAt = System.currentTimeMillis();
            f.lastStatus = "запрос отправлен: на телефоне (Yandex ID / приложение Яндекса) "
                    + "появится код подтверждения — введите его в поле ниже (код живёт несколько минут)";
            flow = f;
            log.info("YA QR FLOW started: login={}, track={}, push={}", f.login, f.trackId, push);
        } catch (Exception e) {
            f.lastStatus = "ошибка запуска: " + e.getMessage();
            flow = f;
            log.warn("YA QR start error", e);
        }
    }

    // ------------------------------------------------------------- code submit

    /** Шаги 6-7: проверка кода + коммит → куки. Возвращает текст статуса. */
    public synchronized String submitCode(String code) {
        code = code == null ? "" : code.replaceAll("\\s", "");
        if (code.isEmpty()) return "введите код с телефона";
        if (trackId.isEmpty()) return "сначала отправьте запрос на телефон";
        try {
            // 6) проверка кода
            JsonNode check = post(API + "/auth/check-push-code",
                    "track_id", trackId, "code", enc(code));
            if (check.has("errors")) {
                lastStatus = "код не принят: " + check.toString()
                        + " — если код верный, но старый: запросите новый (кнопка выше)";
                return lastStatus;
            }
            // 7) коммит авторизации
            HttpResponse<String> resp = postRaw(API + "/auth/multi-step-commit-push-code",
                    "track_id", trackId, "code", enc(code));
            String body = resp.body() == null ? "" : resp.body();
            List<String> setCookies = resp.headers().allValues("Set-Cookie");
            log.info("YA QR COMMIT: status={}, body={}, set-cookie={}",
                    resp.statusCode(), body, setCookies.size());
            String collected = collectNeededCookies();
            for (String sc : setCookies) {
                collected = mergeCookie(collected, sc);
            }
            if (hasSessionCookies(collected)) {
                PageYaCookies.applyCookies(collected);
                cookiesSaved = true;
                lastStatus = "ГОТОВО: cookies Яндекса получены автоматически ("
                        + PageYaCookies.cookieNames(collected)
                        + ") — озвучка голосом Алисы активна";
            } else {
                lastStatus = "код принят, но коммит не отдал куки сессии "
                        + "(ответ: " + body + "; set-cookie: " + setCookies.size()
                        + " шт) — детали в client-stdout.log";
            }
            return lastStatus;
        } catch (Exception e) {
            lastStatus = "ошибка ввода кода: " + e.getMessage();
            log.warn("YA QR submitCode error", e);
            return lastStatus;
        }
    }

    // ------------------------------------------------------------------ helpers

    /** POST form-encoded с обязательными заголовками (вернул JsonNode). */
    private JsonNode post(String url, String... formPairs) throws Exception {
        HttpResponse<String> r = postRaw(url, formPairs);
        try {
            return mapper.readTree(r.body() == null ? "{}" : r.body());
        } catch (Exception e) {
            return mapper.createObjectNode();
        }
    }

    private HttpResponse<String> postRaw(String url, String... formPairs) throws Exception {
        StringBuilder body = new StringBuilder();
        for (int i = 0; i + 1 < formPairs.length; i += 2) {
            if (body.length() > 0) body.append('&');
            body.append(formPairs[i]).append('=').append(formPairs[i + 1]);
        }
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", UA)
                .header("Accept", "application/json")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("X-CSRF-Token", csrf)
                .header("Origin", PASSPORT)
                .header("Referer", PASSPORT + "/auth")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    /** Куки «name=value» из cookie-store (domain *.yandex.ru), только нужные. */
    private String collectNeededCookies() {
        StringBuilder sb = new StringBuilder();
        cookies.getCookieStore().getCookies().forEach(c -> {
            for (String n : NEEDED) {
                if (n.equalsIgnoreCase(c.getName()) && c.getDomain().contains("yandex")) {
                    if (sb.length() > 0) sb.append("; ");
                    sb.append(n).append('=').append(c.getValue());
                }
            }
        });
        return sb.toString();
    }

    /** Добавить куку из заголовка Set-Cookie («name=value; Path=/; ...»). */
    static String mergeCookie(String current, String setCookieHeader) {
        if (setCookieHeader == null) return current;
        int eq = setCookieHeader.indexOf('=');
        if (eq <= 0) return current;
        String name = setCookieHeader.substring(0, eq).trim();
        String value = setCookieHeader.substring(eq + 1);
        int semi = value.indexOf(';');
        if (semi >= 0) value = value.substring(0, semi);
        value = value.trim();
        for (String n : NEEDED) {
            if (n.equalsIgnoreCase(name)) {
                if (current.contains(n + "=")) return current;
                return current.isEmpty() ? (n + "=" + value) : (current + "; " + n + "=" + value);
            }
        }
        return current;
    }

    private static boolean hasSessionCookies(String cookiesHeader) {
        return cookiesHeader != null && cookiesHeader.contains("Session_id");
    }

    private static String extract(String html, String begin, String end) {
        if (html == null) return "";
        int i = html.indexOf(begin);
        if (i < 0) return "";
        int j = html.indexOf(end, i + begin.length());
        if (j < 0) return "";
        return html.substring(i + begin.length(), j);
    }

    private static String enc(String s) {
        return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    /** Возраст флоу (для страницы). */
    public long ageSeconds() {
        return startedAt == 0 ? 0 : (System.currentTimeMillis() - startedAt) / 1000;
    }

    /** Краткий статус для страницы. */
    public static String statusForPage() {
        YandexQrLogin f = flow;
        if (f == null) return "не запускался";
        return f.lastStatus + " (логин: " + f.login + ", " + f.ageSeconds() + " сек назад)";
    }
}
