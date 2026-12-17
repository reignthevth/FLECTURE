#!/usr/bin/env node
/* Dependency-free tests: node test/run.js
   Optional: ORIG=/path/to/older/single-file-tracker.html node test/run.js
   also checks that the report functions give byte-identical results to that older file. */
"use strict";
const fs = require("fs"), path = require("path"), assert = require("assert");

const FIXED = Date.UTC(2026, 11, 15, 10, 30, 0);   // fixed clock so the ZIP timestamps match between runs
class FixedDate extends Date {
  constructor(...a){ if (a.length) super(...a); else super(FIXED); }
  static now(){ return FIXED; }
}
function loadCore(file, fixedDate){
  const html = fs.readFileSync(file, "utf8");
  const m = html.match(/<script id="core">([\s\S]*?)<\/script>/);
  if (!m) throw new Error("no <script id=\"core\"> in "+file);
  const module = {exports:{}};
  new Function("module", "Date", m[1])(module, fixedDate ? FixedDate : Date);
  return module.exports;
}
const APP = path.join(__dirname, "..", "index.html");
const C = loadCore(APP, false);

let passed = 0, failed = 0;
const queue = [];
function test(name, fn){ queue.push([name, fn]); }

/* ---------------- sample data (synthetic) ---------------- */
const sampleEntries = () => [
  {id:"a1", date:"2026-11-28", start:"09:00", end:"12:30", breakMin:15, hours:3.25, category:"Meeting", description:"Kick-off", output:"", include:true},
  {id:"a2", date:"2026-12-01", start:"", end:"", breakMin:0, hours:0.5, category:"Literature review", description:"Reading – Ünïcödé & <tags>", output:"notes", include:true},
  {id:"a3", date:"2026-12-07", start:"10:45", end:"17:00", breakMin:135, hours:4, category:"Hardware", description:"Comparison", output:"pdf", include:true},
  {id:"a4", date:"2026-12-07", start:"", end:"", breakMin:0, hours:1.13, category:"Simulation", description:"Model", output:"", include:true},
  {id:"a5", date:"2026-12-12", start:"", end:"", breakMin:0, hours:null, category:"Diagrams", description:"Open hours", output:"x.png", include:true},
  {id:"a6", date:"2026-12-12", start:"", end:"", breakMin:0, hours:2, category:"Other", description:"Excluded", output:"", include:false},
  {id:"a7", date:"2026-12-31", start:"22:00", end:"01:30", breakMin:0, hours:3.5, category:"", description:"Night", output:"", include:true},
  {id:"a8", date:"2027-02-03", start:"08:00", end:"17:00", breakMin:45, hours:8.25, category:"Software", description:"Feb", output:"", include:true},
  {id:"a9", date:"2027-03-15", start:"", end:"", breakMin:0, hours:7.4, category:"Meeting", description:"Mar", output:"", include:true},
];
const sampleSettings = () => ({name:"Test Person", project:"Sample project", supervisor:"Sample supervisor", pomo:false, work:25, brk:5, longBrk:15,
  maxH:10, round:0, showBalance:true, periods:[{from:"2027-02", hours:39}, {from:"2027-03", hours:20}]});
const bytes = parts => Buffer.concat(parts.map(p => Buffer.from(p.buffer, p.byteOffset, p.byteLength)));

/* ---------------- report functions ---------------- */
test("report functions still work on sample data", () => {
  const s = C.monthSummary(sampleEntries(), "2026-12", 0);
  assert.strictEqual(s.total, 9.13); assert.strictEqual(s.todo, 1); assert.strictEqual(s.off, 1);
  assert.strictEqual(C.targetFor(sampleSettings().periods, "2027-01"), 0);
  assert.strictEqual(C.targetFor(sampleSettings().periods, "2027-02"), 39);
  const bal = C.balanceRows(sampleEntries(), sampleSettings(), "2027-03");
  assert.strictEqual(bal.length, 5); assert.strictEqual(bal[bal.length-1].cum, r2(3.25+9.13+0+(8.25-39)+(7.4-20)));
  const x = C.buildXlsx(C.normalizeData({entries:sampleEntries()}).entries, sampleSettings(), "2026-12");
  assert.ok(bytes(x.parts).length > 1000);
});
function r2(x){ return Math.round(x*100)/100; }

