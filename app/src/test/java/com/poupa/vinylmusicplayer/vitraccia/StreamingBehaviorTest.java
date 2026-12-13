// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poupa.vinylmusicplayer.model.Song;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import mockwebserver3.MockWebServer;
import mockwebserver3.MockResponse;
import mockwebserver3.Dispatcher;
import mockwebserver3.RecordedRequest;
import okhttp3.Call;
import okhttp3.Response;
import org.junit.Test;
import static org.junit.Assert.*;

/** VER-018: context preservation and source-neutral voice queues. */
public class StreamingBehaviorTest {
    private static JsonObject json(String value){return JsonParser.parseString(value).getAsJsonObject();}
    private static Song song(String id,String title,String artist,String album){return VitracciaSong.from(json("{\"id\":\""+id+"\",\"title\":\""+title+"\",\"artist_name\":\""+artist+"\",\"album_name\":\""+album+"\"}"),"profile-test");}
    @Test public void backRestoresSearchResultsAndExactScrollAnchor(){
        StreamingNavigation nav=new StreamingNavigation();nav.root(StreamingNavigation.Kind.ARTISTS,"Artisti");nav.scroll(23,-17);
        var search=new StreamingNavigation.Page(StreamingNavigation.Kind.SEARCH,"","Ricerca");search.query="U2";search.data=json("{\"tracks\":[]}");nav.push(search);nav.scroll(8,-31);
        nav.push(new StreamingNavigation.Page(StreamingNavigation.Kind.ALBUM,"album","Album"));assertEquals("Artisti › Ricerca › Album",nav.breadcrumb());assertTrue(nav.back());assertSame(search,nav.current());assertEquals("U2",nav.current().query);assertEquals(8,nav.current().position);assertEquals(-31,nav.current().top);assertNotNull(nav.current().data);
        assertTrue(nav.back());assertEquals(23,nav.current().position);assertFalse(nav.back());
    }
    @Test public void switchingRootsPreservesIndependentLists(){
        StreamingNavigation nav=new StreamingNavigation();nav.current().data=json("{\"items\":[1]}");nav.scroll(40,-5);nav.root(StreamingNavigation.Kind.ALBUMS,"Album");nav.scroll(7,-2);nav.root(StreamingNavigation.Kind.ARTISTS,"Artisti");assertEquals(40,nav.current().position);assertNotNull(nav.current().data);nav.root(StreamingNavigation.Kind.ALBUMS,"Album");assertEquals(7,nav.current().position);
    }
    @Test public void processStatePersistsOnlyPathQueryAndAnchors(){
        StreamingNavigation nav=new StreamingNavigation();var page=new StreamingNavigation.Page(StreamingNavigation.Kind.SEARCH,"","Ricerca");page.query="U2";page.data=json("{\"rich_catalog_should_stay_out\":true}");nav.push(page);nav.scroll(14,-60);
        String saved=nav.save();assertFalse(saved.contains("rich_catalog"));var restored=StreamingNavigation.restore(saved);assertEquals("U2",restored.current().query);assertEquals(14,restored.current().position);assertNull(restored.current().data);assertTrue(restored.back());assertFalse(restored.back());
        assertEquals(StreamingNavigation.Kind.ARTISTS,StreamingNavigation.restore("broken").current().kind);
    }
    @Test public void artistVoiceWithoutStructuredExtrasResolvesAllOfU2(){
        var songs=List.of(song("1","One","U2","Achtung Baby"),song("2","Beautiful Day","U2","All That"),song("3","Other","Other Artist","Other"));
        assertEquals(2,VoiceSelection.local(songs,new VoiceSelection.Query("U2",null,null,null,null)).size());assertEquals(2,VoiceSelection.local(songs,new VoiceSelection.Query("U2",VoiceSelection.Focus.ARTIST,"","","")).size());
    }
    @Test public void structuredTitleAlbumAndArtistConstraintsAreCombined(){
        var songs=List.of(song("1","One","U2","Achtung Baby"),song("2","One","Other","Achtung Baby"),song("3","Different","U2","Achtung Baby"),song("4","One","U2","Compilation"));
        var selected=VoiceSelection.local(songs,new VoiceSelection.Query("One by U2",VoiceSelection.Focus.SONG,"U2","Achtung Baby","One"));assertEquals(1,selected.size());assertEquals(songs.get(0),selected.get(0));
    }
    @Test public void accentsAndPunctuationDoNotBreakNamesAndExactTitleHasPrecedence(){
        var songs=List.of(song("1","Jóga","Björk","Homogenic"),song("2","Other","Joga","Other"));
        assertEquals(songs.get(0),VoiceSelection.local(songs,new VoiceSelection.Query("joga",null,null,null,null)).get(0));assertTrue(VoiceSelection.same("Björk","bjork"));assertEquals(2,VoiceSelection.local(songs,new VoiceSelection.Query(null,null,null,null,null)).size());
    }
    private static final class FakeClient implements StreamingClient {
        final AtomicInteger albums=new AtomicInteger();
        @Override public JsonObject search(String q){return json("{\"artists\":[{\"id\":\"u2\",\"name\":\"U2\"}],\"albums\":[],\"tracks\":[]}");}
        @Override public JsonObject artist(String id){return json("{\"artist\":{\"id\":\"u2\",\"name\":\"U2\"},\"albums\":[{\"id\":\"a\"},{\"id\":\"b\"}]}");}
        @Override public JsonObject album(String id){albums.incrementAndGet();return json("{\"tracks\":[{\"id\":\"shared\",\"title\":\"One\",\"artist_id\":\"u2\",\"artist_name\":\"U2\"},{\"id\":\""+id+"\",\"title\":\"Song\",\"artist_id\":\"u2\"},{\"id\":\"other\",\"title\":\"Other Artist\",\"artist_id\":\"other\"}]}");}
        @Override public JsonObject login(){return new JsonObject();}@Override public JsonObject artists(int offset){return new JsonObject();}@Override public JsonObject albums(int offset){return new JsonObject();}@Override public JsonObject track(String id){return new JsonObject();}
        @Override public Response stream(String id,String range,Consumer<Call> observe)throws IOException{throw new IOException();}@Override public Response cover(String id)throws IOException{throw new IOException();}@Override public void logout(){}@Override public void close(){}
    }
    @Test public void remoteArtistQueuesEveryAlbumDeduplicatesAndExcludesOtherArtists()throws Exception{
        FakeClient client=new FakeClient();List<Song> songs=RemoteVoiceSearch.resolve(client,"profile-test",new VoiceSelection.Query("U2",null,null,null,null),()->false);assertEquals(2,client.albums.get());assertEquals(3,songs.size());assertTrue(songs.stream().allMatch(VitracciaSong::isRemote));assertFalse(songs.stream().anyMatch(s->VitracciaSong.track(s.data).equals("other")));
    }
    @Test public void cancelledVoiceStopsBeforeFetchingAnotherAlbum()throws Exception{
        FakeClient client=new FakeClient();try{RemoteVoiceSearch.artist(client,"profile-test","u2",()->client.albums.get()>0);fail();}catch(InterruptedIOException expected){assertEquals(1,client.albums.get());}
    }
    @Test public void autoMediaIdsRoundTripReservedCharactersWithoutAuthenticatedUrls(){
        String value=StreamingMediaId.create("profile-test","track","id/a?b&c","album /?",100);var item=StreamingMediaId.parse(value);assertEquals("id/a?b&c",item.id());assertEquals("album /?",item.album());assertEquals(100,item.offset());assertFalse(value.contains("password"));assertFalse(StreamingMediaId.online(null));
    }
    @Test public void cancellationUnblocksOnlyTheOwningVoiceRequest()throws Exception{
        try(MockWebServer server=new MockWebServer()){
            CountDownLatch started=new CountDownLatch(1);server.setDispatcher(new Dispatcher(){@Override public MockResponse dispatch(RecordedRequest r){if(r.getUrl().encodedPath().endsWith("getArtist.view")){started.countDown();return new MockResponse.Builder().headersDelay(5,TimeUnit.SECONDS).body("{}").build();}return new MockResponse.Builder().setHeader("Content-Type","audio/mpeg").body("audio").build();}});server.start();
            try(SubsonicClient client=new SubsonicClient(server.url("/").toString(),"fake","test-pass")){
                var worker=Executors.newSingleThreadExecutor();var owner=new StreamingRequestScope.Owner();try{
                    var result=worker.submit(()->{try(var scope=new StreamingRequestScope(owner)){client.artist("u2");return false;}catch(IOException cancelled){return true;}});
                    assertTrue(started.await(2,TimeUnit.SECONDS));try(Response stream=client.stream("song",null,null)){owner.cancel();assertTrue(result.get(2,TimeUnit.SECONDS));assertEquals("audio",stream.body().string());}
                }finally{owner.cancel();owner.finish();worker.shutdownNow();}
            }
        }
    }
}
