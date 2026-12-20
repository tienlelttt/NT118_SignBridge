// Dựng sơ đồ UML từ một file JSON mô tả (toạ độ do script Python tính sẵn).
// Chạy: StarUML.exe exec <base.mdj> --command=signbridge:build --arg=<spec.json>
// Kết quả: ghi file .mdj (spec.out). Xuất ảnh bằng: StarUML.exe image <file.mdj>
const fs = require("fs");

function log(msg) {
  try {
    require("electron").ipcRenderer.send("console-log", "[signbridge] " + msg);
  } catch (e) {}
}

const pendingRefs = [];

function stereo(name) {
  return app.repository.select("@UMLStereotype").find((s) => s.name === name);
}

function setProp(el, field, value) {
  app.engine.setProperty(el, field, value);
}

function buildActivity(root, d) {
  const diagram = app.factory.createDiagram({
    id: "UMLActivityDiagram",
    parent: root,
    diagramInitializer: (x) => (x.name = d.name),
  });
  const activity = diagram._parent;
  setProp(activity, "name", d.title || d.name);
  const views = {};
  for (const lane of d.lanes) {
    app.factory.createModelAndView({
      id: "UMLActivityPartition",
      parent: activity,
      diagram,
      x1: lane.x1, y1: lane.y1, x2: lane.x2, y2: lane.y2,
      modelInitializer: (m) => (m.name = lane.name),
    });
  }
  const typeMap = {
    action: "UMLAction", initial: "UMLInitialNode", final: "UMLActivityFinalNode",
    decision: "UMLDecisionNode", merge: "UMLMergeNode", object: "UMLObjectNode",
  };
  for (const n of d.nodes) {
    const v = app.factory.createModelAndView({
      id: typeMap[n.type],
      parent: activity,
      diagram,
      x1: n.x1, y1: n.y1, x2: n.x2, y2: n.y2,
      modelInitializer: (m) => { m.name = n.name || ""; },
    });
    // Chữ xuống dòng trong hộp (như vẽ tay trong StarUML), không kéo dãn hộp
    if (n.type === "action") {
      setProp(v, "autoResize", false);
      setProp(v, "wordWrap", true);
      setProp(v, "left", n.x1);
      setProp(v, "top", n.y1);
      setProp(v, "width", n.x2 - n.x1);
      setProp(v, "height", n.y2 - n.y1);
    }
    views[n.id] = v;
  }
  for (const e of d.flows) {
    const t = views[e.from], h = views[e.to];
    if (!t || !h) { log("thieu nut " + e.from + " -> " + e.to); continue; }
    const v = app.factory.createModelAndView({
      id: "UMLControlFlow",
      parent: activity,
      diagram,
      tailView: t, headView: h, tailModel: t.model, headModel: h.model,
      modelInitializer: (m) => { m.guard = e.guard || ""; },
    });
    setProp(v, "lineStyle", 0);
    if (e.points) {
      try {
        const pts = v.points.clear ? v.points : null;
        if (pts) {
          pts.clear();
          for (const p of e.points) pts.add(new type.Point(p[0], p[1]));
        } else {
          log("khong gan duoc points");
        }
      } catch (err) {
        log("points: " + err);
      }
    }
  }
  return diagram;
}

