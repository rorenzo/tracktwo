package com.poupa.vinylmusicplayer.musicinfo;

import android.content.Context;

import androidx.annotation.NonNull;

import com.poupa.vinylmusicplayer.util.PreferenceUtil;

/**
 * The switch of each online service (PB-041, SPEC-INFO-01).
 *
 * A service may send a request only if its own switch is on and the network choice of the user (always, only
 * Wi-Fi, never) allows it at that moment. The identification on MusicBrainz has no switch: it runs only for the
 * services that need it, so it stops with them.
 */
public final class OnlineServices {
    private OnlineServices() {}

    /** One entry per service; the key is the one of its switch in the settings (res/xml/pref_online_services.xml) */
    public enum Service {
        /** Artist biographies and album descriptions from Wikipedia (PB-030) */
        WIKIPEDIA(PreferenceUtil.ONLINE_WIKIPEDIA),
        /** Artist images from Wikimedia Commons (PB-045) */
        ARTIST_IMAGES(PreferenceUtil.ONLINE_ARTIST_IMAGES),
        /** Missing album covers from the Cover Art Archive (PB-043) */
        COVERS(PreferenceUtil.ONLINE_COVERS),
        /** Lyrics from LRCLIB (PB-042) */
        LYRICS(PreferenceUtil.ONLINE_LYRICS),
        /** Song information from MusicBrainz (PB-044) */
        TRACK_INFO(PreferenceUtil.ONLINE_TRACK_INFO);

        @NonNull
        public final String preferenceKey;

        Service(@NonNull final String preferenceKey) {
            this.preferenceKey = preferenceKey;
        }
    }

    /** @return whether the service may send a request now */
    public static boolean isAllowed(@NonNull final Context context, @NonNull final Service service) {
        return isAllowed(PreferenceUtil.getInstance().isOnlineServiceEnabled(service.preferenceKey),
                PreferenceUtil.isAllowedToDownloadMetadata(context));
    }

    /**
     * @return whether the service may send a request asked explicitly by the user (a menu item): the switch must
     * be on and the network not excluded, but "only Wi-Fi" does not block it, as in Vinyl. It is also the hard
     * gate of MusicInfoRepository: with the switch off or "never", no request leaves the phone
     */
    public static boolean isAllowedOnDemand(@NonNull final Service service) {
        return isAllowed(PreferenceUtil.getInstance().isOnlineServiceEnabled(service.preferenceKey),
                !PreferenceUtil.isMetadataDownloadNever());
    }

    /** Both conditions are needed: a switch on does not override a network choice of "never" */
    static boolean isAllowed(final boolean switchOn, final boolean networkAllowed) {
        return switchOn && networkAllowed;
    }
}
