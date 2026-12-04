package com.velo.ui.sandbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velo.R
import com.velo.engine.VeloEngine
import com.velo.ui.theme.VeloColors
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SandboxScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { 6 })
    val scope = rememberCoroutineScope()
    val logEntries by VeloEngine.logEntries.collectAsState()
    var showLogSheet by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState) {
        VeloEngine.shakeEvents.collectLatest {
            val nextPage = (pagerState.currentPage + 1) % 6
            pagerState.animateScrollToPage(nextPage)
        }
    }

    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sandbox_title), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = VeloColors.Accent)
                    }
                },
                actions = {
                    IconButton(onClick = { showLogSheet = !showLogSheet }) {
                        Icon(Icons.Default.BugReport, contentDescription = stringResource(R.string.sandbox_log_title), tint = VeloColors.Accent)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val pageColor = when (page) {
                        0 -> Color(0xFF0A0A0A)
                        1 -> Color(0xFF121212)
                        2 -> Color(0xFF1E1E1E)
                        3 -> Color(0xFF2A2A2A)
                        4 -> Color(0xFF333333)
                        else -> Color(0xFF0A0A0A)
                    }
                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(pageColor)
                            .border(1.dp, VeloColors.Accent.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                    )
                    Text(
                        text = "فيديو تجريبي #${page + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            AnimatedVisibility(visible = showLogSheet) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp).widthIn(max = 700.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.sandbox_log_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        LazyColumn(
                            modifier = Modifier.height(200.dp),
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            items(logEntries) { entry ->
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = entry.formattedTime,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(48.dp)
                                    )
                                    Text(
                                        text = if (entry.isExecuted) "✓ " else "✗ ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (entry.isExecuted) Color(0xFF00C853) else Color(0xFFFFB300)
                                    )
                                    Text(
                                        text = entry.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Button(onClick = { showLogSheet = false }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.back))
                        }
                    }
                }
            }
        }
    }
}
