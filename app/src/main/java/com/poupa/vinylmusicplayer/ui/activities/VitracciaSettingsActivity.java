// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.ui.activities;

// SPEC-VIT-01: an explicit save verifies credentials/catalog without embedding the development account.
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.databinding.ActivityVitracciaSettingsBinding;
import com.poupa.vinylmusicplayer.ui.activities.base.AbsBaseActivity;
import com.poupa.vinylmusicplayer.vitraccia.VitracciaManager;
import com.poupa.vinylmusicplayer.vitraccia.VitracciaVault;
import com.poupa.vinylmusicplayer.vitraccia.StreamingClient;
import com.poupa.vinylmusicplayer.vitraccia.StreamingProvider;
import com.poupa.vinylmusicplayer.vitraccia.StreamingException;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class VitracciaSettingsActivity extends AbsBaseActivity {
    private ActivityVitracciaSettingsBinding binding;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile StreamingClient probe;
    private boolean destroyed;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityVitracciaSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot()); setDrawUnderStatusbar(); setStatusbarColorAuto(); setNavigationbarColorAuto();
        binding.toolbar.setBackgroundColor(com.poupa.vinylmusicplayer.theme.ThemeStore.primaryColor(this));
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {getSupportActionBar().setDisplayHomeAsUpEnabled(true);}
        // The generic connection title is long; let it wrap with the user's font scale.
        binding.toolbar.post(() -> {
            for (int i=0;i<binding.toolbar.getChildCount();i++) {
                android.view.View child=binding.toolbar.getChildAt(i);
                if (child instanceof android.widget.TextView title && title.getText().toString().contentEquals(binding.toolbar.getTitle())) {
                    title.setSingleLine(false); title.setMaxLines(4); title.setEllipsize(null);
                }
            }
        });
        busy(true);
        worker.execute(() -> {
            try {
                VitracciaVault.Config config = VitracciaManager.get(this).config();
                runOnUiThread(() -> {
                    if (destroyed) {return;}
                    if (config != null) {
                        binding.server.setText(config.server); binding.username.setText(config.username);
                        binding.password.setText(config.password);
                        binding.status.setText(getString(R.string.streaming_configured, StreamingProvider.saved(config.provider).label));
                    }
                    busy(false);
                });
            } catch (IOException error) {finishWork(error.getMessage());}
        });
        binding.connect.setOnClickListener(v -> connect());
        binding.disconnect.setOnClickListener(v -> {
            busy(true);
            worker.execute(() -> {
                VitracciaManager.get(this).disconnect();
                runOnUiThread(() -> {if (!destroyed) {binding.password.setText(""); busy(false); binding.status.setText(R.string.vitraccia_not_configured);}});
            });
        });
        binding.clearCache.setOnClickListener(v -> {
            busy(true);
            worker.execute(() -> {
                try {VitracciaManager.get(this).clearCache(); finishWork(getString(R.string.vitraccia_cache_cleared));}
                catch (IOException error) {finishWork(error.getMessage());}
            });
        });
    }
    private void connect() {
        final VitracciaVault.Config candidate;
        try {candidate = new VitracciaVault.Config(binding.server.getText().toString(), binding.username.getText().toString(), binding.password.getText().toString());}
        catch (IllegalArgumentException error) {binding.status.setText(error.getMessage()); return;}
        busy(true); binding.status.setText(R.string.vitraccia_connecting);
        worker.execute(() -> {
            StreamingProvider provider = StreamingProvider.detect(candidate.server);
            if (Thread.currentThread().isInterrupted()) {return;}
            StreamingClient client = provider.client(candidate.server, candidate.username, candidate.password);
            probe = client;
            try {
                client.login(); client.albums(0);
                candidate.provider = provider.key();
                if (!Thread.currentThread().isInterrupted()) {VitracciaManager.get(this).save(candidate);}
                finishWork(getString(R.string.streaming_connected, provider.label));
            } catch (IOException error) {finishWork(error instanceof StreamingException ? error.getMessage() : getString(R.string.vitraccia_connection_failed));}
            finally {try {client.logout();} catch (IOException ignored) {} client.close(); probe = null;}
        });
    }
    private void busy(boolean busy) {
        binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.connect.setEnabled(!busy); binding.disconnect.setEnabled(!busy); binding.clearCache.setEnabled(!busy);
        binding.server.setEnabled(!busy); binding.username.setEnabled(!busy); binding.password.setEnabled(!busy);
    }
    private void finishWork(String message) {runOnUiThread(() -> {if (!destroyed) {busy(false); binding.status.setText(message);}});}
    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {getOnBackPressedDispatcher().onBackPressed(); return true;}
        return super.onOptionsItemSelected(item);
    }
    @Override protected void onDestroy() {destroyed = true; if (probe != null) {probe.close();} worker.shutdownNow(); super.onDestroy();}
}
