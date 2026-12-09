package com.paab.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.paab.app.ui.navigation.Screen
import com.paab.app.ui.theme.PaabTheme

@Preview(
    name = "paab catalog scroll / 360",
    widthDp = 360,
    heightDp = 800,
    showBackground = true
)
@Composable
private fun PaabMobileComponentsPreview() {
    PreviewScaffold {
        MobileComponentCatalog()
    }
}

@Preview(
    name = "home components / 360",
    widthDp = 360,
    heightDp = 800,
    showBackground = true
)
@Composable
private fun HomeComponentsPreview() {
    PreviewScaffold {
        PreviewLabel("PageHeader Mobile")
        PageHeader(
            title = "Now playing",
            showActions = true
        )

        PreviewLabel("Player Mobile")
        PlayerView(modifier = Modifier.fillMaxWidth())

        PreviewLabel("EpisodeRow Mobile")
        EpisodeRow(
            title = "Why store loyalty cards became a UX minefield",
            podcastName = "Decoder Ring",
            duration = "54m",
            isPlaying = true
        )
        EpisodeRow(
            title = "How public transit maps teach invisible habits",
            podcastName = "Decoder Ring",
            duration = "36m",
            date = "31.03.26",
            inPlaylist = true,
            downloaded = true
        )

        PreviewLabel("Bottom Nav")
        PaabBottomNav(
            currentRoute = Screen.Home.route,
            onNavigate = {}
        )

        PreviewLabel("MiniPlayer / Paused")
        MiniPlayer(
            isPlaying = false,
            onPlayToggle = {},
            onSeekBackward = {},
            onSeekForward = {}
        )

        PreviewLabel("MiniPlayer / Playing")
        MiniPlayer(
            isPlaying = true,
            onPlayToggle = {},
            onSeekBackward = {},
            onSeekForward = {}
        )
    }
}

@Preview(
    name = "cards and forms / 360",
    widthDp = 360,
    heightDp = 800,
    showBackground = true
)
@Composable
private fun CardsAndFormsPreview() {
    PreviewScaffold {
        PreviewLabel("PodcastCard Mobile")
        PodcastCard(
            title = "Decoder Ring",
            description = "Culture stories behind everyday design",
            selected = false,
            onUnsubscribe = {}
        )
        PodcastCard(
            title = "Decoder Ring",
            description = "Culture stories behind everyday design",
            selected = true,
            onUnsubscribe = {}
        )

        PreviewLabel("SettingItem")
        SettingItem(
            title = "Export OPML",
            description = "Download the current subscription list as an OPML file."
        )

        PreviewLabel("FileDropzone")
        FileDropzone(
            modifier = Modifier.fillMaxWidth()
        )

        PreviewLabel("AddPodcast Mobile / RSS")
        AddPodcastMobile(
            mode = AddPodcastMode.RssFeedUrl,
            onModeChange = {},
            url = "",
            onUrlChange = {}
        )
    }
}

