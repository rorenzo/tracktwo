// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: no Android dependencies; the session and HTTP failure cases are tested against a local server.
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import okhttp3.Call;
import okhttp3.FormBody;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public final class VitracciaClient implements StreamingClient {
    public static final String USER_AGENT = "TrackTwo/1.0 (+https://github.com/rorenzo/TrackTwo)";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private final OkHttpClient http;
    private final HttpUrl base;
    private final String username;
    private final String password;
    private String accessToken;
    private String refreshToken;
    private volatile boolean closed;

    public static final class ApiException extends StreamingException {
        ApiException(int status) {
            super(status, status == 401 ? "Credenziali non valide o sessione scaduta."
                    : status == 403 ? "Accesso non consentito per questo account."
                    : status == 404 ? "Contenuto non disponibile."
                    : status == 429 ? "Troppe richieste: riprova fra poco."
                    : status >= 500 ? "Il servizio Vi-Traccia non è disponibile (HTTP " + status + ")."
                    : "Richiesta Vi-Traccia non riuscita (HTTP " + status + ").");
        }
    }

    public VitracciaClient(String baseUrl, String username, String password) {
        this.base = HttpUrl.get(baseUrl);
        this.username = username;
        this.password = password;
        http = new OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build();
    }

    /** Validation belongs at the settings boundary; HTTP remains usable by the loopback test server. */
    public static String normalizeServer(String url) {
        HttpUrl parsed = HttpUrl.parse(url.trim());
        if (parsed == null || !parsed.isHttps() || !parsed.username().isEmpty() || !parsed.password().isEmpty()
                || parsed.query() != null || parsed.fragment() != null) {
            throw new IllegalArgumentException("Inserisci un URL HTTPS, senza credenziali, query o frammenti.");
        }
        String normalized = parsed.toString();
        return normalized.endsWith("/") ? normalized : normalized + "/";
    }

    private HttpUrl url(String route, String id) {
        HttpUrl.Builder builder = base.newBuilder().addPathSegments(route);
        if (id != null) {builder.addPathSegment(id);}
        return builder.build();
    }

    private Request.Builder request(HttpUrl url) throws IOException {
        if (closed) {throw new IOException("Collegamento Vi-Traccia chiuso.");}
        return new Request.Builder().url(url).header("User-Agent", USER_AGENT)
                .header("Accept-Encoding", "identity");
    }

    private static JsonObject json(Response response) throws IOException {
        if (!response.isSuccessful()) {throw new ApiException(response.code());}
        if (response.body() == null) {throw new IOException("Risposta Vi-Traccia vuota.");}
        byte[] bytes = VitracciaAudioCache.readAtMost(response.body().byteStream(), 4 * 1024 * 1024 + 1);
        if (bytes.length > 4 * 1024 * 1024) {throw new IOException("Risposta Vi-Traccia troppo grande.");}
        try {return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();}
        catch (RuntimeException invalid) {throw new IOException("Risposta Vi-Traccia non valida.");}
    }
    // Login and refresh run under the token lock on behalf of an audio read or a prediction: they report their call
    // to the same observer, so cancelling playback or the prediction also cancels a stalled authentication.
    private Response send(Request request, Consumer<Call> observe) throws IOException {
        Call call = StreamingRequestScope.observe(http.newCall(request));
        if (observe != null) {observe.accept(call);}
        return call.execute();
    }

    public JsonObject login() throws IOException {return login(null);}

    private synchronized JsonObject login(Consumer<Call> observe) throws IOException {
        Request req = request(url("api/v1/auth/login", null)).post(new FormBody.Builder()
                .add("username", username).add("password", password).build()).build();
        try (Response response = send(req, observe)) {
            JsonObject result = json(response);
            acceptTokens(result);
            return result.getAsJsonObject("user");
        }
    }

    private void acceptTokens(JsonObject result) throws IOException {
        if (!result.has("access_token") || !result.get("access_token").isJsonPrimitive()
                || result.get("access_token").getAsString().isBlank()) {
            throw new IOException("Il servizio non ha restituito un token di accesso.");
        }
        accessToken = result.get("access_token").getAsString();
        refreshToken = result.has("refresh_token") && !result.get("refresh_token").isJsonNull()
                ? result.get("refresh_token").getAsString() : null;
    }

    private synchronized String token(Consumer<Call> observe) throws IOException {
        if (accessToken == null) {login(observe);}
        return accessToken;
    }

    private synchronized String renew(String rejected, Consumer<Call> observe) throws IOException {
        // Another cover/catalog/audio request may already have renewed this same session.
        if (accessToken != null && !accessToken.equals(rejected)) {return accessToken;}
        if (refreshToken != null) {
            JsonObject payload = new JsonObject(); payload.addProperty("refresh_token", refreshToken);
            Request req = request(url("api/v1/auth/refresh", null))
                    .post(RequestBody.create(payload.toString(), JSON)).build();
            try (Response response = send(req, observe)) {
                if (response.isSuccessful()) {acceptTokens(json(response)); return accessToken;}
                if (response.code() != 401 && response.code() != 403) {throw new ApiException(response.code());}
            }
        }
        accessToken = null; refreshToken = null;
        login(observe);
        return accessToken;
    }

    private Response authorized(HttpUrl target, String range, Consumer<Call> observe) throws IOException {
        String bearer = token(observe);
        Response response = execute(target, range, bearer, observe);
        if (response.code() == 401) {
            response.close();
            response = execute(target, range, renew(bearer, observe), observe);
        }
        if (!response.isSuccessful()) {
            int status = response.code(); response.close(); throw new ApiException(status);
        }
        return response;
    }

    private Response execute(HttpUrl target, String range, String bearer, Consumer<Call> observe) throws IOException {
        for (int redirect = 0; redirect < 4; redirect++) {
            Request.Builder builder = request(target).header("Authorization", "Bearer " + bearer);
            if (range != null) {builder.header("Range", range);}
            Call call = StreamingRequestScope.observe(http.newCall(builder.build()));
            if (observe != null) {observe.accept(call);}
            Response response = call.execute();
            if (!response.isRedirect()) {return response;}
            HttpUrl next = response.header("Location") == null ? null : target.resolve(response.header("Location"));
            response.close();
            // Never disclose bearer credentials to a redirect's other host or downgrade to HTTP.
            if (next == null || !next.scheme().equals(base.scheme()) || !next.host().equals(base.host())
                    || next.port() != base.port() || !next.username().isEmpty() || !next.password().isEmpty()) {
                throw new IOException("Il servizio richiede un reindirizzamento non consentito.");
            }
            target = next;
        }
        throw new IOException("Troppi reindirizzamenti dal servizio Vi-Traccia.");
    }

    private JsonObject get(HttpUrl url) throws IOException {
        try (Response response = authorized(url, null, null)) {return json(response);}
    }
    public JsonObject albums(int offset) throws IOException {
        return get(url("api/v1/music/albums", null).newBuilder().addQueryParameter("limit", "50")
                .addQueryParameter("offset", Integer.toString(offset)).build());
    }
    public JsonObject artists(int offset) throws IOException {
        return get(url("api/v1/music/artists", null).newBuilder().addQueryParameter("limit", "50")
                .addQueryParameter("offset", Integer.toString(offset)).build());
    }
    public JsonObject album(String id) throws IOException {return get(url("api/v1/music/albums", id));}
    public JsonObject artist(String id) throws IOException {return get(url("api/v1/music/artists", id));}
    public JsonObject track(String id) throws IOException {return get(url("api/v1/music/tracks", id));}
    public JsonObject search(String query) throws IOException {
        String q = query.trim();
        if (q.isEmpty() || q.length() > 120) {throw new IOException("La ricerca deve contenere da 1 a 120 caratteri.");}
        return get(url("api/v1/music/search", null).newBuilder().addQueryParameter("q", q)
                .addQueryParameter("limit", "100").build());
    }
    public Response stream(String id, String range, Consumer<Call> observe) throws IOException {
        return authorized(url("api/v1/music/stream", id), range, observe);
    }
    public Response cover(String id) throws IOException {
        return authorized(url("api/v1/music/cover", id).newBuilder().addQueryParameter("size", "600").build(), null, null);
    }
    public synchronized void logout() throws IOException {
        try {
            if (refreshToken != null) {
                JsonObject body = new JsonObject(); body.addProperty("refresh_token", refreshToken);
                try (Response response = send(new Request.Builder().url(url("api/v1/auth/logout", null)).header("User-Agent", USER_AGENT)
                        .post(RequestBody.create(body.toString(), JSON)).build(), null)) {
                    if (!response.isSuccessful()) {throw new ApiException(response.code());}
                }
            }
        } finally {accessToken = null; refreshToken = null;}
    }
    @Override public void close() {closed = true; http.dispatcher().cancelAll(); http.connectionPool().evictAll();}
}
