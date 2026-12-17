package com.example.chinesepractice.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chinesepractice.data.PinyinResolver
import com.example.chinesepractice.model.OrderMode
import com.example.chinesepractice.model.PlaybackState
import com.example.chinesepractice.model.PracticeType
import com.example.chinesepractice.model.StudyItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    uiState: PracticeUiState,
    onSelectPracticeType: (PracticeType) -> Unit,
    onPronounce: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onReshuffle: () -> Unit,
    onTogglePinyin: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val activeSession = uiState.activeSession
    val currentItem = activeSession.currentItem

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chinese Practice") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PracticeType.entries.forEachIndexed { index, type ->
                        SegmentedButton(
                            selected = uiState.selectedType == type,
                            onClick = { onSelectPracticeType(type) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = PracticeType.entries.size,
                            ),
                        ) {
                            Text(type.displayName)
                        }
                    }
                }

                if (activeSession.deck != null && activeSession.totalCount > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    DeckStatusRow(
                        fileName = activeSession.deck.fileName,
                        position = activeSession.currentPosition + 1,
                        total = activeSession.totalCount,
                        orderMode = uiState.orderMode,
                        onReshuffle = onReshuffle,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (currentItem == null) {
                    EmptyPracticeState(
                        practiceType = uiState.selectedType,
                        onOpenSettings = onOpenSettings,
                    )
                } else {
                    FlashcardContent(
                        item = currentItem,
                        practiceType = uiState.selectedType,
                        showPinyin = uiState.showPinyin,
                        chineseFontFamily = uiState.activeFontFamily,
                        playbackState = uiState.playbackState,
                        onTogglePinyin = onTogglePinyin,
                        onPronounce = onPronounce,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = activeSession.canGoPrevious,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Previous")
                }

                Button(
                    onClick = onNext,
                    enabled = activeSession.canGoNext,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Next")
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckStatusRow(
    fileName: String,
    position: Int,
    total: Int,
    orderMode: OrderMode,
    onReshuffle: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = fileName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AssistChip(
                onClick = { if (orderMode == OrderMode.RANDOM) onReshuffle() },
                label = {
                    Text(
                        text = if (orderMode == OrderMode.RANDOM) "Random" else "File order",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                leadingIcon = if (orderMode == OrderMode.RANDOM) {
                    {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Reshuffle",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                } else {
                    null
                },
            )

            Text(
                text = "$position / $total",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlashcardContent(
    item: StudyItem,
    practiceType: PracticeType,
    showPinyin: Boolean,
    chineseFontFamily: FontFamily,
    playbackState: PlaybackState,
    onTogglePinyin: () -> Unit,
    onPronounce: () -> Unit,
) {
    val showPinyinInteractionSource = remember { MutableInteractionSource() }
    val isPinyinPressed by showPinyinInteractionSource.collectIsPressedAsState()
    val isPinyinVisible = showPinyin || isPinyinPressed

    val showMeaningInteractionSource = remember { MutableInteractionSource() }
    val isMeaningPressed by showMeaningInteractionSource.collectIsPressedAsState()

    val hasMeaning = !item.meaning.isNullOrBlank()
    val resolvedPinyin = remember(item) { PinyinResolver.resolve(item) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (practiceType == PracticeType.WORDS) "WORD" else "SENTENCE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.5.sp,
            )

            Spacer(modifier = Modifier.height(20.dp))

            SelectionContainer {
                Text(
                    text = item.text,
                    fontFamily = chineseFontFamily,
                    fontSize = if (practiceType == PracticeType.WORDS) 44.sp else 28.sp,
                    lineHeight = if (practiceType == PracticeType.WORDS) 52.sp else 38.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isPinyinVisible || (isMeaningPressed && hasMeaning)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isPinyinVisible) {
                            Text(
                                text = resolvedPinyin ?: "PinYin unavailable",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (isMeaningPressed && hasMeaning) {
                            if (isPinyinVisible) {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Text(
                                text = item.meaning.orEmpty(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (hasMeaning) {
                            "Tap \"Show PinYin\" or hold \"Show Meaning\""
                        } else {
                            "Tap \"Show PinYin\" to reveal"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val pinyinButtonPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                if (showPinyin) {
                    FilledTonalButton(
                        onClick = onTogglePinyin,
                        interactionSource = showPinyinInteractionSource,
                        contentPadding = pinyinButtonPadding,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Show PinYin", maxLines = 1)
                    }
                } else {
                    OutlinedButton(
                        onClick = onTogglePinyin,
                        interactionSource = showPinyinInteractionSource,
                        contentPadding = pinyinButtonPadding,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Show PinYin", maxLines = 1)
                    }
                }

                if (hasMeaning) {
                    OutlinedButton(
                        onClick = {},
                        interactionSource = showMeaningInteractionSource,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = if (isMeaningPressed) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Show Meaning", maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FilledTonalIconButton(
                    onClick = onPronounce,
                    modifier = Modifier.size(64.dp),
                ) {
                    if (playbackState is PlaybackState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Pronounce",
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = when (playbackState) {
                        PlaybackState.Loading -> "Loading pronunciation..."
                        PlaybackState.Playing -> "Playing Mandarin (Simplified)"
                        PlaybackState.Idle -> "Pronounce"
                        is PlaybackState.Error -> "Pronounce"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (playbackState is PlaybackState.Error) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = playbackState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyPracticeState(
    practiceType: PracticeType,
    onOpenSettings: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "No ${practiceType.displayName.lowercase()} imported yet",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Open Settings to import a ${practiceType.acceptedExtensionsLabel} file to start practicing.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Go to Settings")
            }
        }
    }
}
