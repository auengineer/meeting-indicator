"""HTTP routes implementing docs/protocol.md."""

import json

from adafruit_httpserver import (
    GET,
    PUT,
    OPTIONS,
    Request,
    Response,
    JSONResponse,
)

import net
import power

_CORS = {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, PUT, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type",
    # Chrome's Private Network Access: a public-origin page hitting a LAN
    # device must receive this opt-in or the browser blocks the request.
    # Harmless to other browsers that don't enforce PNA.
    "Access-Control-Allow-Private-Network": "true",
}

_INDEX_PATH = "/web/index.html"

# Read the embedded page into memory at boot. ~6 KB stays cached so the
# request path doesn't touch the filesystem.
try:
    with open(_INDEX_PATH, "r") as _f:
        _INDEX_HTML = _f.read()
except OSError:
    _INDEX_HTML = None
    print("api: {} not found — / will 503".format(_INDEX_PATH))


def _read_json_body(request):
    """Returns (parsed_dict, error_msg). On success error_msg is None."""
    raw = request.body
    if isinstance(raw, (bytes, bytearray)):
        try:
            raw = raw.decode("utf-8")
        except UnicodeDecodeError:
            return None, "body must be utf-8"
    if not raw:
        return {}, None
    try:
        parsed = json.loads(raw)
    except ValueError:
        return None, "invalid JSON body"
    return parsed, None


def _state_response(state):
    """Build the GET /api/state payload: stored state + live `power` reading."""
    payload = state.snapshot()
    payload["power"] = power.read()
    return payload


def register_routes(server, state, fw_version):
    """Wire the protocol routes onto the given Server. State + fw_version are
    captured by closure so handlers don't need to look them up each request."""

    @server.route("/", [GET])
    def root(request: Request):
        if _INDEX_HTML is None:
            return Response(
                request,
                "embedded page not installed at {}\n".format(_INDEX_PATH),
                status=503,
                content_type="text/plain",
                headers=_CORS,
            )
        return Response(
            request,
            _INDEX_HTML,
            content_type="text/html; charset=utf-8",
            headers=_CORS,
        )

    @server.route("/api/info", [GET, OPTIONS])
    def info(request: Request):
        if request.method == OPTIONS:
            return Response(request, "", status=204, headers=_CORS)
        return JSONResponse(
            request,
            net.device_info(state.get("deviceName"), fw_version),
            headers=_CORS,
        )

    @server.route("/api/state", [GET, PUT, OPTIONS])
    def api_state(request: Request):
        if request.method == OPTIONS:
            return Response(request, "", status=204, headers=_CORS)
        if request.method == GET:
            return JSONResponse(request, _state_response(state), headers=_CORS)

        # PUT — parse, validate, apply.
        patch, err = _read_json_body(request)
        if err is not None:
            return JSONResponse(request, {"error": err}, status=400, headers=_CORS)

        ok, err, _changed = state.update(patch)
        if not ok:
            return JSONResponse(request, {"error": err}, status=400, headers=_CORS)

        # Note: per protocol.md §3.3, changing deviceName "triggers an mDNS
        # re-advertisement." For v1 that takes effect on next reboot — calling
        # mdns.Server.advertise_service again on a live server is messy and
        # can leave a stale advertisement. Revisit if it becomes a real issue.

        return JSONResponse(request, _state_response(state), headers=_CORS)
