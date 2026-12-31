/**
 * Entry page of the stl previewer.
 *
 * The stage module owns the renderer, the scene, the drawer hooks and the probes; this page only
 * parses the stl container and hands the loaded group over, so a stl never depends on the glb
 * page and both keep exactly the same rendering behaviour.
 */
import { THREE, glbLog, mountRoot, notifyReady, run, setStlStats } from '../core/stage.js';

glbLog('module started, page=stl');
window.__glbModule = true;

// Neutral tone for the facets of an stl that carries no color at all
const STL_GREY = [0.72, 0.75, 0.8];

// True when the leading bytes read as plain text, an ascii stl must never take the binary path
function looksLikeText(buffer) {
    const u8 = new Uint8Array(buffer, 0, Math.min(256, buffer.byteLength));
    for (let i = 0; i < u8.length; i++) {
        const c = u8[i];
        if (c === 10 || c === 13 || c === 9)
            continue;
        if (c < 32 || c > 126)
            return false;
    }
    return true;
}

// Facet count of a binary stl, zero when the header math and the file size disagree
function binaryStlCount(buffer) {
    if (buffer.byteLength < 84)
        return 0;
    const n = new DataView(buffer).getUint32(80, true);
    if (!n)
        return 0;
    const end = 84 + n * 50;
    // An exact size match is proof on its own, a loose match has to rule out a text file
    if (end === buffer.byteLength)
        return n;
    if (end > buffer.byteLength)
        return 0;
    return looksLikeText(buffer) ? 0 : n;
}

// Reads the Solid-Color extension values, unit floats or 0..255 integers both occur
function stlColorOf(line) {
    const p = line.split(/\s+/);
    const n = [];
    for (let i = 1; i < p.length && n.length < 3; i++) {
        const v = Number(p[i]);
        if (isFinite(v))
            n.push(v);
    }
    if (n.length < 3)
        return null;
    const k = n.some((v) => v > 1) ? 255 : 1;
    return n.map((v) => Math.min(Math.max(v / k, 0), 1));
}

// Decodes the packed 5-5-5 attribute word both common stl conventions write per facet
function stlAttrColor(attr) {
    if (!attr)
        return null;
    const r = (attr >> 10) & 0x1f;
    const g = (attr >> 5) & 0x1f;
    const b = attr & 0x1f;
    return [r / 31, g / 31, b / 31];
}

// Materialise Magics keeps one whole model color in the three header bytes after COLOR=
function stlHeadColor(buffer) {
    const head = new Uint8Array(buffer, 0, Math.min(80, buffer.byteLength));
    if (head.length < 9)
        return null;
    let tag = '';
    for (let i = 0; i < 6; i++)
        tag += String.fromCharCode(head[i]);
    if (tag !== 'COLOR=')
        return null;
    return [head[6] / 255, head[7] / 255, head[8] / 255];
}

// Splits an ascii stl into one vertex and color group per solid
function stlParseAscii(text) {
    const groups = [];
    let grp = {
        pos:[],
        col:[]
    };
    groups.push(grp);
    let solidColor = null;
    let facetColor = null;
    let inFacet = false;
    const lines = text.split('\n');
    for (let i = 0; i < lines.length; i++) {
        const line = lines[i].trim();
        if (!line)
            continue;
        const low = line.toLowerCase();
        if (low.indexOf('solid') === 0) {
            // A second solid opens its own part so the explode switch can move it away
            if (grp.pos.length) {
                grp = {
                    pos:[],
                    col:[]
                };
                groups.push(grp);
            }
            solidColor = null;
            facetColor = null;
            inFacet = false;
            continue;
        }
        if (low.indexOf('endsolid') === 0) {
            if (grp.pos.length) {
                grp = {
                    pos:[],
                    col:[]
                };
                groups.push(grp);
            }
            solidColor = null;
            facetColor = null;
            inFacet = false;
            continue;
        }
        // The color keyword is a solid level default or a facet override, depending where it sits
        if (low.indexOf('color') === 0) {
            const c = stlColorOf(line);
            if (c) {
                if (inFacet)
                    facetColor = c;
                else
                    solidColor = c;
            }
            continue;
        }
        if (low.indexOf('facet') === 0) {
            inFacet = true;
            facetColor = null;
            continue;
        }
        if (low.indexOf('vertex') === 0) {
            const p = line.split(/\s+/);
            grp.pos.push(+p[1], +p[2], +p[3]);
            const c = facetColor || solidColor || STL_GREY;
            grp.col.push(c[0], c[1], c[2]);
            continue;
        }
        if (low.indexOf('endfacet') === 0) {
            inFacet = false;
            facetColor = null;
            continue;
        }
    }
    return groups.filter((g) => g.pos.length >= 9);
}

