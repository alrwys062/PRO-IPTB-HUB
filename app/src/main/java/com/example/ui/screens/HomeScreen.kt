package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IptvToolSpec
import com.example.model.ToolCatalog
import com.example.model.ToolId
import com.example.ui.components.NeonBackdrop
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TelegramBlueDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.YouTubeRed
import com.example.ui.theme.YouTubeRedDark
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    searchQuery: String,
    simulationMode: Boolean,
    historyCount: Int,
    onSearchChange: (String) -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onOpenTool: (ToolId) -> Unit,
    onOpenHistory: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val filteredTools = ToolCatalog.allTools.filter { spec ->
        searchQuery.isBlank() ||
            spec.englishTitle.contains(searchQuery, ignoreCase = true) ||
            spec.arabicDescription.contains(searchQuery, ignoreCase = true)
    }

    fun openExternalLink(url: String, label: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            onShowMessage("لا يوجد تطبيق متاح لفتح رابط $label")
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MidnightSurface,
                drawerContentColor = TextPrimary,
                windowInsets = WindowInsets(0, 0, 0, 0),
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_index_iptv_logo),
                            contentDescription = stringResource(R.string.logo_description),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, NeonCyan.copy(alpha = 0.6f), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "PRO IPTV HUB",
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonCyan
                            )
                            Text(
                                text = "Index IPTV Toolbox • 16 Tools",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = GlassBorderSubtle)
                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        color = GlassCardBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GlassBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (simulationMode) Icons.Rounded.Bolt else Icons.Rounded.WifiTethering,
                                contentDescription = null,
                                tint = if (simulationMode) NeonCyan else NeonEmerald
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (simulationMode) "وضع المحاكاة الذكية" else "فحص شبكة فعلي",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (simulationMode) "نتائج فورية تجريبية" else "اتصال مباشر عبر OkHttp/TCP",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Switch(
                                checked = simulationMode,
                                onCheckedChange = onToggleSimulation,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = NeonCyan
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    NavigationDrawerItem(
                        label = { Text("سجل العمليات ($historyCount)") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenHistory()
                        },
                        icon = { Icon(Icons.Rounded.History, contentDescription = null, tint = NeonViolet) },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = GlassCardBg,
                            unselectedTextColor = TextPrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text("قناة يوتيوب") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            openExternalLink("https://www.youtube.com", "يوتيوب")
                        },
                        icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = YouTubeRed) },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = GlassCardBg,
                            unselectedTextColor = TextPrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.telegram_channel_name)) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            openExternalLink(
                                context.getString(R.string.telegram_channel_url),
                                context.getString(R.string.telegram_channel_name)
                            )
                        },
                        icon = { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = TelegramBlue) },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = GlassCardBg,
                            unselectedTextColor = TextPrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.developer_label)) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            openExternalLink(
                                context.getString(R.string.developer_url),
                                context.getString(R.string.developer_label)
                            )
                        },
                        icon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = NeonCyan) },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = GlassCardBg,
                            unselectedTextColor = TextPrimary
                        )
                    )

                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = stringResource(R.string.copyright_channel),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "v1.0 • 16 IPTV Utilities Ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    ) {
        NeonBackdrop {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                val columns = if (maxWidth >= 600.dp) 2 else 1

                Column(
                    modifier = Modifier
                        .widthIn(max = 980.dp)
                        .fillMaxSize()
                ) {
                    // Top App Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = GlassCardBg,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, GlassBorderSubtle),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("hamburger_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = stringResource(R.string.menu_open),
                                    tint = TextPrimary
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.brand_header),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TextPrimary
                            )
                            Text(
                                text = if (simulationMode) "Simulation Mode" else "Live Network Mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (simulationMode) NeonCyan else NeonEmerald
                            )
                        }

                        Surface(
                            color = GlassCardBg,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.4f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = onOpenHistory,
                                modifier = Modifier.testTag("header_history_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = stringResource(R.string.history_title),
                                    tint = NeonViolet
                                )
                            }
                        }
                    }

                    // Main Scrollable Grid (Hero + Social Buttons + Search + 16 Tools)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Hero Section (Full Width)
                        item(span = { GridItemSpan(columns) }) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 6.dp)
                            ) {
                                GlowingHeroLogo()
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.hero_brand_name),
                                    style = TextStyle(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = MaterialTheme.typography.displaySmall.fontSize,
                                        brush = Brush.horizontalGradient(listOf(NeonCyan, Color.White, NeonViolet))
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.hero_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                // Two Large Pill Buttons: YouTube (Red) & Telegram (Blue)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    SocialNeonPillButton(
                                        text = stringResource(R.string.btn_youtube),
                                        icon = Icons.Rounded.PlayArrow,
                                        colors = listOf(YouTubeRed, YouTubeRedDark),
                                        glowColor = YouTubeRed,
                                        onClick = { openExternalLink("https://www.youtube.com", "يوتيوب") },
                                        tag = "youtube_button",
                                        modifier = Modifier.weight(1f)
                                    )
                                    SocialNeonPillButton(
                                        text = stringResource(R.string.btn_telegram),
                                        icon = Icons.AutoMirrored.Rounded.Send,
                                        colors = listOf(TelegramBlue, TelegramBlueDark),
                                        glowColor = TelegramBlue,
                                        onClick = {
                                            openExternalLink(
                                                context.getString(R.string.telegram_channel_url),
                                                context.getString(R.string.telegram_channel_name)
                                            )
                                        },
                                        tag = "telegram_button",
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Search Bar + Mode Pill
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchChange,
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.search_tools_hint),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan)
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onSearchChange("") }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "مسح البحث", tint = TextSecondary)
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(50),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = Color(0xFF23304A),
                                        focusedContainerColor = GlassCardBg,
                                        unfocusedContainerColor = GlassCardBg,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("search_tools_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الأدوات المتاحة (${filteredTools.size}/16)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Surface(
                                        color = if (simulationMode) NeonCyan.copy(alpha = 0.14f) else NeonEmerald.copy(alpha = 0.14f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (simulationMode) NeonCyan.copy(alpha = 0.45f) else NeonEmerald.copy(alpha = 0.45f)
                                        ),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { onToggleSimulation(!simulationMode) }
                                            .testTag("mode_toggle_chip")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (simulationMode) Icons.Rounded.Bolt else Icons.Rounded.WifiTethering,
                                                contentDescription = null,
                                                tint = if (simulationMode) NeonCyan else NeonEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (simulationMode) "محاكاة ذكية" else "فحص فعلي",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (simulationMode) NeonCyan else NeonEmerald
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 16 Tool Cards
                        items(filteredTools, key = { it.id.routeKey }) { tool ->
                            ToolDashboardCard(
                                spec = tool,
                                onClick = { onOpenTool(tool.id) }
                            )
                        }

                        // Channel Rights & Developer Credits Footer
                        item(span = { GridItemSpan(columns) }) {
                            ChannelAndDeveloperFooter(
                                onOpenChannel = {
                                    openExternalLink(
                                        context.getString(R.string.telegram_channel_url),
                                        context.getString(R.string.telegram_channel_name)
                                    )
                                },
                                onOpenDeveloper = {
                                    openExternalLink(
                                        context.getString(R.string.developer_url),
                                        context.getString(R.string.developer_label)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlowingHeroLogo() {
    val infiniteTransition = rememberInfiniteTransition(label = "heroGlow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(124.dp)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonCyan.copy(alpha = glowAlpha),
                            NeonViolet.copy(alpha = glowAlpha * 0.55f),
                            Color.Transparent
                        )
                    ),
                    radius = size.maxDimension * 0.75f
                )
            }
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_index_iptv_logo),
            contentDescription = stringResource(R.string.logo_description),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(NeonCyan, NeonViolet)),
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun SocialNeonPillButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    colors: List<Color>,
    glowColor: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .heightIn(min = 52.dp)
            .shadow(elevation = 10.dp, shape = RoundedCornerShape(50), spotColor = glowColor)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .background(Brush.horizontalGradient(colors), RoundedCornerShape(50))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ToolDashboardCard(
    spec: IptvToolSpec,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 82.dp)
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(GlassCardElevated, GlassCardBg)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(spec.accentColor.copy(alpha = 0.45f), GlassBorderSubtle)
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag("tool_card_${spec.id.routeKey}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Start (Right in RTL): Colorful Neon Icon Container
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(spec.accentColor.copy(alpha = 0.16f))
                .border(1.dp, spec.accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = spec.englishTitle,
                tint = spec.accentColor,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Center: English Tool Name + Arabic Description
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${spec.number.toString().padStart(2, '0')}.",
                    style = MaterialTheme.typography.labelSmall,
                    color = spec.accentColor
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = spec.englishTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = spec.arabicDescription,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // End (Left in RTL): Directional Arrow
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0x33FFFFFF))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "فتح الأداة",
                tint = spec.accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ChannelAndDeveloperFooter(
    onOpenChannel: () -> Unit,
    onOpenDeveloper: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(GlassCardElevated, GlassCardBg)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(TelegramBlue.copy(alpha = 0.45f), NeonViolet.copy(alpha = 0.35f))
                ),
                shape = shape
            )
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.copyright_channel),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = TelegramBlue.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, TelegramBlue.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenChannel)
                    .testTag("footer_channel_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = TelegramBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.telegram_channel_name),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                color = NeonCyan.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenDeveloper)
                    .testTag("footer_developer_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.developer_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

