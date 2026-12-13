package com.example.androidsubbotin2

import android.util.AtomicFile
import org.json.JSONArray
import timber.log.Timber
import java.io.File
import java.io.FileNotFoundException

// Создание: FileStorage(File(filesDir, "todos.json"))
class FileStorage(private val file: File) {

    private val atomicFile = AtomicFile(file)

    private val _items = mutableListOf<TodoItem>()
    val items: List<TodoItem> get() = _items.toList()

    fun add(item: TodoItem) {
        val index = _items.indexOfFirst { it.uid == item.uid }
        if (index >= 0) {
            _items[index] = item
            Timber.i("add: replaced item %s", item.uid)
        } else {
            _items.add(item)
            Timber.i("add: added item %s", item.uid)
        }
    }

    fun remove(uid: String) {
        val removed = _items.removeAll { it.uid == uid }
        if (removed) Timber.i("remove: removed item %s", uid)
        else Timber.w("remove: item %s not found", uid)
    }

    fun save() {
        try {
            writeAll(items)
        } catch (error: Exception) {
            Timber.e(error, "save: failed")
        }
    }

    fun load() {
        _items.clear()
        try {
            _items.addAll(readAll().orEmpty())
        } catch (error: Exception) {
            Timber.e(error, "load: failed")
        }
    }

    fun readAll(): List<TodoItem>? {
        val content = try {
            atomicFile.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (error: FileNotFoundException) {
            if (atomicFile.baseFile.exists()) throw error
            return null
        }
        val array = JSONArray(content)
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index)?.let { TodoItem.parse(it) }
                if (item == null) Timber.w("load: skipped broken record #%d", index)
                else add(item)
            }
        }.also { Timber.d("load: %d items restored", it.size) }
    }

    fun writeAll(items: List<TodoItem>) {
        val array = JSONArray()
        items.forEach { array.put(it.json) }
        val stream = atomicFile.startWrite()
        try {
            stream.write(array.toString().toByteArray(Charsets.UTF_8))
            atomicFile.finishWrite(stream)
        } catch (error: Exception) {
            atomicFile.failWrite(stream)
            throw error
        }
        Timber.i("save: %d items, %d bytes", items.size, file.length())
    }
}
