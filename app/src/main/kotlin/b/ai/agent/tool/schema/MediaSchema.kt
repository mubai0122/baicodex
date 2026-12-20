/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool

import org.json.JSONArray
import org.json.JSONObject

/**
 * Append the render_media definition to [arr].
 *
 * Split out of Tools.definitions() like the other domain files. The description is long on
 * purpose: a model that has never seen the op vocabulary has to be able to write a correct
 * script from this text alone, so the op list is inlined rather than documented elsewhere.
 */
internal fun mediaSchema(arr: JSONArray) {
    val props = JSONObject()
        .put("format", str("png=单张图片 gif=动图 mp4=视频 wav=纯音轨，默认 png"))
        .put("width", num("画布宽，默认 720，最大 4096"))
        .put("height", num("画布高，默认 1280，最大 4096"))
        .put("fps", num("gif/mp4 帧率，默认 12，1-60"))
        .put("script", str("生成脚本：JS 代码（用 media.op 画）或 JSON op 数组字符串；与 ops 二选一。JS 里把 op 数组放在最后一行（ops;）会被自动执行，顶层不能写 return"))
        .put("ops", JSONObject().put("type", "array").put("description", "JSON op 对象数组，直接执行，不需要 JS 引擎"))
        .put("out", str("输出文件绝对路径；留空则落到当前工作区 media/ 下自动命名"))
        .put("font", str("字体文件路径；留空用系统 /system/fonts/NotoSansCJK-Regular.ttc"))

    arr.put(
        fn(
            Tools.RENDER_MEDIA,
            "用代码现场画图/做动画/合成音轨，产物直接落盘，可预览可发送可转发。" +
                "和 generate_image 的区别：那个是调模型出图，这个是精确控制每一个像素与音符。" +
                "\n\n绘制 op（都放进 media.op({op:\"...\"}) 或 ops 数组）：" +
                "clear{color} 铺底；rect{x,y,w,h,color}；round_rect{x,y,w,h,r,color}；" +
                "circle{cx,cy,r,color}；ring{cx,cy,r,w,color}；line{x1,y1,x2,y2,w,color}；" +
                "polygon{points:[[x,y],...]}；gradient_linear{angle,from,to}；" +
                "gradient_radial{cx,cy,r,from,to}；blur{r}；rotate{cx,cy,angle,rad}；" +
                "text{text,x,y,size,color,align,maxw,maxlines} 返回高度。" +
                "\n\n颜色三种写法都行：0xRRGGBBAA 整数、\"#RRGGBB\" / \"#RRGGBBAA\"、[r,g,b,a]。" +
                "\n\n动画：每画完一帧调 frame{clear_after}，然后继续画下一帧；" +
                "gif / mp4 会把这些帧串成动画。" +
                "\n\n音轨：audio{rate,seconds} 建轨（默认 44100 / 4 秒）；" +
                "tone{start,dur,hz,wave,gain,attack,decay,sustain,release,vib_hz,vib_depth}" +
                " 叠一个音，wave 可选 sine/square/saw/triangle/noise；" +
                "echo{delay,feedback,wet}；master{peak} 归一化并软限幅。" +
                "hz 可以给数字（440）或音名（\"A4\"）。mp4 会自动把音轨混进去。",
            JSONObject().put("type", "object").put("properties", props)
                .put("required", JSONArray().put("format"))
        )
    )
}