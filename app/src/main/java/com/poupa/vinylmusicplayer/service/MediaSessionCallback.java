package com.poupa.vinylmusicplayer.service;

import static com.poupa.vinylmusicplayer.service.MusicService.CYCLE_REPEAT;
import static com.poupa.vinylmusicplayer.service.MusicService.TAG;
import static com.poupa.vinylmusicplayer.service.MusicService.TOGGLE_FAVORITE;
import static com.poupa.vinylmusicplayer.service.MusicService.TOGGLE_SHUFFLE;

import android.content.Intent;
import android.os.Bundle;
import android.provider.MediaStore;
import android.support.v4.media.session.MediaSessionCompat;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;

import com.poupa.vinylmusicplayer.discog.Discography;
import com.poupa.vinylmusicplayer.helper.ShuffleHelper;
import com.poupa.vinylmusicplayer.loader.AlbumLoader;
import com.poupa.vinylmusicplayer.loader.ArtistLoader;
import com.poupa.vinylmusicplayer.loader.LastAddedLoader;
import com.poupa.vinylmusicplayer.loader.SongLoader;
import com.poupa.vinylmusicplayer.loader.TopAndRecentlyPlayedTracksLoader;
import com.poupa.vinylmusicplayer.model.Album;
import com.poupa.vinylmusicplayer.model.Artist;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.provider.StaticPlaylist;
import com.poupa.vinylmusicplayer.util.MusicUtil;

import java.util.ArrayList;

public final class MediaSessionCallback extends MediaSessionCompat.Callback {
    private final MusicService musicService;

    MediaSessionCallback(MusicService musicService) {
        this.musicService = musicService;
    }

    @Override
    public void onPlay() {
        musicService.cancelPendingSearch(); musicService.play();
    }

    @Override
    public void onPlayFromMediaId(String mediaId, Bundle extras) {
        select(mediaId, true);
    }

