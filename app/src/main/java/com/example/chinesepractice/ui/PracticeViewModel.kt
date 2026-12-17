package com.example.chinesepractice.ui

import android.net.Uri
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chinesepractice.audio.GoogleTranslateTtsPlayer
import com.example.chinesepractice.data.PracticeRepository
import com.example.chinesepractice.model.ChineseFont
import com.example.chinesepractice.model.ImportedDeck
import com.example.chinesepractice.model.OrderMode
import com.example.chinesepractice.model.PlaybackState
import com.example.chinesepractice.model.PracticeType
import com.example.chinesepractice.model.StudyItem
import com.example.chinesepractice.model.buildPracticeSequence
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * In-memory navigation state for a single [PracticeType] deck.
 */
data class DeckSession(
    val deck: ImportedDeck? = null,
    val sequence: List<Int> = emptyList(),
    val currentPosition: Int = 0,
) {
    val totalCount: Int
        get() = sequence.size

    val currentItem: StudyItem?
        get() {
            val items = deck?.items ?: return null
            val itemIndex = sequence.getOrNull(currentPosition) ?: return null
            return items.getOrNull(itemIndex)
        }

    val canGoPrevious: Boolean
        get() = currentPosition > 0

    val canGoNext: Boolean
        get() = sequence.isNotEmpty() && currentPosition < sequence.lastIndex
}

/**
 * Feedback message shown in Settings after importing or clearing a file.
 */
data class ImportFeedback(
    val message: String,
    val isError: Boolean,
)

/**
 * Complete UI state observed by the Practice and Settings screens.
 */
data class PracticeUiState(
    val selectedType: PracticeType = PracticeType.WORDS,
    val orderMode: OrderMode = OrderMode.FILE_ORDER,
    val selectedFont: ChineseFont = ChineseFont.DEFAULT,
    val activeFontFamily: FontFamily = FontFamily.Default,
    val fontStates: Map<ChineseFont, FontLoadStatus> = emptyMap(),
    val sessions: Map<PracticeType, DeckSession> = emptyMap(),
    val showPinyin: Boolean = false,
    val playbackState: PlaybackState = PlaybackState.Idle,
    val importFeedback: ImportFeedback? = null,
) {
    val activeSession: DeckSession
        get() = sessions[selectedType] ?: DeckSession()

    fun sessionFor(type: PracticeType): DeckSession = sessions[type] ?: DeckSession()
}

