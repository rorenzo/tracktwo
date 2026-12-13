package com.poupa.vinylmusicplayer.glide.audiocover;

// SPEC-VIT-01: remote sources use the common queue and remain separate from local-file operations.

import com.poupa.vinylmusicplayer.vitraccia.VitracciaManager;
import com.poupa.vinylmusicplayer.vitraccia.VitracciaSong;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Priority;
import com.poupa.vinylmusicplayer.App;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.musicinfo.MusicInfoRepository;
import com.poupa.vinylmusicplayer.musicinfo.OnlineServices;
import com.poupa.vinylmusicplayer.util.MusicUtil;
import com.poupa.vinylmusicplayer.util.OopsHandler;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

/**
 * Cover of a song: tags, MediaStore, image in the folder, then the Cover Art Archive (PB-043, SPEC-INFO-01).
 *
 * @author Karim Abou Zeid (kabouzeid)
 * @author SC (soncaokim)
 */
public class SongCoverFetcher extends AbsCoverFetcher {
    private final SongCover model;
    private volatile boolean isCancelled;

    public SongCoverFetcher(@NonNull final SongCover value) {
        super();
        model = value;
    }

    @Override
    public void loadData(@NonNull final Priority priority, @NonNull final DataCallback<? super InputStream> callback) {
        try {
            if (VitracciaSong.isRemote(model.song)) {
                InputStream remote = VitracciaManager.get(App.getStaticContext()).cover(model.song);
                if (remote != null && !isCancelled) {callback.onDataReady(keep(remote));}
                else {if (remote != null) {remote.close();} callback.onLoadFailed(new IOException("Copertina Vi-Traccia non disponibile."));}
                return;
            }
            final InputStream input = loadData();
            if (input != null) {
                callback.onDataReady(input);
                return;
            }
            final String album = albumOf(model.song);
            final String artist = artistOf(model.song);
            if ((album == null) || (artist == null)
                    || !OnlineServices.isAllowed(App.getStaticContext(), OnlineServices.Service.COVERS)) {
                callback.onLoadFailed(new IOException("Cannot load cover for song"));
                return;
            }
            // Looked up on the image thread of MusicInfoRepository: Glide accepts the answer from there, and its
            // own threads go on decoding the local covers meanwhile
            MusicInfoRepository.getInstance(App.getStaticContext()).findAlbumCover(album, artist, () -> isCancelled, file -> {
                if (isCancelled || (file == null)) {
                    callback.onLoadFailed(new IOException("No cover for song, also online"));
                    return;
                }
                try {
                    callback.onDataReady(keep(new FileInputStream(file)));
                } catch (final FileNotFoundException e) {
                    callback.onLoadFailed(e); // removed from the cache meanwhile
                }
            });
        } catch (final Exception e) {
            OopsHandler.collectStackTrace(e);
            callback.onLoadFailed(e);
        }
    }

    /** Synchronous: the local sources, then a cover already downloaded, never the network (media session) */
    @Nullable
    public InputStream loadData() {
        if (VitracciaSong.isRemote(model.song)) {
            InputStream cached = VitracciaManager.get(App.getStaticContext()).cachedCover(model.song);
            return cached == null ? null : keep(cached);
        }
        InputStream input = loadCoverFromAudioTags(model.song);
        if (input == null) {
            input = loadCoverFromMediaStore(model.song);
        }
        if (input == null) {
            input = loadCoverFromFolderImage(new File(model.song.data));
        }
        if (input == null) {
            input = loadDownloadedCover();
        }
        return input;
    }

    @Nullable
    private InputStream loadDownloadedCover() {
        final String album = albumOf(model.song);
        final String artist = artistOf(model.song);
        if ((album == null) || (artist == null)) {return null;}
        final File file = MusicInfoRepository.getInstance(App.getStaticContext()).cachedAlbumCover(album, artist);
        if (file == null) {return null;}
        try {
            return keep(new FileInputStream(file));
        } catch (final FileNotFoundException e) {
            return null;
        }
    }

    /** @return the album of the song, null if unknown: an album without name cannot be looked up */
    @Nullable
    public static String albumOf(@NonNull final Song song) {
        final String album = song.albumName;
        return ((album == null) || album.trim().isEmpty() || MusicUtil.isAlbumNameUnknown(album)) ? null : album;
    }

    /** @return the artist of the album (album artist, else first artist), null if unknown */
    @Nullable
    public static String artistOf(@NonNull final Song song) {
        final String artist = !song.albumArtistNames.isEmpty() ? song.albumArtistNames.get(0)
                : (!song.artistNames.isEmpty() ? song.artistNames.get(0) : null);
        return ((artist == null) || artist.trim().isEmpty() || MusicUtil.isArtistNameUnknown(artist)) ? null : artist;
    }

    @Override
    public void cancel() {
        isCancelled = true;
    }
}
