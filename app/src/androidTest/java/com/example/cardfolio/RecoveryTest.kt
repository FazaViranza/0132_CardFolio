package com.example.cardfolio

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cardfolio.data.remote.CardfolioApi
import com.example.cardfolio.data.repository.CardListRepository
import com.example.cardfolio.viewmodel.CardfolioViewModel
import java.io.IOException
import java.lang.reflect.Proxy
import java.net.SocketTimeoutException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import okhttp3.ResponseBody.Companion.toResponseBody

class RecoveryTest {
    @get:Rule val ui = createComposeRule()
    private val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application

    @Test fun unavailableCardCanGoBack() {
        var returned = false
        ui.setContent { MissingCard { returned = true } }
        ui.onNodeWithText(app.getString(R.string.missing_card_title)).assertIsDisplayed()
        ui.onNodeWithText(app.getString(R.string.back)).performClick()
        ui.runOnIdle { assertTrue(returned) }
    }

    @Test fun failedRequestsPreserveSavedCards() = runBlocking {
        val owner = -System.nanoTime()
        val card = "DLR-008"
        val cache = CardListRepository(app, owner)
        cache.save(setOf(card), emptySet(), mapOf(card to "foil"))
        var failure: Exception = IOException("offline")
        val api = Proxy.newProxyInstance(CardfolioApi::class.java.classLoader,
            arrayOf(CardfolioApi::class.java)) { _, _, _ -> throw failure } as CardfolioApi
        val vm = CardfolioViewModel(app, api)
        suspend fun checkResult(expected: Int, action: () -> Unit) {
            withContext(Dispatchers.Main) { action() }
            val state = withTimeout(30000) { vm.state.first { !it.busy } }
            assertEquals(expected, state.error)
            assertEquals(setOf(card), state.owned)
            assertEquals("foil", cache.load().notes[card])
            assertEquals(setOf(card), cache.load().first)
        }
        try {
            checkResult(R.string.sync_failed) { vm.open(owner) }
            checkResult(R.string.change_failed) { vm.removeFromCollection(card) }
            failure = SocketTimeoutException()
            checkResult(R.string.sync_failed) { vm.sync() }
            failure = com.google.gson.JsonSyntaxException("invalid response")
            checkResult(R.string.sync_failed) { vm.sync() }
            failure = HttpException(Response.error<Any>(401, "{}".toResponseBody()))
            checkResult(R.string.session_expired) { vm.sync() }
        } finally {
            withContext(Dispatchers.Main) { vm.close() }
            app.deleteSharedPreferences("binder_$owner")
            java.io.File(app.noBackupFilesDir, "binder_$owner.json").delete()
        }
        Unit
    }
}
