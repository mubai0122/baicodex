/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 08:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Tool schema of the PLC drawing tool.
 *
 * The tool sits next to model3d and turns a small op list into a vector electrical sheet. The
 * description lists every op and its arguments so the model never has to guess a field name.
 */

package b.ai.agent.tool.schema.device

import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools
import b.ai.agent.tool.exec.model3d
import b.ai.agent.tool.exec.net.rail
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.num
import b.ai.agent.tool.schema.str
import b.ai.agent.tool.schema.toolIn

internal fun plcSchema(arr: JSONArray) {
    val props =
        JSONObject()
            .put(
                "ops",
                JSONObject()
                    .put("type", "array")
                    .put(
                        "description",
                        "图纸元素数组（或 JSON 字符串），每条一个 op 对象：" +
                            "rail{x,y1,y2} 竖直母线；wire{pts:[[x,y],...]} 折线导线；" +
                            "contact{x,y,kind:no|nc,tag,label} 触点；coil{x,y,kind:coil|set|reset,tag,label} 线圈；" +
                            "box{x,y,w,h,tag,label} 功能块；terminal{x,y,tag,label} 端子；" +
                            "label{x,y,text,size,anchor:start|middle|end} 文字标注",
                    ),
            )
            .put("title", str("图纸标题，写进标题栏，留空用 PLC 图纸"))
            .put("code", str("图号，写进标题栏"))
            .put("author", str("设计人，写进标题栏"))
            .put("date", str("日期，写进标题栏"))
            .put("width", num("图纸宽，默认 297（A4 横向），60-2000"))
            .put("height", num("图纸高，默认 210（A4 横向），40-2000"))
            .put("grid", JSONObject().put("type", "boolean").put("description", "是否画 10 毫米参考网格，默认关"))
            .put("out", str("输出 SVG 绝对路径；留空落到当前工作区 draw/ 下自动命名"))

    arr.put(
        fn(
            Tools.PLC_DRAW,
            "画 PLC 电气图纸并输出 SVG，App 内可直接预览。和 model3d 的分工：那个出三维模型，" +
                "这个出二维电气原理图 / 端子图 / 功能块图。\n\n" +
                "图纸自带图框与右下角标题栏（标题 / 图号 / 设计 / 日期），坐标以毫米计，" +
                "原点在左上角，默认 A4 横向 297×210。\n\n" +
                "op 一览：rail 竖直母线；wire 导线折线；contact 触点（kind=no 常开 / nc 常闭）；" +
                "coil 线圈（kind=coil 普通 / set 置位 / reset 复位）；box 功能块或模块外框；" +
                "terminal 端子（小圆点 + 位号）；label 文字标注。\n\n" +
                "生成后把返回的路径交给用户即可预览；标错某个元素的坐标时下一次只改那一条 op，不必重画整张。",
            toolIn(props, "ops"),
        ),
    )
}