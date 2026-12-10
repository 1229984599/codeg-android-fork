package app.codeg.android.feature.server

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.codeg.android.core.data.ServerRepository
import app.codeg.android.core.datastore.ServerProfile
import app.codeg.android.core.network.CodegClient
import app.codeg.android.core.network.displayMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** Add/edit form state for a server profile, plus the Test Connection probe. */
@HiltViewModel
class ServerEditorViewModel @Inject constructor(
    private val repository: ServerRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val editingId: String? = savedStateHandle["serverId"]
    val isEditing: Boolean = editingId != null

    var name by mutableStateOf("")
        private set
    var url by mutableStateOf("")
        private set
    var token by mutableStateOf("")
        private set
    var test by mutableStateOf<TestState>(TestState.Idle)
        private set

    /** A save that could not be written: the form stays up with why. */
    var saveError by mutableStateOf(false)
        private set

    /** The profile as loaded, to tell an untouched form from an edited one. */
    private var loaded: Snapshot? = null

    init {
        if (editingId != null) loadExisting(editingId)
    }

    fun onNameChange(value: String) { name = value; saveError = false }
    fun onUrlChange(value: String) { url = value; saveError = false }
    fun onTokenChange(value: String) { token = value; saveError = false }

    private data class Snapshot(val name: String, val url: String, val token: String)

    /** Whether leaving now would throw away something typed. */
    val hasUnsavedChanges: Boolean
        get() = Snapshot(name, url, token) != (loaded ?: Snapshot("", "", ""))

    val canSave: Boolean
        get() = name.isNotBlank() && ServerUrl.problem(url) == null && token.isNotBlank()

    /** An address there is something to dial, and a token to dial with. */
    val canTest: Boolean
        get() = ServerUrl.problem(url) == null && token.isNotBlank()

    private fun loadExisting(id: String) {
        viewModelScope.launch {
            val profile = repository.profiles.first().firstOrNull { it.id == id } ?: return@launch
            name = profile.name
            url = profile.baseUrl
            token = repository.token(id).orEmpty()
            loaded = Snapshot(name, url, token)
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            test = TestState.Testing
            test = try {
                val health = repository.transientClient(url.trim(), token.trim()).health()
                TestState.Success(health.version)
            } catch (e: Exception) {
                TestState.Failure(e.displayMessage())
            }
        }
    }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            saveError = false
            val id = editingId ?: UUID.randomUUID().toString()
            val profile = ServerProfile(
                id = id,
                name = name.trim(),
                baseUrl = CodegClient.normalizeBaseUrl(url),
            )
            // A save that did not land must not look like one: the form stays, and the next
            // tap tries again rather than the server being silently missing from the list.
            if (!repository.save(profile, token.trim())) {
                saveError = true
                return@launch
            }
            if (editingId == null) repository.select(id)
            onDone()
        }
    }
}

sealed interface TestState {
    data object Idle : TestState
    data object Testing : TestState
    data class Success(val version: String) : TestState
    data class Failure(val message: String) : TestState
}
