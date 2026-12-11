"""Use ordinary trusted HTTPS for the exact preview origin; keep credentials out of child environments."""
import base64
import hashlib
import http.client
import json
import os
import re
import ssl

HOST = "tatmain.javedab.com"


def authorization():
    password = os.environ.get("TATMAIN_PREVIEW_PASSWORD")
    if not password or len(password) < 32:
        raise RuntimeError("Run edge-prove with the explicit Web_Runtime Fnox config; preview secret unavailable")
    value = "Basic " + base64.b64encode(("preview:" + password).encode()).decode()
    # Fnox can inject unrelated secrets. ADB/SSH/rsync must receive only ordinary runtime variables.
    names = {"HOME", "PATH", "USER", "LOGNAME", "SHELL", "LANG", "LANGUAGE", "LC_ALL", "LC_CTYPE", "TZ",
             "XDG_RUNTIME_DIR", "TMPDIR", "JAVA_HOME", "ANDROID_HOME", "ANDROID_SDK_ROOT", "SSH_AUTH_SOCK"}
    environment = {key: value for key, value in os.environ.items() if key in names}
    os.environ.clear(); os.environ.update(environment)
    return value


def request(path, auth=None, *, status=200, expected=None, method="GET"):
    if path != "/api/healthz" and not re.fullmatch(r"/objects/[0-9a-f]{64}/[A-Za-z0-9][A-Za-z0-9._-]*", path):
        raise RuntimeError("Preview request is outside the fixed health/object route")
    connection = http.client.HTTPSConnection(HOST, timeout=45, context=ssl.create_default_context())
    headers = {"Accept-Encoding": "identity"}
    if auth is not None:
        headers["Authorization"] = auth
    try:
        connection.request(method, path, headers=headers)
        response = connection.getresponse()
        if response.status != status or response.getheader("Content-Encoding") not in (None, "identity"):
            raise RuntimeError(f"Preview response contract failed: status={response.status}, expected={status}")
        if response.getheader("Cache-Control") != "private, no-store":
            raise RuntimeError("Preview response unexpectedly permits shared caching")
        limit = expected["bytes"] if expected else 65536
        if expected and response.getheader("Content-Length") != str(limit):
            raise RuntimeError("Preview compressed response length differs from its signed inventory")
        digest, count, body = hashlib.sha256(), 0, bytearray()
        while part := response.read(65536):
            count += len(part)
            if count > limit:
                raise RuntimeError("Preview response exceeded its bounded inventory")
            digest.update(part)
            if expected is None:
                body.extend(part)
        if expected and (count != limit or digest.hexdigest() != expected["sha256"]):
            raise RuntimeError("Preview response differs from the exact compressed inventory")
        return bytes(body) if expected is None else {"name": expected["name"], "bytes": count, "sha256": digest.hexdigest()}
    finally:
        connection.close()


def health(auth):
    record = json.loads(request("/api/healthz", auth))
    if record["status"] != "ready" or any(not re.fullmatch("[0-9a-f]{64}", record[key]) for key in ("release_id", "publication_sha256")):
        raise RuntimeError("Preview health did not report a ready, immutable service identity")
    return {key: record[key] for key in ("status", "release_id", "publication_sha256")}
