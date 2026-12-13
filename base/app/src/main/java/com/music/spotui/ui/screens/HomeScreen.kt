package com.music.spotui.ui.screens

import com.music.spotui.ui.theme.tone
import com.music.spotui.ui.theme.AppText
import com.music.spotui.ui.theme.AppMuted
import com.music.spotui.ui.theme.AppAccent

import com.music.spotui.ui.components.SkeletonKind
import com.music.spotui.ui.components.pressable

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.LocalContext
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import app.myspoti.engine.R
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.HomeFeedModel
import com.music.spotui.data.entity.HomeItem
import com.music.spotui.data.entity.homeShortcuts
import com.music.spotui.data.entity.withoutDj
import com.music.spotui.data.entity.withoutPodcastShows
import com.music.spotui.data.entity.HomeSection
import com.music.spotui.data.entity.preparedForHome
import com.music.spotui.ui.components.Loader
import com.music.spotui.ui.components.homeItemSharedKey
import com.music.spotui.ui.components.onHomeItemClick
import com.music.spotui.ui.components.prefetchHomeItem
import com.music.spotui.ui.components.prefetchHomeShortcuts
import com.music.spotui.ui.components.sharedCardBounds
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.theme.AppBackground
import com.music.spotui.ui.theme.GridBackground
import com.music.spotui.ui.viewmodel.HomeViewModel
import com.music.spotui.data.entity.providerUri


