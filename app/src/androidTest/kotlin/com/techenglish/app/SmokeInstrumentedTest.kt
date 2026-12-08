package com.techenglish.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techenglish.app.core.database.TechEnglishDatabase
import com.techenglish.app.core.security.AndroidKeystoreTokenStore
import com.techenglish.domain.model.AuthProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmokeInstrumentedTest {

    @Test
    fun keystoreTokenStoreRoundTripAndClearSession() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tokenStore = AndroidKeystoreTokenStore(context)
        tokenStore.clearSession()

        tokenStore.saveTokensAndSession(
            accessToken = "inst_access_token_123",
            refreshToken = "inst_refresh_token_456",
            userId = "inst-user-1",
            username = "inst_dev",
            email = "inst@techenglish.app",
            provider = AuthProvider.EMAIL
        )

        val session = tokenStore.sessionFlow.first()
        assertEquals("inst-user-1", session.userId)
        assertEquals("inst_dev", session.username)
        assertEquals("inst_access_token_123", tokenStore.getAccessToken())
        assertEquals("inst_refresh_token_456", tokenStore.getRefreshToken())

        tokenStore.clearSession()
        assertTrue(tokenStore.sessionFlow.first().isGuest)
        assertNull(tokenStore.getAccessToken())
    }

    @Test
    fun seedDatabaseOpensAtRoomV7WithPopulatedData() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "smoke_inst_test.db"
        context.deleteDatabase(dbName)
        val db = Room.databaseBuilder(context, TechEnglishDatabase::class.java, dbName)
            .createFromAsset(TechEnglishDatabase.SEED_ASSET_PATH)
            .addMigrations(*TechEnglishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val wordCount = db.wordDao().observeTotalWordCount().first()
            val academicCount = db.academicTermDao().getVerifiedCount()
            assertTrue("Expected seeded core words >= 200, got $wordCount", wordCount >= 200)
            assertTrue("Expected seeded academic terms >= 20,000, got $academicCount", academicCount >= 20_000)
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }
}
