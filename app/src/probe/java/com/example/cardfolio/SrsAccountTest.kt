package com.example.cardfolio

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cardfolio.data.remote.ApiClient
import com.example.cardfolio.data.remote.TokenStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SrsAccountTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun label(id: Int) = ui.activity.getString(id)
    private fun await(value: String) = ui.waitUntil(30000) {
        ui.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty()
    }
    private fun button(id: Int) = ui.onAllNodes(hasText(label(id)) and hasClickAction()).onFirst()
    private fun tap(id: Int, scroll: Boolean = false) {
        await(label(id))
        val node = button(id)
        ui.waitUntil(30000) { runCatching { node.assertIsEnabled() }.isSuccess }
        if (scroll) node.performScrollTo()
        node.performClick()
    }
    private fun fill(index: Int, value: String) {
        ui.onAllNodes(hasSetTextAction())[index].performScrollTo().performTextReplacement(value)
    }

    @Test fun collectorJourney() {
        check(BuildConfig.CARDFOLIO_API_BASE_URL == "http://127.0.0.1:14613/")
        val trial = requireNotNull(InstrumentationRegistry.getArguments().getString("trial")) + "srs"
        val email = "$trial@example.org"
        val store = TokenStore(ui.activity.application)
        try {
            await(label(R.string.sign_in))
            button(R.string.sign_in).assertIsNotEnabled()
            tap(R.string.new_account, true)
            fill(0, "Q")
            fill(1, email)
            fill(2, trial)
            button(R.string.create_account).assertIsNotEnabled()
            fill(0, "QA Collector")
            tap(R.string.create_account, true)
            await(label(R.string.home))
            val original = requireNotNull(store.refreshToken())
            await("0")
            ui.onAllNodesWithText("0").assertCountEquals(2)
            tap(R.string.collection)
            await(label(R.string.empty_collection))
            tap(R.string.wishlist)
            await(label(R.string.empty_wishlist))
            tap(R.string.catalog)
            ui.onNode(hasSetTextAction()).performTextReplacement("zz-no-card-999")
            await(label(R.string.no_matches))
            ui.onNode(hasSetTextAction()).performTextReplacement("DLR-008")
            await("Shaymin")
            ui.onNodeWithText("Shaymin").performClick()
            await(label(R.string.view_full_card))
            tap(R.string.add_wishlist, true)
            await(label(R.string.remove_wishlist))
            tap(R.string.back)
            tap(R.string.wishlist)
            await("Shaymin")
            ui.onNodeWithText("Shaymin").performClick()
            tap(R.string.remove_wishlist, true)
            await(label(R.string.add_wishlist))
            tap(R.string.add_collection, true)
            await(label(R.string.remove_collection))
            tap(R.string.back)
            tap(R.string.collection)
            await("DLR #8")
            ui.onNodeWithText("DLR #8").performClick()
            await(label(R.string.remove_collection))
            tap(R.string.back)
            tap(R.string.home)
            await(label(R.string.recently_added))
            ui.onAllNodesWithText("1").assertCountEquals(1)
            ui.onAllNodesWithText("0").assertCountEquals(1)
            tap(R.string.profile)
            await(email)
            tap(R.string.edit_profile, true)
            fill(0, "X")
            button(R.string.save_changes).assertIsNotEnabled()
            fill(0, "QA Updated")
            tap(R.string.save_changes, true)
            await("QA Updated")
            ui.waitUntil(30000) { ui.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty() }
            // The disposable API issues five-second access tokens.
            if (original == store.refreshToken()) Thread.sleep(5500)
            assertEquals("QA Updated", runBlocking { ApiClient.create(store).me().user.name })
            assertNotNull(store.refreshToken())
            assertTrue(original != store.refreshToken())
            tap(R.string.sign_out, true)
            await(label(R.string.confirm_logout))
            ui.onNode(hasText(label(R.string.sign_out)) and hasAnyAncestor(isDialog())).performClick()
            await(label(R.string.sign_in))
            assertNull(store.accessToken())
            fill(0, email)
            fill(1, trial + "wrong")
            tap(R.string.sign_in, true)
            await(label(R.string.invalid_login))
            fill(1, trial)
            tap(R.string.sign_in, true)
            await(label(R.string.home))
            tap(R.string.collection)
            await("DLR #8")
            ui.onNodeWithText("DLR #8").performClick()
            tap(R.string.remove_collection, true)
            await(label(R.string.add_wishlist))
            tap(R.string.back)
            await(label(R.string.empty_collection))
        } finally {
            store.clear()
        }
    }
}
