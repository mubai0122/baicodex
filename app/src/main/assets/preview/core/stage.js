/**
 * Shared render stage of the bundled model viewer pages.
 *
 * One opaque webgl renderer copied every frame into a plain 2d canvas, a fixed scene with the
 * display helpers, the orbit controls, the drawer hooks and the host probes all live here. Each
 * page only supplies the parser that turns the model bytes into a root object, so glb and stl
 * never drift apart on the rendering behaviour the host relies on.
 */
import *as THREE from '../vendor/three.module.min.js';
import { OrbitControls } from '../vendor/OrbitControls.js';

export { THREE };

// Every failure path reports to the host log so a blank page never stays unexplained
export function glbLog(msg) {
    if (window.BaiGlb && BaiGlb.log)
        BaiGlb.log(msg);
}

// Boot options come from the host settings page as a query string, a missing or dirty value
// falls back to the same default the host uses so the page never runs on a garbage number
const Q = new URLSearchParams(location.search);
function qNum(key, def, min, max) {
    const v = Number(Q.get(key));
    if (!isFinite(v) || Q.get(key) === null || Q.get(key) === '')
        return def;
    return Math.min(Math.max(Math.round(v), min), max);
}
const OPT = {
    bg: (function () {
        const s = (Q.get('bg') || '').replace(/^#/, '');
        return /^[0-9a-fA-F]{6}$/.test(s) ? s : '10131a';
    })(),
    fov: qNum('fov', 42, 20, 90),
    dist: qNum('dist', 135, 80, 200),
    dpr: qNum('dpr', 2, 1, 3),
    aa: Q.get('aa') !== '0',
    play: Q.get('play') !== '0',
    loop: Q.get('loop') !== '0',
    engine: (Q.get('engine') || 'webview').toLowerCase(),
    // Grid cells across the model, an even count keeps the centre line on the origin
    gridDiv: qNum('gridDiv', 10, 4, 40),
    // Overlay switches the host draws itself, the page only reports the camera they read
    compass: Q.get('compass') === '1',
    zoomPad: Q.get('zoomPad') === '1',
    perf: Q.get('perf') === '1',
};
document.documentElement.style.background = '#' + OPT.bg;
document.body.style.background = '#' + OPT.bg;

const hint = document.getElementById('hint');

export function setHint(text) {
    hint.textContent = text;
    hint.style.display = text ? 'block' : 'none';
}

// The viewer never fetches the model over the network: the host streams the file through
// the BaiGlb bridge so a multi megabyte model never goes through WebView resource interception
export function readModel() {
    const total = BaiGlb.size();
    if (!total)
        throw new Error('0File');
    const CHUNK = 384 * 1024;
    const out = new Uint8Array(total);
    let off = 0;
    while (off < total) {
        const n = Math.min(CHUNK, total - off);
        const bin = atob(BaiGlb.read(off, n));
        for (let i = 0; i < bin.length; i++)
            out[off + i] = bin.charCodeAt(i);
        off += n;
        setHint('Loading… ' + Math.round((off / total) * 100) + '%');
    }
    return out.buffer;
}

let renderer;
try {
    // An opaque gl surface keeps the page on the ordinary compositing path, a transparent
    // surface has the gpu canvas layer dropped on several WebView builds
    renderer = new THREE.WebGLRenderer({
        antialias: OPT.aa,
        alpha: false
    });
} catch (e) {
    // A device without a usable WebGL context must say so instead of showing an empty page
    const msg = (e && e.message) || String(e);
    setHint('3D Not Create\n' + msg);
    if (window.BaiGlb && BaiGlb.log)
        BaiGlb.log('webgl failed: ' + msg);
    throw e;
}
renderer.setPixelRatio(Math.min(window.devicePixelRatio, OPT.dpr));
renderer.setSize(window.innerWidth, window.innerHeight);
renderer.outputColorSpace = THREE.SRGBColorSpace;
renderer.toneMapping = THREE.ACESFilmicToneMapping;
renderer.toneMappingExposure = 1.05;
renderer.localClippingEnabled = true;
document.body.appendChild(renderer.domElement);

// The gl canvas is never shown directly: on several WebView builds the compositor drops the
// gpu texture layer of a webgl context while ordinary raster content still paints, so every
// frame is copied into a plain 2d canvas and that mirror is the only visible surface
const stage = document.createElement('canvas');
stage.id = 'stage';
stage.style.cssText = 'position:fixed;left:0;top:0;width:100%;height:100%';
const stageCtx = stage.getContext('2d', {
    alpha: false
});
// A missing 2d context means no mirror at all, the gl canvas then has to stay the visible surface
const mirrorOk = !!stageCtx;
if (mirrorOk) {
    stage.style.display = 'block';
    document.body.appendChild(stage);
    renderer.domElement.style.display = 'none';
} else {
    // Without a mirror the gl canvas must fill the viewport itself
    renderer.domElement.style.position = 'fixed';
    renderer.domElement.style.left = '0';
    renderer.domElement.style.top = '0';
}
function syncStage() {
    if (!stageCtx)
        return;
    stage.width = renderer.domElement.width;
    stage.height = renderer.domElement.height;
}
syncStage();

glbLog('mirror=' + mirrorOk + ' stage=' + (stageCtx ? stage.width + 'x' + stage.height : 'none'));

// Name the live gl backend, a software or blocked backend shows up here first
(function logGl() {
    const gl = renderer.getContext();
    const dbg = gl.getExtension('WEBGL_debug_renderer_info');
    const attrs = gl.getContextAttributes() || {};
    const info = {
        vendor: dbg ? gl.getParameter(dbg.UNMASKED_VENDOR_WEBGL) : gl.getParameter(gl.VENDOR),
        renderer: dbg ? gl.getParameter(dbg.UNMASKED_RENDERER_WEBGL) : gl.getParameter(gl.RENDERER),
        version: gl.getParameter(gl.VERSION),
        alpha: attrs.alpha === true,
        antialias: attrs.antialias === true,
        alphaBits: gl.getParameter(gl.ALPHA_BITS),
        lost: gl.isContextLost(),
        canvas:[renderer.domElement.width, renderer.domElement.height],
        css:[window.innerWidth, window.innerHeight],
        dpr: window.devicePixelRatio,
        engine: OPT.engine,
    };
    glbLog('gl ' + JSON.stringify(info));
})();
renderer.domElement.addEventListener(
    'webglcontextlost',
    function (e) {
        glbLog('context lost ' + ((e && e.statusMessage) || 'no-status'));
    }
);

const scene = new THREE.Scene();
scene.background = new THREE.Color('#' + OPT.bg);

// A procedural sky and ground equirect image: without an environment map a PBR metal
// surface has nothing to reflect and renders pure black against the dark background
function makeEnv() {
    const c = document.createElement('canvas');
    c.width = 128;
    c.height = 64;
    const g = c.getContext('2d');
    const grad = g.createLinearGradient(0, 0, 0, 64);
    grad.addColorStop(0, '#a8c6ff');
    grad.addColorStop(0.45, '#e9effc');
    grad.addColorStop(0.5, '#3a4253');
    grad.addColorStop(1, '#1a1d24');
    g.fillStyle = grad;
    g.fillRect(0, 0, 128, 64);
    const tex = new THREE.CanvasTexture(c);
    tex.mapping = THREE.EquirectangularReflectionMapping;
    tex.colorSpace = THREE.SRGBColorSpace;
    return tex;
}
scene.environment = makeEnv();

const persp = new THREE.PerspectiveCamera(OPT.fov, window.innerWidth / window.innerHeight, 0.01, 5000);
const ortho = new THREE.OrthographicCamera(-1, 1, 1, -1, -5000, 5000);
let camera = persp;

scene.add(new THREE.HemisphereLight(0xcfe4ff, 0x1a1f2b, 1.15));
const key = new THREE.DirectionalLight(0xffffff, 2.2);
key.position.set(5, 8, 4);
scene.add(key);
const rim = new THREE.DirectionalLight(0x6ea8ff, 0.9);
rim.position.set(-5, 3, -5);
scene.add(rim);

// Tools the drawer toggles, all hidden until the host switches them on
const helpers = new THREE.Group();
scene.add(helpers);

let gridDivNow = OPT.gridDiv;
// Last applied switch set so a grid rebuild can restore the helper placement
let lastTools = null;
let grid = new THREE.GridHelper(10, gridDivNow, 0x44557a, 0x232c3c);
grid.visible = false;
helpers.add(grid);
// Grid density is a boot option, a rebuild swaps the helper while the span scaling stays the same
function rebuildGrid(div) {
    const n = Math.min(Math.max(Math.round(Number(div) || 10), 4), 40);
    if (n === gridDivNow)
        return;
    gridDivNow = n;
    helpers.remove(grid);
    grid.dispose();
    grid = new THREE.GridHelper(10, n, 0x44557a, 0x232c3c);
    grid.visible = !!(lastTools && lastTools.grid);
    helpers.add(grid);
    // Re-apply the switches so the fresh helper gets its span scale and position back
    if (lastTools)
        applyTools(lastTools);
}

const axes = new THREE.AxesHelper(2);
axes.visible = false;
helpers.add(axes);

const plane = new THREE.Mesh(
    new THREE.PlaneGeometry(1, 1),
    new THREE.MeshBasicMaterial({
        color: 0xFFFFFF,
        transparent: true,
        opacity: 0.12,
        side: THREE.DoubleSide
    }),
);
plane.rotation.x = -Math.PI / 2;
plane.visible = false;
helpers.add(plane);

const clipPlane = new THREE.Plane(new THREE.Vector3(1, 0, 0), 0);

let root = null;
let controls = null;
let bounds = new THREE.Box3();
let center = new THREE.Vector3();
let size = new THREE.Vector3(1, 1, 1);
const explodeBase = [];
// Animation state: a model without clips keeps mixer null and the host hides its timeline
let mixer = null;
let animClipCount = 0;
let animName = '';
let animDuration = 0;
let animTime = 0;
let animPlaying = false;
const animClock = new THREE.Clock();

// Facet counters the probe reports, a glb leaves them at zero
let stlTris = 0;
let stlParts = 0;
let stlAscii = false;

// Counters of the stl parser family so the probe can explain a blank stl
export function setStlStats(tris, parts, ascii) {
    stlTris = tris;
    stlParts = parts;
    stlAscii = ascii;
}

function fitCamera() {
    if (!root)
        return;
    const radius = Math.max(size.length() * 0.5, 0.001);
    const dist = (radius / Math.sin((persp.fov * Math.PI) / 360)) * (OPT.dist / 100);
    persp.position.set(center.x + dist * 0.55, center.y + radius * 0.9, center.z + dist * 0.85);
    persp.near = Math.max(radius / 200, 0.001);
    persp.far = radius * 200;
    persp.updateProjectionMatrix();
    ortho.left = -radius * 1.3;
    ortho.right = radius * 1.3;
    ortho.top = radius * 1.3;
    ortho.bottom = -radius * 1.3;
    ortho.near = -radius * 40;
    ortho.far = radius * 40;
    ortho.position.copy(persp.position);
    ortho.zoom = 1;
    ortho.updateProjectionMatrix();
    if (controls) {
        controls.object = camera;
        controls.target.copy(center);
        controls.update();
    }
}

function applyTools(s) {
    if (!root)
        return;
    // Keep the switch set so a later grid rebuild can restore the helper placement
    lastTools = s;
    // A live gridDiv change rebuilds the helper, the recursive apply is guarded by the value check
    if (s.gridDiv !== undefined)
        rebuildGrid(s.gridDiv);
    grid.visible = !!s.grid;
    axes.visible = !!s.axes;
    plane.visible = !!s.plane;
    // Keep the helper geometry around the model instead of the origin
    const span = Math.max(size.x, size.z, 0.001);
    grid.scale.setScalar(span / 10);
    grid.position.set(center.x, bounds.min.y, center.z);
    axes.scale.setScalar(Math.max(span * 0.2, 0.001));
    axes.position.copy(center);
    plane.scale.set(span * 1.2, span * 1.2, 1);
    plane.position.set(center.x, bounds.min.y - span * 0.001, center.z);

    root.traverse(
        (o) => {
            if (!o.isMesh)
                return;
            const mats = Array.isArray(o.material) ? o.material : [o.material];
            mats.forEach(
                (m) => {
                    if (!m)
                        return;
                    m.wireframe = !!s.wire;
                    m.clippingPlanes = s.clip ? [clipPlane] : null;
                    m.needsUpdate = true;
                }
            );
        }
    );
    const pos = Math.min(Math.max(Number(s.clipPos) || 0, 0), 1);
    clipPlane.constant = -(bounds.min.x + (bounds.max.x - bounds.min.x) * pos);

    const amount = Math.min(Math.max(Number(s.explode) || 0, 0), 1);
    explodeBase.forEach((b) => {
        b.obj.position.copy(b.base).addScaledVector(b.dir, span * 0.9 * amount);
    });

    const flat = !!s.flat;
    camera = flat ? ortho : persp;
    if (controls) {
        controls.object = camera;
        controls.target.copy(center);
        controls.update();
    }
}

window.GlbApp = {
    apply: applyTools,
    reset: fitCamera,
    // Playback switch for the timeline; a model without clips ignores it
    play: function (on) {
        if (!mixer)
            return;
        animPlaying = !!on;
        animClock.getDelta();
    },
    // Timeline drag lands here, the fraction is clamped to unit range
    seek: function (f) {
        if (!mixer)
            return;
        var k = Math.min(Math.max(Number(f) || 0, 0), 1);
        animTime = k * animDuration;
        mixer.setTime(animTime);
        animClock.getDelta();
    },
    // Zoom buttons of the host overlay, scale > 1 moves the camera away
    zoom: function (scale) {
        if (!controls)
            return;
        var k = Number(scale) || 1;
        if (!(k > 0))
            return;
        var off = camera.position.clone().sub(controls.target);
        var len = off.length() * k;
        len = Math.min(Math.max(len, controls.minDistance), controls.maxDistance);
        off.setLength(len);
        camera.position.copy(controls.target).add(off);
        controls.update();
    },
    // Grid density change while the page is live
    gridDiv: function (div) {
        rebuildGrid(div);
    },
};

// Shared tail of every parser: the loaded object becomes the root, the bounds and the orbit
// controls follow it and the drawer switches are pushed back in one go
export function mountRoot(obj) {
    setHint('');
    root = obj;
    scene.add(root);
    root.traverse((o) => {
        if (o.isMesh) {
            o.castShadow = true;
            o.receiveShadow = true;
        }
    });
    bounds.setFromObject(root);
    bounds.getSize(size);
    bounds.getCenter(center);
    // Explode moves the top level parts along the direction away from the model center
    explodeBase.length = 0;
    root.children.forEach(
        (child) => {
            const cb = new THREE.Box3().setFromObject(child);
            const cc = cb.getCenter(new THREE.Vector3());
            explodeBase.push({
                obj: child,
                base: child.position.clone(),
                dir: cc.clone().sub(center).normalize(),
            });
        }
    );
    // Input events come from the visible mirror, the hidden gl canvas never gets touches
    controls = new OrbitControls(camera, mirrorOk ? stage : renderer.domElement);
    controls.enableDamping = true;
    controls.dampingFactor = 0.08;
    controls.minDistance = 0.0001;
    controls.maxDistance = Math.max(size.length() * 50, 1);
    fitCamera();
    window.GlbApp.apply(
        {
            grid: false,
            axes: false,
            plane: false,
            wire: false,
            clip: false,
            clipPos: 0.5,
            explode: 0,
            flat: false,
            gridDiv: OPT.gridDiv
        }
    );
}

// Single place that tells the host the model is on screen
export function notifyReady() {
    if (window.BaiGlb && BaiGlb.ready)
        BaiGlb.ready();
}

// Binds the animation of a model that ships clips, a still model keeps mixer null
export function bindClips(clips) {
    animClipCount = clips.length;
    if (animClipCount > 0) {
        mixer = new THREE.AnimationMixer(root);
        const clip = clips[0];
        mixer.clipAction(clip).play();
        animName = clip.name || 'clip';
        animDuration = clip.duration || 0;
        animTime = 0;
        // A config that turns autoplay off starts paused on the first frame of the clip
        animPlaying = OPT.play;
        animClock.getDelta();
        if (window.BaiGlb && BaiGlb.anim) {
            BaiGlb.anim(JSON.stringify({
                clips: animClipCount,
                name: animName,
                duration: animDuration
            }));
        }
    }
}

// Hands the page its own parser, the frame loop and the host probes are already running
export function run(parseFn) {
    try {
        parseFn(readModel());
    } catch (e) {
        const msg = e && e.message ? e.message : String(e);
        setHint('模型读取失败\n' + msg);
        if (window.BaiGlb && BaiGlb.log)
            BaiGlb.log('read failed: ' + msg);
    }
}

function onResize() {
    const w = window.innerWidth;
    const h = window.innerHeight;
    persp.aspect = w / h;
    persp.updateProjectionMatrix();
    const half = Math.max(Math.abs(ortho.right - ortho.left), Math.abs(ortho.top - ortho.bottom)) / 2;
    const ratio = w / Math.max(h, 1);
    ortho.left = -half * ratio;
    ortho.right = half * ratio;
    ortho.top = half;
    ortho.bottom = -half;
    ortho.updateProjectionMatrix();
    renderer.setSize(w, h);
    syncStage();
}
window.addEventListener('resize', onResize);

function tick() {
    if (controls)
        controls.update();
        // Advance the clip only while playback is on, the timeline drag sets the mixer time directly
    if (mixer && animPlaying) {
        const dt = animClock.getDelta();
        animTime += dt;
        if (animDuration > 0 && animTime > animDuration) {
            // A config that turns looping off stops the clip on its last frame instead of wrapping
            if (OPT.loop)
                animTime = animTime % animDuration;
            else {
                animTime = animDuration;
                animPlaying = false;
            }
        }
        mixer.setTime(animTime);
    }
    renderer.render(scene, camera);
    // Copy the finished gl frame into the visible 2d mirror inside the same frame, the buffer is
    // still valid here even without preserveDrawingBuffer
    if (stageCtx)
        stageCtx.drawImage(renderer.domElement, 0, 0);
    window.__glbFrames = (window.__glbFrames || 0) + 1;
    requestAnimationFrame(tick);
}
tick();

// Snapshot of the live scene so the host log can explain an invisible model
window.GlbProbe = function () {
    const info = renderer.info.render;
    const r3 = (v) => +v.toFixed(3);
    return JSON.stringify(
        {
            frames: window.__glbFrames || 0,
            calls: info.calls,
            tris: info.triangles,
            root: root ? root.children.length : -1,
            cam:[r3(camera.position.x), r3(camera.position.y), r3(camera.position.z)],
            target: controls ? [r3(controls.target.x), r3(controls.target.y), r3(controls.target.z)] : null,
            min:[r3(bounds.min.x), r3(bounds.min.y), r3(bounds.min.z)],
            max:[r3(bounds.max.x), r3(bounds.max.y), r3(bounds.max.z)],
            size:[r3(size.x), r3(size.y), r3(size.z)],
            near: r3(camera.near),
            far: r3(camera.far),
            canvas:[renderer.domElement.width, renderer.domElement.height],
            mirror: mirrorOk,
            stage: stageCtx ? [stage.width, stage.height] : null,
            glHidden: renderer.domElement.style.display === 'none',
            stl: stlTris,
            parts: stlParts,
            ascii: stlAscii,
            anim: animClipCount,
            animT: r3(animTime),
            animDur: r3(animDuration),
            playing: animPlaying,
            engine: OPT.engine,
        }
    );
};

// Camera angles of the orbit rig, the compass of the host reads these every poll
window.GlbView = function () {
    const frames = window.__glbFrames || 0;
    if (!controls)
        return JSON.stringify({
            yaw: 0,
            pitch: 0,
            dist: 0,
            frames: frames
        });
    const off = camera.position.clone().sub(controls.target);
    const dist = off.length();
    // Azimuth is measured from the +z axis, the same convention the native camera uses
    const yaw = Math.atan2(off.x, off.z);
    const pitch = dist > 1e-6 ? Math.asin(Math.min(Math.max(off.y / dist, -1), 1)) : 0;
    return JSON.stringify({
        yaw: +yaw.toFixed(4),
        pitch: +pitch.toFixed(4),
        dist: +dist.toFixed(4),
        frames: frames
    });
};
// Timeline snapshot so the host can drive its progress bar without polling the page
window.GlbAnim = function () {
    return JSON.stringify({
        clips: animClipCount,
        name: animName,
        duration: animDuration,
        time: animTime,
        playing: animPlaying,
    });
};

// Reads the drawing buffer to tell a real render apart from an empty composite
window.GlbPixels = function () {
    renderer.render(scene, camera);
    const gl = renderer.getContext();
    const w = renderer.domElement.width;
    const h = renderer.domElement.height;
    const buf = new Uint8Array(w * h * 4);
    gl.readPixels(0, 0, w, h, gl.RGBA, gl.UNSIGNED_BYTE, buf);
    let nonBg = 0;
    let samples = 0;
    const buckets = {};
    const step = 4 * 7;
    for (let i = 0; i < buf.length; i += step) {
        const r = buf[i];
        const g = buf[i + 1];
        const b = buf[i + 2];
        samples++;
        if (Math.abs(r - 16) > 6 || Math.abs(g - 19) > 6 || Math.abs(b - 26) > 6) {
            nonBg++;
            const key = (r >> 4) + ',' + (g >> 4) + ',' + (b >> 4);
            buckets[key] = (buckets[key] || 0) + 1;
        }
    }
    const top = Object.keys(buckets).sort((a, b) => buckets[b] - buckets[a]).slice(0, 4).map((k) => k + 'x' + buckets[k]);
    return JSON.stringify({
        samples: samples,
        nonBg: nonBg,
        top: top,
        err: gl.getError()
    });
};

// Samples the visible 2d mirror, a frame that reached this surface is a plain raster layer the
// compositor can never drop the way it drops a gpu texture layer
window.GlbStage = function () {
    if (!stageCtx)
        return JSON.stringify({
            none: true
        });
    const w = stage.width;
    const h = stage.height;
    let data;
    try {
        data = stageCtx.getImageData(0, 0, w, h).data;
    } catch (e) {
        return JSON.stringify({
            error: (e && e.message) || String(e)
        });
    }
    let nonBg = 0;
    let samples = 0;
    const buckets = {};
    for (let i = 0; i < data.length; i += 4 * 7) {
        const r = data[i];
        const g = data[i + 1];
        const b = data[i + 2];
        samples++;
        if (Math.abs(r - 16) > 6 || Math.abs(g - 19) > 6 || Math.abs(b - 26) > 6) {
            nonBg++;
            const key = (r >> 4) + ',' + (g >> 4) + ',' + (b >> 4);
            buckets[key] = (buckets[key] || 0) + 1;
        }
    }
    const top = Object.keys(buckets).sort((a, b) => buckets[b] - buckets[a]).slice(0, 4).map((k) => k + 'x' + buckets[k]);
    return JSON.stringify({
        size:[w, h],
        samples: samples,
        nonBg: nonBg,
        top: top
    });
};