// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

import android.media.MediaPlayer;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poupa.vinylmusicplayer.misc.queue.IndexedSong;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.service.MultiPlayer;
import mockwebserver3.MockWebServer;
import mockwebserver3.MockResponse;
import mockwebserver3.RecordedRequest;
import mockwebserver3.Dispatcher;
import okio.Buffer;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** VER-016 / SPEC-VIT-01: actual HTTP/session/byte IO, no development credentials or public-service dependency. */
public class VitracciaIntegrationTest {
    private MockWebServer server;
    private VitracciaClient client;
    private VitracciaAudioCache cache;
    private File directory;
    private final byte[] audio = new byte[VitracciaAudioCache.BLOCK_SIZE * 3 + 17];
    private final AtomicInteger logins = new AtomicInteger(), refreshes = new AtomicInteger(), streams = new AtomicInteger();
    private volatile boolean expired, denied, noRanges, brokenRange, serverError, slow, htmlSuccess, stallLogin;
    private volatile int rangeLimit;
    private volatile String lastQuery, lastForm, lastRange, lastRefresh, documentSuccess, audioType = "audio/mpeg";
    private final CountDownLatch prefetchStarted = new CountDownLatch(1);
    private final Semaphore loginStalled = new Semaphore(0);
    private static final String PROFILE = "11111111-2222-4333-8444-555555555555";

