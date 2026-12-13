// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer;

// VER-019: runs the actual Activities and renderer, without test-only changes to production components.
import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

public final class LayoutSmokeInstrumentation extends Instrumentation {
    private File directory;
    private Bundle arguments;
    private String voiceTitle, voiceArtist;
    private final List<String> checks = new ArrayList<>();
    @Override public void onCreate(Bundle args) {super.onCreate(args); arguments = args == null ? Bundle.EMPTY : args; start();}
    private Activity open(String name) {
        Activity activity = startActivitySync(new Intent().setClassName(getTargetContext(), "com.poupa.vinylmusicplayer.ui.activities." + name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        waitForIdleSync(); return activity;
    }
    private void capture(String name) throws Exception {
        waitForIdleSync();
        // TCG can leave a platform ANR dialog after first boot. Record/dismiss it before inspecting app pixels.
        var root=getUiAutomation().getRootInActiveWindow();
        if(root!=null && !root.findAccessibilityNodeInfosByText("System UI").isEmpty()) {
            for(var wait:root.findAccessibilityNodeInfosByText("Wait")){if(wait.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)){checks.add("platform_system_ui_wait");}}
        }
        Thread.sleep(1500); waitForIdleSync();
        Bitmap screenshot = getUiAutomation().takeScreenshot();
        if (screenshot == null) {throw new AssertionError("No screenshot: " + name);}
        try (FileOutputStream stream = new FileOutputStream(new File(directory, name + ".png"))) {screenshot.compress(Bitmap.CompressFormat.PNG, 100, stream);} finally {screenshot.recycle();}
    }
    private static void collect(View view, List<TextView> result) {
        if (view instanceof TextView text) {result.add(text);}
        if (view instanceof ViewGroup group) {for (int i = 0; i < group.getChildCount(); i++) {collect(group.getChildAt(i), result);}}
    }
    private void fullText(Activity activity, String expected) {
        List<TextView> views = new ArrayList<>(); collect(activity.getWindow().getDecorView(), views);
        TextView match = null; for (TextView view : views) {if (view.getText().toString().equals(expected)) {match = view; break;}}
        if (match == null || match.getLayout() == null) {throw new AssertionError("Missing layout for expected text");}
        var layout = match.getLayout();
        for (int line = 0; line < layout.getLineCount(); line++) {
            if (layout.getEllipsisCount(line) != 0 || layout.getLineWidth(line) > match.getWidth() - match.getCompoundPaddingLeft() - match.getCompoundPaddingRight() + 2) {throw new AssertionError("Clipped text: " + expected);}
        }
        if (layout.getHeight() > match.getHeight() - match.getCompoundPaddingTop() - match.getCompoundPaddingBottom() + 2) {throw new AssertionError("Clipped text height: " + expected);}
        checks.add("complete_text:" + expected);
    }
    private void contrast(Activity activity) {
        android.util.TypedValue value=new android.util.TypedValue();activity.getTheme().resolveAttribute(R.attr.cardBackgroundColor,value,true);
        int card=value.resourceId!=0?activity.getColor(value.resourceId):value.data;
        if(android.graphics.Color.alpha(card)!=255){card=android.graphics.Color.WHITE;}
        for(int id:new int[]{R.id.fork_on_github,R.id.changelog,R.id.licenses,R.id.intro,R.id.author_github,R.id.buy_me_beer}){
            com.google.android.material.button.MaterialButton button=activity.findViewById(id);
            int background=button.getBackgroundTintList()==null?card:androidx.core.graphics.ColorUtils.compositeColors(button.getBackgroundTintList().getColorForState(button.getDrawableState(),card),card);
            double ratio=androidx.core.graphics.ColorUtils.calculateContrast(button.getCurrentTextColor(),background);
            if(ratio<4.5){throw new AssertionError("Button text contrast below 4.5: "+ratio);}
        }
        checks.add("about_button_text_contrast_at_least_4.5");
    }
    private static ScrollView scroll(View view) {
        if (view instanceof ScrollView found) {return found;}
        if (view instanceof ViewGroup group) {for (int i=0;i<group.getChildCount();i++){ScrollView found=scroll(group.getChildAt(i));if(found!=null){return found;}}}
        return null;
    }
    private void bottom(Activity activity) {runOnMainSync(() -> {ScrollView scroll = scroll(activity.getWindow().getDecorView()); if (scroll != null) {scroll.fullScroll(View.FOCUS_DOWN);}}); waitForIdleSync();}

    private void await(java.util.function.BooleanSupplier ready, String step) throws Exception {
        long deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(90);
        while(System.nanoTime()<deadline){java.util.concurrent.atomic.AtomicBoolean ok=new java.util.concurrent.atomic.AtomicBoolean();runOnMainSync(()->ok.set(ready.getAsBoolean()));if(ok.get()){waitForIdleSync();return;}Thread.sleep(150);}
        throw new AssertionError("Timeout: "+step);
    }
    private androidx.recyclerview.widget.RecyclerView rows(Activity activity){return activity.findViewById(R.id.list);}
    private void loaded(Activity activity) throws Exception {await(()->activity.findViewById(R.id.progress).getVisibility()!=View.VISIBLE && rows(activity).getAdapter().getItemCount()>0 && rows(activity).getChildCount()>0,"catalog loaded");Thread.sleep(400);waitForIdleSync();}
    private String crumb(Activity activity){return ((TextView)activity.findViewById(R.id.breadcrumb)).getText().toString();}
    private void streaming() throws Exception {
        // Input is copied to the private test device file; never embedded in an APK or emitted in a result.
        File input=new File(getTargetContext().getFilesDir(),"streaming-smoke.json");
        com.google.gson.JsonObject config=com.google.gson.JsonParser.parseString(new String(java.nio.file.Files.readAllBytes(input.toPath()),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();input.delete();
        Activity settings=open("VitracciaSettingsActivity");
        await(()->settings.findViewById(R.id.connect).isEnabled(),"settings ready");
        runOnMainSync(()->{((TextView)settings.findViewById(R.id.server)).setText(config.get("server").getAsString());((TextView)settings.findViewById(R.id.username)).setText(config.get("username").getAsString());((TextView)settings.findViewById(R.id.password)).setText(config.get("password").getAsString());settings.findViewById(R.id.connect).performClick();});
        await(()->settings.findViewById(R.id.connect).isEnabled(),"account verified");
        if(com.poupa.vinylmusicplayer.vitraccia.VitracciaManager.get(getTargetContext()).config()==null){throw new AssertionError("Connection not saved: "+((TextView)settings.findViewById(R.id.status)).getText());}
        checks.add("settings_real_login_and_encrypted_save");runOnMainSync(settings::finish);
        Activity library=open("VitracciaActivity");loaded(library);capture("library-artists");
        String root=crumb(library);runOnMainSync(()->rows(library).getChildAt(0).performClick());loaded(library);String artist=crumb(library);if(artist.equals(root)){throw new AssertionError("Artist level missing");}capture("library-artist-albums");
        runOnMainSync(()->rows(library).getChildAt(0).performClick());loaded(library);if(crumb(library).equals(artist)){throw new AssertionError("Album level missing");}capture("library-album-tracks");
        runOnMainSync(()->rows(library).getChildAt(0).performClick());
        await(()->com.poupa.vinylmusicplayer.vitraccia.VitracciaSong.isRemote(com.poupa.vinylmusicplayer.helper.MusicPlayerRemote.getCurrentSong()) && com.poupa.vinylmusicplayer.helper.MusicPlayerRemote.isPlaying(),"remote audio started");
        var played=com.poupa.vinylmusicplayer.helper.MusicPlayerRemote.getCurrentSong();voiceTitle=played.title;voiceArtist=played.artistNames.isEmpty()?"":played.artistNames.get(0);
        Thread.sleep(800);runOnMainSync(com.poupa.vinylmusicplayer.helper.MusicPlayerRemote::pauseSong);checks.add("remote_playback_and_pause");
        runOnMainSync(()->((androidx.activity.ComponentActivity)library).getOnBackPressedDispatcher().onBackPressed());waitForIdleSync();
        if(!crumb(library).equals(artist)){throw new AssertionError("Back lost artist context");}
        runOnMainSync(()->((androidx.activity.ComponentActivity)library).getOnBackPressedDispatcher().onBackPressed());waitForIdleSync();if(!crumb(library).equals(root)){throw new AssertionError("Back lost root context");}checks.add("artist_album_track_back_hierarchy");
        runOnMainSync(()->((androidx.appcompat.widget.SearchView)library.findViewById(R.id.search)).setQuery("a",true));loaded(library);String searched=crumb(library);capture("library-search");
        androidx.recyclerview.widget.RecyclerView list=rows(library);
        java.util.concurrent.atomic.AtomicInteger selected=new java.util.concurrent.atomic.AtomicInteger(-1);
        runOnMainSync(()->{for(int j=0;j<list.getChildCount();j++){View child=list.getChildAt(j);if(child.isEnabled() && list.getChildAdapterPosition(child)>0){selected.set(j);break;}}if(selected.get()>=0){list.getChildAt(selected.get()).performClick();}});
        loaded(library);
        if(!crumb(library).equals(searched)){runOnMainSync(()->((androidx.activity.ComponentActivity)library).getOnBackPressedDispatcher().onBackPressed());waitForIdleSync();}
        if(!"a".equals(((androidx.appcompat.widget.SearchView)library.findViewById(R.id.search)).getQuery().toString())){throw new AssertionError("Search query lost on Back");}checks.add("search_query_preserved");
        var monitor=addMonitor(library.getClass().getName(),null,false);
        runOnMainSync(library::recreate);
        Activity recreated=waitForMonitorWithTimeout(monitor,30000);removeMonitor(monitor);
        if(recreated==null){throw new AssertionError("Activity recreation missing");}loaded(recreated);
        if(!"a".equals(((androidx.appcompat.widget.SearchView)recreated.findViewById(R.id.search)).getQuery().toString())){throw new AssertionError("Search lost after recreation");}
        checks.add("search_survives_activity_recreation");
        runOnMainSync(recreated::finish);
        browser();
    }
    private void browser() throws Exception {
        var connected=new java.util.concurrent.CountDownLatch(1);var children=new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.atomic.AtomicReference<android.support.v4.media.MediaBrowserCompat> ref=new java.util.concurrent.atomic.AtomicReference<>();
        java.util.concurrent.atomic.AtomicReference<java.util.List<android.support.v4.media.MediaBrowserCompat.MediaItem>> result=new java.util.concurrent.atomic.AtomicReference<>();
        runOnMainSync(()->{var browser=new android.support.v4.media.MediaBrowserCompat(getTargetContext(),new android.content.ComponentName(getTargetContext(),com.poupa.vinylmusicplayer.service.MusicService.class),new android.support.v4.media.MediaBrowserCompat.ConnectionCallback(){@Override public void onConnected(){connected.countDown();}},null);ref.set(browser);browser.connect();});
        try{
            if(!connected.await(45,java.util.concurrent.TimeUnit.SECONDS)){throw new AssertionError("Media browser connection failed");}
            runOnMainSync(()->ref.get().subscribe(ref.get().getRoot(),new android.support.v4.media.MediaBrowserCompat.SubscriptionCallback(){@Override public void onChildrenLoaded(String parent,java.util.List<android.support.v4.media.MediaBrowserCompat.MediaItem> items){result.set(items);children.countDown();}}));
            if(!children.await(45,java.util.concurrent.TimeUnit.SECONDS) || result.get().stream().noneMatch(item->com.poupa.vinylmusicplayer.vitraccia.StreamingMediaId.online(item.getMediaId()))){throw new AssertionError("Provider missing from media browser root");}checks.add("media_browser_provider_with_phone_ui_closed");
            var controller=new android.support.v4.media.session.MediaControllerCompat(getTargetContext(),ref.get().getSessionToken());
            // A freshly bound service can still be restoring its queue; voice must work without prior session metadata.
            String title=voiceTitle, artist=voiceArtist;
            var matches=new java.util.concurrent.CountDownLatch(1);var found=new java.util.concurrent.atomic.AtomicBoolean();
            runOnMainSync(()->ref.get().search(title,null,new android.support.v4.media.MediaBrowserCompat.SearchCallback(){@Override public void onSearchResult(String query,Bundle extras,java.util.List<android.support.v4.media.MediaBrowserCompat.MediaItem> items){found.set(items.stream().anyMatch(android.support.v4.media.MediaBrowserCompat.MediaItem::isPlayable));matches.countDown();}@Override public void onError(String query,Bundle extras){matches.countDown();}}));
            if(!matches.await(90,java.util.concurrent.TimeUnit.SECONDS)||!found.get()){throw new AssertionError("Media browser search failed");}checks.add("media_browser_remote_search");
            Bundle voice=new Bundle();voice.putString(android.provider.MediaStore.EXTRA_MEDIA_FOCUS,android.provider.MediaStore.Audio.Media.ENTRY_CONTENT_TYPE);voice.putString(android.provider.MediaStore.EXTRA_MEDIA_TITLE,title);if(artist!=null){voice.putString(android.provider.MediaStore.EXTRA_MEDIA_ARTIST,artist);}
            var connecting=new java.util.concurrent.CountDownLatch(1);
            var callback=new android.support.v4.media.session.MediaControllerCompat.Callback(){@Override public void onPlaybackStateChanged(android.support.v4.media.session.PlaybackStateCompat state){if(state!=null && state.getState()==android.support.v4.media.session.PlaybackStateCompat.STATE_CONNECTING){connecting.countDown();}}};
            runOnMainSync(()->{controller.registerCallback(callback,new android.os.Handler(android.os.Looper.getMainLooper()));controller.getTransportControls().prepareFromSearch(title,voice);});
            if(!connecting.await(30,java.util.concurrent.TimeUnit.SECONDS)){throw new AssertionError("Voice prepare command not received");}
            await(()->controller.getPlaybackState()!=null && controller.getPlaybackState().getState()==android.support.v4.media.session.PlaybackStateCompat.STATE_PAUSED && controller.getMetadata()!=null && title.equals(controller.getMetadata().getString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_TITLE)),"voice prepared metadata and paused state");
            checks.add("voice_prepare_metadata_without_starting_audio");
            runOnMainSync(()->controller.getTransportControls().playFromSearch(title,voice));
            await(()->controller.getPlaybackState()!=null && controller.getPlaybackState().getState()==android.support.v4.media.session.PlaybackStateCompat.STATE_PLAYING,"voice search playback");
            runOnMainSync(()->controller.getTransportControls().pause());
            await(()->controller.getPlaybackState().getState()==android.support.v4.media.session.PlaybackStateCompat.STATE_PAUSED,"voice pause");checks.add("media_session_voice_prepare_play_and_pause");controller.unregisterCallback(callback);
        }finally{runOnMainSync(()->ref.get().disconnect());}
    }
    @Override public void onStart() {
        Bundle result = new Bundle(); directory = new File(getTargetContext().getFilesDir(), "layout-smoke"); directory.mkdirs();
        try {
            if ("streaming".equals(arguments.getString("mode"))) {
                try {streaming();} finally {com.poupa.vinylmusicplayer.vitraccia.VitracciaManager.get(getTargetContext()).disconnect();}
                result.putString("checks",String.join("\n",checks)); result.putString("result","PASS");finish(Activity.RESULT_OK,result);return;
            }
            Activity about = open("AboutActivity");
            runOnMainSync(() -> {contrast(about);fullText(about, getTargetContext().getString(R.string.app_name)); fullText(about, getTargetContext().getString(R.string.app_payoff)); fullText(about, getTargetContext().getString(R.string.about_description));});
            capture("about-top");
            runOnMainSync(() -> {View support=about.findViewById(R.id.buy_me_beer); if(support!=null){support.requestRectangleOnScreen(new android.graphics.Rect(0,0,support.getWidth(),support.getHeight()),true);}});
            capture("about-support"); bottom(about); capture("about-bottom");
            runOnMainSync(() -> {fullText(about,getTargetContext().getString(R.string.about_buy_beer));fullText(about,getTargetContext().getString(R.string.about_developer_github)); about.finish();});
            Activity settings = open("VitracciaSettingsActivity"); capture("streaming-settings-top"); bottom(settings); capture("streaming-settings-bottom");
            runOnMainSync(() -> {fullText(settings,getTargetContext().getString(R.string.vitraccia_settings));fullText(settings,getTargetContext().getString(R.string.vitraccia_settings_explanation));fullText(settings,getTargetContext().getString(R.string.vitraccia_connect));fullText(settings,getTargetContext().getString(R.string.vitraccia_disconnect));settings.finish();});
            result.putString("checks", String.join("\n",checks)); result.putString("result","PASS"); finish(Activity.RESULT_OK,result);
        } catch (Throwable failure) {result.putString("checks",String.join("\n",checks));result.putString("result","FAIL");result.putString("error",failure.getClass().getSimpleName()+": "+failure.getMessage());finish(Activity.RESULT_CANCELED,result);}
    }
}
