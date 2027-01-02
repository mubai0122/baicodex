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

package b.ai.agent.tool.schema

import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools

internal fun model3dSchema(arr: JSONArray) {
    val props =
        JSONObject()
            .put("action", str("engines（查各引擎是否已装，默认）/ install（装一个引擎）/ run（建模出文件）"))
            .put("engine", str("引擎：mesh 内建网格（免安装）/ blender / openscad / cadquery"))
            .put(
                "script",
                str("run 用：引擎原生脚本。blender 与 cadquery 是 Python，openscad 是 .scad 源码；mesh 用 ops"),
            )
            .put(
                "ops",
                JSONObject()
                    .put("type", "array")
                    .put(
                        "description",
                        "mesh 引擎的建模指令数组（或 JSON 字符串）：box{size,at} sphere{radius,seg,rings,at} " +
                            "cone|cylinder{radius,r2,height,seg,at} torus{radius,tube,seg,rings,at} extrude{points:[[x,y],...],height,at} " +
                            "translate{by} scale{by} rotate{by} flip clear info",
                    ),
            )
            .put(
                "format",
                str(
                    "run 的输出格式：mesh 支持 stl / obj；blender 与 cadquery 由脚本自己导出，openscad 支持 stl / 3mf / dxf",
                ),
            )
            .put("out", str("输出文件绝对路径；留空落到当前工作区 model/ 下自动命名。脚本里可用 out_path 变量拿到它"))
            .put("timeout_sec", num("本次调用最长执行秒数；install 动作会被自动抬到至少 1800 秒"))
            .put(
                "path",
                str(
                    "仅 run：要导入的源模型文件（stl / obj / glb / step 等），相对路径按当前工作区解析。" +
                        "blender 与 cadquery 脚本里用变量 in_path 拿到它；openscad 会自动在脚本前加一行 import()",
                ),
            )

    arr.put(
        fn(
            Tools.MODEL3D,
            "建模出 3D 文件（STL / OBJ / glTF / STEP 等），可选四个引擎，安装与否由用户决定。" +
                "先用 action=engines 看哪些引擎已装；要装别的引擎就 action=install + engine，装完再用 action=run。" +
                "\n\n引擎说明：" +
                "mesh = 内置三角网格内核，免安装、秒级完成，适合盒体 / 球 / 圆锥 / 圆环 / 拉伸轮廓等几何件，导出 STL 或 OBJ；" +
                "blender = Blender 4.0 headless（约 903 MB），Python 脚本驱动，可做复杂模型、Cycles 渲染（必须关降噪）与 glTF 导出；" +
                "openscad = OpenSCAD 2021.01（约 365 MB），.scad 参数化脚本，导出 STL / 3MF / DXF；" +
                "cadquery = CadQuery 2.8 + OCCT（约 1.7 GB），Python 脚本，可导出 STEP 给加工厂。" +
                "\n\nBlender 与 CadQuery 的脚本里直接用变量 out_path 拿到本次输出路径；" +
                "OpenSCAD 的 -o 已自动指向 out。选错引擎时先问用户要装哪个，不要擅自安装。",
            toolIn(props, "action"),
        ),
    )
}