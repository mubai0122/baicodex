/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.model

import b.ai.device.shell.local.Linux
import b.ai.device.shell.local.ShellResult

/**
 * The optional modelling engines and how to install them inside the app's own
 * Ubuntu proot rootfs.
 *
 * Nothing is bundled: the built-in mesh kernel always works, the three external
 * engines are installed on demand by the user from the settings page. Presence
 * is probed from the rootfs on every call, so an engine removed by hand in the
 * terminal disappears from the list of usable engines at once.
 */
object Model3dEnv {

    /** Engine ids; the order is the order shown in the settings page. */
    const val MESH = "mesh"
    const val BLENDER = "blender"
    const val OPENSCAD = "openscad"
    const val CADQUERY = "cadquery"

    val IDS = listOf(MESH, BLENDER, OPENSCAD, CADQUERY)

    /** External engines only, the ones that need an install step. */
    val OPTIONAL = listOf(BLENDER, OPENSCAD, CADQUERY)

    /** One engine: what it is, how to detect it and how to install it. */
    class Engine(
        val id: String,
        /** Display name, same across locales */
        val name: String,
        /** One line hint of what this engine is good at */
        val hint: String,
        /** Rootfs paths; any existing probe means the engine is installed */
        val probes: List<String>,
        /** Package size shown before the user commits to a download */
        val sizeText: String,
        /** Install command run inside the proot shell */
        val installCmd: String,
        /** File extensions this engine can write */
        val formats: List<String>
    ) {
        /** True when the engine is present in the rootfs right now */
        fun present(): Boolean = id == MESH || probes.any { Linux.existsIn(it) }
    }

    /**
     * apt command prefix that pins the Ubuntu ports mirror.
     *
     * The rootfs ships with ports.ubuntu.com which is slow from this region, so
     * the default is the tuna mirror. Rewriting the deb822 file in place keeps
     * the rest of the apt config (keys, suites) untouched.
     */
    fun mirrorCmd(mirror: String): String {
        val host = if (mirror == Model3dConf.MIRROR_OFFICIAL) "http://ports.ubuntu.com/ubuntu-ports/"
        else "https://mirrors.tuna.tsinghua.edu.cn/ubuntu-ports/"
        // Replace only the URIs line: suites, components and signing keys stay as shipped.
        return "sed -i -E 's#^URIs: .*#URIs: $host#' /etc/apt/sources.list.d/ubuntu.sources 2>/dev/null; "
    }

    /** apt helper shared with the terminal page: refresh the index once, retry once on failure. */
    private const val APT_PREP =
        "export DEBIAN_FRONTEND=noninteractive; " +
            "if [ ! -f /var/lib/apt/.bai_stamp ]; then apt-get update -y && touch /var/lib/apt/.bai_stamp; fi; "

    private const val APT_INSTALL =
        "apt-get install -y --no-install-recommends %s || " +
            "{ rm -f /var/lib/apt/.bai_stamp; apt-get update -y && touch /var/lib/apt/.bai_stamp; " +
            "apt-get install -y --no-install-recommends %s; }"

    /** CadQuery goes into its own venv so the system pip stays untouched. */
    private const val CQ_CMD =
        "if [ ! -x /root/cqenv/bin/python ]; then " +
            "apt-get install -y --no-install-recommends python3 python3-venv python3-pip && " +
            "python3 -m venv /root/cqenv && " +
            "/root/cqenv/bin/pip install --no-cache-dir -q cadquery==2.8.0; fi; " +
            "/root/cqenv/bin/python -c 'import cadquery; print(cadquery.__version__)'"

    /** Blender 4.0 headless needs numpy for the glTF exporter. */
    private const val BLENDER_CMD =
        "apt-get install -y --no-install-recommends blender python3-numpy python3-pil || " +
            "{ rm -f /var/lib/apt/.bai_stamp; apt-get update -y && touch /var/lib/apt/.bai_stamp; " +
            "apt-get install -y --no-install-recommends blender python3-numpy python3-pil; }; " +
            "blender --version | head -1"

