package com.poupa.vinylmusicplayer.dialogs;

// SPEC-INFO-01: song information from MusicBrainz (PB-044), below the data of the file

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.text.TextUtils;
import android.text.Spanned;
import android.view.View;
import android.view.LayoutInflater;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.widget.NestedScrollView;
import androidx.appcompat.app.AlertDialog;
import androidx.annotation.StringRes;
import androidx.fragment.app.DialogFragment;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.dialogs.base.Dialogs;
import com.poupa.vinylmusicplayer.discog.tagging.MultiValuesTagUtil;
import com.poupa.vinylmusicplayer.model.Album;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.util.AutoCloseAudioFile;
import com.poupa.vinylmusicplayer.musicinfo.MusicInfoRepository;
import com.poupa.vinylmusicplayer.musicinfo.OnlineServices;
import com.poupa.vinylmusicplayer.musicinfo.TrackInfo;
import com.poupa.vinylmusicplayer.util.MusicUtil;
import com.poupa.vinylmusicplayer.util.SAFUtil;

import java.io.File;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/**
 * @author Karim Abou Zeid (kabouzeid), Aidan Follestad (afollestad)
 */
public class SongDetailDialog extends DialogFragment {

    public static final String TAG = SongDetailDialog.class.getSimpleName();

    @NonNull
    public static SongDetailDialog create(@NonNull Song song) {
        SongDetailDialog dialog = new SongDetailDialog();
        Bundle args = new Bundle();
        args.putParcelable("song", song);
        dialog.setArguments(args);
        return dialog;
    }

    // Utility class, to collect and build rich text
    static class HtmlBuilder {
        private final Context context;
        private final StringBuilder stringBuilder = new StringBuilder();

        HtmlBuilder(@NonNull Context context) {
            this.context = context;
        }

        HtmlBuilder append(@NonNull final String text) {
            stringBuilder.append(text);
            return this;
        }

        HtmlBuilder append(@StringRes int stringId) {
            stringBuilder.append(context.getString(stringId));
            return this;
        }

        HtmlBuilder appendLine(@StringRes int labelStringId, @NonNull final String... texts) {
            append(labelStringId).append(": ").append("<b>");
            for (String text : texts) {
                append(text);
            }
            return append("</b>").append("<br/>");
        }

        Spanned build() {
            final String savedText = stringBuilder.toString();
            stringBuilder.setLength(0); // reset for next use
            return Html.fromHtml(savedText);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        final @NonNull Activity context = requireActivity();
        final @NonNull Song song = requireArguments().getParcelable("song");

        // The details in a scrolling frame with the margins of a dialog (PB-048: AlertDialog in place of material-dialogs)
        final View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_file_details, null, false);
        final NestedScrollView scroll = new NestedScrollView(context);
        final int margin = context.getResources().getDimensionPixelSize(R.dimen.md_dialog_frame_margin);
        scroll.setPadding(margin, margin / 2, margin, 0);
        scroll.addView(dialogView);
        final AlertDialog dialog = Dialogs.accent(Dialogs.builder(context)
                .setView(scroll)
                .setTitle(context.getResources().getString(R.string.label_details))
                .setPositiveButton(android.R.string.ok, null)
                .create());
        final TextView filesystemInfo = dialogView.findViewById(R.id.filesystem_info);
        final TextView discographyInfo = dialogView.findViewById(R.id.discography_info);

        HtmlBuilder htmlBuilder = new HtmlBuilder(context);

        // ---- Information from the filesystem
        final File songFile = new File(song.data);
        if (songFile.exists()) {
            htmlBuilder.appendLine(R.string.label_file_path, songFile.getAbsolutePath())
                    .appendLine(R.string.label_file_size,
                            String.format(Locale.getDefault(), "%.2f MB", 1.0 * songFile.length() / 1024 / 1024));
        } else {
            htmlBuilder.appendLine(R.string.label_file_path, "-");
        }

        try (AutoCloseAudioFile audioFile = SAFUtil.loadReadOnlyAudioFile(context, song)) {
            // Read by TagLib (PB-048); a file it cannot read gives the dashes below
            final AutoCloseAudioFile.AudioHeader audioHeader = Objects.requireNonNull(Objects.requireNonNull(audioFile).getAudioHeader());

            htmlBuilder.appendLine(R.string.label_file_format, audioHeader.getFormat())
                    .appendLine(R.string.label_bit_rate, audioHeader.getBitRate(), " kb/s")
                    .appendLine(R.string.label_sampling_rate, audioHeader.getSampleRate(), " Hz");
        } catch (@NonNull Exception | NoSuchMethodError | VerifyError e) {
            htmlBuilder.appendLine(R.string.label_file_format, "-")
                    .appendLine(R.string.label_bit_rate, "- kb/s")
                    .appendLine(R.string.label_sampling_rate, "- Hz");
        }

        filesystemInfo.setText(htmlBuilder.build());

