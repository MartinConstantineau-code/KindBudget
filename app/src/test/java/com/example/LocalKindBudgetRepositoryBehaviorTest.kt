package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalFinanceDatabase
import com.example.data.local.LocalFinanceStore
import com.example.data.local.LocalKindBudgetRepository
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocalKindBudgetRepositoryBehaviorTest : KindBudgetCoreRepositoryBehaviorTest() {
  private lateinit var database: LocalFinanceDatabase

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database = Room.inMemoryDatabaseBuilder(context, LocalFinanceDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    database.close()
  }

  override suspend fun newSubject(): RepositorySubject {
    val ownerId = "local_" + "1234567890abcdef".repeat(2)
    return RepositorySubject(
      LocalKindBudgetRepository(LocalFinanceStore(database), activeOwnerId = { ownerId }),
      ownerId,
    )
  }
}
