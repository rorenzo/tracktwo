package com.poupa.vinylmusicplayer.helper;

import android.app.SearchManager;
import android.os.Bundle;
import android.provider.MediaStore;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.poupa.vinylmusicplayer.discog.Discography;
import com.poupa.vinylmusicplayer.loader.GenreLoader;
import com.poupa.vinylmusicplayer.loader.PlaylistSongLoader;
import com.poupa.vinylmusicplayer.loader.SongLoader;
import com.poupa.vinylmusicplayer.model.Song;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Karim Abou Zeid (kabouzeid)
 * @author SC (soncaokim)
 */
public class SearchQueryHelper {
    @NonNull
    public static ArrayList<Song> getSongs(@NonNull final Bundle extras) {
        Bundle safe = extras == null ? Bundle.EMPTY : extras;
        String focus = safe.getString(MediaStore.EXTRA_MEDIA_FOCUS, "");
        com.poupa.vinylmusicplayer.vitraccia.VoiceSelection.Focus kind = MediaStore.Audio.Artists.ENTRY_CONTENT_TYPE.equals(focus)
                ? com.poupa.vinylmusicplayer.vitraccia.VoiceSelection.Focus.ARTIST : MediaStore.Audio.Albums.ENTRY_CONTENT_TYPE.equals(focus)
                ? com.poupa.vinylmusicplayer.vitraccia.VoiceSelection.Focus.ALBUM : MediaStore.Audio.Media.ENTRY_CONTENT_TYPE.equals(focus)
                ? com.poupa.vinylmusicplayer.vitraccia.VoiceSelection.Focus.SONG : com.poupa.vinylmusicplayer.vitraccia.VoiceSelection.Focus.ANY;
        return new ArrayList<>(com.poupa.vinylmusicplayer.vitraccia.VoiceSelection.local(
                Discography.getInstance().getAllSongs(SongLoader.getSortOrder()),
                new com.poupa.vinylmusicplayer.vitraccia.VoiceSelection.Query(safe.getString(SearchManager.QUERY, ""), kind,
                        safe.getString(MediaStore.EXTRA_MEDIA_ARTIST, ""), safe.getString(MediaStore.EXTRA_MEDIA_ALBUM, ""), safe.getString(MediaStore.EXTRA_MEDIA_TITLE, ""))));
    }

    @NonNull
    public static List<? extends Song> getSongs(
            @Nullable final String focus,
            @NonNull final Bundle extras) {
        // First try known search metrics Genre and Playlist
        if (focus != null) {
            if (focus.equals(MediaStore.Audio.Playlists.ENTRY_CONTENT_TYPE)) {
                // Ignore Android L deprecation by using direct constant as recommended by
                // https://developer.android.com/guide/components/intents-common
                final String playlist = extras
                        .getString("android.intent.extra.playlist");
                if (playlist != null) {
                    return PlaylistSongLoader.getPlaylistSongList(playlist);
                }
            } else if (focus.equals(MediaStore.Audio.Genres.ENTRY_CONTENT_TYPE)) {
                // Ignore Android L deprecation by using direct constant as recommended by
                // https://developer.android.com/guide/components/intents-common
                final String genre = extras
                        .getString("android.intent.extra.genre");
                if (genre != null) {
                    return GenreLoader.getGenreSongsByName(genre);
                }
            }
        }
        // Otherwise do a generic match on all known songs on the phone
        return getSongs(extras);
    }
}
