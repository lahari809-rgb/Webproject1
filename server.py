from flask import Flask, request, jsonify, send_from_directory
import heapq, os

app = Flask(__name__, static_folder="public")

@app.after_request
def add_cors(resp):
    resp.headers["Access-Control-Allow-Origin"] = "*"
    resp.headers["Access-Control-Allow-Headers"] = "Content-Type"
    resp.headers["Access-Control-Allow-Methods"] = "GET,POST,OPTIONS"
    return resp

NODES = {
    "kukatpally":    [17.4849, 78.3997],
    "kuk":           [17.4849, 78.3997],
    "kphb":          [17.4935, 78.3910],
    "jntu":          [17.4934, 78.3906],
    "bachupally":    [17.5406, 78.3773],
    "miyapur":       [17.4963, 78.3588],
    "kondapur":      [17.4600, 78.3617],
    "hitech city":   [17.4435, 78.3772],
    "madhapur":      [17.4480, 78.3915],
    "gachibowli":    [17.4401, 78.3489],
    "secunderabad":  [17.4399, 78.4983],
    "begumpet":      [17.4418, 78.4691],
    "ameerpet":      [17.4374, 78.4487],
    "sr nagar":      [17.4568, 78.4324],
    "lb nagar":      [17.3483, 78.5529],
    "dilsukhnagar":  [17.3686, 78.5264],
    "uppal":         [17.4057, 78.5592],
    "habsiguda":     [17.4026, 78.5423],
    "nampally":      [17.3871, 78.4726],
    "charminar":     [17.3616, 78.4747],
    "jubilee hills": [17.4313, 78.4072],
    "banjara hills": [17.4062, 78.4399],
    "somajiguda":    [17.4240, 78.4594],
    "punjagutta":    [17.4239, 78.4483],
    "manikonda":     [17.4025, 78.3760],
    "chandanagar":   [17.4943, 78.3248],
    "lingampally":   [17.4876, 78.3268],
    "patancheru":    [17.5304, 78.2638],
    "kompally":      [17.5412, 78.4849],
    "medchal":       [17.6289, 78.4810],
    "trimulgherry":  [17.4617, 78.5168],
    "malkajgiri":    [17.4497, 78.5300],
    "alwal":         [17.4918, 78.5087],
    "tarnaka":       [17.4253, 78.5379],
    "paradise":      [17.4459, 78.5009],
    "old city":      [17.3550, 78.4762],
    "koti":          [17.3814, 78.4835],
    "abids":         [17.3866, 78.4826],
    "lakdikapul":    [17.4043, 78.4593],
    "khairatabad":   [17.4218, 78.4537],
}

