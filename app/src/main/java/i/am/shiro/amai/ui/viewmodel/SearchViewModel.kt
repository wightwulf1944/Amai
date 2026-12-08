package i.am.shiro.amai.ui.viewmodel

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import i.am.shiro.amai.data.repository.SuggestionsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(SavedStateHandleSaveableApi::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    handle: SavedStateHandle,
    private val repository: SuggestionsRepository,
    initialQuery: String
) : ViewModel() {

    val textFieldState by handle.saveable(saver = TextFieldState.Saver) {
        TextFieldState(initialQuery)
    }

    // Core input flow: emits the active term on every text/selection change
    private val activeTermFlow: Flow<ActiveTerm?> = snapshotFlow {
        findActiveTerm(textFieldState.text, textFieldState.selection)
    }

    // Emit cached and refresh from remote
    private val tagsFlow: Flow<List<String>> = activeTermFlow
        .map { it?.term }
        .distinctUntilChanged()
        .flatMapLatest { term ->
            if (term == null) return@flatMapLatest flowOf(emptyList())
            else repository.observeSuggestions(term)
        }

    // Combined UI suggestions flow
    val suggestionsFlow: StateFlow<List<SearchSuggestion>> = combine(
        activeTermFlow,
        tagsFlow
    ) { activeTerm, tags ->
        if (activeTerm == null) return@combine emptyList()

        val negationPrefix = if (activeTerm.isNegated) "-" else ""

        return@combine tags.map { suggestionText ->
            SearchSuggestion(
                text = "$negationPrefix$suggestionText",
                onClick = {
                    val suffix = if (suggestionText.endsWith(':')) "" else " "
                    val textToInsert = "$negationPrefix$suggestionText$suffix"
                    textFieldState.edit {
                        replace(activeTerm.start, activeTerm.end, textToInsert)
                        selection = TextRange(activeTerm.start + textToInsert.length)
                    }
                }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
}

private fun findActiveTerm(text: CharSequence, selection: TextRange): ActiveTerm? {
    if (!selection.collapsed) return null

    val cursor = selection.start

    var inQuotes = false
    var start = 0
    for (i in 0 until cursor) {
        when {
            text[i] == '"' -> inQuotes = !inQuotes
            text[i].isWhitespace() && !inQuotes -> start = i + 1
        }
    }

    var end = text.length
    var quoted = inQuotes
    for (i in cursor until text.length) {
        when {
            text[i] == '"' -> quoted = !quoted
            text[i].isWhitespace() && !quoted -> {
                end = i
                break
            }
        }
    }

    val rawTerm = text.substring(start, end)
    val isNegated = rawTerm.startsWith('-')
    val term = if (isNegated) rawTerm.substring(1) else rawTerm

    return ActiveTerm(start, end, isNegated, term)
}

data class ActiveTerm(
    val start: Int,
    val end: Int,
    val isNegated: Boolean,
    val term: String,
)

data class SearchSuggestion(
    val text: String,
    val onClick: () -> Unit
)