function buildSequence(root, d) {
  const diagram = app.factory.createDiagram({
    id: "UMLSequenceDiagram",
    parent: root,
    diagramInitializer: (x) => (x.name = d.name),
  });
  const interaction = diagram._parent;
  setProp(interaction, "name", d.title);
  const views = {};
  for (const l of d.lifelines) {
    let typeEl;
    if (l.kind === "actor") {
      typeEl = app.factory.createModel({ id: "UMLActor", parent: root, modelInitializer: (m) => (m.name = l.name) });
    } else {
      typeEl = app.factory.createModel({ id: "UMLClass", parent: root, modelInitializer: (m) => (m.name = l.name) });
      if (l.kind !== "participant") setProp(typeEl, "stereotype", stereo(l.kind));
    }
    const v = app.factory.createModelAndView({
      id: "UMLLifeline",
      parent: interaction,
      diagram,
      x1: l.x, y1: d.top, x2: l.x + l.w, y2: d.bottom,
      modelInitializer: (m) => (m.name = ""),
    });
    setProp(v.model.represent, "type", typeEl);
    setProp(v, "stereotypeDisplay", l.kind === "participant" ? "label" : "icon");
    views[l.id] = v;
  }
  for (const m of d.messages) {
    const t = views[m.from], h = views[m.to];
    app.factory.createModelAndView({
      id: "UMLMessage",
      parent: interaction,
      diagram,
      tailView: t, headView: h, tailModel: t.model, headModel: h.model,
      x1: t.left + t.width / 2, y1: m.y, x2: h.left + h.width / 2, y2: m.y,
      modelInitializer: (x) => {
        x.name = m.text;
        if (m.reply) x.messageSort = "reply";
      },
    });
  }
  for (const f of d.fragments || []) {
    if (f.op === "ref") {
      const u = app.factory.createModelAndView({
        id: "UMLInteractionUse",
        parent: interaction,
        diagram,
        x1: f.x1, y1: f.y1, x2: f.x2, y2: f.y2,
        modelInitializer: (x) => (x.name = ""),
      });
      pendingRefs.push([u.model, f.text]);
      continue;
    }
    const v = app.factory.createModelAndView({
      id: "UMLCombinedFragment",
      parent: interaction,
      diagram,
      x1: f.x1, y1: f.y1, x2: f.x2, y2: f.y2,
      modelInitializer: (x) => { x.name = ""; x.interactionOperator = f.op; },
    });
    const frag = v.model;
    setProp(frag.operands[0], "guard", f.guards[0] || "");
    for (let i = 1; i < f.guards.length; i++) {
      app.factory.createModel({
        id: "UMLInteractionOperand",
        parent: frag,
        field: "operands",
        modelInitializer: (o) => (o.guard = f.guards[i]),
      });
    }
    const ops = v.operandCompartment.subViews;
    for (let i = 0; i < ops.length && i < f.heights.length; i++) setProp(ops[i], "height", f.heights[i]);
  }
  // Khung "sd <tên>" do StarUML tự tạo: kéo cho bao trọn sơ đồ
  const frame = diagram.ownedViews.find((x) => x instanceof type.UMLFrameView);
  if (frame && d.frame) {
    setProp(frame, "left", d.frame[0]);
    setProp(frame, "top", d.frame[1]);
    setProp(frame, "width", d.frame[2] - d.frame[0]);
    setProp(frame, "height", d.frame[3] - d.frame[1]);
  }
  return diagram;
}

function buildUseCase(root, d) {
  const diagram = app.factory.createDiagram({
    id: "UMLUseCaseDiagram",
    parent: root,
    diagramInitializer: (x) => (x.name = d.name),
  });
  const views = {};
  if (d.subject) {
    app.factory.createModelAndView({
      id: "UMLUseCaseSubject", parent: root, diagram,
      x1: d.subject.x1, y1: d.subject.y1, x2: d.subject.x2, y2: d.subject.y2,
      modelInitializer: (m) => (m.name = d.subject.name),
    });
  }
  for (const n of d.nodes) {
    const v = app.factory.createModelAndView({
      id: n.kind === "actor" ? "UMLActor" : "UMLUseCase",
      parent: root, diagram,
      x1: n.x1, y1: n.y1, x2: n.x2, y2: n.y2,
      modelInitializer: (m) => (m.name = n.name),
    });
    views[n.id] = v;
  }
  const relMap = { assoc: "UMLAssociation", include: "UMLInclude", extend: "UMLExtend", general: "UMLGeneralization" };
  for (const e of d.links) {
    const t = views[e.from], h = views[e.to];
    const v = app.factory.createModelAndView({
      id: relMap[e.kind], parent: t.model, diagram,
      tailView: t, headView: h, tailModel: t.model, headModel: h.model,
    });
    if (e.kind === "assoc") {
      setProp(v.model.end1, "navigable", "unspecified");
      setProp(v.model.end2, "navigable", "unspecified");
    }
    setProp(v, "lineStyle", e.style === undefined ? 1 : e.style);
  }
  return diagram;
}

// ------------------------------------------------------------- sơ đồ lớp
function addMembers(cls, d) {
  for (const a of d.attrs || []) {
    app.factory.createModel({
      id: "UMLAttribute", parent: cls, field: "attributes",
      modelInitializer: (m) => { m.name = a[0]; m.type = a[1] || ""; m.visibility = a[2] || "private"; },
    });
  }
  for (const o of d.ops || []) {
    app.factory.createModel({
      id: "UMLOperation", parent: cls, field: "operations",
      modelInitializer: (m) => { m.name = o; m.visibility = "public"; },
    });
  }
}