@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HomeScreen(navController: NavController){

    val homeViewModel : HomeViewModel = viewModel()
    // An old feed is read again when Home shows again (see HomeViewModel.refreshIfStale).
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { homeViewModel.refreshIfStale() }
    val home by homeViewModel.home.collectAsState()
    val refreshing by homeViewModel.refreshing.collectAsState()
    val engineReady by app.myspoti.host.android.MyspotiRuntime.api.ready.collectAsState()
    val launchOrRefreshing = refreshing || home is Response.Loading || (!com.music.spotui.di.YtmRuntime.chosen && !engineReady)

    Surface(
        color = com.music.spotui.ui.theme.PageFill,
        modifier = Modifier
            .fillMaxSize()
            .background(com.music.spotui.ui.theme.PageFill)
    ) {
        val feed = (home as? Response.Success)?.data
        val hasFeed = feed != null && feed.sections.isNotEmpty()
        // The feed fades in over the placeholder instead of replacing it in one frame.
        com.music.spotui.ui.components.LoadedFade(!hasFeed) { waiting ->
        when {
            // Preferred: the real personalized Spotify home feed.
            !waiting && feed != null -> {
                HomeFeedContent(
                    navController = navController,
                    feed = feed,
                    facet = homeViewModel.facet.value,
                    refreshing = launchOrRefreshing,
                    layoutSeed = homeViewModel.layoutSeed.longValue,
                    onRefresh = homeViewModel::refresh,
                    onFacet = { homeViewModel.selectFacet(it) },
                )
            }

            // No feed to show (loading, empty chip, error): keep the chips on screen
            // so the user can always switch back to "Tout".
            else -> androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                isRefreshing = launchOrRefreshing,
                onRefresh = homeViewModel::refresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    HomeHeaderRow(navController, homeViewModel.facet.value) { homeViewModel.selectFacet(it) }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        when {
                            // Fading out as the feed fades in: still the placeholder.
                            home is Response.Loading || hasFeed -> Loader(SkeletonKind.Home)
                            else -> androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (home is Response.Error) stringResource(R.string.home_error) else stringResource(R.string.home_empty),
                                    color = AppText,
                                    textAlign = TextAlign.Center,
                                )
                                if (home is Response.Error) androidx.compose.material3.TextButton(onClick = { homeViewModel.retry() }) {
                                    Text(stringResource(R.string.home_retry), color = AppAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
fun HomeFeedContent(
    navController: NavController,
    feed: HomeFeedModel,
    facet: String = "",
    refreshing: Boolean = false,
    layoutSeed: Long = 0L,
    onRefresh: () -> Unit = {},
    onFacet: (String) -> Unit = {},
) {
    // Mirror open.spotify.com exactly: sections render in the order the feed
    // returns them. The 2-column "shortcuts" grid is only used for the UNTITLED
    // section the web home starts with — if the feed leads with a titled section
    // ("Jump back in", "Made For …"), it renders as a titled carousel first,
    // not force-squeezed into the grid.
    // With podcasts off, their shows and episodes leave the feed (and a section left empty goes).
    // Kept between recompositions: a new list for every one of them would restart the rows below.
    val hideDj = com.music.spotui.data.preferences.HideDjPref.hidden
    val audiobooksShown = !com.music.spotui.data.preferences.HideAudiobooksPref.on
    val podcastsShown = com.music.spotui.data.api.Features.PODCASTS
    val hideUpcoming = com.music.spotui.data.preferences.HideUpcomingReleasesPref.on
    val autoArrange = com.music.spotui.data.preferences.AutoArrangeHomePref.on
    val showShortcuts = com.music.spotui.data.preferences.ShowHomeShortcutsPref.on
    val pinLiked = com.music.spotui.data.preferences.PinLikedShortcutPref.on
    val showGreeting = com.music.spotui.data.preferences.HomeGreetingPref.on
    androidx.compose.runtime.LaunchedEffect(podcastsShown, audiobooksShown, facet) {
        val parent = com.music.spotui.data.entity.HomeSubChips.parentOf(facet) ?: facet
        if ((!podcastsShown && parent == "podcasts-chip") || (!audiobooksShown && parent == "audiobooks-chip")) {
            onFacet("")
        }
    }
    val sections = remember(feed, hideDj, podcastsShown, audiobooksShown, hideUpcoming, autoArrange, layoutSeed) {
        feed.sections.preparedForHome(
            hideDj = hideDj,
            hidePodcasts = !podcastsShown,
            hideAudiobooks = !audiobooksShown,
            hideUpcoming = hideUpcoming,
            autoArrange = autoArrange,
            seed = layoutSeed,
            isSpotify = feed.provider == "spotify",
        )
    }
    val gridSection = remember(sections) { sections.firstOrNull()?.takeIf { it.title.isBlank() && !it.speedDial } }
    val carousels = remember(sections, gridSection) { if (gridSection != null) sections.drop(1) else sections }
    val carouselKeys = remember(carousels) { uniqueKeys(carousels.map { it.title }) }
    // Liked Songs leads the shortcuts when Spotify's grid does not carry it.
    val likedName = stringResource(R.string.collection_liked_songs_title)
    val shortcuts = remember(gridSection, sections, facet, likedName, feed.provider, showShortcuts, pinLiked) {
        homeShortcuts(
            grid = gridSection?.items,
            feedEmpty = sections.isEmpty(),
            facet = facet,
            likedName = likedName,
            includeLiked = feed.provider == "spotify" && pinLiked,
            showShortcuts = showShortcuts,
        )
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    var menu by remember { androidx.compose.runtime.mutableStateOf<HomeItem?>(null) }
    val onMenu = remember { { item: HomeItem -> menu = item } }
    menu?.let { item ->
        com.music.spotui.ui.components.HomeItemMenu(
            item = item,
            navController = navController,
            onDismiss = { menu = null },
            onOpen = { onHomeItemClick(navController, item) },
        )
    }
    val playingContext = remember {
        androidx.compose.runtime.derivedStateOf {
            if (com.music.spotui.di.Graph.currentSongState.playingState.value) {
                com.music.spotui.di.SongPlayer.nowPlaying.value.contextUri
            } else ""
        }
    }
    // The shortcuts at the top load in the background, ready before a tap.
    androidx.compose.runtime.LaunchedEffect(shortcuts) { prefetchHomeShortcuts(shortcuts) }
    androidx.compose.runtime.LaunchedEffect(carousels) {
        val urls = carousels.asSequence().flatMap { it.items.asSequence() }.map { it.imageUrl }.toList()
        com.music.spotui.data.api.SessionScreenCache.preloadImages(context, urls, maxCount = 10)
    }

    // Re-tapping the Home tab while on Home scrolls this list back to its top (official
    // behaviour): an animation over the existing items, so nothing is fetched again.
    val initialScroll = remember { com.music.spotui.data.api.SessionScreenCache.homeScrollPosition }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(
        initialFirstVisibleItemIndex = initialScroll.first,
        initialFirstVisibleItemScrollOffset = initialScroll.second,
    )
    androidx.compose.runtime.DisposableEffect(listState) {
        onDispose {
            com.music.spotui.data.api.SessionScreenCache.homeScrollPosition =
                listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.music.spotui.ui.navigation.TabReselect.home.collect {
            if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
                listState.animateScrollToItem(0)
            }
        }
    }

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .background(com.music.spotui.ui.theme.PageFill),
    ) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = com.music.spotui.ui.components.bottomBarsSpace()),
        modifier = Modifier
            .fillMaxSize()
            .background(com.music.spotui.ui.theme.PageFill)
    ) {
        // Sticky filter row: content scrolls underneath it, like the official app.
        stickyHeader {
            // Fade (not a solid band): opaque under the status bar, transparent at the bottom.
            val solidTopBar = com.music.spotui.data.preferences.SolidTopBarPref.on
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (solidTopBar) Modifier.background(AppBackground)
                        else Modifier.background(
                            Brush.verticalGradient(
                                0f to Color(AppBackground.toArgb()),
                                0.55f to Color(AppBackground.toArgb()).copy(alpha = 0.85f),
                                1f to Color.Transparent,
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(bottom = if (solidTopBar) 2.dp else 10.dp)
            ) {
                HomeHeaderRow(navController, facet, feed.facets, onFacet)
            }
        }
        if (showGreeting && feed.greeting.isNotBlank()) {
            item(key = "home:greeting") {
                Text(
                    text = feed.greeting,
                    color = AppText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
                )
            }
        }
        shortcuts?.let { tiles ->
            item {
                HomeShortcutGrid(navController, tiles, playingContext, onMenu)
            }
        }
        items(carousels.size, key = { carouselKeys[it] }) { i ->
            val section = carousels[i]
            if (section.speedDial) com.music.spotui.ui.components.HomeSpeedDial(section, AppText) { onHomeItemClick(navController, it) }
            else HomeFeedSection(navController, section, playingContext, onMenu)
        }
        // Sections from extensions (home.sections), after Spotify's own, each under its extension's name.
        item { com.music.spotui.extensions.ExtensionBlocks(app.myspoti.extensions.Hook.HOME, app.myspoti.extensions.Surface.HOME, "{}") }
    }
    }
}

/** Spotify-style top row: profile avatar on the left (opens Settings, like the
 *  official app's profile drawer), then the filter pills — one single row. */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun HomeHeaderRow(navController: NavController, facet: String, facets: List<com.music.spotui.data.entity.HomeFacet> = emptyList(), onFacet: (String) -> Unit) {
    var showProfile by remember { androidx.compose.runtime.mutableStateOf(false) }
    if (showProfile) ProfileSheet(onOpen = { route -> showProfile = false; navController.navigate(route) }) { showProfile = false }
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.music.spotui.data.api.ProfileCache.ensure(context)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // The row's 10 dp above and below sit in each child instead, so the avatar's tap area
        // takes them in (and the margin up to the separator) without moving anything.
        modifier = Modifier.fillMaxWidth(),
    ) {
        val avatarUrl = com.music.spotui.data.api.ProfileCache.imageUrl
        val initial = com.music.spotui.data.api.ProfileCache.name
            ?.trim()?.firstOrNull()?.uppercase() ?: "•"
        val barVert = if (com.music.spotui.data.preferences.SolidTopBarPref.on) 4.dp else 10.dp
        Box(
            modifier = Modifier
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showProfile = true }
                .padding(start = 16.dp, end = 10.dp, top = barVert, bottom = barVert),
        ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(0xFFE8622C)),
        ) {
            if (avatarUrl != null) {
                GlideImage(
                    model = avatarUrl,
                    contentScale = ContentScale.Crop,
                    contentDescription = stringResource(R.string.recently_played_user_profile),
                    modifier = Modifier.size(34.dp),
                )
            } else {
                Text(
                    text = initial,
                    color = Color.Black,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        }
        if (com.music.spotui.data.preferences.ShowWhatsNewPref.on) {
            WhatsNewBell { navController.navigate(com.music.spotui.ui.navigation.Routes.WhatsNew.route) }
        }
        // B31: a separator between the profile and the options, reported missing from this
        // header (the sheets already carry one).
        Box(
            modifier = Modifier
                .padding(vertical = barVert)
                .size(width = 1.dp, height = 22.dp)
                .background(tone(0xFF3E3E3E)),
        )
        // Scrolls sideways if the pills don't fit, like Spotify's.
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(start = 12.dp, end = 8.dp, top = barVert, bottom = barVert),
        ) {
            // Spotify's home chips. Once one is picked, as in Spotify: a close chip, the picked one,
            // and joined to it the chips it opens (Following: only what the user follows).
            val labels = mapOf(
                "music-chip" to stringResource(R.string.recents_content_filter_music),
                "podcasts-chip" to stringResource(R.string.ad_category_title_podcasts),
                "audiobooks-chip" to stringResource(R.string.audiobooks_title),
            )
            if (com.music.spotui.di.YtmRuntime.chosen) {
                HomePill(stringResource(R.string.filter_chip_all_label), selected = facet.isEmpty()) { onFacet("") }
                facets.forEach { chip -> HomePill(chip.label, selected = chip.id == facet) { onFacet(chip.id) } }
            } else if (facet.isEmpty()) {
                HomePill(stringResource(R.string.filter_chip_all_label), selected = true) {}
                HomePill(labels.getValue("music-chip")) { onFacet("music-chip") }
                if (com.music.spotui.data.api.Features.PODCASTS && !com.music.spotui.di.YtmRuntime.chosen) {
                    HomePill(labels.getValue("podcasts-chip")) { onFacet("podcasts-chip") }
                }
                if (!com.music.spotui.data.preferences.HideAudiobooksPref.on) {
                    HomePill(labels.getValue("audiobooks-chip")) { onFacet("audiobooks-chip") }
                }
            } else {
                val parent = com.music.spotui.data.entity.HomeSubChips.parentOf(facet) ?: facet
                val subs = com.music.spotui.data.entity.HomeSubChips.byParent[parent].orEmpty()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.clip(CircleShape).background(tone(0xFF2A2A2A)).clickable { onFacet("") }.padding(8.dp),
                ) {
                    Icon(androidx.compose.material.icons.Icons.Filled.Close, contentDescription = stringResource(R.string.filter_chip_all_label),
                        tint = AppText, modifier = Modifier.size(18.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    HomePill(labels[parent].orEmpty(), selected = true, shape = if (subs.isEmpty()) RoundedCornerShape(50) else JoinedStart) { onFacet(parent) }
                    subs.forEachIndexed { i, (id, label) ->
                        val shown = remember(id) { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }
                        androidx.compose.animation.AnimatedVisibility(
                            visibleState = shown,
                            enter = androidx.compose.animation.expandHorizontally(expandFrom = Alignment.Start) + androidx.compose.animation.fadeIn(),
                        ) {
                            HomePill(label, selected = facet == id, shape = if (i == subs.lastIndex) JoinedEnd else RoundedCornerShape(4.dp)) { onFacet(id) }
                        }
                    }
                }
            }
        }
        // Friend activity, out of the tab bar: at the end of the header, as Spotify has it.
        if (com.music.spotui.data.preferences.ShowFriendsPref.on) {
            IconButton(onClick = { navController.navigate(com.music.spotui.ui.navigation.Routes.Friends.route) }) {
                Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_friends_big), contentDescription = stringResource(R.string.friends_title),
                    tint = AppText, modifier = Modifier.size(24.dp))
            }
        }
    }
}

/** The left half of two pills joined (a picked chip and the one it opened), and the right one. */
private val JoinedStart = RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50, topEndPercent = 15, bottomEndPercent = 15)
private val JoinedEnd = RoundedCornerShape(topStartPercent = 15, bottomStartPercent = 15, topEndPercent = 50, bottomEndPercent = 50)