test("report functions match the older single-file version (needs ORIG=...)", () => {
  const orig = process.env.ORIG;
  if (!orig){ console.log("    (skipped: set ORIG=/path/to/older/tracker.html to run)"); return "skip"; }
  const O = loadCore(orig, true), N = loadCore(APP, true);
  const ents = sampleEntries(), normalized = N.normalizeData({entries:sampleEntries()}).entries;
  for (const ym of ["2026-11","2026-12","2027-01","2027-02","2027-03"]){
    for (const step of [0, 0.25, 0.5]){
      assert.deepStrictEqual(JSON.stringify(N.monthSummary(ents, ym, step)), JSON.stringify(O.monthSummary(ents, ym, step)), `monthSummary ${ym} ${step}`);
      for (const showBalance of [true, false]){
        const S = {...sampleSettings(), round:step, showBalance};
        const a = bytes(O.buildXlsx(ents, S, ym).parts), b = bytes(N.buildXlsx(normalized, {...N.normalizeData({settings:S}).settings}, ym).parts);
        assert.ok(a.equals(b), `xlsx bytes differ for ${ym} round=${step} balance=${showBalance}`);
      }
    }
    assert.deepStrictEqual(N.balanceRows(ents, sampleSettings(), ym), O.balanceRows(ents, sampleSettings(), ym), `balanceRows ${ym}`);
    assert.strictEqual(N.targetFor(sampleSettings().periods, ym), O.targetFor(sampleSettings().periods, ym));
  }
  for (let d = new Date(2024, 0, 1); d < new Date(2028, 0, 10); d.setDate(d.getDate()+1)) assert.strictEqual(N.isoWeek(d), O.isoWeek(d));
  for (let y = 2025; y <= 2028; y++) for (let mi = 0; mi < 12; mi++) assert.strictEqual(JSON.stringify(N.monthWeeks(y, mi)), JSON.stringify(O.monthWeeks(y, mi)));
  /* the older file's own first-run entries go through the new code unchanged */
  if (O.seedEntries){
    const seed = O.seedEntries(), S = {...sampleSettings(), periods:[{from:"2027-02", hours:39}]};
    const a = bytes(O.buildXlsx(seed, S, "2026-12").parts), b = bytes(N.buildXlsx(N.normalizeData({entries:seed}).entries, N.normalizeData({settings:S}).settings, "2026-12").parts);
    assert.ok(a.equals(b), "xlsx differs for the older file's own entries");
  }
});

/* ---------------- merge ---------------- */
const T = n => new Date(Date.UTC(2026, 11, 1, 0, 0, n)).toISOString();
const E = (id, n, extra={}) => ({id, date:"2026-12-10", start:"", end:"", breakMin:0, hours:1, category:"Other", description:id+"@"+n, output:"", include:true, updatedAt:T(n), ...extra});
const D = (entries, more={}) => C.normalizeData({entries, ...more});
const ids = d => d.entries.map(e => e.id).sort().join(",");
const both = (a, b, fn) => { const m1 = C.mergeData(a, b), m2 = C.mergeData(b, a); assert.ok(C.sameData(m1, m2), "merge is not symmetric"); fn(m1); return m1; };

