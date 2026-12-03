package i.am.shiro.amai.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import i.am.shiro.amai.data.local.entity.ImageEntity

@Dao
interface ImageDao {

    @Upsert
    suspend fun insert(entities: List<ImageEntity>)

    @Query("DELETE FROM ImageEntity WHERE bookId = :bookId")
    suspend fun deleteByBookId(bookId: Int)

    @Query("SELECT * FROM ImageEntity WHERE bookId = :bookId ORDER BY pageIndex")
    suspend fun findByBookId(bookId: Int): List<ImageEntity>
}
