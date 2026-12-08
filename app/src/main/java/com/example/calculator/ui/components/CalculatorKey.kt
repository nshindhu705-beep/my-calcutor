package com.example.calculator.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class KeyStyle {
  DIGIT,
  UTILITY,
  CLEAR,
  OPERATOR,
  EQUALS,
  SCIENTIFIC,
  SCIENTIFIC_ACTIVE,
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorKey(
  label: String,
  style: KeyStyle,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: (() -> Unit)? = null,
  icon: ImageVector? = null,
  accessibilityLabel: String = label,
  fontSize: TextUnit? = null,
  cornerRadius: Int = 22,
) {
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.93f else 1f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
      label = "key_scale",
    )

  val containerColor: Color
  val contentColor: Color
  val borderColor: Color?

  when (style) {
    KeyStyle.DIGIT -> {
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      contentColor = MaterialTheme.colorScheme.onSurface
      borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    KeyStyle.UTILITY -> {
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
      contentColor = MaterialTheme.colorScheme.onSurface
      borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    }
    KeyStyle.CLEAR -> {
      containerColor = MaterialTheme.colorScheme.errorContainer
      contentColor = MaterialTheme.colorScheme.error
      borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
    }
    KeyStyle.OPERATOR -> {
      containerColor = MaterialTheme.colorScheme.primaryContainer
      contentColor = MaterialTheme.colorScheme.onPrimaryContainer
      borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    }
    KeyStyle.EQUALS -> {
      containerColor = MaterialTheme.colorScheme.primary
      contentColor = MaterialTheme.colorScheme.onPrimary
      borderColor = null
    }
    KeyStyle.SCIENTIFIC -> {
      containerColor = MaterialTheme.colorScheme.surfaceContainer
      contentColor = MaterialTheme.colorScheme.onSurfaceVariant
      borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }
    KeyStyle.SCIENTIFIC_ACTIVE -> {
      containerColor = MaterialTheme.colorScheme.secondaryContainer
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer
      borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
    }
  }

  val shape = RoundedCornerShape(cornerRadius.dp)
  val resolvedFontSize =
    fontSize
      ?: when (style) {
        KeyStyle.OPERATOR,
        KeyStyle.EQUALS -> 28.sp
        KeyStyle.SCIENTIFIC,
        KeyStyle.SCIENTIFIC_ACTIVE -> 15.sp
        KeyStyle.CLEAR,
        KeyStyle.UTILITY -> 21.sp
        KeyStyle.DIGIT -> 25.sp
      }

  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(shape)
        .testTag(testTag)
        .semantics { contentDescription = accessibilityLabel }
        .combinedClickable(
          interactionSource = interactionSource,
          indication = ripple(bounded = true),
          role = Role.Button,
          onClick = {
            haptic.performHapticFeedback(
              if (style == KeyStyle.EQUALS) HapticFeedbackType.LongPress
              else HapticFeedbackType.TextHandleMove,
            )
            onClick()
          },
          onLongClick =
            onLongClick?.let { longAction ->
              {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                longAction()
              }
            },
        ),
    shape = shape,
    color = containerColor,
    contentColor = contentColor,
    border = borderColor?.let { BorderStroke(1.dp, it) },
    tonalElevation = if (style == KeyStyle.DIGIT) 1.dp else 0.dp,
  ) {
    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = accessibilityLabel,
          tint = contentColor,
        )
      } else {
        Text(
          text = label,
          color = contentColor,
          fontSize = resolvedFontSize,
          fontWeight =
            when (style) {
              KeyStyle.EQUALS,
              KeyStyle.OPERATOR,
              KeyStyle.CLEAR -> FontWeight.SemiBold
              KeyStyle.SCIENTIFIC,
              KeyStyle.SCIENTIFIC_ACTIVE -> FontWeight.Medium
              else -> FontWeight.Medium
            },
          style = MaterialTheme.typography.titleLarge,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Clip,
        )
      }
    }
  }
}