test("merge: concurrent adds keep both", () => {
  both(D([E("x", 1), E("a", 2)]), D([E("x", 1), E("b", 3)]), m => assert.strictEqual(ids(m), "a,b,x"));
});
test("merge: edit vs edit, newer wins", () => {
  both(D([E("x", 2, {description:"laptop"})]), D([E("x", 3, {description:"phone"})]), m => assert.strictEqual(m.entries[0].description, "phone"));
});
test("merge: equal times pick the same version on both sides", () => {
  both(D([E("x", 2, {description:"one"})]), D([E("x", 2, {description:"two"})]), m => assert.strictEqual(m.entries.length, 1));
});
test("merge: delete after edit removes the entry", () => {
  both(D([], {deleted:{x:T(5)}}), D([E("x", 4)]), m => { assert.strictEqual(ids(m), ""); assert.ok(m.deleted.x); });
});
test("merge: edit after delete keeps the entry and drops the tombstone", () => {
  both(D([], {deleted:{x:T(5)}}), D([E("x", 6)]), m => { assert.strictEqual(ids(m), "x"); assert.strictEqual(m.deleted.x, undefined); });
});
test("merge: tombstone stops a stale copy from coming back, repeatedly", () => {
  const stale = D([E("x", 1), E("y", 1)]);
  let m = C.mergeData(D([E("y", 1)], {deleted:{x:T(3)}}), stale);
  assert.strictEqual(ids(m), "y");
  m = C.mergeData(m, stale); m = C.mergeData(stale, m);
  assert.strictEqual(ids(m), "y");
});
test("merge: wipe removes everything older, keeps newer, and propagates", () => {
  const wiped = D([], {wipedAt:T(10)});
  const other = D([E("a", 1), E("b", 9), E("c", 11)], {deleted:{z:T(5), q:T(12)}});
  both(wiped, other, m => {
    assert.strictEqual(ids(m), "c"); assert.strictEqual(m.wipedAt, T(10));
    assert.deepStrictEqual(Object.keys(m.deleted), ["q"]);   // tombstones older than the wipe are pruned
  });
});
test("merge: legacy entries without updatedAt lose to timestamped ones and are wiped", () => {
  const legacy = {settings:{name:"old"}, entries:[{id:"x", date:"2026-12-10", hours:1, description:"legacy"}]};
  both(legacy, D([E("x", 1, {description:"new"})]), m => assert.strictEqual(m.entries[0].description, "new"));
  both(legacy, D([], {wipedAt:T(1)}), m => assert.strictEqual(m.entries.length, 0));
});
test("merge: settings last writer wins", () => {
  const a = C.normalizeData({settings:{name:"A", updatedAt:T(1)}}), b = C.normalizeData({settings:{name:"B", updatedAt:T(2)}});
  both(a, b, m => assert.strictEqual(m.settings.name, "B"));
  both(C.normalizeData({}), C.normalizeData({settings:{name:"Remote", periods:[{from:"2027-02", hours:39}], updatedAt:T(1)}}),
    m => { assert.strictEqual(m.settings.name, "Remote"); assert.strictEqual(m.settings.periods[0].hours, 39); });
});
test("merge: idempotent and keeps local order first", () => {
  const a = D([E("b", 1), E("a", 1)]), m = C.mergeData(a, D([E("c", 1)]));
  assert.deepStrictEqual(m.entries.map(e => e.id), ["b","a","c"]);
  assert.ok(C.sameData(C.mergeData(m, m), m));
});
test("normalize: drops broken entries and fills defaults", () => {
  const n = C.normalizeData({entries:[null, {id:"x"}, {date:"2026-01-01"}, {id:"ok", date:"2026-01-01"}], settings:{periods:"bad"}});
  assert.strictEqual(ids(n), "ok"); assert.deepStrictEqual(n.settings.periods, []); assert.strictEqual(n.settings.maxH, 10);
  assert.strictEqual(n.settings.project, ""); assert.strictEqual(n.settings.supervisor, "");
});
test("base64 is UTF-8 safe", () => {
  const s = JSON.stringify({d:"ÇĞİÖŞÜ çğıöşü – €😀 \u0000"}).repeat(3000);
  assert.strictEqual(C.b64d(C.b64e(s)), s);
  assert.strictEqual(C.b64d(Buffer.from(s, "utf8").toString("base64").replace(/(.{60})/g, "$1\n")), s);
});

/* ---------------- sync against a fake GitHub ---------------- */
function fakeGitHub(){
  const gh = {file:null, sha:null, n:0, calls:[], beforePut:null, status:null};
  gh.fetch = async (url, o) => {
    assert.ok(url.startsWith("https://api.github.com/repos/me/FLECTURE-data/contents/worklog.json"), url);
    assert.strictEqual(o.headers.Authorization, "Bearer tkn");
    const method = o.method || "GET"; gh.calls.push(method);
    const res = (status, body) => ({status, ok:status >= 200 && status < 300, json:async () => body});
    if (gh.status && gh.status[method]) return res(gh.status[method], {message:"err"});
    if (method === "GET"){
      if (gh.file == null) return res(404, {message:"Not Found"});
      return res(200, {sha:gh.sha, content:Buffer.from(gh.file, "utf8").toString("base64").replace(/(.{60})/g, "$1\n")});
    }
    if (gh.beforePut){ const f = gh.beforePut; gh.beforePut = null; f(); }
    const b = JSON.parse(o.body);
    if (gh.file != null && b.sha !== gh.sha) return res(b.sha ? 409 : 422, {message:"sha"});
    if (gh.file == null && b.sha) return res(422, {message:"sha for missing file"});
    gh.file = Buffer.from(b.content, "base64").toString("utf8"); gh.sha = "sha"+(++gh.n);
    return res(200, {content:{sha:gh.sha}});
  };
  gh.data = () => JSON.parse(gh.file);
  gh.write = d => { gh.file = JSON.stringify(d); gh.sha = "sha"+(++gh.n); };
  return gh;
}
function device(gh, initial, connected=true){
  const dev = {db:C.normalizeData(initial), sets:0, statuses:[]};
  dev.sync = C.createSync({
    fetch:(...a) => gh.fetch(...a),
    getConfig:() => connected ? {owner:"me", repo:"FLECTURE-data", token:"tkn"} : null,
    getLocal:() => dev.db, setLocal:d => { dev.db = d; dev.sets++; },
    onStatus:s => dev.statuses.push(s.busy ? "busy" : s.err ? "err" : s.ok ? "ok" : "idle"), delay:20,
  });
  return dev;
}

