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

object Model3dEnv {

    const val MESH = "mesh"
    const val BLENDER = "blender"
    const val OPENSCAD = "openscad"
    const val CADQUERY = "cadquery"

    val IDS = listOf(MESH, BLENDER, OPENSCAD, CADQUERY)

    val OPTIONAL = listOf(BLENDER, OPENSCAD, CADQUERY)

    class Engine(
        val id: String,
        val name: String,
        val hint: String,
        val probes: List<String>,
        val sizeText: String,
        val installCmd: String,
        val formats: List<String>,
    ) {

        fun present(): Boolean = id == MESH || probes.any { Linux.existsIn(it) }
    }

    fun mirrorCmd(mirror: String): String {
        val host =
            if (mirror == Model3dConf.MIRROR_OFFICIAL) "http://ports.ubuntu.com/ubuntu-ports/"
            else "https://mirrors.tuna.tsinghua.edu.cn/ubuntu-ports/"

        return "sed -i -E 's#^URIs: .*#URIs: $host#' /etc/apt/sources.list.d/ubuntu.sources 2>/dev/null; "
    }

    private const val APT_PREP =
        "export DEBIAN_FRONTEND=noninteractive; " +
            "if [ ! -f /var/lib/apt/.bai_stamp ]; then apt-get update -y && touch /var/lib/apt/.bai_stamp; fi; "

    private const val APT_INSTALL =
        "apt-get install -y --no-install-recommends %s || " +
            "{ rm -f /var/lib/apt/.bai_stamp; apt-get update -y && touch /var/lib/apt/.bai_stamp; " +
            "apt-get install -y --no-install-recommends %s; }"

    private const val CQ_CMD =
        "if [ ! -x /root/cqenv/bin/python ]; then " +
            "apt-get install -y --no-install-recommends python3 python3-venv python3-pip && " +
            "python3 -m venv /root/cqenv && " +
            "/root/cqenv/bin/pip install --no-cache-dir -q cadquery==2.8.0; fi; " +
            "/root/cqenv/bin/python -c 'import cadquery; print(cadquery.__version__)'"

    private const val BLENDER_CMD =
        "apt-get install -y --no-install-recommends blender python3-numpy python3-pil || " +
            "{ rm -f /var/lib/apt/.bai_stamp; apt-get update -y && touch /var/lib/apt/.bai_stamp; " +
            "apt-get install -y --no-install-recommends blender python3-numpy python3-pil; }; " +
            "blender --version | head -1"

    val ENGINES: List<Engine> =
        listOf(
            Engine(
                MESH,
                "内建网格",
                "内置三角网格内核，免安装，盒体/球/锥/圆环/拉伸，导出 STL 或 OBJ",
                listOf(),
                "0 MB",
                "",
                listOf("stl", "obj"),
            ),
            Engine(
                BLENDER,
                "Blender",
                "Blender 4.0 headless：Cycles 渲染、建模脚本、导出 glTF / STL / OBJ",
                listOf("usr/bin/blender"),
                "≈903 MB",
                APT_PREP + BLENDER_CMD,
                listOf("glb", "gltf", "stl", "obj", "blend", "png"),
            ),
            Engine(
                OPENSCAD,
                "OpenSCAD",
                "OpenSCAD 2021.01：参数化脚本建模，导出 STL / 3MF / DXF",
                listOf("usr/bin/openscad"),
                "≈365 MB",
                APT_PREP +
                    String.format(APT_INSTALL, "openscad", "openscad") +
                    "; openscad --version 2>&1 | head -1",
                listOf("stl", "3mf", "dxf", "scad"),
            ),
            Engine(
                CADQUERY,
                "CadQuery",
                "CadQuery 2.8：基于 OCCT 的 CAD 脚本，能导出 STEP / STL",
                listOf("root/cqenv/pyvenv.cfg"),
                "≈1.7 GB",
                APT_PREP + CQ_CMD,
                listOf("step", "stp", "stl"),
            ),
        )

    fun engine(id: String): Engine? = ENGINES.firstOrNull { it.id == id }

    fun install(id: String, timeoutMs: Long = 1_800_000L): ShellResult {
        val e = engine(id) ?: return ShellResult(-1, "不认识的引擎：$id")
        if (e.id == MESH) return ShellResult(0, "内建网格引擎无需安装")
        if (!Linux.installed()) {
            return ShellResult(-1, "还没装 Ubuntu 环境：设置 → 扩展 → Linux 环境 里点安装后再回来")
        }
        val cmd = mirrorCmd(Model3dConf.load().mirror) + e.installCmd
        return Linux.run(cmd, timeoutMs)
    }

    fun uninstall(id: String, timeoutMs: Long = 600_000L): ShellResult {
        val e = engine(id) ?: return ShellResult(-1, "不认识的引擎：$id")
        if (e.id == MESH) return ShellResult(-1, "内建网格引擎不支持卸载")
        if (!Linux.installed()) {
            return ShellResult(-1, "还没装 Ubuntu 环境：设置 → 扩展 → Linux 环境 里点安装后再回来")
        }
        val cmd =
            when (id) {
                BLENDER ->
                    "export DEBIAN_FRONTEND=noninteractive; apt-get remove -y --purge blender " +
                        "&& apt-get autoremove -y; blender --version 2>&1 | head -1"
                OPENSCAD ->
                    "export DEBIAN_FRONTEND=noninteractive; apt-get remove -y --purge openscad " +
                        "&& apt-get autoremove -y; openscad --version 2>&1 | head -1"
                CADQUERY -> "rm -rf /root/cqenv && echo removed /root/cqenv"
                else -> ""
            }
        return Linux.run(cmd, timeoutMs)
    }

    fun choosable(installed: Collection<String>): List<String> = IDS.filter { it in installed }

    fun fallbackDefault(current: String, removed: String): String =
        if (current == removed) MESH else current

    fun tail(out: String, lines: Int = 24): String {
        val kept = out.trim().lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        if (kept.size <= lines) return kept.joinToString("\n")
        return "… " +
            (kept.size - lines) +
            " lines skipped\n" +
            kept.takeLast(lines).joinToString("\n")
    }

    fun installed(): List<String> = ENGINES.filter { it.present() }.map { it.id }

    fun pickDefault(preferred: String): String {
        val want = preferred.trim().lowercase()
        if (want in IDS && engine(want)?.present() == true) return want
        return MESH
    }
}