@Composable
private fun PreviewScaffold(
    content: @Composable ColumnScope.() -> Unit
) {
    PaabTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
private fun MobileComponentCatalog() {
    PreviewLabel("PageHeader Mobile")
    PageHeader(
        title = "Now playing",
        showActions = true
    )

    PreviewLabel("Player Mobile")
    PlayerView(modifier = Modifier.fillMaxWidth())

    PreviewLabel("EpisodeRow Mobile")
    EpisodeRow(
        title = "Why store loyalty cards became a UX minefield",
        duration = "54m",
        isPlaying = true,
        compactPlaybackMenu = true,
        downloaded = false
    )
    EpisodeRow(
        title = "Why store loyalty cards became a UX minefield",
        duration = "54m",
        isPlaying = false,
        compactPlaybackMenu = true,
        downloaded = true
    )
    EpisodeRow(
        title = "How public transit maps teach invisible habits",
        duration = "36m",
        date = "31.03.26",
        inPlaylist = true,
        downloaded = true
    )

    PreviewLabel("PodcastCard Mobile")
    PodcastCard(
        title = "Decoder Ring",
        description = "Culture stories behind everyday design",
        selected = false,
        onUnsubscribe = {}
    )
    PodcastCard(
        title = "Decoder Ring",
        description = "Culture stories behind everyday design",
        selected = true,
        onUnsubscribe = {}
    )

    PreviewLabel("SettingItem")
    SettingItem(
        title = "Export OPML",
        description = "Download the current subscription list as an OPML file."
    )

    PreviewLabel("FileDropzone")
    FileDropzone(
        modifier = Modifier.fillMaxWidth()
    )

    PreviewLabel("AddPodcast Mobile / RSS")
    AddPodcastMobile(
        mode = AddPodcastMode.RssFeedUrl,
        onModeChange = {},
        url = "",
        onUrlChange = {}
    )

    PreviewLabel("AddPodcast Mobile / OPML")
    AddPodcastMobile(
        mode = AddPodcastMode.ImportOpmlFile,
        onModeChange = {},
        url = "",
        onUrlChange = {}
    )

    PreviewLabel("Show Notes Mobile")
    ShowNotesMobile()

    PreviewLabel("Bottom Nav")
    PaabBottomNav(
        currentRoute = Screen.Home.route,
        onNavigate = {}
    )
}

@Preview(
    name = "Modal screen mobile / 360",
    widthDp = 360,
    heightDp = 800,
    showBackground = true
)
@Composable
private fun ModalScreenMobilePreview() {
    PaabTheme {
        ModalScreenMobile()
    }
}

@Preview(
    name = "audiobook components / 360",
    widthDp = 360,
    heightDp = 800,
    showBackground = true
)
@Composable
private fun AudiobookComponentsPreview() {
    PreviewScaffold {
        PreviewLabel("FilemanagerItem / Directory")
        FilemanagerItem(
            title = "Folder with abooks",
            type = FilemanagerItemType.Directory,
            onClick = {}
        )

        PreviewLabel("FilemanagerItem / AudiobookDirectory")
        FilemanagerItem(
            title = "Folder with audiobook chapters",
            type = FilemanagerItemType.AudiobookDirectory,
            durationText = "43h 12m",
            actionIconRes = com.paab.app.R.drawable.ic_huge_playlist_add,
            actionContentDescription = "Add to playlist",
            onActionClick = {},
            onClick = {}
        )

        PreviewLabel("FilemanagerItem / AudioFile")
        FilemanagerItem(
            title = "A story.mp3",
            type = FilemanagerItemType.AudioFile,
            durationText = "1h 24m",
            actionIconRes = com.paab.app.R.drawable.ic_huge_playlist_remove,
            actionContentDescription = "Remove from playlist",
            onActionClick = {},
            onClick = {}
        )

        PreviewLabel("PlayerView / Audiobook")
        PlayerView(
            title = "The Fellowship of the Ring",
            podcastTitle = "J.R.R. Tolkien",
            isAudiobook = true,
            hasChapters = true,
            speedLabel = "1.0",
            onShowChaptersClick = {},
            modifier = Modifier.fillMaxWidth()
        )

        PreviewLabel("PlayerView / Audiobook (Single file)")
        PlayerView(
            title = "Ananasnaya voda",
            podcastTitle = "Author",
            isAudiobook = true,
            hasChapters = false,
            speedLabel = "1.0",
            modifier = Modifier.fillMaxWidth()
        )

        PreviewLabel("PlayerPlaylistItem / Audiobook (Multi-chapter)")
        PlayerPlaylistItem(
            title = "Tonino Benakvista - Malavita",
            chapterInfo = "Chapter 14 / 66",
            duration = "05:11 / 1:28:05",
            isCurrent = true,
            isPlaying = false,
            downloaded = true,
            actionsEnabled = true
        )

        PreviewLabel("PlayerPlaylistItem / Audiobook (Single file)")
        PlayerPlaylistItem(
            title = "Э. М. Ремарк (2006) - На западном фронте без перемен",
            chapterInfo = null,
            duration = "00:08 / 1:42:45",
            isCurrent = false,
            isPlaying = false,
            downloaded = true,
            actionsEnabled = true
        )
    }
}

@Composable
private fun PreviewLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