function buildClass(root, d) {
  const diagram = app.factory.createDiagram({
    id: "UMLClassDiagram", parent: root, diagramInitializer: (x) => (x.name = d.name),
  });
  const views = {};
  for (const n of d.nodes) {
    if (n.kind === "actor") {
      views[n.id] = app.factory.createModelAndView({
        id: "UMLActor", parent: root, diagram, x1: n.x, y1: n.y, x2: n.x + 40, y2: n.y + 70,
        modelInitializer: (m) => (m.name = n.name),
      });
      continue;
    }
    const v = app.factory.createModelAndView({
      id: "UMLClass", parent: root, diagram, x1: n.x, y1: n.y, x2: n.x + (n.w || 160), y2: n.y + 40,
      modelInitializer: (m) => (m.name = n.name),
    });
    if (n.stereo) {
      setProp(v.model, "stereotype", stereo(n.stereo));
      setProp(v, "stereotypeDisplay", "decoration-label");
    }
    addMembers(v.model, n);
    if (!(n.ops || []).length) setProp(v, "suppressOperations", true);
    views[n.id] = v;
  }
  for (const e of d.links) linkUML(root, diagram, views, e);
  return diagram;
}

function linkUML(root, diagram, views, e) {
  const t = views[e.from], h = views[e.to];
  const ids = { dep: "UMLDependency", assoc: "UMLAssociation", comp: "UMLAssociation", general: "UMLGeneralization" };
  const v = app.factory.createModelAndView({
    id: ids[e.kind], parent: t.model, diagram,
    tailView: t, headView: h, tailModel: t.model, headModel: h.model,
    modelInitializer: (m) => { if (e.label) m.name = e.label; },
  });
  if (e.kind === "assoc" || e.kind === "comp") {
    setProp(v.model.end1, "navigable", "unspecified");
    setProp(v.model.end2, "navigable", "unspecified");
    if (e.m1) setProp(v.model.end1, "multiplicity", e.m1);
    if (e.m2) setProp(v.model.end2, "multiplicity", e.m2);
    if (e.kind === "comp") setProp(v.model.end2, "aggregation", "composite");
  }
  setProp(v, "lineStyle", e.style === undefined ? 1 : e.style);
  if (v.showVisibility !== undefined) setProp(v, "showVisibility", false);
  return v;
}

// ------------------------------------------------------------- sơ đồ trạng thái
function buildState(root, d) {
  const diagram = app.factory.createDiagram({
    id: "UMLStatechartDiagram", parent: root, diagramInitializer: (x) => (x.name = d.name),
  });
  const sm = diagram._parent;
  const views = {};
  for (const n of d.nodes) {
    let id = "UMLState", opt = {};
    if (n.kind === "initial") { id = "UMLPseudostate"; opt.pseudostateKind = "initial"; }
    if (n.kind === "final") id = "UMLFinalState";
    const w = n.kind === "state" ? (n.w || 170) : 26;
    const h = n.kind === "state" ? 50 : 26;
    const v = app.factory.createModelAndView(Object.assign({
      id, parent: sm, diagram, x1: n.x, y1: n.y, x2: n.x + w, y2: n.y + h,
      modelInitializer: (m) => { if (n.name) m.name = n.name; },
    }, opt));
    views[n.id] = v;
  }
  for (const e of d.links) {
    const t = views[e.from], h = views[e.to];
    const v = app.factory.createModelAndView({
      id: "UMLTransition", parent: sm, diagram,
      tailView: t, headView: h, tailModel: t.model, headModel: h.model,
      modelInitializer: (m) => { m.guard = e.label || ""; },
    });
    setProp(v, "lineStyle", e.style === undefined ? 1 : e.style);
    if (e.points) {
      setProp(v, "lineStyle", 0);
      v.points.clear();
      for (const p of e.points) v.points.add(new type.Point(p[0], p[1]));
    }
  }
  return diagram;
}

