// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: normalized catalog and authenticated bytes, independent of the detected provider.
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.function.Consumer;
import okhttp3.Call;
import okhttp3.Response;

public interface StreamingClient extends AutoCloseable {
    JsonObject login() throws IOException;
    JsonObject artists(int offset) throws IOException;
    JsonObject albums(int offset) throws IOException;
    JsonObject artist(String id) throws IOException;
    JsonObject album(String id) throws IOException;
    JsonObject track(String id) throws IOException;
    JsonObject search(String query) throws IOException;
    default JsonObject search(String query, int offset) throws IOException {return search(query);}
    Response stream(String id, String range, Consumer<Call> observe) throws IOException;
    Response cover(String id) throws IOException;
    void logout() throws IOException;
    @Override void close();
}
