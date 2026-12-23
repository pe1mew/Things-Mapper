#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
"""A tile server for the map trial, on this computer only: no trial may load a public server.

    python3 tools/map-trial/tile-server.py [port]

It draws rings and a grid that continue from tile to tile and from zoom level to zoom level, so that a tile in the
wrong place shows. When it ends it prints how many tiles it gave, how many it only confirmed (304), how often it was
asked for a tile that it had given already, and how many requests came at the same time at most.
"""

import math
import signal
import struct
import sys
import threading
import time
import zlib
from functools import lru_cache
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

SIDE = 256
RINGS = 2.0**11
LATENCY = 0.05  # seconds, as over the internet


@lru_cache(maxsize=4096)
def tile(z, x, y):
    n = 2.0**z
    rows = bytearray()
    for py in range(SIDE):
        rows.append(0)
        wy = (y + py / SIDE) / n - 0.33
        for px in range(SIDE):
            wx = (x + px / SIDE) / n - 0.5145
            ring = math.sin(math.sqrt(wx * wx + wy * wy) * RINGS * 2 * math.pi)
            edge = px == 0 or py == 0
            # A little noise makes the file as large as that of a street map
            shade = int(215 + 25 * ring) + (px * 7 + py * 13) % 5
            rows += bytes((150, 150, 150)) if edge else bytes((shade, shade, 245 - z % 2 * 30))

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    header = struct.pack(">IIBBBBB", SIDE, SIDE, 8, 2, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(bytes(rows), 1)) + chunk(b"IEND", b"")


class Counts:
    lock = threading.Lock()
    given = 0
    confirmed = 0
    again = 0
    now = 0
    most = 0
    agents = set()
    seen = set()


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def do_GET(self):
        with Counts.lock:
            Counts.now += 1
            Counts.most = max(Counts.most, Counts.now)
            Counts.agents.add(self.headers.get("User-Agent"))
        try:
            self.answer()
        finally:
            with Counts.lock:
                Counts.now -= 1

    def answer(self):
        time.sleep(LATENCY)
        try:
            z, x, y = (int(part) for part in self.path.removesuffix(".png").strip("/").split("/"))
        except ValueError:
            return self.reply(404, b"")
        if not (0 <= z <= 19 and 0 <= x < 2**z and 0 <= y < 2**z):
            return self.reply(404, b"")
        tag = f'"{z}-{x}-{y}"'
        known = self.headers.get("If-None-Match") == tag
        with Counts.lock:
            Counts.again += (z, x, y) in Counts.seen and not known
            Counts.seen.add((z, x, y))
            Counts.confirmed += known
            Counts.given += not known
        return self.reply(304, b"", tag) if known else self.reply(200, tile(z, x, y), tag)

    def reply(self, status, body, tag=None):
        self.send_response(status)
        if tag:
            self.send_header("ETag", tag)
            self.send_header("Cache-Control", "max-age=604800")
        if status != 304:
            self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *_):
        pass


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8099
    server = ThreadingHTTPServer(("127.0.0.1", port), Handler)
    # A shell starts programs in the background without the interrupt signal
    signal.signal(signal.SIGTERM, signal.default_int_handler)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    print(f"given {Counts.given}, confirmed {Counts.confirmed}, given again {Counts.again}, "
          f"at the same time {Counts.most}, for {Counts.agents}")