// Reads the facet blocks of a binary stl, the stored normals are dropped in favour of the winding
function stlParseBinary(buffer) {
    const dv = new DataView(buffer);
    const n = Math.min(dv.getUint32(80, true), Math.floor((buffer.byteLength - 84) / 50));
    const pos = [];
    const col = [];
    const head = stlHeadColor(buffer);
    let off = 84;
    for (let i = 0; i < n; i++) {
        off += 12;
        for (let v = 0; v < 9; v++)
            pos.push(dv.getFloat32(off + v * 4, true));
        off += 36;
        const attr = dv.getUint16(off, true);
        off += 2;
        const c = stlAttrColor(attr) || head || STL_GREY;
        for (let v = 0; v < 3; v++)
            col.push(c[0], c[1], c[2]);
    }
    return [{
        pos: pos,
        col: col
    }];
}

// Wraps one vertex and color group into a drawable geometry with flat facet normals
function stlGeometry(g) {
    const geo = new THREE.BufferGeometry();
    geo.setAttribute('position', new THREE.BufferAttribute(new Float32Array(g.pos), 3));
    geo.setAttribute('color', new THREE.BufferAttribute(new Float32Array(g.col), 3));
    // Facets are unindexed, so the recomputed normals stay flat instead of smoothing the hull
    geo.computeVertexNormals();
    geo.computeBoundingSphere();
    return geo;
}

// Turns the raw bytes into text for the ascii branch, chunked so no huge argument list builds
function stlAsciiText(buffer) {
    const u8 = new Uint8Array(buffer);
    const CHUNK = 32768;
    let out = '';
    for (let i = 0; i < u8.length; i += CHUNK) {
        out += String.fromCharCode.apply(null, u8.subarray(i, Math.min(i + CHUNK, u8.length)));
    }
    return out;
}

// Parses whichever stl flavour the file is, binary first because its header is self checking
function stlParse(buffer) {
    const n = binaryStlCount(buffer);
    if (n)
        return {
            groups: stlParseBinary(buffer),
            tris: n,
            ascii: false
        };
    const groups = stlParseAscii(stlAsciiText(buffer));
    let tris = 0;
    groups.forEach((g) => {
        tris += g.pos.length / 9;
    });
    return {
        groups: groups,
        tris: tris,
        ascii: true
    };
}

// An stl has no animation and no material of its own, so one vertex colored material serves
// every part and the facet colors ride on the geometry attributes
function bootStl(buffer) {
    const stl = stlParse(buffer);
    if (!stl.groups.length)
        throw new Error('NoFacets');
    setStlStats(stl.tris, stl.groups.length, stl.ascii);
    const mat = new THREE.MeshStandardMaterial({
        color: 0xFFFFFF,
        vertexColors: true,
        metalness: 0.12,
        roughness: 0.62,
        side: THREE.DoubleSide,
    });
    const grp = new THREE.Group();
    stl.groups.forEach((g) => grp.add(new THREE.Mesh(stlGeometry(g), mat)));
    mountRoot(grp);
    glbLog('stl ascii=' + stl.ascii + ' tris=' + stl.tris + ' parts=' + stl.groups.length);
    notifyReady();
}

run(bootStl);

// by Crysta