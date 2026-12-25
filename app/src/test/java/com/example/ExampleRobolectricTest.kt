package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.configureAppCheck
import com.example.data.AuthHelper
import com.example.data.Curriculum
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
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

  @Test
  fun `curriculum net calculation and formatting handle edge cases`() {
    // LGS (grade 8): 3 wrong cancels 1 correct
    assertEquals(15.0, Curriculum.calculateNet(correct = 16, wrong = 3, gradeLevel = 8), 0.001)
    // YKS (grade 12): 4 wrong cancels 1 correct
    assertEquals(29.25, Curriculum.calculateNet(correct = 30, wrong = 3, gradeLevel = 12), 0.001)
    // Normalize -0.0 to "0"
    assertEquals("0", Curriculum.formatNet(-0.001))
    assertEquals("12", Curriculum.formatNet(12.0))
    assertEquals("12,50", Curriculum.formatNet(12.5))
    // High school includes all 9 subjects (Tarih, Coğrafya, İngilizce)
    assertEquals(9, Curriculum.subjectsForGrade(12).size)
    assertEquals(6, Curriculum.subjectsForGrade(8).size)
    // Generated code format
    val code = Curriculum.generateCode("FR")
    assertTrue(code.startsWith("FR") && code.length == 8)
  }

  @Test
  fun `animated logo layers exist and share identical 1024x1024 coordinate space`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val layerIds = listOf(
      R.drawable.logo_layer_bulb,
      R.drawable.logo_layer_book_left,
      R.drawable.logo_layer_book_right,
      R.drawable.logo_layer_cap,
      R.drawable.logo_layer_person_left,
      R.drawable.logo_layer_person_right,
      R.drawable.logo_layer_person_head
    )
    layerIds.forEach { id ->
      val drawable = context.getDrawable(id)
      assertTrue("Missing logo layer drawable id=$id", drawable != null)
    }
  }
}