    private void select(String mediaId, boolean start) {
        if (mediaId == null) {return;}
        if (com.poupa.vinylmusicplayer.vitraccia.StreamingMediaId.online(mediaId) || mediaId.startsWith(OnlineMediaController.LOCAL_SEARCH)) {
            musicService.playOnlineMedia(mediaId, start); return;
        }
        musicService.cancelPendingSearch();

        final String musicId = BrowsableMediaIDHelper.extractMusicID(mediaId);
        final long itemId = !TextUtils.isEmpty(musicId) ? Long.parseLong(musicId) : -1;
        final String category = BrowsableMediaIDHelper.extractCategory(mediaId);

        final ArrayList<Song> songs = new ArrayList<>();
        int startPosition = 0;

        if (category.equals(BrowsableMediaIDHelper.MEDIA_ID_ARTIST_SHUFFLE)) {
            // Same as the shuffle action of the artist page: the shuffle mode is turned on
            final ArrayList<Song> artistSongs = ArtistLoader.getArtist(itemId).getSongs();
            // The random start position cannot be picked in an empty list
            if (artistSongs.isEmpty()) {return;}
            musicService.openQueue(artistSongs, MusicService.RANDOM_START_POSITION_ON_SHUFFLE, start, MusicService.SHUFFLE_MODE_SHUFFLE);
            if (start) {musicService.play();}
            return;
        }

        if (category.equals(BrowsableMediaIDHelper.MEDIA_ID_MUSICS_BY_SHUFFLE)) {
            songs.addAll(Discography.getInstance().getAllSongs(null));
            ShuffleHelper.makeShuffleList(songs, -1);
        } else {
            if (category.startsWith(BrowsableMediaIDHelper.MEDIA_ID_MUSICS_BY_QUEUE)) {
                songs.addAll(musicService.getPlayingQueue());
            } else if (category.startsWith(BrowsableMediaIDHelper.MEDIA_ID_MUSICS_BY_LAST_ADDED)) {
                songs.addAll(LastAddedLoader.getLastAddedSongs());
            } else if (category.startsWith(BrowsableMediaIDHelper.MEDIA_ID_MUSICS_BY_HISTORY)) {
                songs.addAll(TopAndRecentlyPlayedTracksLoader.getRecentlyPlayedTracks(musicService));
            } else if (category.startsWith(BrowsableMediaIDHelper.MEDIA_ID_MUSICS_BY_NOT_RECENTLY_PLAYED)) {
                songs.addAll(TopAndRecentlyPlayedTracksLoader.getNotRecentlyPlayedTracks(musicService));
            } else if (category.startsWith(BrowsableMediaIDHelper.MEDIA_ID_MUSICS_BY_TOP_TRACKS)) {
                songs.addAll(TopAndRecentlyPlayedTracksLoader.getTopTracks(musicService));
            } else if (category.startsWith(BrowsableMediaIDHelper.MEDIA_ID_MUSICS_BY_PLAYLIST)) {
                final String playlistIdStr = BrowsableMediaIDHelper.extractSubCategoryFromCategory(category);
                final long playlistId = !TextUtils.isEmpty(playlistIdStr) ? Long.parseLong(playlistIdStr) : -1;
                final StaticPlaylist playlist = StaticPlaylist.getPlaylist(playlistId);
                if (playlist != null) {
                    songs.addAll(playlist.asSongs());
                }
            } else if (category.startsWith(BrowsableMediaIDHelper.MEDIA_ID_MUSICS_BY_ALBUM)) {
                final String albumIdStr = BrowsableMediaIDHelper.extractSubCategoryFromCategory(category);
                final long albumId = !TextUtils.isEmpty(albumIdStr) ? Long.parseLong(albumIdStr) : -1;
                Album album = AlbumLoader.getAlbum(albumId);
                songs.addAll(album.songs);
            }
            startPosition = Math.max(MusicUtil.indexOfSongInList(songs, itemId), 0);
        }

        musicService.openQueue(songs, startPosition, start);
        if (start) {musicService.play();}
    }

    /**
     * Inspired by <a href="https://developer.android.com/guide/topics/media-apps/interacting-with-assistant">...</a>
     */
    @Override
    public void onPlayFromSearch(String query, Bundle extras) {
        musicService.playFromSearch(query, extras, true);
    }

    @Override public void onPrepareFromSearch(String query, Bundle extras) {musicService.playFromSearch(query, extras, false);}
    @Override public void onPrepareFromMediaId(String id, Bundle extras) {
        select(id, false);
    }

    @Override
    public void onPause() {
        musicService.pause();
    }

    @Override
    public void onSkipToNext() {
        musicService.cancelPendingSearch(); musicService.playNextSong(true);
    }

    @Override
    public void onSkipToPrevious() {
        musicService.cancelPendingSearch(); musicService.back(true);
    }

    @Override
    public void onStop() {
        musicService.quit();
    }

    @Override
    public void onSeekTo(long pos) {
        musicService.seek((int) pos);
    }

    @Override
    public boolean onMediaButtonEvent(Intent mediaButtonEvent) {
        return MediaButtonIntentReceiver.handleIntent(musicService, mediaButtonEvent);
    }

    @Override
    public void onCustomAction(@NonNull String action, Bundle extras) {
        switch (action) {
            case CYCLE_REPEAT:
                musicService.cycleRepeatMode();
                musicService.updateMediaSessionPlaybackState();
                break;

            case TOGGLE_SHUFFLE:
                musicService.toggleShuffle();
                musicService.updateMediaSessionPlaybackState();
                break;

            case TOGGLE_FAVORITE:
                MusicUtil.toggleFavorite(musicService, musicService.getCurrentSong());
                musicService.updateMediaSessionPlaybackState();
                break;

            default:
                Log.d(TAG, "Unsupported action: " + action);
                break;
        }
    }
}
