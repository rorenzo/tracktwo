package com.poupa.vinylmusicplayer.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

/**
 * Broadcasts exchanged between the components of the app only (state changes of the service, library
 * changes, widget updates).
 *
 * - Sent to the package of the app: another app using the same actions (e.g. Vinyl Music Player installed
 *   next to TrackTwo, PB-001) neither receives them nor sends them to us.
 * - Received by receivers registered as not exported (PB-013): mandatory when targeting Android 14+,
 *   and system broadcasts (e.g. audio becoming noisy) are still delivered to them.
 *
 * Public broadcasts are not sent from here on purpose: audio effect sessions (equalizers) and the
 * "now playing" intents for scrobblers.
 */
public final class InternalBroadcast {
    private InternalBroadcast() {}

    public static void send(@NonNull final Context context, @NonNull final Intent intent) {
        intent.setPackage(context.getPackageName());
        context.sendBroadcast(intent);
    }

    public static void send(@NonNull final Context context, @NonNull final String action) {
        send(context, new Intent(action));
    }

    public static void register(@NonNull final Context context, @NonNull final BroadcastReceiver receiver,
                                @NonNull final IntentFilter filter) {
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
    }
}
