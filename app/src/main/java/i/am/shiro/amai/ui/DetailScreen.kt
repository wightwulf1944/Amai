package i.am.shiro.amai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import i.am.shiro.amai.R
import i.am.shiro.amai.model.BookDetail
import i.am.shiro.amai.model.Tag
import i.am.shiro.amai.model.Thumbnail
import i.am.shiro.amai.ui.common.BookThumbnail
import i.am.shiro.amai.ui.common.TopBarContainer
import i.am.shiro.amai.ui.common.TopBarPill
import i.am.shiro.amai.ui.theme.AmaiTheme
import i.am.shiro.amai.ui.utils.Toggle
import i.am.shiro.amai.ui.utils.union
import i.am.shiro.amai.ui.viewmodel.DetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import java.time.ZoneOffset
import java.time.ZonedDateTime

@Composable
fun DetailScreen(
    bookId: Int,
    highlightedPageIndex: Int?,
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    onReadPage: (Int) -> Unit,
    onTagClick: (Tag) -> Unit,
    viewModel: DetailViewModel = koinViewModel {
        parametersOf(bookId)
    }
) {
    val model by viewModel.uiState.collectAsStateWithLifecycle()
    model?.let {
        DetailContent(
            model = it,
            highlightedPageIndex = highlightedPageIndex,
            onBackClick = onBackClick,
            onShareClick = onShareClick,
            onFavoriteToggle = viewModel::onFavoriteToggle,
            onReadPage = onReadPage,
            onTagClick = onTagClick
        )
    }
}

@Composable
fun DetailContent(
    model: BookDetail,
    highlightedPageIndex: Int?,
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    onFavoriteToggle: (Boolean) -> Unit,
    onReadPage: (Int) -> Unit,
    onTagClick: (Tag) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val gridState = rememberLazyGridState()

    FavoriteSnackbarEffect(
        isFavorite = model.isFavorite,
        snackbarHostState = snackbarHostState
    )

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },
        topBar = {
            DetailTopBar(
                isFavorite = model.isFavorite,
                onBackClick = onBackClick,
                onShareClick = onShareClick,
                onFavoriteToggle = onFavoriteToggle
            )
        },
        bottomBar = {
            NavigationBarScrim()
        },
        floatingActionButton = {
            val isFabExpanded by remember {
                derivedStateOf { !gridState.canScrollBackward || !gridState.canScrollForward }
            }

            SmallExtendedFloatingActionButton(
                onClick = { onReadPage(0) },
                icon = {
                    Icon(painterResource(R.drawable.ic_book_ribbon), null)

                },
                text = {
                    Text(stringResource(R.string.read))
                },
                expanded = isFabExpanded
            )
        },
        content = { innerPadding ->
            DetailBody(
                model = model,
                highlightedPageIndex = highlightedPageIndex,
                onThumbnailClick = onReadPage,
                onTagClick = onTagClick,
                contentPadding = innerPadding,
                gridState = gridState,
            )
        }
    )
}

@Composable
fun FavoriteSnackbarEffect(
    isFavorite: Boolean,
    snackbarHostState: SnackbarHostState
) {
    var isFirstComposition by remember { mutableStateOf(true) }

    val addedMessage = stringResource(R.string.added_to_favorites)
    val removedMessage = stringResource(R.string.removed_from_favorites)

    LaunchedEffect(isFavorite) {
        if (isFirstComposition) {
            isFirstComposition = false
        } else {
            snackbarHostState.showSnackbar(
                message = if (isFavorite) addedMessage else removedMessage
            )
        }
    }
}

@Composable
private fun DetailTopBar(
    isFavorite: Boolean,
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    onFavoriteToggle: (Boolean) -> Unit,
) {
    TopBarContainer {
        TopBarPill {
            IconButton(onClick = onBackClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back)
                )
            }
        }
        Spacer(Modifier.weight(1f))
        TopBarPill {
            IconButton(onClick = onShareClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_share),
                    contentDescription = stringResource(R.string.share)
                )
            }
            val haptic = LocalHapticFeedback.current
            IconToggleButton(
                checked = isFavorite,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.Toggle(it))
                    onFavoriteToggle(it)
                },
                colors = IconButtonDefaults.iconToggleButtonColors(
                    checkedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_favorite),
                    contentDescription = stringResource(R.string.favorite),
                )
            }
        }
    }
}