GRAPH = {
    "kukatpally":    [("kphb",2.1),("miyapur",3.5),("sr nagar",4.2)],
    "kuk":           [("kphb",2.1),("miyapur",3.5),("sr nagar",4.2)],
    "kphb":          [("kukatpally",2.1),("kuk",2.1),("jntu",0.8),("miyapur",2.0)],
    "jntu":          [("kphb",0.8),("bachupally",6.4),("miyapur",2.8)],
    "bachupally":    [("jntu",6.4),("miyapur",4.2),("chandanagar",8.1),("kompally",9.3)],
    "miyapur":       [("kphb",2.0),("jntu",2.8),("bachupally",4.2),("chandanagar",3.1),("kondapur",5.2),("lingampally",2.6)],
    "kondapur":      [("miyapur",5.2),("hitech city",3.1),("gachibowli",4.5),("jubilee hills",5.8),("madhapur",4.0)],
    "hitech city":   [("kondapur",3.1),("madhapur",2.2),("gachibowli",5.3),("jubilee hills",4.9)],
    "madhapur":      [("hitech city",2.2),("kondapur",4.0),("jubilee hills",4.5),("ameerpet",7.1)],
    "gachibowli":    [("kondapur",4.5),("hitech city",5.3),("manikonda",5.6),("jubilee hills",7.0)],
    "jubilee hills": [("kondapur",5.8),("hitech city",4.9),("madhapur",4.5),("banjara hills",3.2),("punjagutta",5.1),("somajiguda",6.0)],
    "banjara hills": [("jubilee hills",3.2),("punjagutta",3.1),("ameerpet",4.0),("somajiguda",4.5),("khairatabad",3.8)],
    "punjagutta":    [("banjara hills",3.1),("ameerpet",1.8),("somajiguda",2.5),("jubilee hills",5.1)],
    "ameerpet":      [("punjagutta",1.8),("sr nagar",2.3),("begumpet",3.5),("somajiguda",2.2),("khairatabad",3.0),("banjara hills",4.0)],
    "sr nagar":      [("kukatpally",4.2),("kuk",4.2),("ameerpet",2.3)],
    "somajiguda":    [("punjagutta",2.5),("ameerpet",2.2),("jubilee hills",6.0),("begumpet",2.6),("khairatabad",2.0)],
    "khairatabad":   [("somajiguda",2.0),("ameerpet",3.0),("banjara hills",3.8),("nampally",2.5),("lakdikapul",1.8)],
    "begumpet":      [("ameerpet",3.5),("secunderabad",3.8),("somajiguda",2.6),("paradise",3.1)],
    "secunderabad":  [("begumpet",3.8),("paradise",1.5),("alwal",6.2),("trimulgherry",4.4),("malkajgiri",5.1)],
    "paradise":      [("secunderabad",1.5),("begumpet",3.1),("malkajgiri",4.0),("tarnaka",5.2),("alwal",6.6)],
    "alwal":         [("secunderabad",6.2),("paradise",6.6),("kompally",5.4),("malkajgiri",4.8),("medchal",10.2)],
    "kompally":      [("bachupally",9.3),("alwal",5.4),("medchal",6.3)],
    "medchal":       [("kompally",6.3),("alwal",10.2)],
    "trimulgherry":  [("secunderabad",4.4),("malkajgiri",2.9),("tarnaka",3.8),("habsiguda",4.2)],
    "malkajgiri":    [("secunderabad",5.1),("paradise",4.0),("trimulgherry",2.9),("tarnaka",3.1),("uppal",6.5)],
    "tarnaka":       [("trimulgherry",3.8),("malkajgiri",3.1),("habsiguda",2.0),("uppal",5.3)],
    "habsiguda":     [("trimulgherry",4.2),("tarnaka",2.0),("uppal",3.5)],
    "uppal":         [("habsiguda",3.5),("tarnaka",5.3),("malkajgiri",6.5),("lb nagar",7.8),("dilsukhnagar",8.2)],
    "lb nagar":      [("uppal",7.8),("dilsukhnagar",5.2)],
    "dilsukhnagar":  [("lb nagar",5.2),("uppal",8.2),("koti",6.3)],
    "nampally":      [("khairatabad",2.5),("abids",1.4),("koti",2.3),("lakdikapul",2.0)],
    "abids":         [("nampally",1.4),("koti",1.2),("charminar",3.5),("old city",3.8)],
    "koti":          [("abids",1.2),("nampally",2.3),("dilsukhnagar",6.3),("charminar",2.8)],
    "charminar":     [("abids",3.5),("koti",2.8),("old city",1.5)],
    "old city":      [("charminar",1.5),("abids",3.8)],
    "lakdikapul":    [("khairatabad",1.8),("nampally",2.0),("manikonda",8.5)],
    "manikonda":     [("gachibowli",5.6),("lakdikapul",8.5)],
    "chandanagar":   [("miyapur",3.1),("bachupally",8.1),("lingampally",1.8),("patancheru",7.9)],
    "lingampally":   [("miyapur",2.6),("chandanagar",1.8),("patancheru",6.8)],
    "patancheru":    [("chandanagar",7.9),("lingampally",6.8)],
}

TRANSPORTS = [
    {"mode":"Car",   "emoji":"Car",  "speed":35, "fuel_rate":0.08, "cost_per_l":102},
    {"mode":"Bike",  "emoji":"Bike", "speed":40, "fuel_rate":0.04, "cost_per_l":102},
    {"mode":"Bus",   "emoji":"Bus",  "speed":22, "flat_cost":25},
    {"mode":"Auto",  "emoji":"Auto", "speed":28, "fare_per_km":18},
    {"mode":"Walk",  "emoji":"Walk", "speed":5,  "flat_cost":0},
]

def dijkstra(start, end):
    dist = {}
    for n in GRAPH:
        dist[n] = float("inf")
    dist[start] = 0
    prev = {}
    heap = [(0, start)]
    visited = set()
    while heap:
        d, u = heapq.heappop(heap)
        if u in visited:
            continue
        visited.add(u)
        if u == end:
            break
        for v, w in GRAPH.get(u, []):
            nd = d + w
            if nd < dist.get(v, float("inf")):
                dist[v] = nd
                prev[v] = u
                heapq.heappush(heap, (nd, v))
    if dist.get(end, float("inf")) == float("inf"):
        return None
    path = []
    cur = end
    while cur:
        path.insert(0, cur)
        cur = prev.get(cur)
    return {"path": path, "distance": dist[end]}

