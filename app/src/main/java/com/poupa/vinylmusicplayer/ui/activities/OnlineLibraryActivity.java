// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.ui.activities;

// SPEC-VIT-01: provider-neutral library with an explicit hierarchy and persistent Back context.
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.databinding.ActivityVitracciaBinding;
import com.poupa.vinylmusicplayer.databinding.SlidingMusicPanelLayoutBinding;
import com.poupa.vinylmusicplayer.glide.GlideApp;
import com.poupa.vinylmusicplayer.glide.VinylGlideExtension;
import com.poupa.vinylmusicplayer.helper.MusicPlayerRemote;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.theme.ThemeStore;
import com.poupa.vinylmusicplayer.ui.activities.base.AbsSlidingMusicPanelActivity;
import com.poupa.vinylmusicplayer.vitraccia.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class OnlineLibraryActivity extends AbsSlidingMusicPanelActivity {
    public static class BrowserState extends ViewModel {
        public StreamingNavigation navigation = new StreamingNavigation();
        public String profile, label;
        public boolean initialized;
    }
    private record Row(String type, JsonObject data, String profile) {}
    private ActivityVitracciaBinding binding;
    private BrowserState model;
    private final ExecutorService worker = Executors.newFixedThreadPool(2);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final RowsAdapter adapter = new RowsAdapter();
    private List<Row> rows = List.of();
    private int generation;
    private boolean loading, destroyed, rendering, serviceReady;
    private Runnable pendingSearch;
    private Future<?> lookup;
    private com.poupa.vinylmusicplayer.vitraccia.StreamingRequestScope.Owner requestOwner;
    private List<Song> pendingQueue;
    private int pendingPosition;

    @Override protected View createContentView() {
        SlidingMusicPanelLayoutBinding panel = createSlidingMusicPanel();
        binding = ActivityVitracciaBinding.inflate(getLayoutInflater(), panel.contentContainer, true); return panel.getRoot();
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setDrawUnderStatusbar(); setStatusbarColorAuto(); setNavigationbarColorAuto(); setTaskDescriptionColorAuto();
        model = new ViewModelProvider(this).get(BrowserState.class);
        if (!model.initialized) {
            model.navigation = StreamingNavigation.restore(state == null ? null : state.getString("online_navigation"));
            model.profile = state == null ? null : state.getString("online_profile"); model.initialized = true;
        }
        binding.toolbar.setBackgroundColor(ThemeStore.primaryColor(this)); setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {getSupportActionBar().setDisplayHomeAsUpEnabled(true); getSupportActionBar().setTitle(R.string.streaming_online);}
        binding.list.setLayoutManager(new LinearLayoutManager(this)); binding.list.setAdapter(adapter);
        binding.artists.setOnClickListener(v -> root(StreamingNavigation.Kind.ARTISTS));
        binding.albums.setOnClickListener(v -> root(StreamingNavigation.Kind.ALBUMS));
        binding.more.setOnClickListener(v -> {remember(); load(true);});
        binding.search.setIconifiedByDefault(false); binding.search.setQueryHint(getString(R.string.vitraccia_search));
        android.widget.EditText query = binding.search.findViewById(androidx.appcompat.R.id.search_src_text);
        if (query != null) {query.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(120)});}
        binding.search.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String query) {if (!rendering) {search(query, 0); binding.search.clearFocus();} return true;}
            @Override public boolean onQueryTextChange(String query) {if (!rendering) {search(query, 400);} return true;}
        });
    }
    @Override protected void onResume() {
        super.onResume(); cancelLookup(); int expected = generation; busy(true);
        worker.execute(() -> {
            try {
                VitracciaManager.Session session = VitracciaManager.get(this).session();
                runOnUiThread(() -> {
                    if (destroyed || generation != expected) {return;}
                    if (model.profile != null && !model.profile.equals(session.profile)) {model.navigation = new StreamingNavigation();}
                    model.profile = session.profile; model.label = session.provider.label;
                    if (getSupportActionBar() != null) {getSupportActionBar().setTitle(model.label);}
                    display();
                });
            } catch (IOException error) {failure(expected, error);}
        });
    }
    @Override protected void onPause() {remember(); super.onPause();}
    @Override protected void reload() { /* A local MediaStore refresh must not reset remote navigation. */ }
    private void root(StreamingNavigation.Kind kind) {
        if (model.profile == null) {return;}
        remember(); cancelLookup(); model.navigation.root(kind, getString(kind == StreamingNavigation.Kind.ARTISTS ? R.string.streaming_artists : R.string.streaming_albums)); display();
    }
    private void remember() {
        if (model == null || binding == null) {return;}
        LinearLayoutManager layout = (LinearLayoutManager) binding.list.getLayoutManager();
        int first = layout.findFirstVisibleItemPosition(); View view = layout.findViewByPosition(first);
        if (first >= 0 && view != null) {model.navigation.scroll(first, view.getTop() - binding.list.getPaddingTop());}
    }
    private void cancelLookup() {++generation; if (requestOwner != null) {requestOwner.cancel(); requestOwner = null;} if (pendingSearch != null) {handler.removeCallbacks(pendingSearch);} if (lookup != null) {lookup.cancel(true);}}
    private void busy(boolean busy) {loading = busy; binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE); binding.more.setEnabled(!busy);}
    @MainThread private void search(String text, int delay) {
        remember(); cancelLookup();
        StreamingNavigation.Page page = model.navigation.current();
        if (text.trim().isEmpty()) {
            if (page.kind == StreamingNavigation.Kind.SEARCH) {model.navigation.back(); display();}
            return;
        }
        if (page.kind != StreamingNavigation.Kind.SEARCH) {
            page = new StreamingNavigation.Page(StreamingNavigation.Kind.SEARCH, "", getString(R.string.streaming_search_section)); model.navigation.push(page);
        }
        page.query = text.trim(); page.data = null; page.position = 0; page.top = 0;
        busy(true); binding.more.setVisibility(View.GONE); binding.status.setText(R.string.vitraccia_loading);
        pendingSearch = () -> load(false); handler.postDelayed(pendingSearch, delay);
    }
    private void display() {
        StreamingNavigation.Page page = model.navigation.current();
        if (page.title.isEmpty()) {page.title = getString(page.kind == StreamingNavigation.Kind.ARTISTS ? R.string.streaming_artists : R.string.streaming_albums);}
        rendering = true;
        binding.search.setQuery(page.kind == StreamingNavigation.Kind.SEARCH ? page.query : "", false);
        rendering = false;
        binding.artists.setSelected(model.navigation.rootKind() == StreamingNavigation.Kind.ARTISTS);
        binding.albums.setSelected(model.navigation.rootKind() == StreamingNavigation.Kind.ALBUMS);
        binding.breadcrumb.setText(model.navigation.breadcrumb());
        if (page.data == null) {load(false);} else {render(page);}
    }
    @MainThread private void load(boolean append) {
        if (pendingSearch != null) {handler.removeCallbacks(pendingSearch);}
        StreamingNavigation.Page page = model.navigation.current(); int expected = ++generation;
        var owner = new com.poupa.vinylmusicplayer.vitraccia.StreamingRequestScope.Owner(); requestOwner = owner;
        String query = page.query;
        int offset = append && page.data != null ? (int) VitracciaSong.number(page.data, "next_offset") : 0;
        busy(true); binding.status.setText(R.string.vitraccia_loading);
        lookup = worker.submit(() -> {
            try (var scope = new com.poupa.vinylmusicplayer.vitraccia.StreamingRequestScope(owner)) {
                VitracciaManager.Session session = VitracciaManager.get(this).session();
                if (!session.profile.equals(model.profile)) {throw new IOException("Il collegamento streaming è cambiato.");}
                JsonObject result = switch (page.kind) {
                    case ARTISTS -> session.client.artists(offset);
                    case ALBUMS -> session.client.albums(offset);
                    case ARTIST -> session.client.artist(page.id);
                    case ALBUM -> session.client.album(page.id);
                    case SEARCH -> session.client.search(query, offset);
                };
                runOnUiThread(() -> {
                    if (destroyed || generation != expected || model.navigation.current() != page) {return;}
                    if (append && page.data != null) {
                        for (String key : List.of("items", "artists", "albums", "tracks")) {
                            JsonArray old = SubsonicClient.array(page.data, key), added = SubsonicClient.array(result, key);
                            if (!old.isEmpty()) {old.addAll(added); result.add(key, old);}
                        }
                    }
                    page.data = result; render(page);
                });
            } catch (IOException | RuntimeException error) {failure(expected, error);}
            finally {owner.finish();}
        });
    }
    private void failure(int expected, Exception error) {
        runOnUiThread(() -> {
            if (destroyed || generation != expected) {return;}
            busy(false); rows = List.of(); adapter.submitList(rows); binding.more.setVisibility(View.GONE);
            binding.status.setText(error instanceof StreamingException || error.getMessage() != null && error.getMessage().startsWith("Configura")
                    ? error.getMessage() : getString(R.string.vitraccia_connection_failed));
        });
    }
    private void section(List<Row> result, JsonObject data, String field, String type, boolean header) {
        JsonArray array = SubsonicClient.array(data, field);
        if (header && !array.isEmpty()) {
            JsonObject title = new JsonObject(); title.addProperty("id", "header:" + type);
            title.addProperty("name", getString(type.equals("artist") ? R.string.streaming_artists : type.equals("album") ? R.string.streaming_albums : R.string.streaming_songs));
            result.add(new Row("header", title, model.profile));
        }
        for (JsonElement value : array) {
            if (value.isJsonObject() && !VitracciaSong.text(value.getAsJsonObject(), "id").isEmpty()) {result.add(new Row(type, value.getAsJsonObject(), model.profile));}
        }
    }
    private void render(StreamingNavigation.Page page) {
        busy(false); binding.breadcrumb.setText(model.navigation.breadcrumb());
        List<Row> result = new ArrayList<>();
        switch (page.kind) {
            case ARTISTS -> section(result, page.data, "items", "artist", false);
            case ALBUMS -> section(result, page.data, "items", "album", false);
            case ARTIST -> section(result, page.data, "albums", "album", false);
            case ALBUM -> section(result, page.data, "tracks", "track", false);
            case SEARCH -> {section(result, page.data, "artists", "artist", true); section(result, page.data, "albums", "album", true); section(result, page.data, "tracks", "track", true);}
        }
        rows = result;
        adapter.submitList(new ArrayList<>(result), () -> {
            if (!destroyed && model.navigation.current() == page) {((LinearLayoutManager) binding.list.getLayoutManager()).scrollToPositionWithOffset(page.position, page.top);}
        });
        binding.status.setText(result.isEmpty() ? getString(R.string.vitraccia_empty) : page.kind == StreamingNavigation.Kind.SEARCH ? getString(R.string.vitraccia_results, page.query) : page.title);
        boolean more = page.data.has("has_more") && page.data.get("has_more").isJsonPrimitive() && page.data.get("has_more").getAsBoolean();
        binding.more.setVisibility(more ? View.VISIBLE : View.GONE);
    }
    @MainThread private void open(Row row) {
        if (loading || !rows.contains(row) || row.type.equals("header")) {return;}
        remember();
        if (row.type.equals("track")) {
            List<Song> queue = new ArrayList<>(); int selected = 0;
            for (Row candidate : rows) {
                if (candidate == row) {selected = queue.size();}
                if (candidate.type.equals("track")) {queue.add(VitracciaSong.from(candidate.data, candidate.profile));}
            }
            if (serviceReady) {play(queue, selected);} else {pendingQueue = queue; pendingPosition = selected;}
            return;
        }
        cancelLookup(); model.navigation.push(new StreamingNavigation.Page(row.type.equals("artist") ? StreamingNavigation.Kind.ARTIST : StreamingNavigation.Kind.ALBUM,
                VitracciaSong.text(row.data, "id"), VitracciaSong.text(row.data, "name"))); display();
    }
    @MainThread private void play(List<Song> queue, int position) {
        if (!destroyed) {worker.execute(() -> {
            try {VitracciaManager.get(this).forReference(queue.get(position).data); MusicPlayerRemote.openQueue(queue, position, true);}
            catch (IOException ignored) { /* The account was disconnected after this selection. */ }
        });}
    }
    @Override public void onServiceConnected() {super.onServiceConnected(); serviceReady = true; if (pendingQueue != null) {play(pendingQueue, pendingPosition); pendingQueue = null;}}
    @Override public void onServiceDisconnected() {serviceReady = false; super.onServiceDisconnected();}
    @Override public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(Menu.NONE, Menu.FIRST, Menu.NONE, R.string.streaming_retry);
        menu.add(Menu.NONE, R.id.nav_settings, Menu.NONE, R.string.vitraccia_settings); return true;
    }
    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == Menu.FIRST) {remember(); cancelLookup(); model.navigation.current().data = null; load(false); return true;}
        if (item.getItemId() == android.R.id.home) {getOnBackPressedDispatcher().onBackPressed(); return true;}
        if (item.getItemId() == R.id.nav_settings) {startActivity(new Intent(this, VitracciaSettingsActivity.class)); return true;}
        return super.onOptionsItemSelected(item);
    }
    @Override public boolean handleBackPress() {
        if (super.handleBackPress()) {return true;}
        remember(); cancelLookup();
        if (model.navigation.back()) {display(); return true;}
        return false;
    }
    @Override protected void onSaveInstanceState(@NonNull Bundle out) {
        remember(); out.putString("online_navigation", model.navigation.save()); out.putString("online_profile", model.profile); super.onSaveInstanceState(out);
    }
    @Override protected String[] getPermissionsToRequest() {return null;}
    @Override protected void onDestroy() {destroyed = true; cancelLookup(); handler.removeCallbacksAndMessages(null); worker.shutdownNow(); super.onDestroy();}
    private int dp(int value) {return Math.round(value * getResources().getDisplayMetrics().density);}
    private final class RowsAdapter extends ListAdapter<Row, RowHolder> {
        RowsAdapter() {super(new DiffUtil.ItemCallback<>() {
            @Override public boolean areItemsTheSame(@NonNull Row a, @NonNull Row b) {return a.type.equals(b.type) && a.profile.equals(b.profile) && VitracciaSong.text(a.data, "id").equals(VitracciaSong.text(b.data, "id"));}
            @Override public boolean areContentsTheSame(@NonNull Row a, @NonNull Row b) {return a.data.equals(b.data);}
        });}
        @NonNull @Override public RowHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            LinearLayout row = new LinearLayout(OnlineLibraryActivity.this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(8), dp(12), dp(8)); row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)); row.setMinimumHeight(dp(72));
            ImageView image = new ImageView(OnlineLibraryActivity.this); image.setScaleType(ImageView.ScaleType.CENTER_CROP); row.addView(image, new LinearLayout.LayoutParams(dp(48), dp(48)));
            LinearLayout labels = new LinearLayout(OnlineLibraryActivity.this); labels.setOrientation(LinearLayout.VERTICAL); labels.setPadding(dp(12), 0, 0, 0);
            TextView title = new TextView(OnlineLibraryActivity.this); title.setTextSize(16); title.setMaxLines(2);
            TextView subtitle = new TextView(OnlineLibraryActivity.this); subtitle.setTextSize(13); subtitle.setMaxLines(2);
            labels.addView(title); labels.addView(subtitle); row.addView(labels, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            return new RowHolder(row, image, title, subtitle);
        }
        @Override public void onBindViewHolder(@NonNull RowHolder holder, int position) {
            Row row = getItem(position); boolean header = row.type.equals("header");
            holder.title.setText(VitracciaSong.text(row.data, row.type.equals("track") ? "title" : "name"));
            holder.title.setTypeface(null, header ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            holder.image.setVisibility(header ? View.GONE : View.VISIBLE); holder.subtitle.setVisibility(header ? View.GONE : View.VISIBLE);
            holder.itemView.setOnClickListener(header ? null : v -> open(row)); holder.itemView.setClickable(!header);
            if (!header) {
                String artist = VitracciaSong.text(row.data, "artist_name");
                holder.subtitle.setText(artist.isEmpty() ? getString(row.type.equals("track") ? R.string.streaming_songs : row.type.equals("album") ? R.string.streaming_albums : R.string.streaming_artists) : artist);
                JsonObject cover = row.data.deepCopy(); if (!row.type.equals("track")) {cover.addProperty("title", VitracciaSong.text(row.data, "name"));}
                if (VitracciaSong.text(cover, "cover_art").isEmpty() && !VitracciaSong.text(cover, "album_cover_art").isEmpty()) {cover.add("cover_art", cover.get("album_cover_art"));}
                Song song = VitracciaSong.from(cover, row.profile); GlideApp.with(OnlineLibraryActivity.this).load(VinylGlideExtension.getSongModel(song)).songOptions(song).into(holder.image);
            }
        }
    }
    private static final class RowHolder extends RecyclerView.ViewHolder {
        final ImageView image; final TextView title, subtitle;
        RowHolder(View view, ImageView image, TextView title, TextView subtitle) {super(view); this.image = image; this.title = title; this.subtitle = subtitle;}
    }
}
