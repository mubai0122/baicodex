/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 07:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Parsers for the `chart`, `timeline` and `flow` fenced blocks.
 *
 * All three dialects are line based and deliberately forgiving, because the source is whatever a
 * model wrote and a single unexpected line must not blank the whole diagram:
 *
 * - `chart`: `title:` / `type: line|bar` / `labels: a, b, c` / `name: 1, 2, 3` rows. Any other
 *   `name: values` row becomes a data series, which is the shape models produce most often.
 * - `timeline`: `when: what` rows, a row without a colon keeps the text as the event body.
 * - `flow`: `A --> B`, `A --label--> B` or `A -> B` edges. A leading `flowchart TD` style header
 *   (as copied from mermaid) is ignored.
 *
 * The parsers are pure so the dialects can be unit tested without a Compose harness.
 */
package b.ai.ui.widget.doc.chart

/** Chart family a fenced block may declare. */
internal enum class ChartKind {
    Line,
    Bar,
}

/** One named data series; values align with [ChartSpec.labels] by index. */
internal data class ChartSerie(val name: String, val values: List<Double>)

/** Parsed `chart` fence. */
internal data class ChartSpec(
    val title: String,
    val kind: ChartKind,
    val labels: List<String>,
    val series: List<ChartSerie>,
) {
    /** Widest series length, which is the column count of the plot. */
    val count: Int
        get() = series.maxOfOrNull { it.values.size } ?: 0
}

/** One row of a `timeline` fence; [at] is the left column, [what] the event body. */
internal data class TlEvent(val at: String, val what: String)

/** Parsed `timeline` fence. */
internal data class TimelineSpec(val title: String, val events: List<TlEvent>)

/** One node of a `flow` fence; [id] is the declaration order. */
internal data class FlowNode(val id: Int, val text: String)

/** One directed edge of a `flow` fence. */
internal data class FlowEdge(val from: Int, val to: Int, val label: String)

/** Parsed `flow` fence. */
internal data class FlowSpec(
    val title: String,
    val nodes: List<FlowNode>,
    val edges: List<FlowEdge>,
)

/** Convenience view of one edge with the node objects already resolved. */
internal data class FlowLink(val from: FlowNode, val to: FlowNode, val label: String)

internal object ChartParse {

    /** Hard caps: a runaway model output must never allocate without a bound. */
    private const val MAX_COLUMNS = 60
    private const val MAX_SERIES = 8
    private const val MAX_EVENTS = 200
    private const val MAX_NODES = 200

    /** Separators accepted between two list values. */
    private val CSV = Regex("[,，|、]")

    /** `A --label--> B` */
    private val flowLabel = Regex("^(.+?)\\s*--\\s*(.+?)\\s*-->\\s*(.+)$")

    /** `A --> B`, `A -> B`, `A ---> B` */
    private val flowPlain = Regex("^(.+?)\\s*-{1,3}>\\s*(.+)$")

    /** Node text wrappers copied from mermaid, e.g. `A[开始]`. */
    private val nodeWrap = Regex("^([^\\[({]*)[\\[({\"']?(.*?)[\\])(}\"']?$")

    /** Strip thousands separators and a percent sign, then parse. */
    fun num(raw: String): Double? =
        raw.trim().replace(",", "").removeSuffix("%").trim().toDoubleOrNull()

    /** Split a value list; empty entries are dropped so trailing commas stay harmless. */
    private fun csv(raw: String): List<String> =
        raw.split(CSV).map { it.trim() }.filter { it.isNotEmpty() }

    /** First colon of either width, or -1. */
    private fun colon(line: String): Int = line.indexOfFirst { it == ':' || it == '：' }

