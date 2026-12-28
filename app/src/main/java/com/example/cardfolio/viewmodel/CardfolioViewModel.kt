package com.example.cardfolio.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cardfolio.R
import com.example.cardfolio.data.catalog.deltaReignCards
import com.example.cardfolio.data.catalog.parseExpansionCard
import com.example.cardfolio.data.model.PokemonCard
import com.example.cardfolio.data.remote.*
import com.example.cardfolio.data.repository.CardListRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class BinderState(
    val cards: List<PokemonCard> = deltaReignCards,
    val owned: Set<String> = emptySet(),
    val wanted: Set<String> = emptySet(),
    val ownerId: Long = 0,
    val notes: Map<String, String> = emptyMap(),
    val busy: Boolean = false,
    @StringRes val error: Int? = null,
)

private fun ApiCard.model() =
    PokemonCard(
        id,
        name,
        expansionCode,
        expansionName,
        cardNumber,
        category,
        types,
        rarity,
        imageUrl,
    )

class CardfolioViewModel internal constructor(
    application: Application,
    private val api: CardfolioApi,
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, ApiClient.create(TokenStore(application)))
    private val bundled =
        viewModelScope.async(Dispatchers.IO) {
            deltaReignCards +
                application.assets.open("expansions.tsv").bufferedReader().useLines { rows ->
                    rows.filter { it.isNotBlank() }.map(::parseExpansionCard).toList()
                }
        }
    private val current = MutableStateFlow(BinderState(cards = emptyList()))
    val state = current.asStateFlow()
    private var task: Job? = null
    private var account: Long? = null
    private var cache: CardListRepository? = null

    fun open(id: Long) {
        if (account == id) return
        close()
        account = id
        val context = getApplication<Application>()
        current.value = BinderState(cards = emptyList(), busy = true)
        task =
            viewModelScope.launch {
                try {
                    val cards = bundled.await()
                    ensureActive()
                    val repository = withContext(Dispatchers.IO) { CardListRepository(context, id) }
                    cache = repository
                    val (owned, wanted, notes) = withContext(Dispatchers.IO) { repository.load() }
                    val saved = BinderState(cards, owned, wanted - owned, id, notes)
                    if (id == 0L) current.value = saved else syncFrom(saved)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    ensureActive()
                    cache = null
                    current.value = BinderState(emptyList(), ownerId = id, error = R.string.cache_failed)
                }
            }
    }

    fun close() {
        task?.cancel()
        cache = null
        account = null
        current.value = BinderState(cards = emptyList())
    }

    fun sync() {
        val id = account ?: return
        if (current.value.busy) return
        if (cache == null) {
            close()
            open(id)
            return
        }
        if (id == 0L) return
        syncFrom(current.value)
    }

    private fun syncFrom(saved: BinderState) {
        runOperation(R.string.sync_failed, saved) {
            val cards = withContext(Dispatchers.Default) { api.cards().cards.map { it.model() } }
            val collection = api.collection().cards
            val wishlist = api.wishlist().cards
            val owned = collection.map { it.id }.toSet()
            val wanted = wishlist.map { it.id }.toSet()
            val ids = cards.map { it.id }.toSet()
            require(ids.size == cards.size && ids.containsAll(owned) && ids.containsAll(wanted))
            require(owned.intersect(wanted).isEmpty())
            val notes = (wishlist + collection).associate { it.id to it.note.orEmpty() }
                .filterValues { it.isNotEmpty() }
            BinderState(cards, owned, wanted - owned, requireNotNull(account), notes)
        }
    }

    private fun runOperation(
        @StringRes message: Int,
        before: BinderState = current.value,
        action: suspend () -> BinderState,
    ) {
        if (account == null || before.busy) return
        val repository = cache ?: return
        current.value = before.copy(busy = true, error = null)
        task =
            viewModelScope.launch {
                try {
                    val result = action()
                    ensureActive()
                    withContext(Dispatchers.IO) { repository.save(result.owned, result.wanted, result.notes) }
                    current.value = result.copy(busy = false)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ensureActive()
                    val expired = (e as? retrofit2.HttpException)?.code() == 401
                    current.value =
                        current.value.copy(
                            busy = false,
                            error = if (expired) R.string.session_expired else message,
                        )
                }
            }
    }

    private fun change(id: String, owned: Boolean, add: Boolean) {
        if (!owned && add && id in current.value.owned) return
        runOperation(R.string.change_failed) {
            if (account != 0L) {
                if (owned) {
                    if (add) api.addToCollection(id) else api.removeFromCollection(id)
                } else {
                    if (add) api.addToWishlist(id) else api.removeFromWishlist(id)
                }
            }
            val before = if (add) current.value else current.value.copy(notes = current.value.notes - id)
            val ids = if (owned) before.owned else before.wanted
            val after = if (add) setOf(id) + ids else ids - id
            if (owned) before.copy(owned = after, wanted = before.wanted - id)
            else before.copy(wanted = after)
        }
    }

    fun updateNote(id: String, text: String) {
        val state = current.value
        if (text.length > 200 || (id !in state.owned && id !in state.wanted)) return
        val list = if (id in state.owned) "collection" else "wishlist"
        runOperation(R.string.change_failed) {
            val note = if (account == 0L) text.trim()
                else api.updateNote(list, id, EntryNote(text.trim())).note
            state.copy(error = null, notes = if (note.isEmpty()) state.notes - id else state.notes + (id to note))
        }
    }

    fun addToCollection(id: String) = change(id, true, true)

    fun removeFromCollection(id: String) = change(id, true, false)

    fun addToWishlist(id: String) = change(id, false, true)

    fun removeFromWishlist(id: String) = change(id, false, false)
}