def find_routes(frm, to):
    primary = dijkstra(frm, to)
    if not primary:
        return []
    routes = [{"path": primary["path"], "distance": primary["distance"], "type": "fastest"}]

    for mid in ["ameerpet","miyapur","jubilee hills","begumpet","kondapur","sr nagar"]:
        if mid == frm or mid == to:
            continue
        s1 = dijkstra(frm, mid)
        s2 = dijkstra(mid, to)
        if not s1 or not s2:
            continue
        d = s1["distance"] + s2["distance"]
        p = s1["path"] + s2["path"][1:]
        if primary["distance"] * 1.05 < d < primary["distance"] * 2.0:
            routes.append({"path": p, "distance": d, "type": "alternate"})
            break

    for mid in ["hitech city","secunderabad","gachibowli","uppal","kompally","paradise"]:
        if mid == frm or mid == to:
            continue
        s1 = dijkstra(frm, mid)
        s2 = dijkstra(mid, to)
        if not s1 or not s2:
            continue
        d = s1["distance"] + s2["distance"]
        p = s1["path"] + s2["path"][1:]
        existing = [r["path"] for r in routes]
        if p not in existing and d < primary["distance"] * 2.2:
            routes.append({"path": p, "distance": d, "type": "highway"})
            break

    return routes

META = {
    "fastest":   {"label":"Fastest Route",  "color":"#00f5d4", "badge":"Recommended"},
    "alternate": {"label":"Alternate Route", "color":"#f5a623", "badge":"Fewer highways"},
    "highway":   {"label":"Highway Route",   "color":"#a78bfa", "badge":"Major roads"},
}

def build_transports(dist_km):
    result = []
    for t in TRANSPORTS:
        mins = round((dist_km / t["speed"]) * 60)
        if mins < 60:
            time_str = str(mins) + " min"
        else:
            time_str = str(mins // 60) + "h " + str(mins % 60) + "m"
        if t.get("fuel_rate", 0) > 0:
            fuel_l = round(dist_km * t["fuel_rate"], 2)
            fuel = str(fuel_l) + " L"
            cost = "Rs." + str(round(fuel_l * t["cost_per_l"]))
        elif "flat_cost" in t:
            fuel = "-"
            cost = "Rs." + str(t["flat_cost"])
        else:
            fuel = "-"
            cost = "Rs." + str(round(dist_km * t["fare_per_km"]))
        result.append({
            "mode": t["mode"],
            "time": time_str,
            "fuel": fuel,
            "cost": cost
        })
    return result

def build_segments(path):
    segs = []
    for i in range(len(path) - 1):
        frm = path[i]
        to = path[i + 1]
        edge = 0
        for n, w in GRAPH.get(frm, []):
            if n == to:
                edge = w
                break
        segs.append({"from": frm, "to": to, "distance": round(edge, 1)})
    return segs

@app.route("/api/routes", methods=["POST", "OPTIONS"])
def route_api():
    if request.method == "OPTIONS":
        return "", 204
    data = request.json
    frm = data.get("from", "").lower().strip()
    to  = data.get("to", "").lower().strip()
    if not frm or not to:
        return jsonify({"error": "Please enter both locations"}), 400
    if frm not in NODES:
        return jsonify({"error": "Location not found: " + frm}), 404
    if to not in NODES:
        return jsonify({"error": "Location not found: " + to}), 404
    if frm == to:
        return jsonify({"error": "Start and destination cannot be the same"}), 400
    raw = find_routes(frm, to)
    if not raw:
        return jsonify({"error": "No route found"}), 404
    results = []
    for r in raw:
        m = META.get(r["type"], {"label":"Route","color":"#fff","badge":""})
        results.append({
            "label":      m["label"],
            "badge":      m["badge"],
            "color":      m["color"],
            "distance":   round(r["distance"], 1),
            "path":       r["path"],
            "coords":     [NODES[n] for n in r["path"] if n in NODES],
            "segments":   build_segments(r["path"]),
            "transports": build_transports(r["distance"]),
        })
    return jsonify({"from": frm, "to": to, "routes": results})

@app.route("/api/locations", methods=["GET", "OPTIONS"])
def locations_api():
    if request.method == "OPTIONS":
        return "", 204
    return jsonify({"locations": sorted(NODES.keys())})

@app.route("/")
def index():
    return send_from_directory("public", "index.html")

@app.route("/<path:p>")
def static_files(p):
    return send_from_directory("public", p)

if __name__ == "__main__":
    print("")
    print("====================================")
    print("  Server is RUNNING successfully!")
    print("====================================")
    print("  Open browser and go to:")
    print("  http://localhost:3000")
    print("  Keep this terminal OPEN!")
    print("====================================")
    app.run(host="0.0.0.0", port=3000, debug=False, use_reloader=False)