class PracticeViewModel(
    private val repository: PracticeRepository,
    private val ttsPlayer: GoogleTranslateTtsPlayer,
    private val fontManager: ChineseFontManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    init {
        fontManager.ensureFontLoaded(_uiState.value.selectedFont)
        viewModelScope.launch {
            ttsPlayer.playbackState.collect { playback ->
                _uiState.update { it.copy(playbackState = playback) }
            }
        }
        viewModelScope.launch {
            fontManager.fontStates.collect { states ->
                _uiState.update { state ->
                    state.copy(
                        fontStates = states,
                        activeFontFamily = fontManager.resolveFontFamily(state.selectedFont, states),
                    )
                }
            }
        }
    }

    private fun createInitialState(): PracticeUiState {
        val orderMode = repository.loadOrderMode()
        val selectedType = repository.loadSelectedPracticeType()
        val selectedFont = repository.loadSelectedFont()
        val sessions = PracticeType.entries.associateWith { type ->
            val deck = repository.loadDeck(type)
            buildSession(deck, orderMode)
        }
        return PracticeUiState(
            selectedType = selectedType,
            orderMode = orderMode,
            selectedFont = selectedFont,
            sessions = sessions,
        )
    }

    private fun buildSession(deck: ImportedDeck?, orderMode: OrderMode): DeckSession {
        if (deck == null || deck.items.isEmpty()) {
            return DeckSession(deck = deck)
        }
        return DeckSession(
            deck = deck,
            sequence = buildPracticeSequence(deck.items.size, orderMode),
            currentPosition = 0,
        )
    }

    fun selectPracticeType(type: PracticeType) {
        if (_uiState.value.selectedType == type) return
        ttsPlayer.stop()
        repository.saveSelectedPracticeType(type)
        _uiState.update { it.copy(selectedType = type, showPinyin = false) }
    }

    fun nextItem() {
        moveBy(delta = 1)
    }

    fun previousItem() {
        moveBy(delta = -1)
    }

    private fun moveBy(delta: Int) {
        val currentState = _uiState.value
        val session = currentState.activeSession
        val targetPos = session.currentPosition + delta
        if (targetPos !in session.sequence.indices) return

        ttsPlayer.stop()
        val updatedSession = session.copy(currentPosition = targetPos)
        _uiState.update { state ->
            state.copy(
                sessions = state.sessions + (state.selectedType to updatedSession),
                showPinyin = false,
            )
        }
    }

    fun reshuffleActiveDeck() {
        val currentState = _uiState.value
        if (currentState.orderMode != OrderMode.RANDOM) return
        val deck = currentState.activeSession.deck ?: return

        ttsPlayer.stop()
        val updatedSession = buildSession(deck, OrderMode.RANDOM)
        _uiState.update { state ->
            state.copy(
                sessions = state.sessions + (state.selectedType to updatedSession),
                showPinyin = false,
            )
        }
    }

    fun togglePinyin() {
        _uiState.update { it.copy(showPinyin = !it.showPinyin) }
    }

    fun pronounceCurrent() {
        val text = _uiState.value.activeSession.currentItem?.text ?: return
        ttsPlayer.pronounce(text)
    }

    fun setOrderMode(orderMode: OrderMode) {
        if (_uiState.value.orderMode == orderMode) return
        ttsPlayer.stop()
        repository.saveOrderMode(orderMode)
        _uiState.update { state ->
            val rebuiltSessions = PracticeType.entries.associateWith { type ->
                buildSession(state.sessionFor(type).deck, orderMode)
            }
            state.copy(
                orderMode = orderMode,
                sessions = rebuiltSessions,
                showPinyin = false,
            )
        }
    }

    fun importFile(uri: Uri, type: PracticeType) {
        ttsPlayer.stop()
        repository.importFromUri(uri, type)
            .onSuccess { deck ->
                val orderMode = _uiState.value.orderMode
                val newSession = buildSession(deck, orderMode)
                _uiState.update { state ->
                    state.copy(
                        sessions = state.sessions + (type to newSession),
                        showPinyin = false,
                        importFeedback = ImportFeedback(
                            message = "Imported ${deck.items.size} ${type.displayName.lowercase()} from ${deck.fileName}.",
                            isError = false,
                        ),
                    )
                }
            }
            .onFailure { error ->
                _uiState.update { state ->
                    state.copy(
                        importFeedback = ImportFeedback(
                            message = error.message ?: "Failed to import ${type.requiredExtension} file.",
                            isError = true,
                        ),
                    )
                }
            }
    }

    fun clearDeck(type: PracticeType) {
        ttsPlayer.stop()
        repository.clearDeck(type)
        _uiState.update { state ->
            state.copy(
                sessions = state.sessions + (type to DeckSession()),
                showPinyin = false,
                importFeedback = ImportFeedback(
                    message = "Cleared imported ${type.displayName.lowercase()}.",
                    isError = false,
                ),
            )
        }
    }

    fun dismissImportFeedback() {
        _uiState.update { it.copy(importFeedback = null) }
    }

    fun selectFont(font: ChineseFont) {
        repository.saveSelectedFont(font)
        fontManager.ensureFontLoaded(font)
        _uiState.update { state ->
            state.copy(
                selectedFont = font,
                activeFontFamily = fontManager.resolveFontFamily(font, state.fontStates),
            )
        }
    }

    override fun onCleared() {
        ttsPlayer.release()
        fontManager.release()
        super.onCleared()
    }

    class Factory(
        private val repository: PracticeRepository,
        private val ttsPlayer: GoogleTranslateTtsPlayer,
        private val fontManager: ChineseFontManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(PracticeViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return PracticeViewModel(repository, ttsPlayer, fontManager) as T
        }
    }
}
