# Sinh spec JSON cho extension StarUML "signbridge-diagrams" từ các file PlantUML trong docs/so-do.
# Dùng: python gen_spec.py <thư mục so-do> <file spec ra> <file .mdj đích>
import json, math, re, sys

SO_DO, OUT, MDJ = sys.argv[1], sys.argv[2], sys.argv[3]

def clean(t):
    return t.replace("\\n", " ").replace("  ", " ").strip()

def blocks(path):
    txt = open(path, encoding="utf-8").read()
    for m in re.finditer(r"@startuml (\S+)\n(.*?)@enduml", txt, re.S):
        yield m.group(1), m.group(2).splitlines()

# ---------------------------------------------------------------- hoạt động
ACT_W, COL_W, ROW_H, TOP = 160, 180, 76, 60

def parse_activity(lines):
    lanes, cur = [], [None]
    def item_node(kind, text=""):
        return {"t": "node", "kind": kind, "text": clean(text), "lane": cur[0]}
    root = []
    stack = [root]
    i = 0
    while i < len(lines):
        s = lines[i].strip(); i += 1
        # nhãn hành động viết trên nhiều dòng: ghép tới dấu ';'
        while s.startswith(":") and not re.search(r";( <<bang>>)?$", s) and i < len(lines):
            s += " " + lines[i].strip(); i += 1
        if not s or s.startswith("'") or s.startswith("!include") or s.startswith("note") or s == "detach":
            continue
        m = re.match(r"^\|(.+)\|$", s)
        if m:
            if m.group(1) not in lanes: lanes.append(m.group(1))
            cur[0] = m.group(1); continue
        if s == "start": stack[-1].append(item_node("initial")); continue
        if s == "stop": stack[-1].append(item_node("final")); continue
        m = re.match(r"^:(.*); <<bang>>$", s)
        if m: stack[-1].append(item_node("object", m.group(1))); continue
        m = re.match(r"^if \((.*)\) then \((.*)\)$", s)
        if m:
            node = {"t": "if", "lane": cur[0], "branches": [[m.group(2), []]]}
            stack[-1].append(node); stack.append(node["branches"][0][1]); continue
        m = re.match(r"^elseif \((.*)\) then \((.*)\)$", s)
        if m:
            stack.pop(); node = stack[-1][-1]
            node["branches"].append([m.group(2), []]); stack.append(node["branches"][-1][1]); continue
        m = re.match(r"^else \((.*)\)$", s)
        if m:
            stack.pop(); node = stack[-1][-1]
            node["branches"].append([m.group(1), []]); stack.append(node["branches"][-1][1]); continue
        if s == "endif" or s == "endswitch":
            stack.pop(); continue
        if s.startswith("switch"):
            node = {"t": "if", "lane": cur[0], "branches": [], "switch": True}
            stack[-1].append(node); stack.append([]); continue
        m = re.match(r"^case \((.*)\)$", s)
        if m:
            stack.pop(); node = stack[-1][-1]
            node["branches"].append([m.group(1), []]); stack.append(node["branches"][-1][1]); continue
        m = re.match(r"^repeat(?: :(.*);)?$", s)
        if m:
            node = {"t": "repeat", "body": [], "back": None}
            if m.group(1): node["body"].append(item_node("action", m.group(1)))
            stack[-1].append(node); stack.append(node["body"]); continue
        m = re.match(r"^backward :(.*);$", s)
        if m:
            stack[-2][-1]["back"] = item_node("action", m.group(1)); continue
        m = re.match(r"^repeat while \((.*)\) is \((.*)\) not \((.*)\)$", s)
        if m:
            stack.pop(); node = stack[-1][-1]
            node["gback"], node["gexit"], node["lane"] = m.group(2), m.group(3), cur[0]; continue
        m = re.match(r"^:(.*);$", s)
        if m: stack[-1].append(item_node("action", m.group(1))); continue
        # nhãn nhiều dòng của action (":...\n...;") không dùng trong file nguồn
    return lanes, root