test("sync: remote file missing -> local is pushed", async () => {
  const gh = fakeGitHub(), dev = device(gh, {entries:[E("a", 1), E("b", 2)], settings:{name:"N", updatedAt:T(1)}});
  await dev.sync.sync();
  assert.deepStrictEqual(gh.calls, ["GET", "PUT"]);
  assert.ok(C.sameData(gh.data(), dev.db)); assert.ok(gh.data().savedAt); assert.strictEqual(gh.data().schema, 2);
  assert.strictEqual(dev.sync.state.ok, true); assert.strictEqual(dev.sync.state.err, "");
  /* nothing changed -> next sync only reads */
  gh.calls.length = 0; await dev.sync.sync(); assert.deepStrictEqual(gh.calls, ["GET"]);
});
test("sync: remote exists -> merged by id, both sides updated", async () => {
  const gh = fakeGitHub();
  gh.write(C.normalizeData({entries:[E("r", 3), E("shared", 5, {description:"remote newer"})], deleted:{gone:T(9)}, settings:{name:"Remote", updatedAt:T(2)}}));
  const dev = device(gh, {entries:[E("l", 4), E("shared", 1), E("gone", 2)], settings:{name:"Local", updatedAt:T(1)}});
  await dev.sync.sync();
  assert.strictEqual(ids(dev.db), "l,r,shared"); assert.strictEqual(dev.db.settings.name, "Remote");
  assert.strictEqual(dev.db.entries.find(e => e.id === "shared").description, "remote newer");
  assert.ok(C.sameData(gh.data(), dev.db)); assert.deepStrictEqual(gh.calls, ["GET", "PUT"]);
});
test("sync: fresh empty device adopts remote without writing", async () => {
  const gh = fakeGitHub(); gh.write(C.normalizeData({entries:[E("r", 3)], settings:{name:"Remote", updatedAt:T(2)}}));
  const dev = device(gh, {});
  await dev.sync.sync();
  assert.strictEqual(ids(dev.db), "r"); assert.strictEqual(dev.db.settings.name, "Remote"); assert.deepStrictEqual(gh.calls, ["GET"]);
});
test("sync: 409 conflict -> re-pull, merge, retry", async () => {
  const gh = fakeGitHub(); gh.write(C.normalizeData({entries:[E("r", 1)]}));
  const dev = device(gh, {entries:[E("l", 2)]});
  gh.beforePut = () => gh.write(C.mergeData(gh.data(), D([E("other", 3)])));   // another device writes in between
  await dev.sync.sync();
  assert.deepStrictEqual(gh.calls, ["GET", "PUT", "GET", "PUT"]);
  assert.strictEqual(ids(gh.data()), "l,other,r"); assert.strictEqual(ids(dev.db), "l,other,r"); assert.strictEqual(dev.sync.state.ok, true);
});
test("sync: 422 (missing sha) is treated like a conflict", async () => {
  const gh = fakeGitHub(), dev = device(gh, {entries:[E("l", 2)]});
  gh.beforePut = () => gh.write(C.normalizeData({entries:[E("r", 1)]}));        // file created after our 404
  await dev.sync.sync();
  assert.deepStrictEqual(gh.calls, ["GET", "PUT", "GET", "PUT"]); assert.strictEqual(ids(gh.data()), "l,r");
});
test("sync: error messages for 401 / 403 / 404 / offline", async () => {
  for (const [code, method, word] of [[401, "GET", "token"], [403, "PUT", "Read and write"], [404, "PUT", "not found"]]){
    const gh = fakeGitHub(); gh.status = {[method]:code};
    const dev = device(gh, {entries:[E("l", 1)]});
    await dev.sync.sync();
    assert.ok(dev.sync.state.err.includes(word), code+": "+dev.sync.state.err); assert.strictEqual(dev.sync.state.ok, false);
    assert.strictEqual(ids(dev.db), "l");
  }
  const gh = fakeGitHub(), dev = device(gh, {entries:[E("l", 1)]});
  gh.fetch = async () => { throw new TypeError("Failed to fetch"); };
  await dev.sync.sync(); assert.ok(/offline/.test(dev.sync.state.err));
  const bad = fakeGitHub(); bad.file = "{not json"; bad.sha = "s";
  const d2 = device(bad, {}); await d2.sync.sync(); assert.ok(/could not be read/.test(d2.sync.state.err));
});
test("sync: not configured -> no requests", async () => {
  const gh = fakeGitHub(), dev = device(gh, {entries:[E("l", 1)]}, false);
  await dev.sync.sync(); dev.sync.schedule(); await dev.sync.maybePull(0);
  assert.deepStrictEqual(gh.calls, []);
});
test("sync: debounce collapses many changes into one sync", async () => {
  const gh = fakeGitHub(), dev = device(gh, {entries:[E("l", 1)]});
  for (let i = 0; i < 5; i++) dev.sync.schedule();
  await new Promise(r => setTimeout(r, 120));
  assert.deepStrictEqual(gh.calls, ["GET", "PUT"]);
});
test("sync: edit made while a sync is in flight is kept and pushed afterwards", async () => {
  const gh = fakeGitHub(); gh.write(C.normalizeData({entries:[E("r", 1)]}));
  const dev = device(gh, {entries:[E("l", 2)]});
  const realFetch = gh.fetch; let first = true;
  gh.fetch = async (u, o) => {
    if (first && (o.method || "GET") === "GET"){ first = false; dev.db.entries.push(E("typed", 3)); dev.sync.sync(); }
    return realFetch(u, o);
  };
  await dev.sync.sync();
  await new Promise(r => setTimeout(r, 20));
  assert.strictEqual(ids(dev.db), "l,r,typed"); assert.strictEqual(ids(gh.data()), "l,r,typed");
});
test("sync: two devices converge (adds, deletes, wipe)", async () => {
  const gh = fakeGitHub();
  const laptop = device(gh, {entries:[E("a", 1), E("b", 1)]}), phone = device(gh, {});
  await laptop.sync.sync(); await phone.sync.sync();
  assert.strictEqual(ids(phone.db), "a,b");
  phone.db.entries.push(E("p", 5)); phone.db.deleted.a = T(6); phone.db.entries = phone.db.entries.filter(e => e.id !== "a");
  laptop.db.entries.push(E("l", 7)); laptop.db.entries.find(e => e.id === "b").description = "edited"; laptop.db.entries.find(e => e.id === "b").updatedAt = T(8);
  await phone.sync.sync(); await laptop.sync.sync(); await phone.sync.sync();
  assert.strictEqual(ids(laptop.db), "b,l,p"); assert.ok(C.sameData(laptop.db, phone.db)); assert.ok(C.sameData(gh.data(), phone.db));
  assert.strictEqual(phone.db.entries.find(e => e.id === "b").description, "edited");
  /* wipe on the laptop; the phone adds one entry after the wipe */
  laptop.db.entries = []; laptop.db.deleted = {}; laptop.db.wipedAt = T(20);
  await laptop.sync.sync();
  phone.db.entries.push(E("after", 21));
  await phone.sync.sync(); await laptop.sync.sync();
  assert.strictEqual(ids(phone.db), "after"); assert.ok(C.sameData(laptop.db, phone.db)); assert.ok(C.sameData(gh.data(), laptop.db));
});

(async () => {
  for (const [name, fn] of queue){
    try { const r = await fn(); console.log((r === "skip" ? "SKIP " : "ok   ")+name); passed++; }
    catch(e){ failed++; console.log("FAIL "+name+"\n     "+(e && e.stack || e).toString().split("\n").slice(0, 4).join("\n     ")); }
  }
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(failed ? 1 : 0);
})();
