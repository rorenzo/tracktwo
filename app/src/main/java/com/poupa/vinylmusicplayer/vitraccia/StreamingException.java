// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: user-safe failures, without request URLs, credentials or provider-controlled error bodies.
import java.io.IOException;

public class StreamingException extends IOException {
    public final int status;
    public StreamingException(int status, String message) {super(message); this.status = status;}
    public static StreamingException http(int status, String provider) {
        return new StreamingException(status, status == 401 ? "Credenziali non valide o sessione scaduta."
                : status == 403 ? "Accesso non consentito per questo account."
                : status == 404 ? "Contenuto non disponibile."
                : status == 429 ? "Troppe richieste: riprova fra poco."
                : "Il servizio " + provider + " non è disponibile (HTTP " + status + ").");
    }
}
