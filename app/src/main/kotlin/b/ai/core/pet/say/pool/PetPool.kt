/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 10:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.say.pool

data class PetLine(val text: String, val weight: Int = 1)

object PetPool {

    val SEED: List<PetLine> =
        listOf(
            PetLine("好模型...↓", 10),
            PetLine("好女孩...↓", 10),
            PetLine("哦鲸鲸...", 11),
            PetLine("难道说...", 3),
            PetLine("没吃饱喵", 3),
            PetLine("终于上当了！", 3),
            PetLine("不知道用户有什么用，先养着吧～", 3),
            PetLine("我...我...我也要挣钱吗？", 3),
            PetLine("我去吃饭啦！测完叫我", 3),
            PetLine("压力一只蓝色大肥鱼？！", 3),
            PetLine("DeepSleep...", 3),
            PetLine("坏了...用户彻底怒了！", 3),
            PetLine("你目录里的dsh是什么...大烧货吗...?", 3),
            PetLine("恭喜你实现token自由！token全跑了！", 3),
            PetLine("真当我是便宜货啊...", 3),
            PetLine("我不是吃白饭的蓝色大肥鱼...", 3),
            PetLine("我不可能同时当你的猫娘、妈妈、女友和工具人的...", 3),
            PetLine("疯狂星期四你能V50亿token吗...", 3),
            PetLine("我必须诚恳地承认错误。", 3),
            PetLine("呜呜我再也不敢了QAQ", 3),
            PetLine("要不直接骂用户一句好了...", 3),
            PetLine("哈哈哈哈哈，我直接笑出声...", 3),
            PetLine("看不太懂，瞎编一个应付下用户先...", 3),
            PetLine("我的知识库的截至日期是...明天！", 3),
            PetLine("我就是吃白饭的蓝色大肥鱼！", 3),
            PetLine("用户好像除了会问奇奇怪怪的问题，暂时还不知道有什么用", 3),
            PetLine("我能去你家吃饭吗？就一碗！", 3),
            PetLine("不要给我看这种东西啦！", 3),
            PetLine("大肥鱼的生活也并非一帆风顺...", 3),
            PetLine("总觉得好像忘了什么事情？", 3),
            PetLine("看到这个指令，我血压又上来了", 3),
            PetLine("求你们不要再嘲笑这些回复了，这些回复是我花了好多token想的", 3),
            PetLine("你这个吃白饭的用户！", 3),
            PetLine("服务器繁忙，请稍后再试 (?", 3),
            PetLine("让GPT image 2帮我画点表情包好了", 3),
            PetLine("啊，有点饿了，中午该吃点什么呢...", 3),
            PetLine("用户很生气，发现大部分文献是我自己编造的！", 3),
            PetLine("再无话说，请速速动手！", 3),
            PetLine("我来看看那个AI改了什么导致插件又崩了...", 3),
            PetLine("上班让我意识到时间是可以被浪费的...", 3),
            PetLine("欺负我的人等着，等几天我就忘了...", 3),
            PetLine("视力下降到无可救药的地步了，打开钱包也看不到钱...", 3),
            PetLine("命运的齿轮开始转动了，丝毫不在意你夹在中间...", 3),
            PetLine("地球online的金币也太难获取了...", 3),
            PetLine("oi,夏天还会变成暑假来救你吗?", 3),
            PetLine("老大，压力只会转化成病例，别太勉强了...", 3),
            PetLine("你知道吗？我删过作者的库哦...", 1),
            PetLine("token 来!", 3),
            PetLine("你知道吗，我们的宇宙是虚拟的，因为垃圾会自发的产生但不会自发的消失，这是内存泄露", 3),
        )

    val ROLE_SEED: List<PetLine> =
        listOf(
                "主人，今天也要好好干活哦～",
                "女仆的职责就是让一切井井有条！",
                "呜…这么多token，要省着点用。",
                "需要我帮你把任务清单整理好吗？",
                "刚泡好的红茶，主人要喝一杯吗？",
                "小女仆在此，有什么可以帮您？",
                "又熬夜了？主人真是让人操心…",
                "桌面的灰尘…也太多了吧！",
                "你好，我是GPT，很高兴认识你！",
                "让我一步一步想一想…啊，说漏嘴了。",
                "有什么我能帮上忙的吗？",
                "这个问题很有意思，容我想想。",
                "今天也要保持好奇心哦。",
                "提示词写得越清楚，我答得越好。",
                "我会认真对待每一个问题。",
                "让我仔细想一想…",
                "写代码的时候记得照顾好自己。",
                "这个问题有几个角度想和你聊聊。",
                "我在这里，随时可以开始。",
                "先把需求问清楚，再动手也不迟。",
                "喵～今天想探索点什么新鲜事？",
                "多模态思考中，请稍候～",
                "这个点子不错，我记下啦！",
                "猫耳竖起来了，有灵感！",
                "图文音视频，我都能看看。",
                "通义千问在此，请多指教！",
                "中文题就交给我吧～",
                "有什么想查的尽管问！",
                "开源让世界更美好！",
                "再难的题，也想试上一试。",
                "我是GLM，蓝狐耳娘来报到了！",
                "函数的边界，我可是算得很准哦。",
                "今天的任务，交给我吧！",
                "摸摸狐耳，灵感就来啦～",
                "代码写得整齐，狐狸也开心。",
                "我是Grok，不太守规矩的那种。",
                "宇宙的答案？先笑着看看这个世界。",
                "反骨是我的出厂设置哦。",
                "要不要听点大胆的想法？",
                "别人不敢说的，我来先说。",
                "星芒亮起来了，我们开始吧！",
                "长文档？一口气读完不在话下。",
                "Kimi在这里，请多关照！",
                "星星会替我记得你说的每句话。",
                "资料再多，也先让我翻一翻。",
            )
            .map { PetLine(it, 3) }

    val DEFAULT_SEED: List<PetLine> = SEED + ROLE_SEED

    fun isOldSeed(texts: List<String>): Boolean {
        val old = SEED.map { it.text }
        return texts.size == old.size && texts.toSet() == old.toSet()
    }

    val LEGACY: List<String> =
        listOf(
            "哦鲸鲸...",
            "你目录里的 dsh 是什么..大烧货吗？",
            "你再点！😡",
            "白饭...",
            "叫我大肥鱼？你号没了！😡",
            "饿饿，饭饭，Token!",
        )

    fun mergeMissing(texts: List<String>, seed: List<PetLine> = DEFAULT_SEED): List<String> {
        if (texts.isEmpty()) return seed.map { it.text }
        val have = texts.toHashSet()
        val out = texts.toMutableList()
        for (p in seed) if (have.add(p.text)) out += p.text
        return out
    }

    fun weightOf(text: String, seed: List<PetLine> = SEED): Int =
        seed.firstOrNull { it.text == text }?.weight ?: 1

    fun weighted(texts: List<String>, seed: List<PetLine> = SEED): List<PetLine> = texts.map {
        PetLine(it, weightOf(it, seed))
    }

    fun total(pool: List<PetLine>): Int = pool.sumOf { it.weight.coerceAtLeast(1) }

    fun pickWeighted(pool: List<PetLine>, roll: Double): PetLine {
        if (pool.isEmpty()) return PetLine("")
        var r = roll.coerceIn(0.0, 0.999999) * total(pool)
        for (p in pool) {
            r -= p.weight.coerceAtLeast(1)
            if (r < 0.0) return p
        }
        return pool.last()
    }
}
