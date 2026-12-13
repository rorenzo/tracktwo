// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: identify without credentials first; failed Vi-Traccia authentication is never a Subsonic fallback.
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public enum StreamingProvider {
    VITRACCIA("Vi-Traccia"), SUBSONIC("Subsonic");
    public final String label;
    StreamingProvider(String label) {this.label = label;}
    public static StreamingProvider saved(String type) {return "subsonic".equals(type) ? SUBSONIC : VITRACCIA;}
    public String key() {return name().toLowerCase(java.util.Locale.ROOT);}
    public StreamingClient client(String server, String username, String password) {
        return this == VITRACCIA ? new VitracciaClient(server, username, password) : new SubsonicClient(server, username, password);
    }
    public static StreamingProvider detect(String server) {
        OkHttpClient http = new OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS)
                .followRedirects(false).followSslRedirects(false).build();
        Request request = new Request.Builder().url(HttpUrl.get(server).newBuilder().addPathSegments("api/openapi.json").build())
                .header("User-Agent", VitracciaClient.USER_AGENT).build();
        try (Response response = http.newCall(request).execute()) {
            if (response.isSuccessful() && response.body() != null) {
                byte[] bytes = VitracciaAudioCache.readAtMost(response.body().byteStream(), 2 * 1024 * 1024 + 1);
                if (bytes.length <= 2 * 1024 * 1024) {
                    JsonObject doc = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
                    JsonObject paths = SubsonicClient.object(doc, "paths");
                    if (paths.has("/api/v1/auth/login") && paths.has("/api/v1/music/albums") && paths.has("/api/v1/music/stream/{track_id}")) {return VITRACCIA;}
                }
            }
        } catch (IOException | RuntimeException notVitraccia) { /* Validate Subsonic by its authenticated ping, not by an HTML success page. */ }
        finally {http.connectionPool().evictAll();}
        return SUBSONIC;
    }
}
