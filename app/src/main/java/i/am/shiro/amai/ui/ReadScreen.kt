package i.am.shiro.amai.ui

import androidx.activity.compose.BackHandler
import androidx.collection.mutableIntSetOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.decode.BlackholeDecoder
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import i.am.shiro.amai.model.Page
import i.am.shiro.amai.ui.image.PageModel
import i.am.shiro.amai.ui.image.ThumbnailModel
import i.am.shiro.amai.ui.theme.AmaiTheme
import i.am.shiro.amai.ui.utils.VolumeKeyScroller
import i.am.shiro.amai.ui.utils.animateScrollPageBy
import i.am.shiro.amai.ui.viewmodel.ReadViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ReadScreen(
    bookId: Int,
    initialPage: Int,
    onClose: (Int) -> Unit,
    viewModel: ReadViewModel = koinViewModel {
        parametersOf(bookId)
    }
) {
    val pages by viewModel.pagesFlow.collectAsStateWithLifecycle()
    if (pages.isNotEmpty()) {
        ReadContent(
            initialPage = initialPage,
            pages = pages,
            onClose = onClose
        )
    }
}

@Composable
fun ReadContent(
    initialPage: Int,
    pages: List<Page>,
    onClose: (Int) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialPage) { pages.size }
    val focusRequester = remember { FocusRequester() }
    var turboOn by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val handler = remember {
        VolumeKeyScroller(
            scope = scope,
            onHoldChange = { turboOn = it },
            onScroll = pagerState::animateScrollPageBy
        )
    }

    BackHandler {
        onClose(pagerState.settledPage)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent(handler::handleKeyEvent)
    ) {
        ReadPager(
            pages = pages,
            pagerState = pagerState,
            turboOn = turboOn
        )

        PageCounter(
            currentPage = pagerState.currentPage + 1,
            pageCount = pages.size
        )
    }

    CoilPrefetcherEffect(
        pagerState = pagerState,
        pages = pages
    )

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}

@Composable
fun ReadPager(
    pages: List<Page>,
    pagerState: PagerState,
    turboOn: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (turboOn) 0.85f else 1f,
        label = "pageScale"
    )
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize()
    ) { index ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val page = pages[index]
            val imageModifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .aspectRatio(page.aspectRatio)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }

            if (turboOn) {
                AsyncImage(
                    model = ThumbnailModel(page.thumbnailPath),
                    filterQuality = FilterQuality.None,
                    contentDescription = null,
                    modifier = imageModifier,
                    placeholder = ColorPainter(Color.Gray)
                )
            } else {
                SubcomposeAsyncImage(
                    model = PageModel(page.path),
                    filterQuality = FilterQuality.High,
                    contentDescription = null,
                    modifier = imageModifier,
                    loading = {
                        AsyncImage(
                            model = ThumbnailModel(page.thumbnailPath),
                            filterQuality = FilterQuality.None,
                            contentDescription = null,
                            modifier = Modifier.aspectRatio(page.aspectRatio),
                            placeholder = ColorPainter(Color.Gray)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun BoxScope.PageCounter(
    currentPage: Int,
    pageCount: Int,
) {
    val bg = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.5f)
    Text(
        text = "$currentPage/$pageCount",
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .safeDrawingPadding()
            .padding(bottom = 16.dp)
            .background(bg, CircleShape)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@OptIn(ExperimentalCoilApi::class)
@Composable
fun CoilPrefetcherEffect(
    pagerState: PagerState,
    pages: List<Page>
) {
    val context = LocalContext.current
    val imageLoader = remember { SingletonImageLoader.get(context) }
    val requested = remember { mutableIntSetOf() }

    LaunchedEffect(pagerState.currentPage) {
        val prefetchCount = 5
        val startIndex = pagerState.currentPage + 1
        val endIndex = (startIndex + prefetchCount).coerceAtMost(pages.size)

        for (i in startIndex until endIndex) {
            if (requested.add(i)) {
                imageLoader.enqueue(
                    ImageRequest.Builder(context)
                        .data(ThumbnailModel(pages[i].thumbnailPath))
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .decoderFactory(BlackholeDecoder.Factory())
                        .build()
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PageCounterPreview() {
    AmaiTheme {
        Box {
            PageCounter(
                currentPage = 5,
                pageCount = 42
            )
        }
    }
}

@Preview
@Composable
private fun ReadContentPreview() {
    AmaiTheme {
        ReadContent(
            initialPage = 2,
            pages = List(10) { Page(0, "", 1f, "", 0f) },
            onClose = {}
        )
    }
}
