package i.am.shiro.amai.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
class TagEntity(
    @PrimaryKey
    val tagId: Int,
    val type: String,
    val name: String,
    val count: Int,
)
