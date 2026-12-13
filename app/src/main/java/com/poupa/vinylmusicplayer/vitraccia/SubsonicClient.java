// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01 / IF-15: Subsonic ID3 catalog normalized for the same browser and byte cache.
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public final class SubsonicClient implements StreamingClient {
    private final HttpUrl base;
    private final String username, password;
    private final OkHttpClient http = new OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build();
    private final SecureRandom random = new SecureRandom();
    /** API version and authentication a request is built with, read once so its failure can be judged against it. */
    private record Mode(String version, boolean password) {}
    private volatile Mode mode = new Mode("1.16.1", false);
    private volatile boolean closed;
    private JsonArray artistCache;

    public static final class ApiException extends StreamingException {
        public final int code;
        ApiException(int code) {
            super(code == 40 ? 401 : code == 50 ? 403 : code == 70 ? 404 : 0,
                    code == 40 ? "Nome utente o password Subsonic non validi."
                    : code == 50 ? "Questo account Subsonic non è autorizzato all'operazione."
                    : code == 70 ? "Contenuto Subsonic non disponibile."
                    : code == 20 || code == 30 ? "Versione API Subsonic non compatibile."
                    : code == 41 ? "Il server Subsonic non accetta l'autenticazione con token per questo account."
                    : "Il server Subsonic ha segnalato un errore (" + code + ").");
            this.code = code;
        }
    }
    public SubsonicClient(String server, String username, String password) {
        base = HttpUrl.get(server); this.username = username; this.password = password;
    }
    private static String hex(byte[] bytes) {
        char[] result = new char[bytes.length * 2]; String digits = "0123456789abcdef";
        for (int i = 0; i < bytes.length; i++) {result[2 * i] = digits.charAt((bytes[i] & 255) >>> 4); result[2 * i + 1] = digits.charAt(bytes[i] & 15);}
        return new String(result);
    }
    private HttpUrl url(String operation, Mode used, String... parameters) throws IOException {
        if (closed) {throw new IOException("Collegamento streaming chiuso.");}
        byte[] nonce = new byte[16]; random.nextBytes(nonce); String salt = hex(nonce);
        final String token;
        try {token = hex(MessageDigest.getInstance("MD5").digest((password + salt).getBytes(StandardCharsets.UTF_8)));}
        catch (NoSuchAlgorithmException unavailable) {throw new IOException("Autenticazione Subsonic non disponibile.");}
        HttpUrl.Builder builder = base.newBuilder();
        java.util.List<String> segments = base.pathSegments();
        String last = segments.size() > 1 && segments.get(segments.size() - 1).isEmpty() ? segments.get(segments.size() - 2) : segments.get(segments.size() - 1);
        if (!"rest".equals(last)) {builder.addPathSegment("rest");}
        builder.addPathSegment(operation + ".view").addQueryParameter("u", username);
        if (used.password()) {builder.addQueryParameter("p", "enc:" + hex(password.getBytes(StandardCharsets.UTF_8)));}
        else {builder.addQueryParameter("t", token).addQueryParameter("s", salt);}
        builder.addQueryParameter("v", used.version()).addQueryParameter("c", "TrackTwo").addQueryParameter("f", "json");
        for (int i = 0; i < parameters.length; i += 2) {builder.addQueryParameter(parameters[i], parameters[i + 1]);}
        return builder.build();
    }
    private Response request(String operation, Mode used, String range, Consumer<Call> observe, String... params) throws IOException {
        Request.Builder request = new Request.Builder().url(url(operation, used, params)).header("User-Agent", VitracciaClient.USER_AGENT)
                .header("Accept-Encoding", "identity");
        if (range != null) {request.header("Range", range);}
        Call call = StreamingRequestScope.observe(http.newCall(request.build())); if (observe != null) {observe.accept(call);}
        final Response response;
        try {response = call.execute();}
        catch (IOException transport) {throw new IOException("Impossibile raggiungere il servizio Subsonic.");}
        if (!response.isSuccessful()) {int code = response.code(); response.close(); throw StreamingException.http(code, "Subsonic");}
        return response;
    }
    private static JsonObject payload(Response response) throws IOException {
        if (response.body() == null) {throw new IOException("Risposta Subsonic vuota.");}
        byte[] bytes = VitracciaAudioCache.readAtMost(response.body().byteStream(), 4 * 1024 * 1024 + 1);
        if (bytes.length > 4 * 1024 * 1024) {throw new IOException("Risposta Subsonic troppo grande.");}
        String body = new String(bytes, StandardCharsets.UTF_8);
        if (body.stripLeading().startsWith("<")) {
            java.util.regex.Matcher error = java.util.regex.Pattern.compile("<error\\b[^>]*\\bcode=[\"'](\\d+)[\"']").matcher(body);
            if (error.find()) {throw new ApiException(Integer.parseInt(error.group(1)));}
            throw new IOException("Il server non ha restituito una risposta Subsonic JSON valida.");
        }
        final JsonObject root;
        try {root = JsonParser.parseString(body).getAsJsonObject().getAsJsonObject("subsonic-response");}
        catch (RuntimeException invalid) {throw new IOException("Il server non ha restituito una risposta Subsonic valida.");}
        if (root == null) {throw new IOException("Il servizio non è riconosciuto come Subsonic.");}
        if (!"ok".equals(VitracciaSong.text(root, "status"))) {
            JsonObject error = object(root, "error"); throw new ApiException((int) VitracciaSong.number(error, "code"));
        }
        return root;
    }
    // Judged on the mode the failed request used, not on the current one: concurrent first requests all get the
    // same error, and those that find the fallback already applied by another request must retry, not fail.
    private synchronized boolean compatibility(ApiException error, Mode used) {
        if (error.code == 30 && !used.version().equals("1.13.0")) {mode = new Mode("1.13.0", mode.password()); return true;}
        if (error.code == 41 && !used.password()) {mode = new Mode(mode.version(), true); return true;}
        return false;
    }
    private JsonObject get(String operation, String... params) throws IOException {
        // A restored account has a new stateless client: negotiate on its first real operation too.
        for (int attempt = 0; attempt < 3; attempt++) {
            Mode used = mode;
            try (Response response = request(operation, used, null, null, params)) {return payload(response);}
            catch (ApiException error) {if (attempt == 2 || !compatibility(error, used)) {throw error;}}
        }
        throw new IOException("Versione o autenticazione Subsonic non supportata.");
    }
    public static JsonArray array(JsonObject data, String key) {return data.has(key) && data.get(key).isJsonArray() ? data.getAsJsonArray(key) : new JsonArray();}
    public static JsonObject object(JsonObject data, String key) {return data.has(key) && data.get(key).isJsonObject() ? data.getAsJsonObject(key) : new JsonObject();}
    private static JsonObject normalize(JsonObject original, String kind) {
        JsonObject item = new JsonObject();
        for (String field : new String[]{"id", "name", "title", "genre", "year"}) {if (original.has(field)) {item.add(field, original.get(field));}}
        String[][] fields = {{"artistId","artist_id"},{"albumId","album_id"},{"artist","artist_name"},{"album","album_name"},
                {"coverArt","cover_art"},{"track","track_number"},{"discNumber","disc_number"},{"duration","duration_seconds"},
                {"size","size_bytes"},{"songCount","song_count"},{"albumCount","album_count"}};
        for (String[] mapping : fields) {if (original.has(mapping[0])) {item.add(mapping[1], original.get(mapping[0]));}}
        if (kind.equals("album") && !item.has("name")) {item.addProperty("name", VitracciaSong.text(original, "title"));}
        return item;
    }
    private static JsonArray normalize(JsonArray originals, String kind) {
        JsonArray result = new JsonArray();
        for (JsonElement element : originals) {if (element.isJsonObject()) {result.add(normalize(element.getAsJsonObject(), kind));}}
        return result;
    }
    private static JsonObject page(JsonArray items, int offset, boolean more) {
        JsonObject result = new JsonObject(); result.add("items", items); result.addProperty("has_more", more);
        if (more) {result.addProperty("next_offset", offset + items.size());}
        return result;
    }
    @Override public JsonObject login() throws IOException {return get("ping");}
    @Override public synchronized JsonObject artists(int offset) throws IOException {
        if (artistCache == null || offset == 0) {
            JsonArray fetched = new JsonArray();
            for (JsonElement index : array(object(get("getArtists"), "artists"), "index")) {
                if (index.isJsonObject()) {fetched.addAll(normalize(array(index.getAsJsonObject(), "artist"), "artist"));}
            }
            artistCache = fetched;
        }
        JsonArray items = new JsonArray();
        for (int i = offset; i < Math.min(offset + 50, artistCache.size()); i++) {items.add(artistCache.get(i));}
        return page(items, offset, offset + items.size() < artistCache.size());
    }
    @Override public JsonObject albums(int offset) throws IOException {
        JsonArray items = normalize(array(object(get("getAlbumList2", "type", "alphabeticalByName", "size", "50", "offset", Integer.toString(offset)), "albumList2"), "album"), "album");
        return page(items, offset, items.size() == 50);
    }
    @Override public JsonObject artist(String id) throws IOException {
        JsonObject artist = object(get("getArtist", "id", id), "artist"), result = new JsonObject();
        result.add("artist", normalize(artist, "artist")); result.add("albums", normalize(array(artist, "album"), "album")); return result;
    }
    @Override public JsonObject album(String id) throws IOException {
        JsonObject album = object(get("getAlbum", "id", id), "album"), result = new JsonObject();
        result.add("album", normalize(album, "album")); result.add("tracks", normalize(array(album, "song"), "track")); return result;
    }
    @Override public JsonObject track(String id) throws IOException {return normalize(object(get("getSong", "id", id), "song"), "track");}
    @Override public JsonObject search(String query) throws IOException {return search(query, 0);}
    @Override public JsonObject search(String query, int offset) throws IOException {
        String q = query.trim(); if (q.isEmpty() || q.length() > 120) {throw new IOException("La ricerca deve contenere da 1 a 120 caratteri.");}
        JsonObject matches = object(get("search3", "query", q, "artistCount", "100", "albumCount", "100", "songCount", "100",
                "artistOffset", Integer.toString(offset), "albumOffset", Integer.toString(offset), "songOffset", Integer.toString(offset)), "searchResult3");
        JsonObject result = new JsonObject(); result.add("artists", normalize(array(matches, "artist"), "artist"));
        result.add("albums", normalize(array(matches, "album"), "album")); result.add("tracks", normalize(array(matches, "song"), "track"));
        boolean more = array(matches, "artist").size() == 100 || array(matches, "album").size() == 100 || array(matches, "song").size() == 100;
        result.addProperty("has_more", more); if (more) {result.addProperty("next_offset", offset + 100);} return result;
    }
    private Response media(String operation, String range, Consumer<Call> observe, String... params) throws IOException {
        for (int attempt = 0; attempt < 3; attempt++) {
            Mode used = mode;
            Response response = request(operation, used, range, observe, params);
            String type = response.header("Content-Type", "");
            if (!type.contains("json") && !type.contains("xml")) {return response;}
            try (response) {payload(response); throw new IOException("Il servizio Subsonic non ha restituito contenuti multimediali.");}
            catch (ApiException error) {if (attempt == 2 || !compatibility(error, used)) {throw error;}}
        }
        throw new IOException("Versione o autenticazione Subsonic non supportata.");
    }
    @Override public Response stream(String id, String range, Consumer<Call> observe) throws IOException {return media("stream", range, observe, "id", id, "format", "raw");}
    @Override public Response cover(String id) throws IOException {return media("getCoverArt", null, null, "id", id, "size", "600");}
    @Override public void logout() { /* Stateless salted authentication: no remote session is created. */ }
    @Override public void close() {closed = true; http.dispatcher().cancelAll(); http.connectionPool().evictAll();}
}