    /** The four engines with their probes and install commands. */
    val ENGINES: List<Engine> = listOf(
        Engine(
            MESH, "内建网格", "内置三角网格内核，免安装，盒体/球/锥/圆环/拉伸，导出 STL 或 OBJ",
            listOf(), "0 MB", "", listOf("stl", "obj")
        ),
        Engine(
            BLENDER, "Blender", "Blender 4.0 headless：Cycles 渲染、建模脚本、导出 glTF / STL / OBJ",
            listOf("usr/bin/blender"), "≈903 MB",
            APT_PREP + BLENDER_CMD, listOf("glb", "gltf", "stl", "obj", "blend", "png")
        ),
        Engine(
            OPENSCAD, "OpenSCAD", "OpenSCAD 2021.01：参数化脚本建模，导出 STL / 3MF / DXF",
            listOf("usr/bin/openscad"), "≈365 MB",
            APT_PREP + String.format(APT_INSTALL, "openscad", "openscad") + "; openscad --version 2>&1 | head -1",
            listOf("stl", "3mf", "dxf", "scad")
        ),
        Engine(
            CADQUERY, "CadQuery", "CadQuery 2.8：基于 OCCT 的 CAD 脚本，能导出 STEP / STL",
            //Probe the venv marker, not bin/python: that one is a symlink chain into the guest
            //root (/usr/bin/python3) which the app uid cannot resolve from the host filesystem
            listOf("root/cqenv/pyvenv.cfg"), "≈1.7 GB",
            APT_PREP + CQ_CMD, listOf("step", "stp", "stl")
        )
    )

    /** Look up an engine by id, null when unknown. */
    fun engine(id: String): Engine? = ENGINES.firstOrNull { it.id == id }

    /** Install one optional engine; returns the raw proot result for the caller to report. */
    fun install(id: String, timeoutMs: Long = 1_800_000L): ShellResult {
        val e = engine(id) ?: return ShellResult(-1, "不认识的引擎：$id")
        if (e.id == MESH) return ShellResult(0, "内建网格引擎无需安装")
        if (!Linux.installed()) {
            return ShellResult(-1, "还没装 Ubuntu 环境：设置 → 扩展 → Linux 环境 里点安装后再回来")
        }
        val cmd = mirrorCmd(Model3dConf.load().mirror) + e.installCmd
        return Linux.run(cmd, timeoutMs)
    }

    /**
     * Remove one optional engine from the rootfs.
     *
     * The built-in mesh kernel cannot be removed, it is part of the app itself. The apt
     * engines are purged together with their dependency closure; CadQuery only owns its
     * private venv, so deleting the directory is the whole uninstall.
     */
    fun uninstall(id: String, timeoutMs: Long = 600_000L): ShellResult {
        val e = engine(id) ?: return ShellResult(-1, "不认识的引擎：$id")
        if (e.id == MESH) return ShellResult(-1, "内建网格引擎不支持卸载")
        if (!Linux.installed()) {
            return ShellResult(-1, "还没装 Ubuntu 环境：设置 → 扩展 → Linux 环境 里点安装后再回来")
        }
        val cmd = when (id) {
            BLENDER -> "export DEBIAN_FRONTEND=noninteractive; apt-get remove -y --purge blender " +
                "&& apt-get autoremove -y; blender --version 2>&1 | head -1"
            OPENSCAD -> "export DEBIAN_FRONTEND=noninteractive; apt-get remove -y --purge openscad " +
                "&& apt-get autoremove -y; openscad --version 2>&1 | head -1"
            CADQUERY -> "rm -rf /root/cqenv && echo removed /root/cqenv"
            else -> ""
        }
        return Linux.run(cmd, timeoutMs)
    }

    /** Engine ids a default-engine picker may offer: installed engines in canonical order. */
    fun choosable(installed: Collection<String>): List<String> = IDS.filter { it in installed }

    /** Default engine after one engine was removed: an uninstalled default falls back to the built-in mesh. */
    fun fallbackDefault(current: String, removed: String): String = if (current == removed) MESH else current

    /** Last [lines] non blank lines of process output, with a marker when earlier lines were cut. */
    fun tail(out: String, lines: Int = 24): String {
        val kept = out.trim().lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        if (kept.size <= lines) return kept.joinToString("\n")
        return "… " + (kept.size - lines) + " lines skipped\n" + kept.takeLast(lines).joinToString("\n")
    }

    /** Engine ids currently installed, in the canonical order. */
    fun installed(): List<String> = ENGINES.filter { it.present() }.map { it.id }

    /** First installed engine in preference order: the configured default if usable, else mesh. */
    fun pickDefault(preferred: String): String {
        val want = preferred.trim().lowercase()
        if (want in IDS && engine(want)?.present() == true) return want
        return MESH
    }
}