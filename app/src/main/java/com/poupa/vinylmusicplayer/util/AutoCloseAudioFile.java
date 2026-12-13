package com.poupa.vinylmusicplayer.util;

import android.os.ParcelFileDescriptor;
import android.system.ErrnoException;
import android.system.Os;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.kyant.taglib.AudioProperties;
import com.kyant.taglib.AudioPropertiesReadStyle;
import com.kyant.taglib.Metadata;
import com.kyant.taglib.Picture;
import com.kyant.taglib.TagLib;
import com.poupa.vinylmusicplayer.discog.tagging.AudioFormats;
import com.poupa.vinylmusicplayer.discog.tagging.TagValues;

import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Objects;

/**
 * An audio file open for TagLib (PB-048, DEC-015), closed with the object: tags, front cover, audio properties.
 *
 * TagLib (io.github.kyant0:taglib) works on the number of a file descriptor and takes it over: its native code
 * wraps it in a FILE* with fdopen() and closes it with fclose() at the end of every call. Every call therefore gets
 * its own duplicate, detached from Java (dup().detachFd()), and the descriptor of this object stays ours until
 * close(). Passing getFd() would let TagLib close a descriptor that the ParcelFileDescriptor still owns: the second
 * close would hit whatever file got that number meanwhile, and Android's fdsan aborts the app on it.
 * Duplicates share the position in the file, so nothing here relies on it: TagLib seeks, reads use pread.
 *
 * TagLib recognises the format from the extension of the path behind the descriptor (/proc/self/fd), then from
 * the content; a descriptor from MediaStore points to the real file, so the extension is there.
 *
 * Errors: TagLib answers null or false and does not throw. A native library that cannot be loaded (LinkageError)
 * is logged and treated as an unreadable file, so that a library scan goes on with the values of MediaStore.
 */
public class AutoCloseAudioFile implements AutoCloseable {
    private static final String TAG = AutoCloseAudioFile.class.getSimpleName();
    /** Type of the front cover in TagLib's pictures, the same name as in ID3v2 and FLAC */
    static final String FRONT_COVER = "Front Cover";

    @NonNull private final ParcelFileDescriptor descriptor;
    /** Path of the file, for the messages and the extension; not used to open it again */
    @NonNull private final String path;
    @Nullable private TagValues tags;
    private boolean tagsRead;

    private AutoCloseAudioFile(@NonNull final ParcelFileDescriptor descriptor, @NonNull final String path) {
        this.descriptor = descriptor;
        this.path = path;
    }

    /** @param descriptor open on the file, read only or read-write; closed by {@link #close()} */
    @NonNull
    public static AutoCloseAudioFile create(@NonNull final ParcelFileDescriptor descriptor, @NonNull final String path) {
        return new AutoCloseAudioFile(descriptor, path);
    }

    /** One TagLib call on the number of a descriptor, which TagLib takes over and closes */
    private interface TagLibCall<T> {
        T run(int fd);
    }

    /**
     * Runs one TagLib call on its own duplicate of the descriptor (see the class).
     *
     * A duplicate that never reaches the native code would stay open, one per call (a library scan makes thousands
     * and runs out of descriptors). Java evaluates the arguments of a call before initialising the class, and the
     * static initialiser of the binding is what loads the native library: the binding is therefore initialised
     * here first, so that a library that cannot be loaded throws its LinkageError before any duplicate is made.
     * A native method that cannot be linked throws UnsatisfiedLinkError at the call, also before the native code
     * runs: that duplicate is closed here. Any other error may come after the native code took the duplicate, and
     * closing it again would be the double close the class avoids.
     * If TagLib stops before fdopen() (it could not resolve /proc/self/fd), the duplicate stays open until the
     * process ends: an unlikely leak, preferred to the risk of a double close.
     */
    private <T> T callTagLib(@NonNull final TagLibCall<T> call) throws IOException {
        Objects.requireNonNull(TagLib.INSTANCE); // initialises the binding: System.loadLibrary("taglib")
        final int fd = descriptor.dup().detachFd();
        try {
            return call.run(fd);
        } catch (final UnsatisfiedLinkError e) {
            try {
                ParcelFileDescriptor.adoptFd(fd).close();
            } catch (final IOException closeError) {
                e.addSuppressed(closeError);
            }
            throw e;
        }
    }

    /** @return the tags of the file, read once; null when TagLib cannot read the file */
    @Nullable
    public TagValues get() {
        if (!tagsRead) {
            tagsRead = true;
            try {
                final Metadata metadata = callTagLib(fd -> TagLib.getMetadata(fd, false));
                tags = (metadata == null) ? null : new TagValues(metadata.getPropertyMap());
            } catch (IOException | LinkageError e) {
                Log.w(TAG, "Cannot read the tags of " + path, e);
            }
        }
        return tags;
    }

    /** @return the image of the front cover, otherwise of the first picture; null when the file has none */
    @Nullable
    public byte[] getFrontCover() {
        try {
            return frontCover(callTagLib(TagLib::getPictures));
        } catch (IOException | LinkageError e) {
            Log.w(TAG, "Cannot read the pictures of " + path, e);
            return null;
        }
    }

