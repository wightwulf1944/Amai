package i.am.shiro.amai.data.local.dao

import androidx.room.Dao
import androidx.room.Upsert
import i.am.shiro.amai.data.local.entity.TagEntity

@Dao
interface TagDao {

    @Upsert
    suspend fun insert(tagEntities: List<TagEntity>)
}
