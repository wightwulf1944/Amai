package i.am.shiro.amai.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import i.am.shiro.amai.data.local.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Upsert
    suspend fun insert(tagEntities: List<TagEntity>)

    @Query(
        """
        SELECT * FROM TagEntity
        WHERE (:type IS NULL OR type = :type)
        AND (:query IS NULL OR name LIKE '%' || :query || '%')
        ORDER BY count DESC
        LIMIT 25
    """
    )
    fun search(type: String?, query: String?): Flow<List<TagEntity>>
}
