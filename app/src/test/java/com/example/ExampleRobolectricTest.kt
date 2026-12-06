package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read DSC Coaching branding and firestore database config from resources`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("DSC Coaching", context.getString(R.string.app_name))
    assertEquals("DSC — Dheeraj Sir Coaching", context.getString(R.string.brand_full_name))
    val dbId = context.getString(R.string.firestore_database_id)
    assertTrue("Provisioned Firestore database ID must be non-empty", dbId.isNotBlank())
  }
}
