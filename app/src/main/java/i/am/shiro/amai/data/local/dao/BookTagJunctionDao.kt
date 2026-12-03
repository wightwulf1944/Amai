package i.am.shiro.amai.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import i.am.shiro.amai.data.local.entity.BookTagJunctionEntity

@Dao
interface BookTagJunctionDao {

    @Upsert
    suspend fun insert(entities: List<BookTagJunctionEntity>)

    @Query("DELETE FROM BookTagJunctionEntity WHERE bookId = :bookId")
    suspend fun deleteByBookId(bookId: Int)
}