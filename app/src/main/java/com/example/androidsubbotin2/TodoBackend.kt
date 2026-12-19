package com.example.androidsubbotin2

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.io.IOException
import java.util.Date

interface TodoBackend {
    suspend fun configureToken(token: String)
    suspend fun loadTodos(): List<TodoItem>
    suspend fun save(item: TodoItem)
    suspend fun delete(uid: String)
}

data class ServerObject(
    val id: String,
    val payload: JsonElement,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("changed_at") val changedAt: Long,
    @SerializedName("last_updated_by") val lastUpdatedBy: String
)

data class ServerObjects(val objects: List<ServerObject>, val revision: Long)
data class ServerResult(@SerializedName("object") val item: ServerObject, val revision: Long)

interface TodoApi {
    @GET("objects")
    suspend fun getAll(): ServerObjects

    @POST("objects")
    suspend fun create(@Header("X-Last-Known-Revision") revision: Long, @Body item: ServerObject): ServerResult

    @PUT("objects/{id}")
    suspend fun update(@Path("id") id: String, @Header("X-Last-Known-Revision") revision: Long, @Body item: ServerObject): ServerResult

    @DELETE("objects/{id}")
    suspend fun delete(@Path("id") id: String, @Header("X-Last-Known-Revision") revision: Long): ServerResult
}

fun createTodoApi(baseUrl: String, tokenProvider: () -> String?): TodoApi {
    val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
            tokenProvider()?.takeIf { it.isNotBlank() }?.let {
                request.header("Authorization", "Bearer $it")
            }
            chain.proceed(request.build())
        }
        .build()
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(TodoApi::class.java)
}

class BackendException(val status: Int) : IOException("Backend HTTP $status")

class RetrofitTodoBackend(
    private val api: TodoApi,
    private val deviceId: String,
    private val saveToken: suspend (String) -> Unit
) : TodoBackend {
    private val mutex = Mutex()
    private var revision: Long? = null
    private var objects = mutableMapOf<String, ServerObject>()

    override suspend fun configureToken(token: String) = mutex.withLock {
        saveToken(token)
        revision = null
        objects.clear()
    }

    override suspend fun loadTodos(): List<TodoItem> = mutex.withLock {
        try {
            refresh().objects.mapNotNull { it.toTodo() }
        } catch (error: HttpException) {
            throw BackendException(error.code())
        }
    }

    override suspend fun save(item: TodoItem) = change {
        val existing = objects[item.uid]
        val now = System.currentTimeMillis() / 1000
        val body = item.toServerObject(deviceId, existing?.createdAt ?: now, now)
        val current = checkNotNull(revision)
        val result = if (existing == null) api.create(current, body)
        else api.update(item.uid, current, body)
        revision = result.revision
        objects[item.uid] = result.item
    }

    override suspend fun delete(uid: String) = change {
        if (objects.containsKey(uid)) {
            val result = api.delete(uid, checkNotNull(revision))
            revision = result.revision
            objects.remove(uid)
        }
    }

    private suspend fun refresh(): ServerObjects {
        val response = api.getAll()
        revision = response.revision
        objects = response.objects.associateBy { it.id }.toMutableMap()
        return response
    }

    private suspend fun change(operation: suspend () -> Unit) = mutex.withLock {
        try {
            if (revision == null) refresh()
            try {
                operation()
            } catch (error: HttpException) {
                val conflict = error.code() == 400 &&
                    error.response()?.errorBody()?.string()?.contains("unsynchronizedData") == true
                if (!conflict) throw error
                refresh()
                operation()
            }
        } catch (error: HttpException) {
            revision = null
            throw BackendException(error.code())
        } catch (error: IOException) {
            revision = null
            throw error
        }
    }
}

private fun TodoItem.toServerObject(deviceId: String, createdAt: Long, changedAt: Long): ServerObject {
    val payload = JsonObject().apply {
        addProperty("uid", uid)
        addProperty("text", text)
        addProperty("importance", importance.name)
        addProperty("color", color)
        deadline?.let { addProperty("deadline", it.time) }
        addProperty("isDone", isDone)
    }
    return ServerObject(uid, payload, createdAt, changedAt, deviceId)
}

private fun ServerObject.toTodo(): TodoItem? = try {
    val value = payload.takeIf { it.isJsonObject }?.asJsonObject
    val text = value?.get("text")?.takeUnless { it.isJsonNull }?.asString ?: value?.get("title")?.takeUnless { it.isJsonNull }?.asString
    if (text == null || value == null) null else TodoItem(
        uid = id,
        text = text,
        importance = Importance.entries.firstOrNull { it.name == value.get("importance")?.asString } ?: Importance.NORMAL,
        color = value.get("color")?.asInt ?: -1,
        deadline = value.get("deadline")?.takeUnless { it.isJsonNull }?.asLong?.let(::Date),
        isDone = (value.get("isDone") ?: value.get("done"))?.asBoolean ?: false
    )
} catch (_: RuntimeException) {
    null
}
