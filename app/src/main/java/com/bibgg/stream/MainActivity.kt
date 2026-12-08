package com.bibgg.stream

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF0B0D12)
private val Panel = Color(0xFF151923)
private val PanelSoft = Color(0xFF1D2330)
private val Lime = Color(0xFFC6F36A)
private val Muted = Color(0xFF9AA3B2)
private val White = Color(0xFFF5F7FA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Ink,
                surface = Panel,
                primary = Lime,
                onPrimary = Ink,
                onBackground = White,
                onSurface = White
            )) {
                NovaApp()
            }
        }
    }
}

private data class HomeCategory(val title: String, val symbol: String)

@Composable
private fun NovaApp() {
    var selectedTab by remember { mutableStateOf("Home") }
    var selectedCategory by remember { mutableStateOf("For you") }
    var searchText by remember { mutableStateOf("") }
    var searchSubmitted by remember { mutableStateOf(false) }

    val categories = listOf(
        HomeCategory("For you", "✦"),
        HomeCategory("Trending", "↗"),
        HomeCategory("Music", "♫"),
        HomeCategory("Gaming", "▣"),
        HomeCategory("Podcasts", "◉"),
        HomeCategory("Live", "●")
    )

    Scaffold(
        containerColor = Ink,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar(
                containerColor = Panel,
                contentColor = White,
                windowInsets = WindowInsets.navigationBars
            ) {
                val tabs = listOf(
                    Triple("Home", Icons.Outlined.Home, "Home"),
                    Triple("Explore", Icons.Outlined.Explore, "Explore"),
                    Triple("Downloads", Icons.Outlined.Download, "Downloads"),
                    Triple("Library", Icons.Outlined.LibraryBooks, "Library")
                )
                tabs.forEach { (label, icon, destination) ->
                    NavigationBarItem(
                        selected = selectedTab == destination,
                        onClick = { selectedTab = destination },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp) }
                    )
                }
            }
        }
    ) { padding ->
        if (selectedTab == "Home") {
            HomeScreen(
                modifier = Modifier.padding(padding),
                categories = categories,
                selectedCategory = selectedCategory,
                onCategorySelected = { selectedCategory = it },
                searchText = searchText,
                onSearchTextChanged = {
                    searchText = it
                    searchSubmitted = false
                },
                onSearch = { searchSubmitted = searchText.isNotBlank() }
            )
        } else {
            ComingNextScreen(
                title = selectedTab,
                modifier = Modifier.padding(padding),
                onBackHome = { selectedTab = "Home" }
            )
        }
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier = Modifier,
    categories: List<HomeCategory>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    searchText: String,
    onSearchTextChanged: (String) -> Unit,
    onSearch: () -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("N O V A", color = Lime, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Text("YOUR SPACE. YOUR STREAM.", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                }
                RoundIconButton(icon = { Icon(Icons.Outlined.Cast, contentDescription = "Cast", tint = White) }, onClick = {})
                Spacer(Modifier.width(9.dp))
                RoundIconButton(icon = { Icon(Icons.Outlined.NotificationsNone, contentDescription = "Notifications", tint = White) }, onClick = {})
                Spacer(Modifier.width(9.dp))
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(Lime),
                    contentAlignment = Alignment.Center
                ) {
                    Text("N", color = Ink, fontWeight = FontWeight.Black)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text("Find your next favourite.", color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(PanelSoft).padding(horizontal = 15.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search", tint = Muted)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (searchText.isEmpty()) Text("Search videos, channels or links", color = Muted, fontSize = 14.sp)
                        BasicTextField(
                            value = searchText,
                            onValueChange = onSearchTextChanged,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchText.isNotEmpty()) {
                        Text("GO", color = Lime, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onSearch() })
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                categories.forEach { category ->
                    val active = selectedCategory == category.title
                    Surface(
                        color = if (active) Lime else Panel,
                        shape = RoundedCornerShape(30.dp),
                        modifier = Modifier.clickable { onCategorySelected(category.title) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(category.symbol, color = if (active) Ink else Lime, fontSize = 13.sp)
                            Spacer(Modifier.width(7.dp))
                            Text(category.title, color = if (active) Ink else White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(25.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF263A37), Color(0xFF18212C), Color(0xFF3C3152))))
                    .padding(20.dp)
            ) {
                Box(Modifier.align(Alignment.TopEnd).size(142.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.045f)))
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 42.dp, bottom = 18.dp).size(70.dp).clip(CircleShape).background(Lime.copy(alpha = 0.12f)))
                Column(modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth(0.76f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("THE WORLD, ON PLAY", color = Lime, fontSize = 10.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold)
                    Text("One place for everything you love to watch.", color = White, fontSize = 23.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
                    Text("Discover videos from your favourite platforms.", color = White.copy(alpha = 0.72f), fontSize = 11.sp)
                }
                Icon(Icons.Outlined.SmartDisplay, contentDescription = null, tint = Lime.copy(alpha = 0.85f), modifier = Modifier.align(Alignment.BottomEnd).size(42.dp))
            }
        }

        item {
            SectionHeader(title = "Pick up where you left off", action = "History")
            EmptyContentCard(
                icon = { Icon(Icons.Outlined.SmartDisplay, contentDescription = null, tint = Lime, modifier = Modifier.size(26.dp)) },
                title = "Your watch history starts here",
                subtitle = "Videos you play will show up here, ready to continue."
            )
        }

        item {
            SectionHeader(title = "Explore your vibe", action = "All topics")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MoodTile("Music", "♫", Color(0xFF3A2D4C), Modifier.weight(1f)) { onCategorySelected("Music") }
                MoodTile("Gaming", "▣", Color(0xFF263D3A), Modifier.weight(1f)) { onCategorySelected("Gaming") }
                MoodTile("Podcasts", "◉", Color(0xFF44352B), Modifier.weight(1f)) { onCategorySelected("Podcasts") }
            }
        }

        item {
            SectionHeader(title = "Supported platforms", action = "About")
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PlatformRow("YouTube", "Videos and channels", "YT")
                PlatformRow("SoundCloud", "Music and audio", "SC")
                PlatformRow("PeerTube", "Community video", "PT")
                PlatformRow("Bandcamp", "Independent music", "BC")
            }
        }

        if (searchSubmitted) {
            item {
                Text(
                    "Search interface is ready. Live provider results are the next integration step.",
                    color = Muted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun RoundIconButton(icon: @Composable () -> Unit, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(38.dp).clip(CircleShape).background(Panel).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { icon() }
}

@Composable
private fun SectionHeader(title: String, action: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(action, color = Lime, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(11.dp))
}

@Composable
private fun EmptyContentCard(icon: @Composable () -> Unit, title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(PanelSoft), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.width(13.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun MoodTile(title: String, symbol: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.height(92.dp).clip(RoundedCornerShape(17.dp)).background(color).clickable(onClick = onClick).padding(13.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(symbol, color = Lime, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(title, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PlatformRow(name: String, description: String, monogram: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(PanelSoft), contentAlignment = Alignment.Center) {
            Text(monogram, color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = Muted, fontSize = 11.sp)
        }
        Text("SUPPORTED", color = Lime, fontSize = 8.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ComingNextScreen(title: String, modifier: Modifier = Modifier, onBackHome: () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = Lime, modifier = Modifier.size(42.dp))
        Spacer(Modifier.height(16.dp))
        Text("$title is next", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("This section will be built after the Home screen.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        Button(onClick = onBackHome, colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink)) {
            Text("Back to Home")
        }
    }
}
