package ru.polytech.mediachat.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ChatRepository(context: Context) {
    private val database = ChatDatabase(context.applicationContext)

    suspend fun chats(): List<ChatSummary> = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery(
            """
            SELECT c.id, c.title, c.initials, m.id, m.chat_id, m.author, m.body,
                   m.kind, m.time_millis, m.is_mine
            FROM chats c
            LEFT JOIN messages m ON m.id = (
                SELECT id FROM messages WHERE chat_id = c.id ORDER BY id DESC LIMIT 1
            )
            ORDER BY c.id
            """.trimIndent(),
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val chat = Chat(cursor.getLong(0), cursor.getString(1), cursor.getString(2))
                    add(ChatSummary(chat, if (cursor.isNull(3)) null else cursor.messageAt(3)))
                }
            }
        }
    }

    suspend fun messages(chatId: Long): List<Message> = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery(
            """
            SELECT id, chat_id, author, body, kind, time_millis, is_mine
            FROM messages WHERE chat_id = ? ORDER BY id DESC
            """.trimIndent(),
            arrayOf(chatId.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.messageAt(0))
            }
        }
    }

    suspend fun addText(chatId: Long, draft: String): Message = withContext(Dispatchers.IO) {
        val body = draft.trim()
        require(body.isNotEmpty())
        val message = Message(0, chatId, "Вы", body, MessageKind.Text, System.currentTimeMillis(), true)
        val id = database.writableDatabase.insertOrThrow("messages", null, message.values())
        message.copy(id = id)
    }

    fun close() = database.close()
}

private class ChatDatabase(context: Context) : SQLiteOpenHelper(context, "mediachat.db", null, 2) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE chats (
                id INTEGER PRIMARY KEY,
                title TEXT NOT NULL,
                initials TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE messages (
                id INTEGER PRIMARY KEY,
                chat_id INTEGER NOT NULL REFERENCES chats(id),
                author TEXT NOT NULL,
                body TEXT NOT NULL,
                kind TEXT NOT NULL,
                time_millis INTEGER NOT NULL,
                is_mine INTEGER NOT NULL CHECK (is_mine IN (0, 1))
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX messages_chat_id_id ON messages(chat_id, id)")

        val now = System.currentTimeMillis()
        for ((chat, messages) in demoChats) {
            val chatValues = ContentValues().apply {
                put("id", chat.id)
                put("title", chat.title)
                put("initials", chat.initials)
            }
            db.insertOrThrow("chats", null, chatValues)
            for ((index, item) in messages.withIndex()) {
                val time = now - (messages.size - index) * 60_000L
                val message = Message(0, chat.id, item.author, item.body, item.kind, time, false)
                db.insertOrThrow("messages", null, message.values())
            }
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        check(oldVersion == 1 && newVersion == 2)
        val time = db.rawQuery("SELECT MAX(time_millis) FROM messages WHERE id BETWEEN 1 AND 5", null)
            .use { cursor -> cursor.moveToFirst(); cursor.getLong(0) }
        db.delete("messages", "chat_id = 1 AND id BETWEEN 1 AND 5 AND is_mine = 0", null)
        val demo = demoChats.first()
        demo.messages.forEachIndexed { index, item ->
            val id = (index - demo.messages.size).toLong()
            val message = Message(id, demo.chat.id, item.author, item.body, item.kind, time + id * 60_000L, false)
            db.insertOrThrow("messages", null, message.values().apply { put("id", id) })
        }
    }
}

private fun Message.values() = ContentValues().apply {
    put("chat_id", chatId)
    put("author", author)
    put("body", body)
    put("kind", kind.name)
    put("time_millis", timeMillis)
    put("is_mine", if (isMine) 1 else 0)
}

private fun Cursor.messageAt(start: Int) = Message(
    id = getLong(start),
    chatId = getLong(start + 1),
    author = getString(start + 2),
    body = getString(start + 3),
    kind = MessageKind.valueOf(getString(start + 4)),
    timeMillis = getLong(start + 5),
    isMine = getInt(start + 6) != 0
)