def layout_activity(name, lines):
    lanes, items = parse_activity(lines)
    nodes, flows = [], []
    def add(kind, lane, row, col, text=""):
        nid = "n%d" % len(nodes)
        nodes.append({"id": nid, "type": kind, "lane": lane, "row": row, "col": col, "name": text})
        return nid
    def connect(prev, nid):
        for p, g in prev: flows.append({"from": p, "to": nid, "guard": g or ""})
    def run(items, row, col, prev):
        first = None
        for it in items:
            if it["t"] == "node":
                nid = add(it["kind"], it["lane"], row, col, it["text"])
                first = first or nid
                connect(prev, nid); row += 1
                prev = [] if it["kind"] == "final" else [(nid, None)]
            elif it["t"] == "if":
                d = add("decision", it["lane"], row, col)
                first = first or d
                connect(prev, d); row += 1
                br = it["branches"]
                n = len(br)
                spread = 1.5 if n == 2 else 1.15
                offs = [col + (k - (n - 1) / 2) * spread for k in range(n)]
                outs, rows = [], [row]
                for k, (g, sub) in enumerate(br):
                    if not sub:
                        outs.append((d, g)); continue
                    r2, o2, _ = run(sub, row, offs[k], [(d, g)])
                    rows.append(r2); outs += o2
                row = max(rows)
                if len(outs) >= 2:
                    m = add("merge", it["lane"], row, col)
                    connect(outs, m); prev = [(m, None)]; row += 1
                else:
                    prev = outs
            elif it["t"] == "repeat":
                r2, o2, f = run(it["body"], row, col, prev)
                first = first or f
                w = add("decision", it["lane"], r2, col)
                connect(o2, w)
                if it["back"]:
                    b = add("action", it["back"]["lane"], r2, col + 1, it["back"]["text"])
                    flows.append({"from": w, "to": b, "guard": it["gback"]})
                    flows.append({"from": b, "to": f, "guard": ""})
                else:
                    flows.append({"from": w, "to": f, "guard": it["gback"]})
                prev = [(w, it["gexit"])]; row = r2 + 1
        return row, prev, first
    last_row, _, _ = run(items, 0, 0, [])
    # hình thoi gộp đặt ở làn và cột của bước ngay sau nó
    byid = {n["id"]: n for n in nodes}
    for n in nodes:
        if n["type"] == "merge":
            nxt = [byid[f["to"]] for f in flows if f["from"] == n["id"]]
            if nxt:
                n["lane"], n["col"] = nxt[0]["lane"], nxt[0]["col"]
    # độ rộng mỗi làn theo số cột đang dùng
    span = {l: [0, 0] for l in lanes}
    for n in nodes:
        a = span[n["lane"]]; a[0] = min(a[0], n["col"]); a[1] = max(a[1], n["col"])
    lane_out, x = [], 20
    geom = {}
    for l in lanes:
        lo, hi = span[l]
        w = max(230, round((hi - lo) * COL_W) + ACT_W + 40)
        geom[l] = (x, lo, w)
        lane_out.append({"name": l, "x1": x, "y1": 20, "x2": x + w, "y2": 20 + TOP + last_row * ROW_H - ROW_H // 2 + 30})
        x += w
    out_nodes = []
    for n in nodes:
        lx, lo, w = geom[n["lane"]]
        used = (span[n["lane"]][1] - lo) * COL_W + ACT_W
        cx = lx + (w - used) / 2 + (n["col"] - lo) * COL_W + ACT_W / 2
        cy = 20 + TOP + n["row"] * ROW_H
        k = n["type"]
        if k == "action":
            lines_n = max(1, math.ceil(len(n["name"]) / 19))
            ww, hh = ACT_W, 24 + 16 * lines_n
        elif k == "object":
            ww, hh = max(120, len(n["name"]) * 10 + 30), 34
        elif k in ("decision", "merge"):
            ww, hh = 30, 30
        elif k == "initial":
            ww, hh = 22, 22
        else:
            ww, hh = 26, 26
        out_nodes.append({"id": n["id"], "type": k, "name": n["name"],
                          "x1": round(cx - ww / 2), "y1": round(cy - hh / 2),
                          "x2": round(cx + ww / 2), "y2": round(cy + hh / 2)})
    # Đường rẽ nhánh/gộp nhánh: đi ngang từ cạnh hình thoi rồi mới xuống (như vẽ tay)
    geo = {n["id"]: n for n in out_nodes}
    def c(n): return ((n["x1"] + n["x2"]) / 2, (n["y1"] + n["y2"]) / 2)
    for f in flows:
        s_, t_ = geo[f["from"]], geo[f["to"]]
        (sx, sy), (tx, ty) = c(s_), c(t_)
        if abs(sx - tx) < 12:
            continue
        if s_["type"] == "decision" and ty > sy:
            side = s_["x2"] if tx > sx else s_["x1"]
            f["points"] = [[side, sy], [tx, sy], [tx, t_["y1"]]]
        elif t_["type"] == "decision" and sy < ty:
            mid = t_["y1"] - 14
            f["points"] = [[sx, s_["y2"]], [sx, mid], [tx, mid], [tx, t_["y1"]]]
        elif t_["type"] == "merge" and sy < ty:
            side = t_["x2"] if sx > tx else t_["x1"]
            f["points"] = [[sx, s_["y2"]], [sx, ty], [side, ty]]
    return {"kind": "activity", "name": name, "lanes": lane_out, "nodes": out_nodes, "flows": flows}

# ---------------------------------------------------------------- tuần tự
def layout_sequence(name, lines):
    parts, order, title = {}, [], name
    msgs, frags, stack = [], [], []
    y = 170
    for raw in lines:
        s = raw.strip()
        if not s or s.startswith("'") or s.startswith("!include") or s.startswith("autonumber") or s.startswith("deactivate"):
            continue
        m = re.match(r"^mainframe \*\*sd\*\* (.+)$", s)
        if m: title = m.group(1); continue
        m = re.match(r'^(actor|boundary|control|entity|participant) "(.+?)" as (\w+)$', s)
        if m:
            kind, nm, al = m.groups()
            parts[al] = {"id": al, "kind": kind, "name": nm.lstrip(": ").strip()}
            order.append(al); continue
        m = re.match(r"^(\w+)\s*(-->>|->>|-->|->)\s*(\w+)\s*(?:\+\+|--)?\s*:\s*(.*)$", s)
        if m:
            a, arrow, b, text = m.groups()
            msgs.append({"from": a, "to": b, "text": text, "y": y, "reply": arrow.startswith("--")})
            for f in stack: f["msgs"].append((a, b))
            y += 55 if a == b else 40
            continue
        m = re.match(r"^(alt|opt|loop)\s*(.*)$", s)
        if m:
            f = {"op": m.group(1), "guards": [m.group(2)], "y1": y - 22, "splits": [], "msgs": [], "depth": len(stack)}
            stack.append(f); frags.append(f); y += 48; continue
        m = re.match(r"^else\s*(.*)$", s)
        if m:
            f = stack[-1]; f["splits"].append(y - 14); f["guards"].append(m.group(1)); y += 42; continue
        if s == "end":
            f = stack.pop(); f["y2"] = y - 10; y += 16; continue
        m = re.match(r"^ref over (.+?) : (.*)$", s)
        if m:
            als = [a.strip() for a in m.group(1).split(",")]
            f = {"op": "ref", "text": m.group(2), "y1": y - 6, "y2": y + 34, "over": als, "depth": len(stack)}
            frags.append(f)
            for g in stack: g["msgs"].append((als[0], als[-1]))
            y += 56; continue
        if s.startswith("..."):
            y += 30; continue
    # vị trí lifeline
    x, lif = 30, []
    centers = {}
    for al in order:
        p = parts[al]
        w = max(120, len(p["name"]) * 8 + 30)
        lif.append({**p, "x": x, "w": w})
        centers[al] = x + w / 2
        x += w + 70
    total_w = x
    out_frags = []
    for f in frags:
        involved = [centers[a] for pair in f.get("msgs", []) for a in pair] if f["op"] != "ref" else [centers[a] for a in f["over"]]
        if not involved: involved = [centers[order[0]], centers[order[-1]]]
        pad = 85 - 10 * f["depth"]
        x1 = max(15 + 8 * f["depth"], min(involved) - pad)
        x2 = min(total_w - 15 - 8 * f["depth"], max(involved) + pad)
        if f["op"] == "ref":
            out_frags.append({"op": "ref", "text": f["text"].replace("Sequence - ", ""),
                              "x1": round(x1), "y1": f["y1"], "x2": round(x2), "y2": f["y2"]})
            continue
        tops = [f["y1"] + 26] + f["splits"]
        heights = [tops[k + 1] - tops[k] for k in range(len(tops) - 1)] + [f["y2"] - tops[-1]]
        out_frags.append({"op": f["op"], "guards": f["guards"], "x1": round(x1), "y1": f["y1"],
                          "x2": round(x2), "y2": f["y2"], "heights": heights, "splits": f["splits"]})
    bottom = y + 30
    return {"kind": "sequence", "name": name, "title": title, "top": 40, "bottom": bottom,
            "frame": [10, 10, total_w, bottom + 20], "lifelines": lif, "messages": msgs,
            "fragments": out_frags}

import os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from uc_layout import uc_overview, uc_details
from other_layout import other_diagrams

diagrams = [uc_overview()] + uc_details()
for nm, ls in blocks(SO_DO + "/03_hoat_dong.puml"):
    diagrams.append(layout_activity(nm, ls))
for nm, ls in blocks(SO_DO + "/04_tuan_tu.puml"):
    diagrams.append(layout_sequence(nm, ls))
diagrams += other_diagrams()
json.dump({"out": MDJ, "projectName": "SignBridge", "modelName": "SignBridge", "diagrams": diagrams},
          open(OUT, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(diagrams), "so do")
