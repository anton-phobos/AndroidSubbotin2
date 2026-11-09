package com.example.androidsubbotin2

import org.json.JSONArray
import timber.log.Timber
import java.io.File

// Создание: FileStorage(File(filesDir, "todos.json"))
class FileStorage(private val file: File) {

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
        Timber.i("save: start, %d items", _items.size)
        try {
            val array = JSONArray()
            _items.forEach { array.put(it.json) }
            file.writeText(array.toString())
            Timber.i("save: done, %d bytes", file.length())
        } catch (e: Exception) {
            Timber.e(e, "save: failed")
        }
    }

    fun load() {
        _items.clear()
        if (!file.exists()) {
            Timber.w("load: file does not exist, empty list")
            return
        }
        val array = try {
            JSONArray(file.readText())
        } catch (e: Exception) {
            Timber.e(e, "load: file is corrupted")
            return
        }
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i)?.let { TodoItem.parse(it) }
            if (item != null) _items.add(item)
            else Timber.w("load: skipped broken record #%d", i)
        }
        Timber.d("load: %d items restored", _items.size)
    }
}
