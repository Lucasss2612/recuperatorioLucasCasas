package ar.edu.anden

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val LOW_BATTERY = 30

data class PanelState(
    val all: List<Robot> = emptyList(),        // ronda completa (copia local)
    val reviewed: Set<String> = emptySet(),    // ids marcados como revisados
    val selectedId: String? = null,            // la ficha se identifica por id, no por una copia del Robot
    val lowOnly: Boolean = false,
    val busy: Boolean = false,
    val status: String = ""
) {
    /** Lista visible: el filtro solo afecta a la lista. */
    val rows: List<Robot> get() = if (lowOnly) all.filter { it.battery < LOW_BATTERY } else all
    /** La ficha se busca en la ronda completa, así siempre muestra los datos actuales. */
    val detail: Robot? get() = all.firstOrNull { it.id == selectedId }
    val detailReviewed: Boolean get() = selectedId != null && selectedId in reviewed
}

class PanelModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val repo = FleetRepository(app)
    private val current = MutableStateFlow(
        PanelState(lowOnly = saved[KEY_LOW] ?: false, selectedId = saved[KEY_SELECTED])
    )
    val state = current.asStateFlow()

    init { load(false) }

    fun inspect(robot: Robot) = select(robot.id)
    fun closeDetail() = select(null)

    private fun select(id: String?) {
        saved[KEY_SELECTED] = id
        current.update { it.copy(selectedId = id) }
    }

    fun setLowOnly(enabled: Boolean) {
        saved[KEY_LOW] = enabled
        current.update { it.copy(lowOnly = enabled) }
    }

    fun markReviewed() {
        val id = current.value.selectedId ?: return
        viewModelScope.launch {
            try {
                val reviewed = withContext(Dispatchers.IO) {
                    repo.markReviewed(id)
                    repo.reviewed()
                }
                current.update { it.copy(reviewed = reviewed, status = "$id marcada como revisada") }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                current.update { it.copy(status = "No se pudo guardar la revisión. Podés reintentar.") }
            }
        }
    }

    fun load(remote: Boolean) {
        if (current.value.busy) return
        current.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val (rows, reviewed) = withContext(Dispatchers.IO) {
                    (if (remote) repo.refresh() else repo.local()) to repo.reviewed()
                }
                val before = current.value.selectedId
                val selected = before?.takeIf { id -> rows.any { it.id == id } }
                saved[KEY_SELECTED] = selected
                val message = when {
                    before != null && selected == null -> "Ronda recibida. $before ya no está en la ronda: se cerró su ficha."
                    remote -> "Ronda recibida: ${rows.size} unidades"
                    else -> "Copia local"
                }
                current.update { it.copy(all = rows, reviewed = reviewed, selectedId = selected, status = message) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (rejected: InvalidRoundException) {
                current.update { it.copy(status = rejected.message ?: "Ronda rechazada") }
            } catch (error: Exception) {
                current.update { it.copy(status = "Sin conexión con la flota: se muestra la última copia guardada. Podés reintentar.") }
            } finally {
                current.update { it.copy(busy = false) }
            }
        }
    }

    override fun onCleared() { repo.close() }

    private companion object {
        const val KEY_LOW = "lowOnly"
        const val KEY_SELECTED = "selectedId"
    }
}