    @Before public void setup() throws Exception {
        for (int i = 0; i < audio.length; i++) {audio[i] = (byte) (i * 37 + i / 251);}
        server = new MockWebServer();
        server.setDispatcher(new Dispatcher() { @Override public MockResponse dispatch(RecordedRequest request) {return handle(request);} });
        server.start();
        client = new VitracciaClient(server.url("/").toString(), "fake@example.test", "test-pass");
        directory = Files.createTempDirectory("tracktwo-cache-test").toFile();
        cache = new VitracciaAudioCache(directory, VitracciaAudioCache.DEFAULT_QUOTA, client);
    }
    private MockResponse json(int code, String body) {return new MockResponse.Builder().code(code).setHeader("Content-Type", "application/json").body(body).build();}
    private MockResponse handle(RecordedRequest request) {
        String path = request.getUrl().encodedPath();
        if (!request.getHeaders().get("User-Agent").startsWith("TrackTwo/")) {return json(403, "{}");}
        if (path.endsWith("/auth/login")) {
            if (stallLogin) {
                loginStalled.release();
                return new MockResponse.Builder().headersDelay(5, TimeUnit.SECONDS).setHeader("Content-Type", "application/json").body("{}").build();
            }
            logins.incrementAndGet(); lastForm = request.getBody().utf8();
            return json(200, "{\"access_token\":\"token1\",\"refresh_token\":\"refresh1\",\"user\":{\"download_enabled\":false}}");
        }
        if (path.endsWith("/auth/refresh")) {
            refreshes.incrementAndGet(); lastRefresh = request.getBody().utf8();
            return json(200, "{\"access_token\":\"token2\",\"refresh_token\":\"refresh2\"}");
        }
        if (path.endsWith("/auth/logout")) {lastRefresh = request.getBody().utf8(); return json(200, "{}");}
        if (denied) {return json(403, "{\"detail\":\"denied\"}");}
        String bearer = request.getHeaders().get("Authorization");
        if (!((expired ? "Bearer token2" : "Bearer token1").equals(bearer))) {return json(401, "{}");}
        if (path.endsWith("/music/search")) {
            lastQuery = request.getUrl().encodedQuery(); return json(200, "{\"artists\":[],\"albums\":[],\"tracks\":[]}");
        }
        if (!path.contains("/music/stream/")) {return json(200, "{\"items\":[],\"has_more\":false,\"next_offset\":null}");}
        streams.incrementAndGet(); lastRange = request.getHeaders().get("Range");
        if (path.endsWith("/redirect")) {return new MockResponse.Builder().code(302).setHeader("Location", "https://different.example.test/audio").build();}
        if (serverError || htmlSuccess) {return new MockResponse.Builder().code(htmlSuccess ? 200 : 502).setHeader("Content-Type", "text/html").body("<html>upstream failed</html>").build();}
        if (documentSuccess != null) {return new MockResponse.Builder().setHeader("Content-Type", documentSuccess).body("<error code=\"0\"/>").build();}
        if (lastRange != null && !noRanges) {
            String[] parts = lastRange.substring(6).split("-"); int start = Integer.parseInt(parts[0]), end = Math.min(audio.length - 1, Integer.parseInt(parts[1]));
            if (start >= audio.length) {return new MockResponse.Builder().code(416).build();}
            if (rangeLimit > 0) {end = Math.min(end, start + rangeLimit - 1);}
            byte[] bytes = Arrays.copyOfRange(audio, start, brokenRange ? Math.min(start + 5, end) : end + 1);
            MockResponse.Builder partial = new MockResponse.Builder().code(206)
                    .setHeader("Content-Range", "bytes " + start + "-" + end + "/" + audio.length).body(new Buffer().write(bytes));
            if (audioType != null) {partial.setHeader("Content-Type", audioType);}
            return partial.build();
        }
        prefetchStarted.countDown();
        MockResponse.Builder response = new MockResponse.Builder().setHeader("Content-Type", "audio/mpeg").body(new Buffer().write(audio));
        return (slow && path.endsWith("/one") ? response.throttleBody(4096, 10, TimeUnit.MILLISECONDS) : response).build();
    }
    private String ref(String id) {JsonObject track = new JsonObject(); track.addProperty("id", id); track.addProperty("title", "Fictional track"); return VitracciaSong.from(track, PROFILE).data;}
    private void awaitComplete(String ref) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!cache.complete(ref) && System.nanoTime() < deadline) {Thread.sleep(10);}
        assertTrue("Prediction did not finish", cache.complete(ref));
    }
    @After public void cleanup() throws Exception {
        cache.close(); client.close(); server.close();
        try (var files = Files.walk(directory.toPath())) {
            for (var file : files.sorted(java.util.Comparator.reverseOrder()).toList()) {Files.deleteIfExists(file);}
        }
    }
    @Test public void searchEncodesUserInputAndUsesFormLogin() throws Exception {
        client.search("  Björk & friends?  ");
        assertTrue(lastForm.contains("username=fake%40example.test"));
        assertTrue(lastForm.contains("password=test-pass"));
        assertEquals("q=Bj%C3%B6rk%20%26%20friends%3F&limit=100", lastQuery);
        assertEquals(1, logins.get());
    }
    @Test public void concurrentExpiredRequestsShareOneRefreshAndRotateToken() throws Exception {
        client.login(); expired = true;
        ExecutorService callers = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> results = new ArrayList<>();
            for (int i = 0; i < 8; i++) {results.add(callers.submit(() -> {try {client.search("test");} catch (IOException e) {throw new RuntimeException(e);}}));}
            for (Future<?> result : results) {result.get(5, TimeUnit.SECONDS);}
            assertEquals(1, refreshes.get()); assertEquals(1, logins.get());
            client.logout(); assertTrue(lastRefresh.contains("refresh2"));
        } finally {callers.shutdownNow();}
    }
    @Test public void permissionFailureDoesNotRefreshOrLoop() throws Exception {
        denied = true;
        try {client.search("test"); fail();} catch (VitracciaClient.ApiException e) {assertEquals(403, e.status);}
        assertEquals(0, refreshes.get()); assertEquals(1, logins.get());
    }
    @Test public void startsWithOneBlockThenSeeksAndReusesCachedBytes() throws Exception {
        byte[] bytes = new byte[32]; String ref = ref("one");
        assertEquals(32, cache.read(ref, 0, bytes, 0, bytes.length));
        assertArrayEquals(Arrays.copyOfRange(audio, 0, 32), bytes);
        assertEquals("bytes=0-262143", lastRange); assertFalse(cache.complete(ref));
        assertEquals(audio.length, cache.size(ref));
        long position = VitracciaAudioCache.BLOCK_SIZE + 31;
        assertEquals(32, cache.read(ref, position, bytes, 0, bytes.length));
        assertArrayEquals(Arrays.copyOfRange(audio, (int) position, (int) position + 32), bytes);
        int requests = streams.get(); cache.read(ref, position, bytes, 0, 32); assertEquals(requests, streams.get());
    }
    @Test public void handlesServerIgnoringRangeWithoutReturningWrongOffset() throws Exception {
        noRanges = true; byte[] bytes = new byte[37]; int at = VitracciaAudioCache.BLOCK_SIZE + 501;
        assertEquals(37, cache.read(ref("one"), at, bytes, 0, bytes.length));
        assertArrayEquals(Arrays.copyOfRange(audio, at, at + bytes.length), bytes);
    }
    @Test public void predictionDownloadsNextAndSurvivesProcessCacheReopeningOffline() throws Exception {
        String ref = ref("two"); cache.predict(ref); awaitComplete(ref);
        assertNull(lastRange); assertEquals(1, streams.get());
        cache.close(); cache = new VitracciaAudioCache(directory, VitracciaAudioCache.DEFAULT_QUOTA, client);
        server.close(); byte[] bytes = new byte[17];
        assertEquals(17, cache.read(ref, audio.length - 17, bytes, 0, 17));
        assertArrayEquals(Arrays.copyOfRange(audio, audio.length - 17, audio.length), bytes);
        assertEquals(-1, cache.read(ref, audio.length, bytes, 0, 1));
    }
    @Test public void changedPredictionCancelsOldTransfer() throws Exception {
        slow = true; cache.predict(ref("one")); assertTrue(prefetchStarted.await(3, TimeUnit.SECONDS));
        cache.predict(ref("two")); awaitComplete(ref("two"));
        assertFalse(cache.complete(ref("one")));
        int count = streams.get(); cache.predict(ref("two")); assertEquals(count, streams.get());
    }
    @Test public void errorPagesAndTruncatedRangesNeverBecomeCachedAudio() throws Exception {
        serverError = true;
        try {cache.read(ref("one"), 0, new byte[1], 0, 1); fail();} catch (VitracciaClient.ApiException e) {assertEquals(502, e.status);}
        assertFalse(cache.complete(ref("one")));
        assertEquals(0, directory.listFiles().length);
        serverError = false; brokenRange = true;
        try {cache.read(ref("one"), 0, new byte[1], 0, 1); fail();} catch (IOException expected) {assertFalse(cache.complete(ref("one")));}
    }
    @Test public void cacheHonorsQuotaAndCanBeCleared() throws Exception {
        cache.close(); cache = new VitracciaAudioCache(directory, VitracciaAudioCache.BLOCK_SIZE * 2L, client);
        for (int i = 0; i < 3; i++) {cache.read(ref("one"), (long) i * VitracciaAudioCache.BLOCK_SIZE, new byte[1], 0, 1);}
        long total = Arrays.stream(directory.listFiles()).mapToLong(File::length).sum();
        assertTrue(total <= VitracciaAudioCache.BLOCK_SIZE * 2L);
        cache.clear(); assertEquals(0, directory.listFiles().length);
    }
    @Test public void cacheOnlyPreparationCannotStartANetworkTransfer() throws Exception {
        try {cache.read(ref("one"), 0, new byte[1], 0, 1, false); fail();}
        catch (IOException expected) {assertEquals(0, streams.get()); assertEquals(0, logins.get());}
    }
    @Test public void cancellingCurrentReadUnblocksAPlayerRelease() throws Exception {
        noRanges = true; slow = true;
        ExecutorService reader = Executors.newSingleThreadExecutor(); AtomicReference<okhttp3.Call> call = new AtomicReference<>();
        try {
            Future<Boolean> result = reader.submit(() -> {
                try {cache.read(ref("one"), 2L * VitracciaAudioCache.BLOCK_SIZE, new byte[1], 0, 1, true, call::set); return false;}
                catch (IOException cancelled) {return true;}
            });
            assertTrue(prefetchStarted.await(3, TimeUnit.SECONDS)); call.get().cancel();
            assertTrue(result.get(2, TimeUnit.SECONDS)); assertFalse(cache.complete(ref("one")));
        } finally {reader.shutdownNow();}
    }
    @Test public void successfulHttpStatusWithHtmlIsNotAudio() throws Exception {
        htmlSuccess = true;
        try {cache.read(ref("one"), 0, new byte[1], 0, 1); fail();}
        catch (IOException expected) {assertEquals(0, directory.listFiles().length);}
    }
    @Test public void xmlOrJsonSuccessIsNotAudioWhileOctetStreamAndUntypedAudioAre() throws Exception {
        for (String type : List.of("application/xml", "application/problem+xml; charset=utf-8", "application/xhtml+xml", "application/json")) {
            documentSuccess = type;
            try {cache.read(ref("one"), 0, new byte[1], 0, 1); fail(type);}
            catch (IOException expected) {assertEquals(type, 0, directory.listFiles().length);}
        }
        documentSuccess = null;
        for (String type : Arrays.asList("application/octet-stream", null)) {
            audioType = type; cache.clear(); byte[] bytes = new byte[8];
            assertEquals(8, cache.read(ref("one"), 0, bytes, 0, bytes.length));
            assertArrayEquals(Arrays.copyOfRange(audio, 0, 8), bytes);
        }
    }
    @Test public void shortNonFinalRangeIsCompletedBeforeTheBlockIsPublished() throws Exception {
        rangeLimit = 64 * 1024; String ref = ref("one"); byte[] bytes = new byte[32];
        assertEquals(32, cache.read(ref, 0, bytes, 0, bytes.length));
        assertEquals(4, streams.get()); assertEquals("bytes=196608-262143", lastRange);
        // Bytes past the first short response come from the same published block, not a premature end of audio.
        int position = VitracciaAudioCache.BLOCK_SIZE - bytes.length;
        assertEquals(32, cache.read(ref, position, bytes, 0, bytes.length));
        assertArrayEquals(Arrays.copyOfRange(audio, position, position + bytes.length), bytes);
        assertEquals(4, streams.get());
        // The last block is legitimately short and needs no further range.
        assertEquals(17, cache.read(ref, audio.length - 17, new byte[64], 0, 64)); assertEquals(5, streams.get());
    }
    @Test public void cancellingPlaybackOrPredictionAlsoCancelsAStalledLogin() throws Exception {
        stallLogin = true;
        ExecutorService reader = Executors.newSingleThreadExecutor(); AtomicReference<okhttp3.Call> call = new AtomicReference<>();
        try {
            Future<Boolean> playback = reader.submit(() -> {
                try {cache.read(ref("one"), 0, new byte[1], 0, 1, true, call::set); return false;}
                catch (IOException cancelled) {return true;}
            });
            // VitracciaMediaDataSource.close() cancels the observed call: it must be the login this read started.
            assertTrue(loginStalled.tryAcquire(3, TimeUnit.SECONDS)); assertNotNull(call.get()); call.get().cancel();
            assertTrue(playback.get(2, TimeUnit.SECONDS));
            cache.predict(ref("two")); assertTrue(loginStalled.tryAcquire(3, TimeUnit.SECONDS));
            stallLogin = false; cache.predict(null);
            // The cancelled prediction no longer holds the token lock: the next demand read logs in at once.
            byte[] bytes = new byte[8];
            assertEquals(8, (int) reader.submit(() -> cache.read(ref("one"), 0, bytes, 0, bytes.length)).get(2, TimeUnit.SECONDS));
            assertArrayEquals(Arrays.copyOfRange(audio, 0, 8), bytes);
        } finally {reader.shutdownNow();}
    }
    @SuppressWarnings("unchecked")
    @Test public void promotedGaplessPlayerFetchesBlocksNoLongerInTheCache() throws Exception {
        VitracciaVault.Config config = new VitracciaVault.Config("https://example.test/", "fake@example.test", "test-pass");
        config.server = server.url("/").toString(); config.profile = PROFILE; // the loopback test server is plain HTTP
        VitracciaManager.Session session = new VitracciaManager.Session(config, new File(directory, "session"));
        try {
            for (boolean completion : new boolean[]{true, false}) {
                session.cache.clear(); // e.g. Clear cache, or an eviction, after the gapless preparation
                MultiPlayer players = new MultiPlayer(null); MediaPlayer next = new MediaPlayer();
                MediaPlayer current = (MediaPlayer) multiPlayerField("mCurrentMediaPlayer").get(players);
                VitracciaMediaDataSource source = new VitracciaMediaDataSource(null, session, ref("one"), true);
                multiPlayerField("mNextMediaPlayer").set(players, next);
                ((Map<MediaPlayer, VitracciaMediaDataSource>) multiPlayerField("remoteSources").get(players)).put(next, source);
                int requests = streams.get();
                try {source.readAt(0, new byte[1], 0, 1); fail();} catch (IOException cacheOnly) {assertEquals(requests, streams.get());}
                if (completion) {players.onCompletion(current);} else {assertTrue(players.onError(current, MediaPlayer.MEDIA_ERROR_UNKNOWN, 0));}
                byte[] bytes = new byte[32];
                assertEquals(32, source.readAt(0, bytes, 0, bytes.length));
                assertArrayEquals(Arrays.copyOfRange(audio, 0, 32), bytes);
            }
        } finally {session.close();}
    }
    /** MultiPlayer has no seam for a prepared gapless player: set the same state setNextDataSource() leaves. */
    private static java.lang.reflect.Field multiPlayerField(String name) throws NoSuchFieldException {
        java.lang.reflect.Field field = MultiPlayer.class.getDeclaredField(name); field.setAccessible(true); return field;
    }
    @Test public void callsMatchTheSuppliedPrivateContractWhenPresent() throws Exception {
        Path path = Path.of("..", "docs", "openapi.json");
        org.junit.Assume.assumeTrue("The supplier contract is deliberately local-only and absent in public CI", Files.isRegularFile(path));
        JsonObject doc = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertTrue(doc.get("openapi").getAsString().startsWith("3."));
        assertEquals("0.1.0", doc.getAsJsonObject("info").get("version").getAsString());
        client.albums(50); client.album("fictional-album"); client.artist("fictional-artist"); client.search("fictional song");
        try (var response = client.cover("fictional-cover")) {assertEquals(200, response.code());}
        try (var response = client.stream("fictional-track", "bytes=0-63", null)) {assertEquals(206, response.code());}
        expired = true; client.search("refresh session"); client.logout();
        int count = server.getRequestCount(); assertTrue(count >= 10);
        for (int i = 0; i < count; i++) {
            RecordedRequest request = server.takeRequest(1, TimeUnit.SECONDS); assertNotNull(request);
            JsonObject operation = null;
            for (var entry : doc.getAsJsonObject("paths").entrySet()) {
                String regex = entry.getKey().replaceAll("\\{[^}]+}", "[^/]+");
                if (request.getUrl().encodedPath().matches(regex)) {operation = entry.getValue().getAsJsonObject().getAsJsonObject(request.getMethod().toLowerCase(java.util.Locale.ROOT)); break;}
            }
            assertNotNull(request.getMethod() + " " + request.getUrl().encodedPath(), operation);
            List<String> allowed = new ArrayList<>();
            if (operation.has("parameters")) {
                for (var param : operation.getAsJsonArray("parameters")) {
                    JsonObject p = param.getAsJsonObject();
                    if (p.get("in").getAsString().equals("query")) {allowed.add(p.get("name").getAsString());}
                }
            }
            assertTrue(allowed.containsAll(request.getUrl().queryParameterNames()));
            if (operation.has("security")) {assertTrue(request.getHeaders().get("Authorization").startsWith("Bearer "));}
            if (request.getMethod().equals("POST") && request.getUrl().encodedPath().endsWith("/login")) {
                assertTrue(request.getHeaders().get("Content-Type").startsWith("application/x-www-form-urlencoded"));
                assertTrue(operation.getAsJsonObject("requestBody").getAsJsonObject("content").has("application/x-www-form-urlencoded"));
            }
        }
    }
    @Test public void refusesCrossOriginRedirectBeforeSendingBearer() throws Exception {
        try {cache.read(ref("redirect"), 0, new byte[1], 0, 1); fail();}
        catch (IOException error) {assertTrue(error.getMessage().contains("reindirizzamento"));}
        assertEquals(1, streams.get());
    }
    @Test public void remoteQueueMetadataSurvivesCopiesAndJsonWithoutCredentials() {
        JsonObject track = JsonParser.parseString("{\"id\":\"remote/id\",\"title\":\"Song\",\"album_id\":\"album\",\"duration_seconds\":123,\"cover_art\":\"cover/id\"}").getAsJsonObject();
        Song song = VitracciaSong.from(track, PROFILE);
        Song restored = new Gson().fromJson(new Gson().toJson(new IndexedSong(song, 3, 5)), Song.class);
        assertTrue(restored.id < -1); assertEquals(123000, restored.duration);
        assertEquals(song.data, restored.data); assertEquals(PROFILE, VitracciaSong.profile(restored.data));
        assertEquals("remote/id", VitracciaSong.track(restored.data)); assertEquals("cover/id", VitracciaSong.cover(restored.data));
        assertNotEquals(song.id, VitracciaSong.id("different-profile", "remote/id"));
        assertFalse(restored.data.contains("fake@example")); assertFalse(restored.data.contains("token"));
    }
    @Test public void settingsRejectHttpAndCredentialsInUrl() {
        assertEquals("https://example.test/prefix/", VitracciaClient.normalizeServer("https://example.test/prefix"));
        for (String invalid : List.of("http://example.test", "https://u:p@example.test", "https://example.test/?token=abc")) {
            try {VitracciaClient.normalizeServer(invalid); fail(invalid);} catch (IllegalArgumentException expected) {assertNotNull(expected.getMessage());}
        }
    }
}