// ------------------------------------------------------------- ERD
function buildERD(root, d) {
  const project = app.project.getProject();
  const dm = app.factory.createModel({ id: "ERDDataModel", parent: project, modelInitializer: (m) => (m.name = d.name) });
  const diagram = app.factory.createDiagram({ id: "ERDDiagram", parent: dm, diagramInitializer: (x) => (x.name = d.name) });
  const views = {};
  for (const n of d.nodes) {
    const v = app.factory.createModelAndView({
      id: "ERDEntity", parent: dm, diagram, x1: n.x, y1: n.y, x2: n.x + 200, y2: n.y + 60,
      modelInitializer: (m) => (m.name = n.name),
    });
    for (const c of n.cols) {
      app.factory.createModel({
        id: "ERDColumn", parent: v.model, field: "columns",
        modelInitializer: (m) => {
          m.name = c[0]; m.type = c[1]; m.length = c[2] || "";
          m.primaryKey = (c[3] || "").includes("PK"); m.foreignKey = (c[3] || "").includes("FK");
          m.unique = (c[3] || "").includes("UK");
        },
      });
    }
    views[n.id] = v;
  }
  for (const e of d.links) {
    const t = views[e.from], h = views[e.to];
    const v = app.factory.createModelAndView({
      id: "ERDRelationship", parent: dm, diagram,
      tailView: t, headView: h, tailModel: t.model, headModel: h.model,
      modelInitializer: (m) => { m.name = e.label || ""; },
    });
    setProp(v.model.end1, "cardinality", e.c1);
    setProp(v.model.end2, "cardinality", e.c2);
    setProp(v, "lineStyle", 0);
  }
  return diagram;
}

// ------------------------------------------------------------- kiến trúc, triển khai
function buildStructure(root, d) {
  const diagram = app.factory.createDiagram({
    id: d.diagramType, parent: root, diagramInitializer: (x) => (x.name = d.name),
  });
  const views = {};
  const ids = { package: "UMLPackage", component: "UMLComponent", node: "UMLNode", artifact: "UMLArtifact", actor: "UMLActor" };
  for (const n of d.nodes) {
    const v = app.factory.createModelAndView({
      id: ids[n.kind], parent: root, diagram,
      x1: n.x, y1: n.y, x2: n.x + n.w, y2: n.y + n.h,
      modelInitializer: (m) => (m.name = n.name),
    });
    if (n.kind !== "actor") {
      setProp(v, "autoResize", false);
      setProp(v, "left", n.x); setProp(v, "top", n.y);
      setProp(v, "width", n.w); setProp(v, "height", n.h);
    }
    if (n.kind === "package") setProp(v, "zIndex", -1);
    views[n.id] = v;
  }
  for (const e of d.links) linkUML(root, diagram, views, e);
  return diagram;
}

function build(specPath) {
  const spec = JSON.parse(fs.readFileSync(specPath, "utf8"));
  const project = app.project.getProject();
  setProp(project, "name", spec.projectName || "SignBridge");
  const root = app.factory.createModel({
    id: "UMLModel",
    parent: project,
    modelInitializer: (m) => (m.name = spec.modelName || "SignBridge"),
  });
  for (const d of spec.diagrams) {
    try {
      if (d.kind === "activity") buildActivity(root, d);
      else if (d.kind === "sequence") buildSequence(root, d);
      else if (d.kind === "usecase") buildUseCase(root, d);
      else if (d.kind === "class") buildClass(root, d);
      else if (d.kind === "state") buildState(root, d);
      else if (d.kind === "erd") buildERD(root, d);
      else if (d.kind === "structure") buildStructure(root, d);
      log("OK " + d.name);
    } catch (err) {
      log("LOI " + d.name + ": " + (err.stack || err));
    }
  }
  // "ref" trỏ tới đúng sơ đồ tuần tự được tham chiếu (theo tên interaction)
  for (const [use, title] of pendingRefs) {
    const target = app.repository.select("@UMLInteraction").find((x) => x.name === title);
    if (target) setProp(use, "refersTo", target);
    else log("khong tim thay interaction: " + title);
  }
  fs.writeFileSync(spec.out, app.repository.writeObject(project), "utf8");
  // Đánh dấu đã lưu để StarUML thoát ngay, không hỏi "lưu thay đổi?"
  app.repository.setModified(false);
  if (app.modifiedChanged) app.modifiedChanged();
  log("saved " + spec.out);
}

function init() {
  app.commands.register("signbridge:build", (specPath) => {
    try {
      build(specPath);
    } catch (err) {
      log("LOI " + (err.stack || err));
    }
  });
}

exports.init = init;
