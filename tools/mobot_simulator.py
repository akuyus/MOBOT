#!/usr/bin/env python3
"""MOBOT ESP32-C3 API simulator. Standard library only; for trusted local Wi-Fi/LAN testing."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs
import argparse, json, time

START = time.monotonic()
EFFECTS = [
("celingak","Celingak-celinguk",0),("mikir","Berpikir",0),("penasaran","Penasaran",0),
("fokus","Menyipit fokus",0),("sinis","Lirikan sinis",0),("melamun","Melamun",0),
("bola","Ikuti bola",0),("kedipcepat","Kedip-kedip",0),("putarmata","Putar mata",0),
("senang","Senang",1),("kaget","Kaget",1),("cinta","Mata hati",1),("bintang","Mata bintang",1),
("ketawa","Ketawa",1),("malu","Malu-malu",1),("gugup","Gugup",1),("marah","Marah",1),
("sedih","Sedih",1),("pusing","Pusing",2),("mati","Mata X",2),("glitch","Glitch",2),
("bersin","Bersin",2),("menguap","Menguap",2),("ngumpet","Petak umpet",2),("loading","Loading",2),
("scan","Memindai",2),("kedipsebelah","Kedip sebelah",2),("terkantuk","Terkantuk-kantuk",0),
("tersentak","Tersentak",0),("mengintip","Mengintip",0),("mimpi","Mimpi indah",0),
("bingung","Bingung",0),("bangga","Bangga",1),("semangat","Semangat",1),("cemas","Cemas",1),
("jengkel","Jengkel",1),("mager","Mager",0),("kedipsenyum","Kedip senyum",2),("panik","Panik",1),
("hiper","Hiperaktif",2),("lapar","Lapar",0),("haus","Haus",0),("sakit","Kurang sehat",1),("curiga","Curiga",0)
]
cfg = dict(kec=207, akt=3, kdp=3, ngt=120, tdr=180, lym=0, put=0,
           wfa=1, wfm=10, led=0, pet=1, idl=str((1 << len(EFFECTS))-1),
           ssid="mobo", sandi="12121212")
state = dict(fase=0, efek="", antri=0, wifiSisa=600, klien=1, pet=1,
             lapar=18, haus=14, capek=8, marah=0, gpx=0, gpxArah="N",
             gpxJarak=0, gpxTitik=0, gpxTotal=0)
last_activity = time.monotonic()

def info():
    state["wifiSisa"] = max(0, int(cfg["wfm"]*60-(time.monotonic()-last_activity))) if cfg["wfm"] else -1
    state["pet"] = int(cfg["pet"])
    return dict(v="SIM-1.0", **state, ssid=cfg["ssid"])

class Handler(BaseHTTPRequestHandler):
    server_version = "MOBOT-Simulator/1.0"
    def log_message(self, fmt, *args):
        print("[%s] %s" % (self.log_date_time_string(), fmt % args))
    def send_json(self, obj, status=200):
        raw = json.dumps(obj, ensure_ascii=True).encode()
        self.send_response(status); self.send_header("Content-Type","application/json; charset=utf-8")
        self.send_header("Content-Length",str(len(raw))); self.send_header("Cache-Control","no-store")
        self.send_header("Access-Control-Allow-Origin","*"); self.end_headers(); self.wfile.write(raw)
    def read_form(self):
        n = int(self.headers.get("Content-Length","0"))
        return {k:v[-1] for k,v in parse_qs(self.rfile.read(n).decode(), keep_blank_values=True).items()}
    def do_OPTIONS(self):
        self.send_response(204); self.send_header("Access-Control-Allow-Origin","*")
        self.send_header("Access-Control-Allow-Methods","GET, POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers","Content-Type"); self.end_headers()
    def do_GET(self):
        global last_activity
        last_activity = time.monotonic()
        if self.path == "/api/info": return self.send_json(info())
        if self.path == "/api/efek":
            return self.send_json([dict(i=i,k=k,n=n,c=c) for i,(k,n,c) in enumerate(EFFECTS)])
        if self.path == "/api/pengaturan": return self.send_json(cfg)
        if self.path == "/": return self.send_json({"ok":True,"service":"MOBOT ESP32-C3 simulator","version":"SIM-1.0","endpoints":["/api/info","/api/efek","/api/pengaturan"]})
        return self.send_json({"ok":False,"galat":"tidak ada"},404)
    def do_POST(self):
        global last_activity
        last_activity = time.monotonic()
        form = self.read_form()
        path = self.path
        if path == "/api/pengaturan":
            for key in ("kec","akt","kdp","ngt","tdr","lym","put","wfa","wfm","led","pet"):
                if key in form:
                    try: cfg[key] = int(form[key])
                    except ValueError: return self.send_json({"ok":False,"galat":key},400)
            for key in ("ssid","sandi","idl"):
                if key in form: cfg[key] = form[key]
            if not (1 <= len(cfg["ssid"]) <= 14 and 8 <= len(cfg["sandi"]) <= 14):
                return self.send_json({"ok":False,"galat":"ssid/sandi"},400)
            return self.send_json(cfg)
        if path == "/api/main":
            key = form.get("k","")
            valid = {e[0] for e in EFFECTS if e[2] != 0 or e[0] not in ("terkantuk","tersentak","mengintip","mimpi")}
            if key not in valid: return self.send_json({"ok":False,"galat":"efek"},400)
            state["efek"] = key; state["fase"] = 0
            return self.send_json({"ok":True,"efek":key})
        if path == "/api/aksi":
            action = form.get("a")
            if action not in ("acak","bangun","ngantuk","tidur"): return self.send_json({"ok":False,"galat":"aksi"},400)
            state["fase"] = {"bangun":0,"ngantuk":1,"tidur":2}.get(action,0)
            if action == "acak": state["efek"] = EFFECTS[int(time.time()) % len(EFFECTS)][0]
            return self.send_json({"ok":True})
        if path == "/api/rawat":
            if not cfg["pet"]: return self.send_json({"ok":False,"galat":"fitur kebutuhan OFF"},409)
            a = form.get("a")
            if a not in ("makan","minum","temani","istirahat"): return self.send_json({"ok":False,"galat":"rawat"},400)
            if a == "makan": state["lapar"] = max(0,state["lapar"]-70)
            elif a == "minum": state["haus"] = max(0,state["haus"]-70)
            elif a == "istirahat": state["capek"] = max(0,state["capek"]-40); state["fase"]=2
            else: state["marah"]=0
            return self.send_json({"ok":True,"lapar":state["lapar"],"haus":state["haus"],"capek":state["capek"],"marah":state["marah"]})
        if path == "/api/gpx":
            active = form.get("state","active") not in ("stopped","completed")
            state.update(gpx=int(active),gpxArah=form.get("direction","N")[:7],
                         gpxJarak=max(0,min(65535,int(form.get("distance","0")))),
                         gpxTitik=max(0,min(65535,int(form.get("point","0")))),
                         gpxTotal=max(0,min(65535,int(form.get("total","0")))))
            return self.send_json({"ok":True})
        if path == "/api/wifi":
            if form.get("a") not in ("mati","ulang"): return self.send_json({"ok":False,"galat":"aksi"},400)
            return self.send_json({"ok":True,"simulasi":True})
        if path == "/api/reset":
            if form.get("a") != "ya": return self.send_json({"ok":False,"galat":"konfirmasi"},400)
            return self.send_json({"ok":True,"simulasi":True})
        return self.send_json({"ok":False,"galat":"tidak ada"},404)

def main():
    parser = argparse.ArgumentParser(description="Simulator API robot MOBOT")
    parser.add_argument("--host", default="0.0.0.0")
    parser.add_argument("--port", type=int, default=8080)
    args = parser.parse_args()
    server = ThreadingHTTPServer((args.host,args.port),Handler)
    print("MOBOT simulator aktif di port %d" % args.port)
    print("Di HP, isi alamat robot dengan IP-LAPTOP:%d" % args.port)
    print("Pastikan laptop dan HP berada di Wi-Fi/LAN yang sama. Ctrl+C untuk berhenti.")
    try: server.serve_forever()
    except KeyboardInterrupt: print("\nSimulator dihentikan.")
    finally: server.server_close()

if __name__ == "__main__": main()
