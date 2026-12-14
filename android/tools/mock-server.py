#!/usr/bin/env python3
"""Mock server kontrak JSON ESP32 PENA Lansia.

Dipakai selama MPU-6050 belum ada: aplikasi Android dibangun dan diuji terhadap
kontrak yang sama persis dengan firmware, bukan terhadap data karangan yang
berbeda bentuk.

Jalankan:  python3 _app/tools/mock-server.py --port 8080
Emulator  : base URL http://10.0.2.2:8080
Ponsel    : base URL http://<ip-laptop>:8080 (satu WiFi)
"""
import argparse
import json
import random
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

STATE = {"tahap": "AMAN", "jatuh": 0, "alarm": 0, "batal": 0, "sejak": 0}


def status():
    tahap = STATE["tahap"]
    return {
        "tahap": tahap,
        "resultan_g": round(1.0 + random.uniform(-0.05, 0.05), 2),
        "miring_deg": 71 if tahap in ("JATUH", "ALARM") else random.randint(2, 8),
        "sisa_konfirmasi_s": 12 if tahap == "JATUH" else 0,
        "jumlah_jatuh": STATE["jatuh"],
        "jumlah_alarm": STATE["alarm"],
        "jumlah_batal": STATE["batal"],
        "ms_sejak_kejadian": STATE["sejak"],
        "sensor_siap": False,
        "mode_jaringan": "access_point",
        "ip": "192.168.4.1",
        "uptime_ms": random.randint(50_000, 90_000),
    }


class Handler(BaseHTTPRequestHandler):
    def _kirim(self, kode, isi):
        badan = json.dumps(isi).encode()
        self.send_response(kode)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(badan)))
        self.end_headers()
        self.wfile.write(badan)

    def do_GET(self):
        if self.path == "/api/status":
            self._kirim(200, status())
        elif self.path == "/api/history":
            self._kirim(200, {"laju_hz": 20,
                              "sampel": [[1000 + random.randint(-40, 40), 5] for _ in range(120)]})
        else:
            self._kirim(404, {"ok": False, "pesan": "jalur tidak dikenal"})

    def do_POST(self):
        panjang = int(self.headers.get("Content-Length") or 0)
        if panjang:
            self.rfile.read(panjang)
        if self.path == "/api/ack":
            if STATE["tahap"] == "JATUH":
                STATE["tahap"] = "BATAL"
                STATE["batal"] += 1
            self._kirim(200, {"ok": True})
        elif self.path == "/api/simulasi/jatuh":
            STATE["tahap"] = "JATUH"
            STATE["jatuh"] += 1
            STATE["sejak"] = 0
            self._kirim(200, {"ok": True, "tahap": "JATUH"})
        elif self.path == "/api/simulasi/aman":
            STATE["tahap"] = "AMAN"
            self._kirim(200, {"ok": True, "tahap": "AMAN"})
        else:
            self._kirim(404, {"ok": False, "pesan": "jalur tidak dikenal"})

    def log_message(self, fmt, *args):
        print("  %s - %s" % (self.address_string(), fmt % args))


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("--port", type=int, default=8080)
    p.add_argument("--host", default="127.0.0.1", help="default localhost (emulator via 10.0.2.2); pakai 0.0.0.0 hanya bila demo HP fisik di LAN")
    a = p.parse_args()
    print(f"Mock server PENA Lansia di http://{a.host}:{a.port}")
    print("  GET  /api/status | /api/history")
    print("  POST /api/ack | /api/simulasi/jatuh | /api/simulasi/aman")
    ThreadingHTTPServer((a.host, a.port), Handler).serve_forever()