        // ---- Information from the mediastore / discography
        // Date and time in the format of the user's locale, not Date.toString() ("Sun Dec 13 10:27:04 UTC 2026")
        final DateFormat dateFormat = DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM, DateFormat.SHORT);
        Function<Long, String> formatDate = seconds -> dateFormat.format(new Date(1000 * seconds));
        htmlBuilder.appendLine(R.string.label_date_added, formatDate.apply(song.dateAdded));
        htmlBuilder.appendLine(R.string.label_date_modified, formatDate.apply(song.dateModified));
        htmlBuilder.appendLine(R.string.track_number, String.valueOf(song.trackNumber));
        htmlBuilder.appendLine(R.string.disc_number, String.valueOf(song.discNumber));
        htmlBuilder.appendLine(R.string.title, song.getTitle());
        htmlBuilder.appendLine(R.string.artist, MultiValuesTagUtil.infoStringAsArtists(song.artistNames));
        htmlBuilder.appendLine(R.string.album, Album.getTitle(song.albumName));
        htmlBuilder.appendLine(R.string.album_artist, MultiValuesTagUtil.infoStringAsArtists(song.albumArtistNames));
        htmlBuilder.appendLine(R.string.genre, MultiValuesTagUtil.infoStringAsGenres(song.genres));
        htmlBuilder.appendLine(R.string.year, MusicUtil.getYearString(song.year));

        htmlBuilder.appendLine(R.string.label_track_length, MusicUtil.getReadableDurationString(song.duration));

        final String rgTrack = song.replayGainTrack != 0.0f
                ? String.format(Locale.getDefault(), "%s: %.2f dB ", context.getString(R.string.song), song.replayGainTrack)
                : "- ";
        final String rgAlbum = song.replayGainAlbum != 0.0f
                ? String.format(Locale.getDefault(), "%s: %.2f dB ", context.getString(R.string.album), song.replayGainAlbum)
                : "- ";
        htmlBuilder.appendLine(R.string.label_replay_gain, rgTrack, rgAlbum);

        final String rgPeakTrack = song.replayGainPeakTrack != 1.0f
                ? String.format(Locale.getDefault(), "%s: %.2f ", context.getString(R.string.song), song.replayGainPeakTrack)
                : "- ";
        final String rgPeakAlbum = song.replayGainPeakAlbum != 1.0f
                ? String.format(Locale.getDefault(), "%s: %.2f ", context.getString(R.string.album), song.replayGainPeakAlbum)
                : "- ";
        htmlBuilder.appendLine(R.string.label_replay_gain_peak, rgPeakTrack, rgPeakAlbum);
        discographyInfo.setText(htmlBuilder.build());

        // ---- Information from MusicBrainz (PB-044): asked when the dialog opens, if the service is on
        final TextView onlineInfo = dialogView.findViewById(R.id.online_info);
        final String artist = song.artistNames.isEmpty() ? "" : song.artistNames.get(0);
        if (OnlineServices.isAllowedOnDemand(OnlineServices.Service.TRACK_INFO) && !MusicUtil.isArtistNameUnknown(artist)) {
            onlineInfo.setVisibility(View.VISIBLE);
            onlineInfo.setText(R.string.track_info_searching);
            MusicInfoRepository.getInstance(context).loadTrackInfo(song.title, artist, song.duration, info -> {
                if (!isAdded()) {return;}
                onlineInfo.setMovementMethod(LinkMovementMethod.getInstance());
                if (info == TrackInfo.UNAVAILABLE) {
                    onlineInfo.setText(R.string.track_info_unavailable);
                } else {
                    onlineInfo.setText((info == null) ? new HtmlBuilder(context).append(R.string.track_info_not_found).build()
                            : trackInfoText(context, info));
                }
            });
        }

        return dialog;
    }

    @NonNull
    private static Spanned trackInfoText(@NonNull final Context context, @NonNull final TrackInfo info) {
        final HtmlBuilder html = new HtmlBuilder(context);
        if (info.firstReleaseDate != null) {html.appendLine(R.string.label_first_release, info.firstReleaseDate);}
        if (!info.composers.isEmpty()) {html.appendLine(R.string.label_composers, TextUtils.htmlEncode(String.join(", ", info.composers)));}
        if (!info.lyricists.isEmpty()) {html.appendLine(R.string.label_lyricists, TextUtils.htmlEncode(String.join(", ", info.lyricists)));}
        if (!info.producers.isEmpty()) {html.appendLine(R.string.label_producers, TextUtils.htmlEncode(String.join(", ", info.producers)));}
        if (!info.genres.isEmpty()) {html.appendLine(R.string.genre, TextUtils.htmlEncode(String.join(", ", info.genres)));}
        if (!info.isrcs.isEmpty()) {html.appendLine(R.string.label_isrc, String.join(", ", info.isrcs));}
        return html.append("<a href=\"").append(info.url).append("\">MusicBrainz</a>").build();
    }
}