@Composable
private fun NavigationBarScrim() = Spacer(
    Modifier
        .fillMaxWidth()
        .windowInsetsBottomHeight(WindowInsets.navigationBars)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    MaterialTheme.colorScheme.background
                )
            )
        )
)

@Composable
fun DetailBody(
    model: BookDetail,
    highlightedPageIndex: Int?,
    onThumbnailClick: (Int) -> Unit,
    onTagClick: (Tag) -> Unit,
    contentPadding: PaddingValues,
    gridState: LazyGridState,
) {
    val gridEdgeMargin = 8.dp
    val smallExtendedFabHeight = 56.dp
    val scaffoldFabBottomSpacing = 16.dp
    val gridContentPadding = contentPadding
        .plus(PaddingValues(vertical = gridEdgeMargin))
        .union(PaddingValues(horizontal = gridEdgeMargin))
        .plus(PaddingValues(bottom = smallExtendedFabHeight + scaffoldFabBottomSpacing))

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize(),
        state = gridState,
        contentPadding = gridContentPadding,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            DetailContentHeader(
                model = model,
                onTagClick = onTagClick,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        itemsIndexed(model.thumbnails) { index, thumbnail ->
            Box(
                modifier = Modifier.clickable(onClick = { onThumbnailClick(index) })
            ) {
                BookThumbnail(
                    path = thumbnail.path,
                    aspectRatio = thumbnail.aspectRatio,
                )
                if (index == highlightedPageIndex) {
                    Icon(
                        painter = painterResource(R.drawable.ic_book_ribbon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(MaterialTheme.colorScheme.primary, TriangleTopEndShape)
                            .padding(top = 4.dp, end = 4.dp, bottom = 20.dp, start = 20.dp)
                            .size(16.dp)
                    )
                }
            }
        }
    }
}

private val TriangleTopEndShape = GenericShape { size, layoutDirection ->
    if (layoutDirection == LayoutDirection.Ltr) {
        lineTo(size.width, 0f)
        lineTo(size.width, size.height)
    } else if (layoutDirection == LayoutDirection.Rtl) {
        lineTo(0f, size.height)
        lineTo(size.width, 0f)
    }
}

@Preview
@Composable
fun DetailTopBarPreview() {
    AmaiTheme {
        Surface {
            DetailTopBar(false, {}, {}, {})
        }
    }
}

@Preview
@Composable
fun DetailContentPreview() {
    AmaiTheme {
        DetailContent(
            model = sampleModel(),
            highlightedPageIndex = 1,
            onBackClick = {},
            onShareClick = {},
            onFavoriteToggle = {},
            onReadPage = {},
            onTagClick = {}
        )
    }
}

fun sampleModel() = BookDetail(
    title = "Amai: The Sweetest Adventure",
    pageCount = 256,
    uploadDate = ZonedDateTime.of(2024, 8, 11, 0, 0, 0, 0, ZoneOffset.UTC).toEpochSecond(),
    isFavorite = true,
    artistTags = listOf(Tag(0, "shiro", ""), Tag(0, "kuro", "")),
    groupTags = listOf(Tag(0, "C86", "")),
    parodyTags = listOf(Tag(0, "Original", "")),
    characterTags = listOf(
        Tag(0, "Amai-chan", ""),
        Tag(0, "Mochi-kun", "")
    ),
    languageTags = listOf(
        Tag(0, "English", ""),
        Tag(0, "Japanese", "")
    ),
    categoryTags = listOf(Tag(0, "Manga", "")),
    generalTags = listOf(
        Tag(0, "sweet", ""),
        Tag(0, "comedy", ""),
        Tag(0, "romance", ""),
        Tag(0, "slice of life", ""),
        Tag(0, "school life", "")
    ),
    thumbnails = List(5) { index ->
        Thumbnail(
            aspectRatio = 0.75f,
            path = "https://example.com/thumb/$index.jpg"
        )
    }
)
