package i.am.shiro.amai.data.repository

import i.am.shiro.amai.data.local.AmaiDatabase
import i.am.shiro.amai.data.local.entity.TagEntity
import i.am.shiro.amai.data.remote.Nhentai
import i.am.shiro.amai.data.remote.dto.TagSearchRequestDto
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

class SuggestionsRepository(
    private val database: AmaiDatabase,
    private val nhentaiApi: Nhentai.Api
) {

    private val queryPrefixes = listOf(
        "id:",
        "tag:",
        "artist:",
        "parody:",
        "character:",
        "group:",
        "language:",
        "category:",
        "pages:",
        "pages:>",
        "pages:<",
        "favorites:",
        "favorites:>",
        "favorites:<",
        "uploaded:",
        "uploaded:>",
        "uploaded:<",
        "title:",
        "jtitle:"
    )

    private val validTagTypes = setOf(
        null,
        "artist",
        "category",
        "character",
        "group",
        "language",
        "parody",
        "tag"
    )

    private suspend fun refreshTags(type: String?, query: String?) {
        val requestBody = TagSearchRequestDto(type, query)

        try {
            val tagEntities = nhentaiApi.searchTag(requestBody).map {
                TagEntity(
                    tagId = it.id,
                    type = it.type,
                    name = it.name,
                    count = it.count,
                )
            }
            database.tagDao.insert(tagEntities)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e)
        }
    }

    private fun formatTag(tag: TagEntity): String {
        val name = if (' ' in tag.name) "\"${tag.name}\"" else tag.name
        return "${tag.type}:$name"
    }

    fun observeSuggestions(operand: String): Flow<List<String>> {
        val matchingPrefixes = queryPrefixes.filter { it.startsWith(operand) }

        val (type, rawQuery) = if (operand.contains(':')) {
            operand.substringBefore(':') to operand.substringAfter(':')
        } else {
            null to operand
        }

        // Don't search if prefix is not a valid tag type
        if (type !in validTagTypes) return flowOf(matchingPrefixes)

        val query = rawQuery.trim('"').ifEmpty { null }

        return channelFlow {
            launch {
                delay(300.milliseconds)
                refreshTags(type, query)
            }
            database.tagDao.search(type, query)
                .map { entities -> matchingPrefixes + entities.map(::formatTag) }
                .collect(::send)
        }
    }
}