    /**
     * jaudiotagger gave the first picture whatever its type; TagLib gives all of them, so the front cover is
     * chosen when there is one. The binding leaves null slots at the end of the array when it skips a picture
     * without data.
     */
    @Nullable
    private static byte[] frontCover(@Nullable final Picture[] pictures) {
        if (pictures == null) {return null;}
        byte[] first = null;
        for (final Picture picture : pictures) {
            if (picture == null || picture.getData().length == 0) {continue;}
            if (FRONT_COVER.equals(picture.getPictureType())) {return picture.getData();}
            if (first == null) {first = picture.getData();}
        }
        return first;
    }

    /** @return format, bit rate and sample rate of the audio, null when TagLib cannot read the file */
    @Nullable
    public AudioHeader getAudioHeader() {
        try {
            final AudioProperties properties = callTagLib(fd -> TagLib.getAudioProperties(fd, AudioPropertiesReadStyle.Average));
            if (properties == null) {return null;}
            return new AudioHeader(formatName(), properties.getBitrate(), properties.getSampleRate());
        } catch (IOException | LinkageError e) {
            Log.w(TAG, "Cannot read the audio properties of " + path, e);
            return null;
        }
    }

    /** @return the name of the format from the first bytes, after an ID3v2 tag if any; otherwise the extension */
    @NonNull
    private String formatName() {
        byte[] head = readHead(AudioFormats.HEAD_SIZE);
        String name = null;
        if (head != null) {
            final long id3v2Size = AudioFormats.id3v2Size(head);
            if (id3v2Size > 0) {head = read(id3v2Size, AudioFormats.HEAD_SIZE);}
            if (head != null) {name = AudioFormats.name(head);}
        }
        if (name == null) {
            final String fileName = new File(path).getName();
            final int dot = fileName.lastIndexOf('.');
            name = (dot < 0) ? "-" : fileName.substring(dot + 1).toUpperCase(Locale.ROOT);
        }
        return name;
    }

    /** @return the first bytes of the file, fewer if the file is shorter; null on a read error */
    @Nullable
    public byte[] readHead(final int size) {
        return read(0, size);
    }

    /** Positional read (pread): it does not move the position shared with the duplicates given to TagLib */
    @Nullable
    private byte[] read(final long position, final int size) {
        final byte[] buffer = new byte[size];
        int done = 0;
        try {
            while (done < size) {
                final int count = Os.pread(descriptor.getFileDescriptor(), buffer, done, size - done, position + done);
                if (count <= 0) {break;} // end of the file
                done += count;
            }
        } catch (ErrnoException | InterruptedIOException e) {
            Log.w(TAG, "Cannot read " + path, e);
            return null;
        }
        return (done == size) ? buffer : Arrays.copyOf(buffer, done);
    }

    /**
     * Saves the tags: TagLib replaces all the properties of the file with this map, so it must contain the ones
     * to keep (TagValues.edited starts from all of them). Pictures are not properties and stay.
     * @return true when TagLib saved; false when the file is read only, unknown to TagLib or the write failed
     */
    public boolean save(@NonNull final HashMap<String, String[]> properties) {
        tagsRead = false; // read again after the save
        tags = null;
        try {
            return callTagLib(fd -> TagLib.savePropertyMap(fd, properties));
        } catch (IOException | LinkageError e) {
            Log.w(TAG, "Cannot save the tags of " + path, e);
            return false;
        }
    }

    /**
     * Replaces all the pictures of the file with this front cover, or removes them all when null: what the album
     * tag editor did with jaudiotagger (deleteArtworkField, then the new artwork as front cover).
     * @param png the image, in PNG as the editor compresses it
     * @return true when TagLib saved
     */
    public boolean saveFrontCover(@Nullable final byte[] png) {
        final Picture[] pictures = (png == null)
                ? new Picture[0]
                : new Picture[]{new Picture(png, "", FRONT_COVER, "image/png")};
        // TagLib writes the whole tag again with the pictures: the tags are read again after this save too, or the
        // check after a cover-only save (SAFUtil.write without edits) would get the values read before it
        tagsRead = false;
        tags = null;
        try {
            return callTagLib(fd -> TagLib.savePictures(fd, pictures));
        } catch (IOException | LinkageError e) {
            Log.w(TAG, "Cannot save the pictures of " + path, e);
            return false;
        }
    }

    @Override
    public void close() {
        try {
            descriptor.close();
        } catch (IOException e) {
            Log.w(TAG, "Cannot close " + path, e);
        }
    }

    /** What the details of a song show about the audio (jaudiotagger's AudioHeader had the same getters) */
    public static final class AudioHeader {
        @NonNull private final String format;
        private final int bitRate;
        private final int sampleRate;

        AudioHeader(@NonNull final String format, final int bitRate, final int sampleRate) {
            this.format = format;
            this.bitRate = bitRate;
            this.sampleRate = sampleRate;
        }

        @NonNull
        public String getFormat() {return format;}

        /** @return the bit rate in kb/s, average for variable bit rates */
        @NonNull
        public String getBitRate() {return String.valueOf(bitRate);}

        /** @return the sample rate in Hz */
        @NonNull
        public String getSampleRate() {return String.valueOf(sampleRate);}
    }
}
