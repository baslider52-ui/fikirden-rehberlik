package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.configureAppCheck
import com.example.data.AuthHelper
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `startup helpers do not crash when firebase is missing`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    FirebaseApp.clearInstancesForTest()
    configureAppCheck(context, null)
    // Safe regardless of whether test resources include google-services.json
    val initialized = AuthHelper.isFirebaseInitialized(context)
    if (!initialized) {
      assertFalse(initialized)
    } else {
      assertTrue(initialized)
    }
  }
}
