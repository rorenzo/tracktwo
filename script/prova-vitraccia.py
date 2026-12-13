#!/usr/bin/env python3
# TrackTwo - Copyright (C) 2026 rorenzo. Free software under the GNU GPL v3 or later: see LICENSE.txt.
"""VER-017: read-only Vi-Traccia probe; report contains no credentials, tokens or library titles.

python3 -I script/prova-vitraccia.py --base-url https://server.example --credentials docs/vittraccia.secret
The local credential file has two non-empty lines: username/email, then password.
Login, token rotation and logout affect only the temporary session used by this probe.
"""
import argparse
import base64
import datetime
import hashlib
import json
from pathlib import Path
import time
import urllib.error
import urllib.parse
import urllib.request


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", required=True)
    parser.add_argument("--credentials", type=Path, required=True)
    parser.add_argument("--report", type=Path, default=Path("dist/vitraccia/prova-servizio.json"))
    args = parser.parse_args()
    base = args.base_url.rstrip("/")
    parsed = urllib.parse.urlsplit(base)
    if parsed.scheme != "https" or parsed.username or parsed.password or parsed.query or parsed.fragment:
        parser.error("Serve un URL HTTPS senza credenziali, query o frammenti.")
    lines = [line.strip() for line in args.credentials.read_text().splitlines() if line.strip()]
    if len(lines) != 2:
        parser.error("Il file locale deve contenere due righe non vuote: utente e password.")
    report = {"date_utc": datetime.datetime.now(datetime.timezone.utc).isoformat(), "checks": []}
    checks = report["checks"]
    opener = urllib.request.build_opener(NoRedirect)

    def request(label, route, token=None, form=None, body=None, headers=None, cap=3_000_000):
        h = {"User-Agent": "TrackTwo/1.0 (+https://github.com/rorenzo/TrackTwo)", **(headers or {})}
        if token:
            h["Authorization"] = "Bearer " + token
        data = None
        if form is not None:
            data = urllib.parse.urlencode(form).encode()
            h["Content-Type"] = "application/x-www-form-urlencoded"
        if body is not None:
            data = json.dumps(body).encode()
            h["Content-Type"] = "application/json"
        try:
            try:
                response = opener.open(urllib.request.Request(base + route, data=data, headers=h), timeout=20)
            except urllib.error.HTTPError as error:
                response = error
            with response:
                raw = response.read(cap)
                result = {"check": label, "status": response.status, "content_type": response.headers.get("Content-Type"),
                          "content_length": response.headers.get("Content-Length"), "content_range": response.headers.get("Content-Range"),
                          "accept_ranges": response.headers.get("Accept-Ranges"), "bytes_read": len(raw)}
                checks.append(result)
                print(label + ": HTTP " + str(response.status))
                return result, raw
        except (OSError, ValueError):
            result = {"check": label, "status": 0, "error": "network_or_response_error"}
            checks.append(result)
            print(label + ": errore di rete o risposta")
            return result, b""

    refresh = None
    audio_ok = False
    basic_ok = False
    try:
        spec_result, spec = request("openapi", "/api/openapi.json")
        if spec_result["status"] == 200:
            report["live_contract_sha256"] = hashlib.sha256(spec).hexdigest()
        result, raw = request("login", "/api/v1/auth/login", form={"username": lines[0], "password": lines[1]})
        if result["status"] != 200:
            return 1
        auth = json.loads(raw)
        token, refresh = auth["access_token"], auth.get("refresh_token")
        user = auth.get("user", {})
        report["access_flags"] = {key: user.get(key) for key in ("download_enabled", "library_all_access", "playlist_enabled")}
        try:
            claims = json.loads(base64.urlsafe_b64decode(token.split(".")[1] + "==="))
            report["access_token_remaining_seconds"] = int(claims["exp"] - time.time())
        except (ValueError, KeyError, IndexError):
            pass
        result, raw = request("albums", "/api/v1/music/albums?limit=3&offset=0", token)
        albums = json.loads(raw).get("items", []) if result["status"] == 200 else []
        query = urllib.parse.urlencode({"q": "a", "limit": 2})
        search, raw = request("search", "/api/v1/music/search?" + query, token)
        if search["status"] == 200:
            data = json.loads(raw)
            report["search_result_counts"] = {key: len(data.get(key, [])) for key in ("artists", "albums", "tracks")}
        missing, _ = request("catalog_without_bearer", "/api/v1/music/albums?limit=1")
        basic_ok = result["status"] == 200 and search["status"] == 200 and missing["status"] == 401
        audio_checks = []
        for index, album in enumerate(albums):
            result, raw = request("album_detail_" + str(index), "/api/v1/music/albums/" + urllib.parse.quote(album["id"], safe=""), token)
            tracks = json.loads(raw).get("tracks", []) if result["status"] == 200 else []
            if not tracks:
                continue
            track = tracks[0]
            route = "/api/v1/music/stream/" + urllib.parse.quote(track["id"], safe="")
            first, a = request("stream_range_start_" + str(index), route, token, headers={"Range": "bytes=0-4095"}, cap=4096)
            second, b = request("stream_range_offset_" + str(index), route, token, headers={"Range": "bytes=4096-8191"}, cap=4096)
            valid = first["status"] == 206 and second["status"] == 206 and len(a) == 4096 and len(b) == 4096
            valid = valid and (first.get("content_range") or "").startswith("bytes 0-4095/") and (second.get("content_range") or "").startswith("bytes 4096-8191/")
            audio_checks.append(bool(valid))
            if track.get("cover_art"):
                request("cover_" + str(index), "/api/v1/music/cover/" + urllib.parse.quote(track["cover_art"], safe="") + "?size=64", token, cap=65536)
        audio_ok = bool(audio_checks) and all(audio_checks)
        if refresh:
            result, raw = request("refresh", "/api/v1/auth/refresh", body={"refresh_token": refresh})
            if result["status"] == 200:
                fresh = json.loads(raw)
                report["refresh_token_rotated"] = fresh.get("refresh_token") != refresh
                refresh = fresh.get("refresh_token") or refresh
                renewed, _ = request("catalog_after_refresh", "/api/v1/music/albums?limit=1", fresh.get("access_token"))
                basic_ok = basic_ok and renewed["status"] == 200
            else:
                basic_ok = False
        report["catalog_session_ok"] = basic_ok
        report["audio_range_ok"] = audio_ok
        return 0 if basic_ok and audio_ok else 1
    except (ValueError, KeyError, TypeError):
        report["error"] = "unexpected_response_schema"
        print("Risposta non conforme allo schema atteso; nessun valore riservato stampato.")
        return 1
    finally:
        if refresh:
            request("logout", "/api/v1/auth/logout", body={"refresh_token": refresh})
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(json.dumps(report, indent=2) + "\n")
        print("Rapporto senza credenziali: " + str(args.report))


if __name__ == "__main__":
    raise SystemExit(main())
