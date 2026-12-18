"""Use ordinary trusted HTTPS for the public object route of tatmain.javedab.com (public since 2026-12-18, no password)."""
import hashlib
import http.client
import re
import ssl

HOST = "tatmain.javedab.com"
# What Caddy sends with an object: public and immutable, since its address carries its hash. A refusal is never cached.
OBJECT_CACHE = "public, max-age=31536000, immutable"
# A real approved file that stays on the host, so the route is checked without a backend process.
PROBE_DIGEST = "7fb917c89019896d0b52ee84b7cbb3304c18cb90b19a62f5e32712bd23e97669"
PROBE_NAME = "AtkinsonHyperlegible-Regular.ttf"
PROBE_PATH = f"/objects/{PROBE_DIGEST}/{PROBE_NAME}"


def request(path, *, status=200, expected=None, method="GET"):
    if path != "/objects/" and not re.fullmatch(r"/objects/[0-9a-f]{64}/[A-Za-z0-9][A-Za-z0-9._-]*", path):
        raise RuntimeError("Object request is outside the fixed object route")
    connection = http.client.HTTPSConnection(HOST, timeout=45, context=ssl.create_default_context())
    headers = {"Accept-Encoding": "identity"}
    try:
        connection.request(method, path, headers=headers)
        response = connection.getresponse()
        if response.status != status or response.getheader("Content-Encoding") not in (None, "identity"):
            raise RuntimeError(f"Object response contract failed: status={response.status}, expected={status}")
        cache = OBJECT_CACHE if status == 200 else "no-cache"
        if response.getheader("Cache-Control") != cache:
            raise RuntimeError(f"Object response has Cache-Control {response.getheader('Cache-Control')!r}, expected {cache!r}")
        limit = expected["bytes"] if expected else 65536
        if expected and response.getheader("Content-Length") != str(limit):
            raise RuntimeError("Object compressed response length differs from its signed inventory")
        digest, count, body = hashlib.sha256(), 0, bytearray()
        while part := response.read(65536):
            count += len(part)
            if count > limit:
                raise RuntimeError("Object response exceeded its bounded inventory")
            digest.update(part)
            if expected is None:
                body.extend(part)
        if expected and (count != limit or digest.hexdigest() != expected["sha256"]):
            raise RuntimeError("Object response differs from the exact compressed inventory")
        return bytes(body) if expected is None else {"name": expected["name"], "bytes": count, "sha256": digest.hexdigest()}
    finally:
        connection.close()


def check_edge():
    """Check the object route and a real approved file without depending on a backend process."""
    request("/objects/", status=404)
    return request(PROBE_PATH, expected={"name": PROBE_NAME, "bytes": 54348, "sha256": PROBE_DIGEST})
