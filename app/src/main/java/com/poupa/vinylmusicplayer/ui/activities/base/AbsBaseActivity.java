package com.poupa.vinylmusicplayer.ui.activities.base;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;

import com.google.android.material.snackbar.BaseTransientBottomBar;
import com.google.android.material.snackbar.Snackbar;
import com.poupa.vinylmusicplayer.theme.ThemeStore;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.util.PreferenceUtil;
import com.poupa.vinylmusicplayer.util.SafeToast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public abstract class AbsBaseActivity extends AbsThemeActivity {
    public static final int PERMISSION_REQUEST = 100;

    private boolean hadPermissions;
    private String[] permissions;
    private String permissionDeniedMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        permissions = getPermissionsToRequest();
        hadPermissions = hasPermissions();

        setPermissionDeniedMessage(null);
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        // Also when the required permissions were granted before the notification one was ever asked (from the
        // system settings, or kept across a reset of the app data): otherwise it would never be asked (PB-016)
        if (!hasPermissions() || ((permissions != null) && notificationPermissionToAsk())) {
            requestPermissions();
        }
    }

    /** The optional notification permission (Android 13+) is asked once, never again after an answer */
    private boolean notificationPermissionToAsk() {
        return (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                && !PreferenceUtil.getInstance().notificationPermissionAsked()
                && (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED);
    }

    @Override
    protected void onResume() {
        super.onResume();
        final boolean hasPermissions = hasPermissions();
        if (hasPermissions != hadPermissions) {
            hadPermissions = hasPermissions;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                onHasPermissionsChanged(hasPermissions);
            }
        }
    }

    protected void onHasPermissionsChanged(boolean hasPermissions) {
        // implemented by sub classes
    }

    @Nullable
    protected String[] getPermissionsToRequest() {
        return null;
    }

    public View getSnackBarContainer() {
        return getWindow().getDecorView();
    }

    protected void setPermissionDeniedMessage(String message) {
        permissionDeniedMessage = message;
    }

    private String getPermissionDeniedMessage() {
        return permissionDeniedMessage == null ? getString(R.string.permissions_denied) : permissionDeniedMessage;
    }

    /**
     * Asks for the permissions the activity needs (PB-016). The optional notification permission (Android 13+)
     * is asked in the same request only the first time: denying it blocks nothing and is not asked again.
     */
    protected void requestPermissions() {
        if (permissions == null) {return;}
        final List<String> toAsk = new ArrayList<>(Arrays.asList(permissions));
        if (notificationPermissionToAsk()) {
            toAsk.add(Manifest.permission.POST_NOTIFICATIONS);
            PreferenceUtil.getInstance().setNotificationPermissionAsked();
        }
        requestPermissions(toAsk.toArray(new String[0]), PERMISSION_REQUEST);
    }

    /** @return whether the required permissions are granted; optional ones (notifications) do not count */
    protected boolean hasPermissions() {
        if (permissions != null) {
            for (String permission : permissions) {
                if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(final int requestCode, @NonNull final String[] permissions, @NonNull final int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != PERMISSION_REQUEST) {return;}

        // Only the required permissions decide: a denied notification permission is accepted silently
        String deniedRequired = null;
        for (int i = 0; i < permissions.length; i++) {
            final boolean required = (this.permissions != null) && Arrays.asList(this.permissions).contains(permissions[i]);
            if (required && (i < grantResults.length) && (grantResults[i] != PackageManager.PERMISSION_GRANTED)) {
                deniedRequired = permissions[i];
                break;
            }
        }
        if (deniedRequired == null) {
            // Not again when onResume already noticed the grant, nor after a request of the notification alone
            if (!hadPermissions && hasPermissions()) {
                hadPermissions = true;
                onHasPermissionsChanged(true);
            }
            return;
        }

        final String message = getPermissionDeniedMessage();
        try {
            final View container = getSnackBarContainer();
            final Snackbar snackbar = Snackbar.make(container, message, BaseTransientBottomBar.LENGTH_INDEFINITE);
            if (ActivityCompat.shouldShowRequestPermissionRationale(this, deniedRequired)) {
                // Denied once: Android still shows its dialog, so ask again from here
                snackbar.setAction(R.string.action_grant, view -> requestPermissions());
            } else {
                // Denied for good (or by policy): only the settings of the app can grant it now.
                // Back from there, onResume notices the change and loads the library
                snackbar.setAction(R.string.action_settings, view -> {
                    final Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", getPackageName(), null));
                    startActivity(intent);
                });
            }
            snackbar.setActionTextColor(ThemeStore.accentColor(this)).show();
        } catch (final IllegalArgumentException ignored) {
            // Issue #908: No suitable parent found from the given view. Please provide a valid view.
            // The error is thrown from here: Snackbar.findSuitableParent

            // Possible cause: The UI state has changed (i.e. user navigated to another view) and not
            // usable anymore for Snackbar implementation
            SafeToast.show(this, message);
        }
    }
}
