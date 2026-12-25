package com.example.v_movie.ui.tv

import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.model.ChannelList
import com.example.v_movie.domain.model.ChannelSource
import com.example.v_movie.domain.model.TvCategory
import com.example.v_movie.domain.model.groupNames
import com.example.v_movie.domain.model.isPersianSpeaking
import com.example.v_movie.domain.repository.TvRepository
import com.example.v_movie.domain.usecase.GetCachedChannelsUseCase
import com.example.v_movie.domain.usecase.GetChannelsUseCase
import com.example.v_movie.domain.usecase.SearchChannelsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LiveTvViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeTvRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = LiveTvViewModel(
        getChannels = GetChannelsUseCase(repository),
        getCachedChannels = GetCachedChannelsUseCase(repository),
        searchChannels = SearchChannelsUseCase(repository),
    )

    private fun TestScope.open(viewModel: LiveTvViewModel, category: TvCategory) {
        viewModel.onCategorySelected(category)
        advanceUntilIdle()
    }

    private fun channel(
        name: String,
        group: String? = null,
        language: String? = null,
        country: String? = null,
        source: ChannelSource = ChannelSource.M3U,
    ) = Channel(
        id = "http://stream/$name",
        name = name,
        streamUrl = "http://stream/$name",
        group = group,
        language = language,
        country = country,
        source = source,
    )

    @Test
    fun `changing the query clears the previous remote results immediately`() = runTest(dispatcher) {
        repository.playlist = listOf(channel("Local"))
        repository.searchHandler = { query ->
            listOf(channel("Remote $query", source = ChannelSource.SEARCH))
        }
        val viewModel = createViewModel()
        open(viewModel, TvCategory.NEWS)

        viewModel.onQueryChange("abc")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.channels.any { it.name == "Remote abc" })

        // Before the debounce of the new query fires, the old remote result must be gone.
        viewModel.onQueryChange("abd")
        assertTrue(viewModel.uiState.value.channels.none { it.source == ChannelSource.SEARCH })

        advanceUntilIdle()
        assertEquals(
            listOf("Remote abd"),
            viewModel.uiState.value.channels.map { it.name },
        )
    }

    @Test
    fun `clearing the query removes remote results`() = runTest(dispatcher) {
        repository.playlist = listOf(channel("Local"))
        repository.searchHandler = { listOf(channel("Remote", source = ChannelSource.SEARCH)) }
        val viewModel = createViewModel()
        open(viewModel, TvCategory.NEWS)

        viewModel.onQueryChange("re")
        advanceUntilIdle()
        viewModel.onQueryChange("")
        advanceUntilIdle()

        assertEquals(listOf("Local"), viewModel.uiState.value.channels.map { it.name })
        assertFalse(viewModel.uiState.value.isRemoteSearching)
    }

    @Test
    fun `persian category keeps only persian speaking search results`() = runTest(dispatcher) {
        // The playlist name matches the query, so it survives the local name filter.
        repository.playlist = listOf(channel("Playlist Search", language = "Persian"))
        repository.searchHandler = {
            listOf(
                channel("Persian Search", language = "Persian;English", source = ChannelSource.SEARCH),
                channel("Iran No Language", country = "IR", source = ChannelSource.SEARCH),
                channel("English Search", language = "English", source = ChannelSource.SEARCH),
            )
        }
        val viewModel = createViewModel()
        open(viewModel, TvCategory.PERSIAN)

        viewModel.onQueryChange("search")
        advanceUntilIdle()

        assertEquals(
            listOf("Persian Search", "Iran No Language", "Playlist Search"),
            viewModel.uiState.value.channels.map { it.name },
        )
    }

    @Test
    fun `persian category keeps untagged persian names and drops tagged foreign ones`() =
        runTest(dispatcher) {
            repository.searchHandler = {
                listOf(
                    channel("شبکه خبر", source = ChannelSource.SEARCH),
                    channel("قناة", language = "Arabic", source = ChannelSource.SEARCH),
                )
            }
            val viewModel = createViewModel()
            open(viewModel, TvCategory.PERSIAN)

            viewModel.onQueryChange("خبر")
            advanceUntilIdle()

            assertEquals(listOf("شبکه خبر"), viewModel.uiState.value.channels.map { it.name })
        }

    @Test
    fun `other categories keep every search result`() = runTest(dispatcher) {
        repository.playlist = listOf(channel("Playlist"))
        repository.searchHandler = {
            listOf(channel("English Search", language = "English", source = ChannelSource.SEARCH))
        }
        val viewModel = createViewModel()
        open(viewModel, TvCategory.NEWS)

        viewModel.onQueryChange("search")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.channels.any { it.name == "English Search" })
    }

    @Test
    fun `combined groups are split into separate chips`() = runTest(dispatcher) {
        repository.playlist = listOf(
            channel("A", group = "News;Sports"),
            channel("B", group = " Music ; News "),
            channel("C", group = null),
            channel("D", group = ";;"),
        )
        val viewModel = createViewModel()
        open(viewModel, TvCategory.NEWS)

        assertEquals(listOf("Music", "News", "Sports"), viewModel.uiState.value.groups)

        viewModel.onGroupSelected("News")
        assertEquals(listOf("A", "B"), viewModel.uiState.value.channels.map { it.name })
        viewModel.onGroupSelected("Sports")
        assertEquals(listOf("A"), viewModel.uiState.value.channels.map { it.name })
    }

    @Test
    fun `group chips are capped`() = runTest(dispatcher) {
        repository.playlist = (1..(LiveTvViewModel.MAX_GROUP_CHIPS + 10)).map { index ->
            channel("Channel $index", group = "Group %03d".format(index))
        }
        val viewModel = createViewModel()
        open(viewModel, TvCategory.NEWS)

        assertEquals(LiveTvViewModel.MAX_GROUP_CHIPS, viewModel.uiState.value.groups.size)
    }

    @Test
    fun `selected group that disappears falls back to all groups`() = runTest(dispatcher) {
        repository.playlist = listOf(
            channel("A", group = "News"),
            channel("B", group = "Sports"),
        )
        val viewModel = createViewModel()
        open(viewModel, TvCategory.NEWS)
        viewModel.onGroupSelected("News")
        assertEquals("News", viewModel.uiState.value.selectedGroup)

        repository.playlist = listOf(channel("B", group = "Sports"))
        viewModel.onRefresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.selectedGroup)
        assertEquals(listOf("Sports"), state.groups)
        assertEquals(listOf("B"), state.channels.map { it.name })
    }

    @Test
    fun `unknown group selection is reset on the next publish`() = runTest(dispatcher) {
        repository.playlist = listOf(channel("A", group = "News"))
        val viewModel = createViewModel()
        open(viewModel, TvCategory.NEWS)

        viewModel.onGroupSelected("Nope")

        assertNull(viewModel.uiState.value.selectedGroup)
        assertEquals(listOf("A"), viewModel.uiState.value.channels.map { it.name })
    }

    @Test
    fun `persian speaking and group name helpers`() {
        assertTrue(channel("a", language = "Persian").isPersianSpeaking())
        assertTrue(channel("a", language = "English;Farsi").isPersianSpeaking())
        assertTrue(channel("a", language = null, country = "IR").isPersianSpeaking())
        // Iran as country is a definitive match on its own.
        assertTrue(channel("a", language = "English", country = "IR").isPersianSpeaking())
        assertTrue(channel("a", language = "fa-IR").isPersianSpeaking())
        assertFalse(channel("a").isPersianSpeaking())
        // Heuristic: only when both language and country are missing.
        assertTrue(channel("شبکه خبر").isPersianSpeaking())
        assertTrue(channel("a", group = "Iran TV").isPersianSpeaking())
        assertTrue(channel("a", group = "Persian").isPersianSpeaking())
        assertFalse(channel("شبکه خبر", language = "Arabic").isPersianSpeaking())
        assertFalse(channel("a", group = "Iran", country = "GB").isPersianSpeaking())
        assertEquals(listOf("A", "B"), channel("a", group = "A; B;A").groupNames())
        assertTrue(channel("a", group = null).groupNames().isEmpty())
    }

    private class FakeTvRepository : TvRepository {
        var playlist: List<Channel> = emptyList()
        var searchHandler: suspend (String) -> List<Channel> = { emptyList() }

        override suspend fun getChannels(
            category: TvCategory,
            forceRefresh: Boolean,
        ): Result<ChannelList> = Result.success(ChannelList(playlist, fromCache = false))

        override suspend fun getCachedChannels(category: TvCategory): List<Channel> = emptyList()

        override suspend fun searchChannels(query: String): Result<List<Channel>> =
            Result.success(searchHandler(query))
    }
}

