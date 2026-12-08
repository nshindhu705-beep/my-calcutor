package com.example

import android.content.Context
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.calculator.ui.CalculatorScreen
import com.example.calculator.ui.CalculatorViewModel
import com.example.ui.theme.CalculatorTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Calculator", appName)
  }

  @Test
  fun `calculator basic multiplication updates display and equals commits result`() {
    val viewModel = CalculatorViewModel()
    composeTestRule.setContent {
      CalculatorTheme(darkTheme = false) {
        CalculatorScreen(viewModel = viewModel)
      }
    }

    composeTestRule.onNodeWithTag("key_7").performClick()
    composeTestRule.onNodeWithTag("key_multiply").performClick()
    composeTestRule.onNodeWithTag("key_6").performClick()

    composeTestRule.onNodeWithTag("expression_display").assertTextEquals("7×6")
    composeTestRule.onNodeWithTag("live_result_display").assertTextEquals("= 42")

    composeTestRule.onNodeWithTag("key_equals").performClick()
    composeTestRule.onNodeWithTag("expression_display").assertTextEquals("42")
  }
}
