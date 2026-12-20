/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15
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

/*
 * Small JSON builders shared by every schema group file.
 *
 * The tool definitions are split per domain, but they all describe parameters the same way,
 * so the four constructors below live here instead of being copied into each group. They are
 * top level internal functions so a schema file can call them without a receiver.
 */

/** One string property. */
internal fun str(desc: String) = JSONObject().put("type", "string").put("description", desc)

/** One integer property. */
internal fun num(desc: String) = JSONObject().put("type", "integer").put("description", desc)

/**
 * Build a parameter table with an explicit required list.
 *
 * Used where the required set is not simply every property, for example the SSH group where
 * each action needs a different subset.
 */
internal fun toolIn(props: JSONObject, vararg required: String): JSONObject {
    val arr = JSONArray()
    required.forEach { arr.put(it) }
    return JSONObject().put("type", "object").put("properties", props).put("required", arr)
} // Tool parameter table

/** Build a parameter table where every listed property is required. */
internal fun params(vararg props: Pair<String, JSONObject>): JSONObject {
    val properties = JSONObject()
    val required = JSONArray()
    props.forEach { (k, v) ->
        properties.put(k, v)
        required.put(k)
    }
    return JSONObject().put("type", "object").put("properties", properties).put("required", required)
}

/** Wrap one parameter table into an OpenAI style function definition. */
internal fun fn(name: String, desc: String, parameters: JSONObject): JSONObject =
    JSONObject().put("type", "function").put(
        "function",
        JSONObject().put("name", name).put("description", desc).put("parameters", parameters)
    )