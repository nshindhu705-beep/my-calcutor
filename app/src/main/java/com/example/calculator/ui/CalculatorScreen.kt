package com.example.calculator.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.calculator.model.CalculatorUiState
import com.example.calculator.model.ThemeMode
import com.example.calculator.ui.components.CalculatorKey
import com.example.calculator.ui.components.DisplayPanel
import com.example.calculator.ui.components.HistoryTapeContent
import com.example.calculator.ui.components.KeyStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
  viewModel: CalculatorViewModel,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val clipboardManager = LocalClipboardManager.current
  val context = LocalContext.current
  var showHistorySheet by remember { mutableStateOf(false) }

  val onCopyResult: (String) -> Unit = { value ->
    clipboardManager.setText(AnnotatedString(value))
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(
        message = context.getString(R.string.copied_to_clipboard, value),
      )
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 14.dp, vertical = 8.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      val isWideTablet = maxWidth >= 840.dp
      val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp

      if (isWideTablet) {
        // Two-pane tablet layout: Calculator + Persistent History Tape
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Column(
            modifier = Modifier.weight(0.64f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CalculatorTopBar(
              state = state,
              showHistoryAction = false,
              showScientificToggle = false,
              onToggleScientific = viewModel::onToggleScientific,
              onOpenHistory = { showHistorySheet = true },
              onCycleTheme = viewModel::onCycleThemeMode,
            )

            DisplayPanel(
              formattedExpression = viewModel.formatExpressionForDisplay(state.expression),
              liveResult = state.liveResult,
              errorMessage = state.errorMessage,
              angleUnit = state.angleUnit,
              isScientificMode = true,
              isInverseMode = state.isInverseMode,
              justEvaluated = state.justEvaluated,
              onToggleAngleUnit = viewModel::onToggleAngleUnit,
              onCopyResult = onCopyResult,
              modifier = Modifier.weight(0.32f),
            )

            Row(
              modifier = Modifier.weight(0.68f).fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ScientificKeypadGrid(
                isInverseMode = state.isInverseMode,
                viewModel = viewModel,
                modifier = Modifier.weight(0.44f).fillMaxHeight(),
              )
              StandardKeypadGrid(
                viewModel = viewModel,
                modifier = Modifier.weight(0.56f).fillMaxHeight(),
              )
            }
          }

          Surface(
            modifier = Modifier.weight(0.36f).fillMaxHeight(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
          ) {
            HistoryTapeContent(
              history = state.history,
              onSelectResult = viewModel::onSelectHistoryEntry,
              onReuseExpression = viewModel::onReuseHistoryExpression,
              onClearHistory = viewModel::onClearHistory,
            )
          }
        }
      } else if (isCompactLandscape) {
        // Landscape phone layout: Display + Scientific left, Standard Keypad right
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CalculatorTopBar(
            state = state,
            showHistoryAction = true,
            showScientificToggle = false,
            onToggleScientific = viewModel::onToggleScientific,
            onOpenHistory = { showHistorySheet = true },
            onCycleTheme = viewModel::onCycleThemeMode,
          )
          Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(
              modifier = Modifier.weight(0.48f).fillMaxHeight(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              DisplayPanel(
                formattedExpression = viewModel.formatExpressionForDisplay(state.expression),
                liveResult = state.liveResult,
                errorMessage = state.errorMessage,
                angleUnit = state.angleUnit,
                isScientificMode = true,
                isInverseMode = state.isInverseMode,
                justEvaluated = state.justEvaluated,
                onToggleAngleUnit = viewModel::onToggleAngleUnit,
                onCopyResult = onCopyResult,
                modifier = Modifier.weight(0.45f),
              )
              ScientificKeypadGrid(
                isInverseMode = state.isInverseMode,
                viewModel = viewModel,
                modifier = Modifier.weight(0.55f).fillMaxWidth(),
              )
            }
            StandardKeypadGrid(
              viewModel = viewModel,
              modifier = Modifier.weight(0.52f).fillMaxHeight(),
            )
          }
        }
      } else {
        // Portrait phone / medium layout
        Column(
          modifier = Modifier.widthIn(max = 560.dp).fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CalculatorTopBar(
            state = state,
            showHistoryAction = true,
            showScientificToggle = true,
            onToggleScientific = viewModel::onToggleScientific,
            onOpenHistory = { showHistorySheet = true },
            onCycleTheme = viewModel::onCycleThemeMode,
          )

          DisplayPanel(
            formattedExpression = viewModel.formatExpressionForDisplay(state.expression),
            liveResult = state.liveResult,
            errorMessage = state.errorMessage,
            angleUnit = state.angleUnit,
            isScientificMode = state.isScientificExpanded,
            isInverseMode = state.isInverseMode,
            justEvaluated = state.justEvaluated,
            onToggleAngleUnit = viewModel::onToggleAngleUnit,
            onCopyResult = onCopyResult,
            modifier = Modifier.weight(0.32f),
          )

          val sciPanelHeight = (this@BoxWithConstraints.maxHeight * 0.23f).coerceIn(156.dp, 188.dp)
          AnimatedVisibility(
            visible = state.isScientificExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            ScientificKeypadCompactPanel(
              isInverseMode = state.isInverseMode,
              viewModel = viewModel,
              modifier = Modifier.fillMaxWidth().height(sciPanelHeight),
            )
          }

          StandardKeypadGrid(
            viewModel = viewModel,
            modifier = Modifier.weight(0.68f),
          )
        }
      }
    }
  }

  if (showHistorySheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showHistorySheet = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      HistoryTapeContent(
        history = state.history,
        onSelectResult = { entry ->
          viewModel.onSelectHistoryEntry(entry)
          showHistorySheet = false
        },
        onReuseExpression = { entry ->
          viewModel.onReuseHistoryExpression(entry)
          showHistorySheet = false
        },
        onClearHistory = viewModel::onClearHistory,
        modifier = Modifier.padding(bottom = 24.dp),
      )
    }
  }
}

