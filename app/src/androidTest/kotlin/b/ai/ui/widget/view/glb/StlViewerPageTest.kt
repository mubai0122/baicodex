/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30 09:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the stl entry page of the bundled 3d viewer.
 *
 * The stl page now owns its own parser and shares the render stage with the gltf page, so both
 * the binary and the ascii flavour, the solid and facet colors and the shared mount path are
 * pinned here against the packaged assets the WebView really loads.
 */

package b.ai.ui.widget.view.glb

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.widget.view.previewAssetUrl
import b.ai.ui.widget.view.previewResponse

@RunWith(AndroidJUnit4::class)
class StlViewerPageTest {

    // Reads one bundled asset through the same route the WebView uses
    private fun asset(path: String): String {
        val res = previewResponse(previewAssetUrl(path), null)
        if (res == null) throw AssertionError("asset must be served: $path")
        return res.data!!.bufferedReader().use { it.readText() }
    }

    // Boot, stage and the stl entry script concatenated, the three files one page load runs
    private fun page(): String =
        asset("preview/core/boot.js") + "\n" + asset("preview/core/stage.js") + "\n" +
            asset("preview/stl/viewer.js") + "\n" + asset(STL_VIEWER_ASSET)

    @Test
    fun htmlPageBootsTheSharedStageAndItsOwnEntryScript() {
        val html = asset(STL_VIEWER_ASSET)
        assertTrue(html.contains("<script src=\"../core/boot.js\"></script>"))
        assertTrue(html.contains("<script type=\"module\" src=\"./viewer.js\"></script>"))
        assertTrue(html.contains("<div id=\"hint\">"))
    }

    // The stl page carries no gltf loader at all, the host routes glb files to their own page
    @Test
    fun stlEntryPageNeverPullsInTheGltfParser() {
        val js = asset("preview/stl/viewer.js")
        assertTrue(js.contains("page=stl"))
        assertFalse(js.contains("GLTFLoader"))
        assertFalse(js.contains("gltf"))
    }

    // A binary stl is recognized by the self checking facet count in its header
    @Test
    fun binaryStlIsSniffedByTheFacetCount() {
        val html = page()
        assertTrue(html.contains("function binaryStlCount(buffer)"))
        assertTrue(html.contains("const n = new DataView(buffer).getUint32(80, true)"))
        assertTrue(html.contains("if (end === buffer.byteLength) return n"))
        // An ascii stl must never be mistaken for a binary one by a sloppy header match
        assertTrue(html.contains("function looksLikeText(buffer)"))
        assertTrue(html.contains("return looksLikeText(buffer) ? 0 : n"))
    }

    // The parser tries the binary header math first and falls back to the text branch
    @Test
    fun binaryBranchWinsAndTextIsTheFallback() {
        val html = page()
        assertTrue(html.contains("function stlParse(buffer)"))
        assertTrue(html.contains("const n = binaryStlCount(buffer)"))
        assertTrue(html.contains("if (n) return { groups: stlParseBinary(buffer), tris: n, ascii: false }"))
        assertTrue(html.contains("const groups = stlParseAscii(stlAsciiText(buffer))"))
    }

    // An ascii stl is read line by line on its keywords
    @Test
    fun asciiStlIsParsedOnItsKeywords() {
        val html = page()
        assertTrue(html.contains("if (low.indexOf('solid') === 0)"))
        assertTrue(html.contains("if (low.indexOf('endsolid') === 0)"))
        assertTrue(html.contains("if (low.indexOf('facet') === 0)"))
        assertTrue(html.contains("if (low.indexOf('vertex') === 0)"))
        assertTrue(html.contains("function stlParseAscii(text)"))
    }

    // Binary facets are read as nine floats plus the packed attribute word every fifty bytes
    @Test
    fun binaryFacetsAreReadInFiftyByteBlocks() {
        val html = page()
        assertTrue(html.contains("function stlParseBinary(buffer)"))
        assertTrue(html.contains("for (let v = 0; v < 9; v++) pos.push(dv.getFloat32(off + v * 4, true))"))
        assertTrue(html.contains("const attr = dv.getUint16(off, true)"))
    }

    // The ascii branch keeps a color per solid and lets a facet override it
    @Test
    fun asciiColorsCoverSolidAndFacetScopes() {
        val html = page()
        assertTrue(html.contains("if (inFacet) facetColor = c"))
        assertTrue(html.contains("else solidColor = c"))
        assertTrue(html.contains("const c = facetColor || solidColor || STL_GREY"))
    }

    // Solid-Color values arrive as unit floats or as 0..255 integers and both must work
    @Test
    fun solidColorAcceptsBothUnitAndByteRanges() {
        val html = page()
        assertTrue(html.contains("function stlColorOf(line)"))
        assertTrue(html.contains("const k = n.some((v) => v > 1) ? 255 : 1"))
    }

    // A binary facet color rides the packed 5-5-5 word, a header COLOR= fills the whole model
    @Test
    fun binaryColorsReadPackedAttributeAndHeaderTag() {
        val html = page()
        assertTrue(html.contains("function stlAttrColor(attr)"))
        assertTrue(html.contains("const r = (attr >> 10) & 0x1f"))
        assertTrue(html.contains("function stlHeadColor(buffer)"))
        assertTrue(html.contains("if (tag !== 'COLOR=') return null"))
        assertTrue(html.contains("const c = stlAttrColor(attr) || head || STL_GREY"))
    }

    // Facet colors reach the screen through one vertex colored material on every part
    @Test
    fun facetColorsRideVertexColorsOnASharedMaterial() {
        val html = page()
        assertTrue(html.contains("vertexColors: true"))
        assertTrue(html.contains("side: THREE.DoubleSide"))
        assertTrue(html.contains("geo.setAttribute('color', new THREE.BufferAttribute(new Float32Array(g.col), 3))"))
        assertTrue(html.contains("geo.computeVertexNormals()"))
    }

    // Several ascii solids become separate parts so the explode switch can pull them apart
    @Test
    fun asciiSolidsBecomeSeparateParts() {
        val html = page()
        assertTrue(html.contains("function bootStl(buffer)"))
        assertTrue(html.contains("stl.groups.forEach((g) => grp.add(new THREE.Mesh(stlGeometry(g), mat)))"))
        assertTrue(html.contains("if (!stl.groups.length) throw new Error('NoFacets')"))
    }

    // The stl page ends in the same shared mount path, so every drawer switch keeps working
    @Test
    fun stlReusesTheSharedMountPath() {
        val html = page()
        assertTrue(html.contains("function mountRoot(obj)"))
        assertTrue(html.contains("explodeBase.length = 0"))
        assertTrue(html.contains("mountRoot(grp)"))
        assertTrue(html.contains("function notifyReady()"))
        assertTrue(html.contains("setStlStats(stl.tris, stl.groups.length, stl.ascii)"))
    }

    // The probe reports the facet count and the flavour so a blank stl stays explainable
    @Test
    fun probeReportsTheStlFacetCounters() {
        val html = page()
        assertTrue(html.contains("stl: stlTris"))
        assertTrue(html.contains("parts: stlParts"))
        assertTrue(html.contains("ascii: stlAscii"))
    }
}