    /** Parse a `chart` fence, or null when no usable series was declared. */
    fun chart(src: String): ChartSpec? {
        var title = ""
        var kind = ChartKind.Bar
        var labels: List<String> = emptyList()
        val series = ArrayList<ChartSerie>()
        src.replace("\r\n", "\n").split("\n").forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("//")) return@forEach
            if (line.startsWith("#")) {
                title = line.trimStart('#').trim()
                return@forEach
            }
            val i = colon(line)
            if (i <= 0) return@forEach
            val key = line.substring(0, i).trim()
            val body = line.substring(i + 1).trim()
            when (key.lowercase()) {
                "type",
                "类型",
                "kind" -> {
                    kind =
                        if (body.lowercase().startsWith("line")) ChartKind.Line else ChartKind.Bar
                } // type
                "x",
                "labels",
                "label",
                "轴",
                "横轴",
                "分类" -> labels = csv(body)
                "title",
                "标题" -> title = body
                else -> {
                    if (series.size >= MAX_SERIES) return@forEach
                    val values = csv(body).mapNotNull { num(it) }
                    if (values.isEmpty()) return@forEach
                    series.add(ChartSerie(key, values.take(MAX_COLUMNS)))
                } // data series
            }
        } // forEach line
        if (series.isEmpty()) return null
        return ChartSpec(title, kind, labels, series)
    } // chart parse

    /** Parse a `timeline` fence, or null when nothing usable was declared. */
    fun timeline(src: String): TimelineSpec? {
        var title = ""
        val events = ArrayList<TlEvent>()
        src.replace("\r\n", "\n").split("\n").forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("//")) return@forEach
            if (line.startsWith("#")) {
                title = line.trimStart('#').trim()
                return@forEach
            }
            if (events.size >= MAX_EVENTS) return@forEach
            val i = colon(line)
            // A bullet prefix such as "- 2020: launch" is accepted as well
            val body = line.removePrefix("- ").removePrefix("* ").trim()
            val j = colon(body)
            if (j > 0)
                events.add(TlEvent(body.substring(0, j).trim(), body.substring(j + 1).trim()))
            else if (i < 0 && body.isNotEmpty()) events.add(TlEvent("", body))
        } // forEach line
        if (events.isEmpty()) return null
        return TimelineSpec(title, events)
    } // timeline parse

    /** Parse a `flow` fence, or null when no edge was declared. */
    fun flow(src: String): FlowSpec? {
        var title = ""
        val ids = LinkedHashMap<String, Int>()
        val nodes = ArrayList<FlowNode>()
        val edges = ArrayList<FlowEdge>()
        // Strip the wrappers models copy from mermaid, e.g. `A[开始]` -> `开始`
        fun nodeId(rawName: String): Int {
            val name = rawName.trim().trim('"', '\'')
            val wrapped = nodeWrap.find(name)
            val text = wrapped?.groupValues?.get(2)?.trim()?.takeIf { it.isNotEmpty() } ?: name
            val key = text.ifEmpty { name }
            return ids.getOrPut(key) {
                val id = nodes.size
                nodes.add(FlowNode(id, key))
                id
            } // getOrPut
        } // nodeId
        src.replace("\r\n", "\n").split("\n").forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("//")) return@forEach
            if (line.startsWith("#")) {
                title = line.trimStart('#').trim()
                return@forEach
            }
            // Mermaid header lines such as `flowchart TD` or `graph LR` carry no edge
            val lower = line.lowercase()
            if (lower.startsWith("flowchart") || lower.startsWith("graph")) return@forEach
            if (nodes.size >= MAX_NODES) return@forEach
            val lbl = flowLabel.find(line)
            if (lbl != null) {
                edges.add(
                    FlowEdge(
                        nodeId(lbl.groupValues[1]),
                        nodeId(lbl.groupValues[3]),
                        lbl.groupValues[2].trim(),
                    ),
                )
                return@forEach
            }
            val plain = flowPlain.find(line)
            if (plain != null) {
                edges.add(FlowEdge(nodeId(plain.groupValues[1]), nodeId(plain.groupValues[2]), ""))
            }
        } // forEach line
        if (edges.isEmpty() || nodes.isEmpty()) return null
        return FlowSpec(title, nodes, edges)
    } // flow parse

    /** Resolve edge endpoints into node objects, dropping edges that point nowhere. */
    fun links(spec: FlowSpec): List<FlowLink> {
        val byId = spec.nodes.associateBy { it.id }
        return spec.edges.mapNotNull { e ->
            val f = byId[e.from] ?: return@mapNotNull null
            val t = byId[e.to] ?: return@mapNotNull null
            FlowLink(f, t, e.label)
        }
    } // links

    /**
     * Layer index of every node: longest path from a source, so every edge points downward. Cycles
     * are tolerated by keeping the first assignment.
     */
    fun layers(spec: FlowSpec): Map<Int, Int> {
        val indeg = HashMap<Int, Int>()
        spec.nodes.forEach { indeg[it.id] = 0 }
        spec.edges.forEach { e -> if (e.from != e.to) indeg[e.to] = (indeg[e.to] ?: 0) + 1 }
        val out = LinkedHashMap<Int, Int>()
        // Kahn style sweep: sources first, then everything they unlock
        val queue = ArrayDeque<Int>()
        spec.nodes.forEach { if ((indeg[it.id] ?: 0) == 0) queue.add(it.id) }
        // Nodes inside a cycle never reach indegree zero, they stay unassigned here
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            val lv = out[id] ?: 0
            spec.edges
                .filter { it.from == id }
                .forEach { e ->
                    if (e.from == e.to) return@forEach
                    val next = maxOf(out[e.to] ?: 0, lv + 1)
                    out[e.to] = next
                    val left = (indeg[e.to] ?: 1) - 1
                    indeg[e.to] = left
                    if (left == 0) queue.add(e.to)
                } // forEach edge
        } // while queue
        // Leftover nodes belong to a cycle: park them one layer below their partners
        spec.nodes.forEach { n ->
            if (out.containsKey(n.id)) return@forEach
            val parents = spec.edges.filter { it.to == n.id }
            out[n.id] = (parents.maxOfOrNull { (out[it.from] ?: 0) + 1 } ?: 0)
        }
        return out
    } // layers
} // chart parser
