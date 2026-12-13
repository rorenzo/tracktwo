package com.poupa.vinylmusicplayer.discog.tagging;

import android.content.Context;

import androidx.annotation.NonNull;

import com.poupa.vinylmusicplayer.App;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.util.AutoCloseAudioFile;
import com.poupa.vinylmusicplayer.util.OopsHandler;
import com.poupa.vinylmusicplayer.util.SAFUtil;
import com.poupa.vinylmusicplayer.util.SafeToast;

import java.io.File;
import java.util.Locale;
import java.util.Map;

/**
 * @author SC (soncaokim)
 */

public class TagExtractor {
    public static void extractTags(@NonNull Song song) {
        final Context context = App.getStaticContext();
        try (AutoCloseAudioFile audio = SAFUtil.loadReadOnlyAudioFile(context, song)){
            // Tags read by TagLib (PB-048); null when the file cannot be opened or TagLib does not know its format
            final TagValues tags = (audio == null) ? null : audio.get();
            if (tags == null) {
                // Cannot get the audio content
                SafeToast.show(context, context.getString(R.string.saf_read_failed, song.data));
                return;
            }
            // Override with metadata extracted from the file ourselves.
            // An MP3 file without tags keeps the values of MediaStore, as with jaudiotagger: for MP3 files it fell
            // back from an empty ID3v2 tag to ID3v1, and with neither it did not override anything
            if (!(tags.isEmpty() && isMp3(song.data))) {
                song.albumName = tags.text(FieldKey.ALBUM, song.albumName);
                song.artistNames = tags.names(FieldKey.ARTIST);
                song.albumArtistNames = tags.names(FieldKey.ALBUM_ARTIST);
                song.title = tags.text(FieldKey.TITLE, song.title);

                song.genres = tags.genres();

                song.discNumber = tags.number(FieldKey.DISC_NO, song.discNumber);
                song.trackNumber = tags.number(FieldKey.TRACK, song.trackNumber);
                song.year = tags.year(song.year);
            }

            if (song.title.isEmpty()) {
                // fallback to use the file name
                song.title = new File(song.data).getName();
            }

            Map<String, Float> replayGain = ReplayGainTagExtractor.parseTags(tags);
            if (replayGain.isEmpty()) {
                replayGain = ReplayGainTagExtractor.parseLameHeader(audio.readHead(ReplayGainTagExtractor.LAME_HEADER_END));
            }
            ReplayGainTagExtractor.ReplayGainValues rgValues = ReplayGainTagExtractor.toValues(replayGain);
            song.replayGainAlbum = rgValues.album;
            song.replayGainTrack = rgValues.track;
            song.replayGainPeakAlbum = rgValues.peakAlbum;
            song.replayGainPeakTrack = rgValues.peakTrack;
        } catch (@NonNull Exception | LinkageError e) {
            OopsHandler.collectStackTrace(e);
        }
    }

    /** jaudiotagger chose its MP3 reader from the extension of the file */
    private static boolean isMp3(@NonNull final String path) {
        return path.toLowerCase(Locale.ROOT).endsWith(".mp3");
    }
}
