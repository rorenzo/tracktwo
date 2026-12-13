// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import mockwebserver3.Dispatcher;
import mockwebserver3.MockWebServer;
import mockwebserver3.MockResponse;
import mockwebserver3.RecordedRequest;
import okio.Buffer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** VER-018: real Subsonic wire format, compatibility decisions and shared cache. */
public class SubsonicIntegrationTest {
    private MockWebServer server;
    private SubsonicClient client;
    @Before public void setup() throws Exception {server = new MockWebServer(); server.start(); client = new SubsonicClient(server.url("/").toString(), "fake@example.test", "test-pass");}
    @After public void cleanup() throws Exception {client.close(); server.close();}
    private static MockResponse okResponse(String fields) {return new MockResponse.Builder().setHeader("Content-Type", "application/json").body("{\"subsonic-response\":{\"status\":\"ok\",\"version\":\"1.16.1\"" + fields + "}}").build();}
    private static MockResponse errorResponse(int code) {return new MockResponse.Builder().setHeader("Content-Type", "application/json").body("{\"subsonic-response\":{\"status\":\"failed\",\"error\":{\"code\":" + code + ",\"message\":\"PRIVATE SERVER MESSAGE\"}}}").build();}
    private void ok(String fields) {server.enqueue(okResponse(fields));}
    private void error(int code) {server.enqueue(errorResponse(code));}
    private RecordedRequest take() throws Exception {RecordedRequest r = server.takeRequest(1, TimeUnit.SECONDS); assertNotNull(r); return r;}
    @Test public void saltedUtf8TokenIsFreshAndNoPasswordIsSent() throws Exception {
        client.close(); client = new SubsonicClient(server.url("/subsonic/").toString(), "fake@example.test", "tèst-pass");
        ok(""); ok(""); client.login(); client.login(); RecordedRequest a = take(), b = take();
        assertEquals("/subsonic/rest/ping.view", a.getUrl().encodedPath()); assertEquals("fake@example.test", a.getUrl().queryParameter("u"));
        String salt = a.getUrl().queryParameter("s"); assertEquals(32, salt.length()); assertNotEquals(salt, b.getUrl().queryParameter("s"));
        assertEquals(java.util.HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(("tèst-pass" + salt).getBytes(StandardCharsets.UTF_8))), a.getUrl().queryParameter("t"));
        assertNull(a.getUrl().queryParameter("p")); assertEquals("TrackTwo", a.getUrl().queryParameter("c"));
    }
    @Test public void explicitVersionAndTokenErrorsAllowBoundedCompatibilityFallbacks() throws Exception {
        error(30); error(41); ok(""); client.login(); RecordedRequest a = take(), b = take(), c = take();
        assertEquals("1.16.1", a.getUrl().queryParameter("v")); assertEquals("1.13.0", b.getUrl().queryParameter("v"));
        assertEquals("enc:746573742d70617373", c.getUrl().queryParameter("p")); assertNull(c.getUrl().queryParameter("t")); assertNull(c.getUrl().queryParameter("s"));
    }
    @Test public void concurrentFirstRequestsAllRetryAfterAnotherAppliedTheFallback() throws Exception {
        for (int code : new int[]{41, 30}) {
            client.close(); client = new SubsonicClient(server.url("/").toString(), "fake", "test-pass");
            CountDownLatch bothRejected = new CountDownLatch(2);
            server.setDispatcher(new Dispatcher() {@Override public MockResponse dispatch(RecordedRequest r) throws InterruptedException {
                boolean original = code == 41 ? r.getUrl().queryParameter("p") == null : "1.16.1".equals(r.getUrl().queryParameter("v"));
                if (!original) {return okResponse("");}
                // Answer only once both requests were built with the original mode, before either fallback.
                bothRejected.countDown(); bothRejected.await(3, TimeUnit.SECONDS); return errorResponse(code);
            }});
            ExecutorService callers = Executors.newFixedThreadPool(2);
            try {
                List<Future<JsonObject>> results = List.of(callers.submit(client::login), callers.submit(client::login));
                for (Future<JsonObject> result : results) {assertNotNull(result.get(5, TimeUnit.SECONDS));}
                assertEquals(0, bothRejected.getCount());
            } finally {callers.shutdownNow();}
        }
        assertEquals(8, server.getRequestCount());
    }
    @Test public void badCredentialsNeverDowngradeAndPrivateErrorTextIsNotExposed() throws Exception {
        error(40); try {client.login(); fail();} catch (SubsonicClient.ApiException e) {assertEquals(401,e.status); assertFalse(e.getMessage().contains("PRIVATE"));}
        assertEquals(1, server.getRequestCount());
    }
    @Test public void id3MetadataAndIndependentSearchOffsetsAreNormalized() throws Exception {
        ok(",\"artist\":{\"id\":\"a\",\"name\":\"U2\",\"album\":[{\"id\":\"b\",\"name\":\"Album\",\"artistId\":\"a\",\"artist\":\"U2\",\"coverArt\":\"cover\"}]}");
        JsonObject artist = client.artist("a"); assertEquals("a", artist.getAsJsonArray("albums").get(0).getAsJsonObject().get("artist_id").getAsString());
        ok(",\"album\":{\"id\":\"b\",\"name\":\"Album\",\"song\":[{\"id\":\"s\",\"title\":\"One\",\"duration\":123,\"size\":456,\"albumId\":\"b\",\"artist\":\"U2\"}]}");
        JsonObject track = client.album("b").getAsJsonArray("tracks").get(0).getAsJsonObject(); assertEquals(123,track.get("duration_seconds").getAsInt()); assertEquals(456,track.get("size_bytes").getAsInt());
        ok(",\"searchResult3\":{\"song\":[{\"id\":\"s\",\"title\":\"One\"}]}"); assertEquals(1,client.search(" Björk & U2? ",100).getAsJsonArray("tracks").size()); take();take(); RecordedRequest q=take();
        assertEquals("Björk & U2?",q.getUrl().queryParameter("query")); for(String key:List.of("artistOffset","albumOffset","songOffset")){assertEquals("100",q.getUrl().queryParameter(key));}
    }
    @Test public void indexedArtistsHaveRealPagesAndFailedRefreshDoesNotPublishEmptyCache() throws Exception {
        List<String> artists=new ArrayList<>();for(int i=0;i<53;i++){artists.add("{\"id\":\""+i+"\",\"name\":\"Artist "+i+"\"}");}
        String fields=",\"artists\":{\"index\":[{\"name\":\"A\",\"artist\":["+String.join(",",artists)+"]}]}";
        ok(fields); assertEquals(50,client.artists(0).getAsJsonArray("items").size()); assertEquals(3,client.artists(50).getAsJsonArray("items").size()); assertEquals(1,server.getRequestCount());
        error(50);try{client.artists(0);fail();}catch(SubsonicClient.ApiException expected){assertEquals(403,expected.status);}
        assertEquals(3,client.artists(50).getAsJsonArray("items").size());
    }
    @Test public void restPrefixIsNotDuplicatedAndAlbumListIsPaged() throws Exception {
        client.close();client=new SubsonicClient(server.url("/subsonic/rest/").toString(),"fake","test-pass");ok(",\"albumList2\":{\"album\":[]}");client.albums(50);RecordedRequest r=take();
        assertEquals("/subsonic/rest/getAlbumList2.view",r.getUrl().encodedPath());assertEquals("alphabeticalByName",r.getUrl().queryParameter("type"));assertEquals("50",r.getUrl().queryParameter("offset"));
    }
    @Test public void rawAudioUsesSharedRangeCacheAndSurvivesReopeningOffline() throws Exception {
        byte[] audio=new byte[600];for(int i=0;i<audio.length;i++){audio[i]=(byte)i;}
        server.enqueue(new MockResponse.Builder().code(206).setHeader("Content-Type","audio/mpeg").setHeader("Content-Range","bytes 0-599/600").body(new Buffer().write(audio)).build());
        Path dir=Files.createTempDirectory("tracktwo-subsonic-cache");JsonObject track=JsonParser.parseString("{\"id\":\"s\"}").getAsJsonObject();String ref=VitracciaSong.from(track,"test-profile").data;
        try{
            try(VitracciaAudioCache cache=new VitracciaAudioCache(dir.toFile(),VitracciaAudioCache.DEFAULT_QUOTA,client)){byte[] out=new byte[17];assertEquals(17,cache.read(ref,301,out,0,17));assertArrayEquals(java.util.Arrays.copyOfRange(audio,301,318),out);assertTrue(cache.complete(ref));}
            RecordedRequest r=take();assertEquals("raw",r.getUrl().queryParameter("format"));assertEquals("bytes=0-262143",r.getHeaders().get("Range"));
            server.close();try(VitracciaAudioCache cache=new VitracciaAudioCache(dir.toFile(),VitracciaAudioCache.DEFAULT_QUOTA,client)){assertEquals(1,cache.read(ref,599,new byte[1],0,1));}
        }finally{try(var files=Files.walk(dir)){for(Path p:files.sorted(java.util.Comparator.reverseOrder()).toList()){Files.deleteIfExists(p);}}}
    }
    @Test public void jsonAndXmlErrorsOnMediaAreNotCachedAsAudio() throws Exception {
        error(70);try(var ignored=client.stream("gone",null,null)){fail();}catch(SubsonicClient.ApiException e){assertEquals(404,e.status);}
        server.enqueue(new MockResponse.Builder().setHeader("Content-Type","text/xml").body("<subsonic-response status=\"failed\"><error code=\"40\" message=\"PRIVATE\"/></subsonic-response>").build());
        try(var ignored=client.cover("private")){fail();}catch(SubsonicClient.ApiException e){assertEquals(401,e.status);assertFalse(e.getMessage().contains("PRIVATE"));}
    }
    @Test public void mediaRedirectDoesNotLeakQueryAuthentication() throws Exception {
        server.enqueue(new MockResponse.Builder().code(302).setHeader("Location","https://other.invalid").build());try(var ignored=client.stream("s",null,null)){fail();}catch(StreamingException e){assertEquals(302,e.status);}assertEquals(1,server.getRequestCount());
    }
    @Test public void providerProbeRequiresTheVitracciaFingerprintAndNeverSendsCredentials() throws Exception {
        server.enqueue(new MockResponse.Builder().body("{\"paths\":{\"/api/v1/auth/login\":{},\"/api/v1/music/albums\":{},\"/api/v1/music/stream/{track_id}\":{}}}").build());
        assertEquals(StreamingProvider.VITRACCIA,StreamingProvider.detect(server.url("/").toString()));RecordedRequest r=take();assertNull(r.getHeaders().get("Authorization"));assertNull(r.getUrl().query());
        server.enqueue(new MockResponse.Builder().body("<html>Subsonic login</html>").build());assertEquals(StreamingProvider.SUBSONIC,StreamingProvider.detect(server.url("/").toString()));assertEquals(StreamingProvider.VITRACCIA,StreamingProvider.saved(null));
    }
    @Test public void requestsMatchTheVersionedProjectContract() throws Exception {
        ok("");client.login();ok(",\"artists\":{}");client.artists(0);ok(",\"albumList2\":{}");client.albums(0);ok(",\"artist\":{}");client.artist("a");ok(",\"album\":{}");client.album("b");ok(",\"song\":{}");client.track("s");ok(",\"searchResult3\":{}");client.search("U2");
        for(String op:List.of("stream","getCoverArt")){server.enqueue(new MockResponse.Builder().setHeader("Content-Type",op.equals("stream")?"audio/mpeg":"image/jpeg").body("binary").build());if(op.equals("stream")){try(var r=client.stream("s","bytes=0-3",null)){assertEquals(200,r.code());}}else{try(var r=client.cover("c")){assertEquals(200,r.code());}}}
        JsonObject spec=JsonParser.parseString(Files.readString(Path.of("..","docs","progetto","interfacce","subsonic.openapi.yaml"))).getAsJsonObject();
        for(int i=0;i<9;i++){RecordedRequest r=take();JsonObject op=spec.getAsJsonObject("paths").getAsJsonObject(r.getUrl().encodedPath()).getAsJsonObject("get");assertNotNull(op);List<String> allowed=new ArrayList<>(List.of("u","t","s","p"));for(var param:op.getAsJsonArray("parameters")){JsonObject p=param.getAsJsonObject();if("query".equals(p.get("in").getAsString())){allowed.add(p.get("name").getAsString());}}assertTrue(allowed.containsAll(r.getUrl().queryParameterNames()));}
    }
    @Test public void restoredStatelessClientNegotiatesOnCatalogAndMediaWithoutExplicitLogin() throws Exception {
        error(41);ok(",\"albumList2\":{\"album\":[]}");client.albums(0);assertNull(take().getUrl().queryParameter("p"));assertNotNull(take().getUrl().queryParameter("p"));
        client.close();client=new SubsonicClient(server.url("/").toString(),"fake","test-pass");error(41);server.enqueue(new MockResponse.Builder().setHeader("Content-Type","audio/mpeg").body("audio").build());
        try(okhttp3.Response r=client.stream("song",null,null)){assertEquals("audio",r.body().string());}assertNull(take().getUrl().queryParameter("p"));assertNotNull(take().getUrl().queryParameter("p"));
    }

}
