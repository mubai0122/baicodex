/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-13 11:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the DeepSeek export scan and the session selection.
 *
 * The import dialog defaults to importing everything and only narrows the set when
 * the user ticked specific sessions, so these cases pin the scan result, the
 * filter used by pick(), and the skipped counter reported back to the UI.
 */

package b.ai.core.data.io

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.ChatMsg
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import b.ai.core.data.io.import.DeepSeekImport

@RunWith(AndroidJUnit4::class)
class DeepSeekImportPickTest {

    private lateinit var dir: File
    private lateinit var zip: File

    /** One conversation json shaped like the real export: title plus fragments. */
    private fun sessionJson(id: String, title: String, turns: Int): String {
        val messages = JSONArray()
        for (i in 0 until turns) {
            val fragments = JSONArray()
                .put(JSONObject().put("type", "REQUEST").put("content", "question $i"))
                .put(JSONObject().put("type", "RESPONSE").put("content", "answer $i"))
            messages.put(JSONObject().put("role", "USER").put("fragments", fragments))
        }
        return JSONObject()
            .put("id", id)
            .put("title", title)
            .put("messages", messages)
            .toString()
    }

    @Before
    fun setUp() {
        dir = File(System.getProperty("java.io.tmpdir"), "bai-ds-${System.nanoTime()}").apply { mkdirs() }
        zip = File(dir, "export.zip")
        ZipOutputStream(FileOutputStream(zip)).use { out ->
            fun put(name: String, body: String) {
                out.putNextEntry(ZipEntry(name))
                out.write(body.toByteArray(Charsets.UTF_8))
                out.closeEntry()
            }
            put("manifest.json", "{}")
            put("chat_sessions/u1.json", sessionJson("u1", "alpha", 2))
            put("chat_sessions/u2.json", sessionJson("u2", "beta", 3))
            // Attachment payloads live under _files and must never be treated as a session
            put("chat_sessions/u2_files/note.txt", "payload")
        }
    }

    @After
    fun tearDown() {
        runCatching { dir.deleteRecursively() }
    }

    // The scan must list conversations only, with their titles and message counts.
    @Test
    fun scanListsSessionsOnly() {
        val list = DeepSeekImport.scan(zip)
        assertEquals("scan must skip _files payloads", 2, list.size)
        assertEquals("alpha", list[0].title)
        assertEquals(2, list[0].msgs)
        assertEquals("beta", list[1].title)
        assertEquals(3, list[1].msgs)
    }

    // A broken zip must degrade to an empty list instead of throwing into the UI.
    @Test
    fun scanOfGarbageReturnsEmpty() {
        val bad = File(dir, "bad.zip").apply { writeText("not a zip at all") }
        assertTrue(DeepSeekImport.scan(bad).isEmpty())
        assertTrue(DeepSeekImport.scan(File(dir, "missing.zip")).isEmpty())
    }

    // A null selection keeps everything, which is the default import mode.
    @Test
    fun pickWithoutSelectionKeepsAll() {
        val all = DeepSeekImport.scan(zip)
        assertEquals(all.size, DeepSeekImport.pick(all, null).size)
    }

    // Ticking one conversation narrows the set to exactly that conversation.
    @Test
    fun pickNarrowsToTickedPaths() {
        val all = DeepSeekImport.scan(zip)
        val one = all.first().path
        val out = DeepSeekImport.pick(all, setOf(one))
        assertEquals(1, out.size)
        assertEquals(one, out[0].path)
    }

    // Importing a subset reports the sessions it skipped, so the dialog can say so.
    // The sink is an in memory recorder so this test never touches the user session table.
    @Test
    fun importSubsetReportsSkipped() {
        val all = DeepSeekImport.scan(zip)
        val one = all.first()
        val sink = MemorySink()
        val r = DeepSeekImport.importZip(zip, "", setOf(one.path), { }, sink)
        assertEquals(null, r.err)
        assertEquals("only the ticked session is imported", 1, r.sessions)
        assertEquals("the other one is counted as skipped", 1, r.skipped)
        assertTrue("messages of the imported session must land", r.msgs > 0)
        // Everything the importer wrote must have gone through the injected sink
        assertEquals(1, sink.sessions.size)
        assertEquals(r.msgs, sink.messages.size)
        assertTrue("every imported message must reach the sink", sink.messages.isNotEmpty())
    }

    /** In memory stand in for the database, counts every write the importer performs. */
    private class MemorySink : DeepSeekImport.Sink {
        val sessions = ArrayList<String>()
        val messages = ArrayList<ChatMsg>()

        override fun newSession(title: String, category: String): String {
            val id = "mem-${sessions.size}"
            sessions.add(title)
            return id
        } //create session

        override fun setWorkspace(sessionId: String, path: String) = Unit

        override fun append(sessionId: String, msg: ChatMsg) {
            messages.add(msg)
        } //append message
    }
}