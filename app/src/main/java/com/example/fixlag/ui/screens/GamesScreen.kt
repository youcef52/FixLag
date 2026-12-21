package com.example.fixlag.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fixlag.data.GameCategory
import com.example.fixlag.data.GameEntry
import com.example.fixlag.ui.FixLagUiState
import com.example.fixlag.ui.LocalizedStrings
import com.example.fixlag.ui.components.GameCoverArt
import com.example.fixlag.ui.theme.NeonBlue
import com.example.fixlag.ui.theme.NeonCyan
import com.example.fixlag.ui.theme.PingGreen

/** Screen 4: Games Library with 3-column gallery & Universal Installed-Game Discovery. */
@Composable
fun GamesScreen(
    uiState: FixLagUiState,
    strings: LocalizedStrings,
    getAppIcon: (String) -> Drawable?,
    onSelectCategory: (GameCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectGame: (GameEntry) -> Unit,
    onToggleMyGame: (GameEntry) -> Unit,
    onRefreshInstalled: () -> Unit
) {
    var showSearch by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val filteredGames = remember(uiState.games, uiState.selectedCategory, uiState.gameSearchQuery) {
        uiState.games.filter { game ->
            val matchesCat = when (uiState.selectedCategory) {
                GameCategory.ALL -> true
                GameCategory.MY_GAMES -> game.isMyGame
                GameCategory.INSTALLED -> game.isInstalled
                GameCategory.POPULAR -> game.isPopular
                else -> game.category == uiState.selectedCategory
            }
            val q = uiState.gameSearchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                game.title.contains(q, ignoreCase = true) ||
                game.packageName.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    val themeColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    Box(modifier = Modifier.fillMaxSize()) {
        com.example.fixlag.ui.components.FixLagNeonBackdrop(
            modifier = Modifier.fillMaxSize(),
            isDark = themeColors.isDark,
            mapAlpha = 0.25f
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .testTag("games_screen")
        ) {
        // Header row: Games title + Refresh + Search icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.gamesTitle,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onRefreshInstalled,
                modifier = Modifier.testTag("games_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh installed games",
                    tint = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary
                )
            }
            IconButton(
                onClick = {
                    showSearch = !showSearch
                    if (!showSearch) onSearchChange("")
                },
                modifier = Modifier.testTag("games_search_toggle")
            ) {
                Icon(
                    imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary
                )
            }
        }

        if (showSearch) {
            OutlinedTextField(
                value = uiState.gameSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchGamesHint, color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.border,
                    focusedTextColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                    unfocusedTextColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                    focusedContainerColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.card,
                    unfocusedContainerColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.card
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
                    .testTag("games_search_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Category chip strip matching reference + My Games / Installed universal discovery
        val chips = listOf(
            GameCategory.ALL to strings.catAll,
            GameCategory.POPULAR to strings.catPopular,
            GameCategory.FPS to strings.catFps,
            GameCategory.MOBA to strings.catMoba,
            GameCategory.RPG to strings.catRpg,
            GameCategory.MY_GAMES to strings.catMyGames,
            GameCategory.INSTALLED to strings.catInstalled
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            chips.forEach { (cat, label) ->
                val selected = uiState.selectedCategory == cat
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) NeonBlue else com.example.fixlag.ui.theme.LocalFixLagColors.current.card)
                        .border(
                            width = 1.dp,
                            color = if (selected) NeonCyan else com.example.fixlag.ui.theme.LocalFixLagColors.current.border,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { onSelectCategory(cat) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("games_chip_${cat.id}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (selected) Color.White else com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredGames.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when (uiState.selectedCategory) {
                            GameCategory.MY_GAMES -> strings.noMyGamesMsg
                            GameCategory.INSTALLED -> strings.noInstalledGamesMsg
                            else -> strings.noMatchingGamesMsg
                        },
                        style = MaterialTheme.typography.titleMedium.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.addGameHint,
                        style = MaterialTheme.typography.bodyMedium.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textMuted)
                    )
                }
            }
        } else {
            // Three-column gaming gallery with Play Store Download button under each game
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredGames, key = { it.packageName }) { game ->
                    val isSelected = uiState.selectedGame.packageName == game.packageName
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.76f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) NeonCyan else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectGame(game) }
                                .testTag("game_card_${game.packageName}")
                        ) {
                            GameCoverArt(
                                game = game,
                                appIcon = if (game.isInstalled) getAppIcon(game.packageName) else null,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Top-right Add/Remove My Game toggle badge
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .clickable { onToggleMyGame(game) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (game.isMyGame) Icons.Filled.CheckCircle else Icons.Filled.Add,
                                    contentDescription = if (game.isMyGame) "Remove from My Games" else "Add to My Games",
                                    tint = if (game.isMyGame) PingGreen else themeColors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Installed indicator badge
                            if (game.isInstalled) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(top = 26.dp, start = 6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(PingGreen.copy(alpha = 0.85f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = strings.installedBadge,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.bg
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(5.dp))
                        if (!game.isInstalled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(themeColors.accent.copy(alpha = if (themeColors.isDark) 0.22f else 0.14f))
                                    .border(
                                        width = 1.dp,
                                        color = themeColors.accent.copy(alpha = 0.70f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { openPlayStore(context, game.packageName) }
                                    .padding(horizontal = 6.dp)
                                    .testTag("game_download_${game.packageName}"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = strings.downloadLabel,
                                    tint = if (themeColors.isDark) NeonCyan else themeColors.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = strings.downloadLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (themeColors.isDark) Color.White else themeColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PingGreen.copy(alpha = 0.14f))
                                    .border(
                                        width = 1.dp,
                                        color = PingGreen.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = strings.installedBadge,
                                    tint = PingGreen,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = strings.installedBadge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PingGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

private fun openPlayStore(context: Context, packageName: String) {
    val marketIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=$packageName")
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching { context.startActivity(marketIntent) }.isSuccess
    if (!opened) {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(webIntent) }
    }
}