@Composable
private fun CalculatorTopBar(
  state: CalculatorUiState,
  showHistoryAction: Boolean,
  showScientificToggle: Boolean,
  onToggleScientific: () -> Unit,
  onOpenHistory: () -> Unit,
  onCycleTheme: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().height(48.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (showScientificToggle) {
      Surface(
        modifier =
          Modifier
            .clip(RoundedCornerShape(14.dp))
            .testTag("toggle_scientific_button")
            .clickable(onClick = onToggleScientific),
        shape = RoundedCornerShape(14.dp),
        color =
          if (state.isScientificExpanded) MaterialTheme.colorScheme.secondaryContainer
          else MaterialTheme.colorScheme.surfaceContainerHigh,
        border =
          BorderStroke(
            1.dp,
            if (state.isScientificExpanded) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
          ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Functions,
            contentDescription = stringResource(R.string.cd_scientific_mode),
            tint =
              if (state.isScientificExpanded) MaterialTheme.colorScheme.onSecondaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text =
              if (state.isScientificExpanded) stringResource(R.string.mode_scientific)
              else stringResource(R.string.mode_standard),
            style = MaterialTheme.typography.labelLarge,
            color =
              if (state.isScientificExpanded) MaterialTheme.colorScheme.onSecondaryContainer
              else MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    } else {
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 4.dp),
      )
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (showHistoryAction) {
        IconButton(
          onClick = onOpenHistory,
          modifier = Modifier.size(48.dp).testTag("history_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = stringResource(R.string.cd_history),
            tint =
              if (state.history.isNotEmpty()) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      IconButton(
        onClick = onCycleTheme,
        modifier = Modifier.size(48.dp).testTag("theme_toggle_button"),
      ) {
        val icon =
          when (state.themeMode) {
            ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
            ThemeMode.DARK -> Icons.Outlined.DarkMode
            ThemeMode.LIGHT -> Icons.Outlined.LightMode
          }
        Icon(
          imageVector = icon,
          contentDescription = stringResource(R.string.cd_theme_toggle),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun ScientificKeypadCompactPanel(
  isInverseMode: Boolean,
  viewModel: CalculatorViewModel,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    val gap = 6.dp
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = "INV",
        style = if (isInverseMode) KeyStyle.SCIENTIFIC_ACTIVE else KeyStyle.SCIENTIFIC,
        testTag = "key_inv",
        onClick = viewModel::onToggleInverseMode,
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = if (isInverseMode) "sin⁻¹" else "sin",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_sin",
        onClick = { viewModel.onFunction(if (isInverseMode) "asin" else "sin") },
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = if (isInverseMode) "cos⁻¹" else "cos",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_cos",
        onClick = { viewModel.onFunction(if (isInverseMode) "acos" else "cos") },
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = if (isInverseMode) "tan⁻¹" else "tan",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_tan",
        onClick = { viewModel.onFunction(if (isInverseMode) "atan" else "tan") },
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "π",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_pi",
        onClick = { viewModel.onConstant("π") },
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = if (isInverseMode) "eˣ" else "ln",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_ln",
        onClick = {
          if (isInverseMode) viewModel.onFunction("exp") else viewModel.onFunction("ln")
        },
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = if (isInverseMode) "10ˣ" else "log",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_log",
        onClick = {
          if (isInverseMode) {
            viewModel.onDigit("1")
            viewModel.onDigit("0")
            viewModel.onOperator("^")
          } else {
            viewModel.onFunction("log")
          }
        },
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = if (isInverseMode) "x²" else "√",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_sqrt",
        onClick = {
          if (isInverseMode) viewModel.onSquare() else viewModel.onFunction("√")
        },
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "xʸ",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_pow",
        onClick = { viewModel.onOperator("^") },
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "e",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_e",
        onClick = { viewModel.onConstant("e") },
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = "(",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_lparen",
        onClick = viewModel::onOpenParen,
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = ")",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_rparen",
        onClick = viewModel::onCloseParen,
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "n!",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_factorial",
        onClick = viewModel::onFactorial,
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "1/x",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_reciprocal",
        onClick = viewModel::onReciprocal,
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "|x|",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_abs",
        onClick = { viewModel.onFunction("abs") },
        cornerRadius = 14,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
  }
}

@Composable
private fun ScientificKeypadGrid(
  isInverseMode: Boolean,
  viewModel: CalculatorViewModel,
  modifier: Modifier = Modifier,
) {
  val gap = 8.dp
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = "INV",
        style = if (isInverseMode) KeyStyle.SCIENTIFIC_ACTIVE else KeyStyle.SCIENTIFIC,
        testTag = "key_inv",
        onClick = viewModel::onToggleInverseMode,
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "(",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_lparen",
        onClick = viewModel::onOpenParen,
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = ")",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_rparen",
        onClick = viewModel::onCloseParen,
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = if (isInverseMode) "sin⁻¹" else "sin",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_sin",
        onClick = { viewModel.onFunction(if (isInverseMode) "asin" else "sin") },
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = if (isInverseMode) "cos⁻¹" else "cos",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_cos",
        onClick = { viewModel.onFunction(if (isInverseMode) "acos" else "cos") },
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = if (isInverseMode) "tan⁻¹" else "tan",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_tan",
        onClick = { viewModel.onFunction(if (isInverseMode) "atan" else "tan") },
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = if (isInverseMode) "eˣ" else "ln",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_ln",
        onClick = {
          if (isInverseMode) viewModel.onFunction("exp") else viewModel.onFunction("ln")
        },
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = if (isInverseMode) "10ˣ" else "log",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_log",
        onClick = {
          if (isInverseMode) {
            viewModel.onDigit("1")
            viewModel.onDigit("0")
            viewModel.onOperator("^")
          } else {
            viewModel.onFunction("log")
          }
        },
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = if (isInverseMode) "x²" else "√",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_sqrt",
        onClick = {
          if (isInverseMode) viewModel.onSquare() else viewModel.onFunction("√")
        },
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = "π",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_pi",
        onClick = { viewModel.onConstant("π") },
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "e",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_e",
        onClick = { viewModel.onConstant("e") },
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "xʸ",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_pow",
        onClick = { viewModel.onOperator("^") },
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = "n!",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_factorial",
        onClick = viewModel::onFactorial,
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "1/x",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_reciprocal",
        onClick = viewModel::onReciprocal,
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "|x|",
        style = KeyStyle.SCIENTIFIC,
        testTag = "key_abs",
        onClick = { viewModel.onFunction("abs") },
        cornerRadius = 16,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
  }
}

@Composable
private fun StandardKeypadGrid(
  viewModel: CalculatorViewModel,
  modifier: Modifier = Modifier,
) {
  val gap = 10.dp
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(gap),
  ) {
    // Row 1: AC, (), %, ÷
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = "AC",
        style = KeyStyle.CLEAR,
        testTag = "key_clear",
        onClick = viewModel::onClear,
        accessibilityLabel = "All clear",
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "( )",
        style = KeyStyle.UTILITY,
        testTag = "key_parentheses",
        onClick = viewModel::onSmartParenthesis,
        accessibilityLabel = "Parentheses",
        fontSize = 19.sp,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "%",
        style = KeyStyle.UTILITY,
        testTag = "key_percent",
        onClick = viewModel::onPercent,
        accessibilityLabel = "Percent",
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "÷",
        style = KeyStyle.OPERATOR,
        testTag = "key_divide",
        onClick = { viewModel.onOperator("÷") },
        accessibilityLabel = "Divide",
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    // Row 2: 7, 8, 9, ×
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = "7",
        style = KeyStyle.DIGIT,
        testTag = "key_7",
        onClick = { viewModel.onDigit("7") },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "8",
        style = KeyStyle.DIGIT,
        testTag = "key_8",
        onClick = { viewModel.onDigit("8") },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "9",
        style = KeyStyle.DIGIT,
        testTag = "key_9",
        onClick = { viewModel.onDigit("9") },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "×",
        style = KeyStyle.OPERATOR,
        testTag = "key_multiply",
        onClick = { viewModel.onOperator("×") },
        accessibilityLabel = "Multiply",
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    // Row 3: 4, 5, 6, −
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = "4",
        style = KeyStyle.DIGIT,
        testTag = "key_4",
        onClick = { viewModel.onDigit("4") },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "5",
        style = KeyStyle.DIGIT,
        testTag = "key_5",
        onClick = { viewModel.onDigit("5") },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "6",
        style = KeyStyle.DIGIT,
        testTag = "key_6",
        onClick = { viewModel.onDigit("6") },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "−",
        style = KeyStyle.OPERATOR,
        testTag = "key_subtract",
        onClick = { viewModel.onOperator("−") },
        accessibilityLabel = "Subtract",
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    // Row 4: 1, 2, 3, +
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = "1",
        style = KeyStyle.DIGIT,
        testTag = "key_1",
        onClick = { viewModel.onDigit("1") },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "2",
        style = KeyStyle.DIGIT,
        testTag = "key_2",
        onClick = { viewModel.onDigit("2") },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "3",
        style = KeyStyle.DIGIT,
        testTag = "key_3",
        onClick = { viewModel.onDigit("3") },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "+",
        style = KeyStyle.OPERATOR,
        testTag = "key_add",
        onClick = { viewModel.onOperator("+") },
        accessibilityLabel = "Add",
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    // Row 5: ±, 0, ., ⌫, = (Wait: 4 columns! Let's put 0, ., ⌫, = and long-press on 0 or ±? Actually let's check!)
    // Better: 4 columns: 0, ., ⌫, = (and ± is easy via − or we can have ± in row 1 or 5? Wait: standard 4x5 Android calculators put:
    // Row 1: AC, (), %, ÷
    // Row 5: 0, ., ⌫, =  (with long-press on ⌫ to clear all, and ± available in scientific or let's check!)
    // Wait: what if someone wants ± in standard mode? Having 0, ., ⌫, = is Google Calculator's exact ergonomic 4-column layout! And `−` at the start or after `(` or `×`/`÷` enters negative directly, PLUS we can add `±` if we want or keep 0, ., ⌫, = which is super clean and familiar! Actually, let's support long-press on `⌫` -> Clear All, and let's check if ± is helpful: in Standard mode, `−` already works as negative sign, and in Row 5 having 4 large keys `0`, `.`, `⌫`, `=` keeps the 4-column symmetry razor sharp!
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      CalculatorKey(
        label = "0",
        style = KeyStyle.DIGIT,
        testTag = "key_0",
        onClick = { viewModel.onDigit("0") },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = ".",
        style = KeyStyle.DIGIT,
        testTag = "key_decimal",
        onClick = viewModel::onDecimalPoint,
        accessibilityLabel = "Decimal point",
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "⌫",
        style = KeyStyle.UTILITY,
        testTag = "key_backspace",
        onClick = viewModel::onBackspace,
        onLongClick = viewModel::onClear,
        icon = Icons.AutoMirrored.Outlined.Backspace,
        accessibilityLabel = stringResource(R.string.cd_backspace),
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalculatorKey(
        label = "=",
        style = KeyStyle.EQUALS,
        testTag = "key_equals",
        onClick = viewModel::onEquals,
        accessibilityLabel = "Equals",
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
  }
}
