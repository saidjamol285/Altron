package uz.altron.memory

import android.content.Context
import androidx.room.*

@Entity
data class Message(@PrimaryKey(autoGenerate = true) val id: Long = 0, val role: String, val text: String)

@Dao
interface MessageDao {
    @Insert fun add(message: Message)
    @Query("SELECT * FROM (SELECT * FROM Message ORDER BY id DESC LIMIT :count) ORDER BY id")
    fun last(count: Int): List<Message>
    @Query("DELETE FROM Message") fun clear()
}

@Database(entities = [Message::class], version = 1, exportSchema = false)
abstract class HistoryDb : RoomDatabase() {
    abstract fun dao(): MessageDao
    companion object {
        fun open(context: Context) =
            Room.databaseBuilder(context.applicationContext, HistoryDb::class.java, "history.db").build()
    }
}
