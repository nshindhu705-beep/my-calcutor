package com.example.calculator.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.model.AngleUnit

@Composable
fun DisplayPanel(
  formattedExpression: String,
  liveResult: String,
  errorMessage: String?,
  angleUnit: AngleUnit,
  isScientificMode: Boolean,
  isInverseMode: Boolean,
  justEvaluated: Boolean,
  onToggleAngleUnit: () -> Unit,
  onCopyResult: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val exprScrollState = rememberScrollState()
  val dotColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)

  LaunchedEffect(formattedExpression) {
    exprScrollState.animateScrollTo(exprScrollState.maxValue)
  }

  val copyableText =
    when {
      liveResult.isNotEmpty() -> liveResult.replace(",", "")
      justEvaluated && formattedExpression.isNotEmpty() -> formattedExpression.replace(",", "")
      else -> null
    }

  val exprLength = formattedExpression.length
  val expressionFontSize =
    when {
      exprLength <= 10 -> 50.sp
      exprLength <= 16 -> 40.sp
      exprLength <= 24 -> 32.sp
      else -> 26.sp
    }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .drawBehind {
            val step = 18.dp.toPx()
            var x = step
            while (x < size.width) {
              var y = step
              while (y < size.height) {
                drawCircle(color = dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
                y += step
              }
              x += step
            }
          }
          .padding(horizontal = 20.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Status indicator strip inside instrument screen
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .testTag("angle_unit_chip")
                .clickable(onClick = onToggleAngleUnit),
            shape = RoundedCornerShape(8.dp),
            color =
              if (isScientificMode) MaterialTheme.colorScheme.secondaryContainer
              else MaterialTheme.colorScheme.surfaceContainerHigh,
          ) {
            Text(
              text =
                if (angleUnit == AngleUnit.DEG) stringResource(R.string.angle_deg)
                else stringResource(R.string.angle_rad),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              style = MaterialTheme.typography.labelMedium,
              color =
                if (isScientificMode) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (isInverseMode && isScientificMode) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text = stringResource(R.string.inv_label),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }

        if (copyableText != null) {
          IconButton(
            onClick = { onCopyResult(copyableText) },
            modifier = Modifier.size(48.dp).testTag("copy_result_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.ContentCopy,
              contentDescription = stringResource(R.string.cd_copy_result),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        } else {
          Spacer(modifier = Modifier.size(48.dp))
        }
      }

      // Main expression & live result area
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Bottom,
      ) {
        Box(
          modifier = Modifier.fillMaxWidth().horizontalScroll(exprScrollState),
          contentAlignment = Alignment.CenterEnd,
        ) {
          Text(
            text = formattedExpression.ifEmpty { "0" },
            modifier = Modifier.testTag("expression_display"),
            color =
              if (formattedExpression.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
              else MaterialTheme.colorScheme.onSurface,
            style =
              MaterialTheme.typography.displayLarge.copy(
                fontSize = expressionFontSize,
                lineHeight = expressionFontSize * 1.12f,
                fontWeight = if (justEvaluated) FontWeight.Bold else FontWeight.SemiBold,
              ),
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        AnimatedContent(
          targetState = Pair(errorMessage, liveResult),
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "live_result_anim",
        ) { (error, result) ->
          when {
            error != null -> {
              Text(
                text = error,
                modifier = Modifier.fillMaxWidth().testTag("error_display"),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            result.isNotEmpty() -> {
              Text(
                text = "= $result",
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .testTag("live_result_display")
                    .clickable { onCopyResult(result.replace(",", "")) },
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            else -> {
              Spacer(modifier = Modifier.height(32.dp))
            }
          }
        }
      }
    }
  }
}