@Composable
private fun HomePill(label: String, selected: Boolean = false, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(50), onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) com.music.spotui.ui.theme.AppAccent else tone(0xFF2A2A2A))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text = label, color = if (selected) Color.Black else AppText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun HomeShortcutGrid(
    navController: NavController,
    items: List<HomeItem>,
    playingContext: androidx.compose.runtime.State<String>,
    onMenu: (HomeItem) -> Unit,
) {
    // Large windows: more tiles per row (two on phones).
    val cols = com.music.spotui.ui.components.windowSize().columns(2, 280.dp)
    Column(modifier = Modifier.padding(8.dp, 4.dp)) {
        items.chunked(cols).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp, 4.dp),
            ) {
                rowItems.forEach { item ->
                    val uri = item.providerUri()
                    val isPlaying = playingContext.value.isNotBlank() && playingContext.value == uri
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(GridBackground.toArgb()))
                            .pressable(0.98f, onPressHint = { prefetchHomeItem(item) }, onLongClick = { onMenu(item) }) { onHomeItemClick(navController, item) }
                            ,
                    ) {
                        val sharedKey = homeItemSharedKey(item)
                        GlideImage(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .sharedCardBounds(sharedKey, cornerRadius = 4.dp),
                            contentScale = ContentScale.Crop,
                            model = item.imageUrl,
                            loading = placeholder(R.drawable.placeholder),
                            failure = placeholder(R.drawable.placeholder),
                            contentDescription = "",
                        )
                        Text(
                            text = item.name,
                            color = if (isPlaying) AppAccent else AppText,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            // Two balanced lines ("Daily / Mix 2") rather than a lone "2" under the rest.
                            style = androidx.compose.ui.text.TextStyle(lineBreak = androidx.compose.ui.text.style.LineBreak.Heading),
                            modifier = Modifier.padding(8.dp, 4.dp),
                        )
                    }
                }
                repeat(cols - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/** A key per entry that stays with it while the others around it change: [raw], with a counter on repeats. */
private fun uniqueKeys(raw: List<String>): List<String> {
    val seen = HashMap<String, Int>()
    return raw.map { k ->
        val n = (seen[k] ?: 0) + 1
        seen[k] = n
        if (n == 1) k else "$k#$n"
    }
}

@Composable
private fun HomeFeedSection(
    navController: NavController,
    section: HomeSection,
    playingContext: androidx.compose.runtime.State<String>,
    onMenu: (HomeItem) -> Unit,
) {
    Text(
        text = section.title,
        color = AppText,
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier = Modifier.padding(16.dp, 20.dp, 16.dp, 4.dp),
    )
    val keys = remember(section) { uniqueKeys(section.items.map { it.name + "|" + it.imageUrl }) }
    LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp, 0.dp)) {
        items(section.items.size, key = { keys[it] }) { i ->
            val item = section.items[i]
            val uri = item.providerUri()
            val isPlaying = playingContext.value.isNotBlank() && playingContext.value == uri
            HomeFeedCard(
                item = item,
                isPlaying = isPlaying,
                onLongClick = { onMenu(item) },
            ) { onHomeItemClick(navController, item) }
        }
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun HomeFeedCard(
    item: HomeItem,
    isPlaying: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val isArtist = item is HomeItem.Artist
    val subtitle = when (item) {
        is HomeItem.Song -> item.song.singer
        is HomeItem.Album -> item.subtitle
        is HomeItem.Playlist -> item.subtitle
        is HomeItem.Artist -> stringResource(R.string.artist_subtitle)
        is HomeItem.Show -> item.subtitle
    }
    Column(
        horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start,
        modifier = Modifier
            .width(150.dp)
            .padding(6.dp)
            .sharedCardBounds(homeItemSharedKey(item), cornerRadius = 8.dp)
            .pressable(0.98f, onPressHint = { prefetchHomeItem(item) }, onLongClick = onLongClick) { onClick() }
            ,
    ) {
        Box {
            GlideImage(
                modifier = Modifier
                    .size(138.dp)
                    .clip(if (isArtist) CircleShape else RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop,
                model = item.imageUrl,
                loading = placeholder(R.drawable.placeholder),
                failure = placeholder(R.drawable.placeholder),
                contentDescription = "",
            )
            if (item is HomeItem.Show && !item.isEpisode) {
                com.music.spotui.ui.components.NewEpisodeDot(item.id, AppAccent, Modifier.align(Alignment.TopEnd).padding(8.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.name,
            color = if (isPlaying) AppAccent else AppText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
        )
        // Always two lines tall: a long artist mix no longer makes one card taller than its row.
        Text(
            text = subtitle,
            color = AppMuted,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            minLines = 2,
            maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
        )
    }
}

/** The bell beside the avatar: opens "What's New". */
@Composable
private fun WhatsNewBell(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(end = 10.dp, top = 10.dp, bottom = 10.dp)
            .size(34.dp),
    ) {
        androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.Outlined.Notifications,
            contentDescription = stringResource(R.string.whats_new_title),
            tint = AppText,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** Profile sheet behind the avatar: account name and sign-out (in the Web Player). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalGlideComposeApi::class)
@Composable
private fun ProfileSheet(onOpen: (route: String) -> Unit = {}, onDismiss: () -> Unit) {
    val name = com.music.spotui.data.api.ProfileCache.name.orEmpty()
    val avatar = com.music.spotui.data.api.ProfileCache.imageUrl
    // Opened in full: half-open, the sheet and its list both moved under the finger.
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = tone(0xFF282828),
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.fillMaxWidth().then(Modifier.windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars))
                .verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(bottom = 16.dp),
        ) {
            // Name and picture open your public profile, as in Spotify.
            val myId = com.music.spotui.data.api.ProfileCache.id
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()
                .clickable(enabled = myId != null) { myId?.let { onOpen(com.music.spotui.ui.navigation.profileRoute(it, name)) } }
                .padding(horizontal = 20.dp, vertical = 8.dp)) {
                com.music.spotui.ui.components.ProfileAvatar(url = avatar, name = name, size = 48.dp)
                Text(name.ifBlank { stringResource(R.string.spotify_account) }, color = AppText, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 14.dp).weight(1f, fill = false))
                com.music.spotui.ui.components.UserBadgesRow(com.music.spotui.data.api.BadgeClient.myState, Modifier.padding(start = 10.dp))
            }
            if (myId != null) Text(stringResource(R.string.view_profile), color = AppMuted, fontSize = 13.sp,
                modifier = Modifier.padding(start = 82.dp, bottom = 4.dp))
            androidx.compose.material3.HorizontalDivider(color = tone(0xFF3E3E3E), modifier = Modifier.padding(vertical = 8.dp))
            // Sound quality, downloads, data, battery, display: one page.
            val sheetCtx = androidx.compose.ui.platform.LocalContext.current
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                com.music.spotui.ui.components.BrikSettingsItem(
                    title = stringResource(R.string.settings_title),
                    subtitle = stringResource(R.string.settings_detail),
                    shape = com.music.spotui.ui.components.brikSegmentedShape(0, 4),
                    onClick = { onOpen(com.music.spotui.ui.navigation.Routes.Settings.route) },
                )
                com.music.spotui.ui.components.BrikSettingsItem(
                    title = stringResource(R.string.recap_title),
                    subtitle = stringResource(R.string.recap_detail),
                    shape = com.music.spotui.ui.components.brikSegmentedShape(1, 4),
                    onClick = { onOpen(com.music.spotui.ui.navigation.Routes.Recap.route) },
                )
                com.music.spotui.ui.components.BrikSettingsItem(
                    title = stringResource(R.string.recents_title),
                    subtitle = stringResource(R.string.recents_detail),
                    shape = com.music.spotui.ui.components.brikSegmentedShape(2, 4),
                    onClick = { onOpen(com.music.spotui.ui.navigation.Routes.Recent.route) },
                )
                com.music.spotui.ui.components.BrikSettingsItem(
                    title = stringResource(R.string.account_page_title),
                    subtitle = stringResource(R.string.account_page_detail),
                    shape = com.music.spotui.ui.components.brikSegmentedShape(3, 4),
                    onClick = {
                        onDismiss()
                        com.music.spotui.ui.screens.AccountBrowser.open(com.music.spotui.di.Graph.app, com.music.spotui.ui.screens.AccountBrowser.ACCOUNT_URL)
                    },
                )
            }
            com.music.spotui.ui.components.BrikDeveloperCard(
                context = sheetCtx,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
            )
        }
    }
}


