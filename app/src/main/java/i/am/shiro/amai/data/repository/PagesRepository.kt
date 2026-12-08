package i.am.shiro.amai.data.repository

import i.am.shiro.amai.data.local.AmaiDatabase
import i.am.shiro.amai.data.local.entity.ImageEntity
import i.am.shiro.amai.model.Page
import kotlinx.coroutines.flow.map

class PagesRepository(
    private val database: AmaiDatabase
) {
    fun getPages(bookId: Int) = database.imageDao.findByBookId(bookId)
        .map { it.map(ImageEntity::toPage) }
}

private fun ImageEntity.toPage() = Page(
    bookId = bookId,
    path = path,
    aspectRatio = width.toFloat() / height.toFloat(),
    thumbnailPath = thumbnailPath,
    thumbnailAspectRatio = thumbnailWidth.toFloat() / thumbnailHeight.toFloat()
)
