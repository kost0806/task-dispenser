package io.github.kost0806.taskdispenser.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.app.ui.theme.TdRadius
import io.github.kost0806.taskdispenser.app.ui.theme.TdSize

enum class Variant { Primary, Secondary, Ghost, Danger, Link }
enum class Size { Lg, Md, Sm }

/**
 * 버튼. 주 버튼(Primary, 잉크 채움)은 화면에 하나만 (DESIGN.md 원칙 2).
 * 아이콘만 있는 버튼은 만들지 않는다: label 은 필수 (원칙 7). 누르는 영역은 Material 이 48dp 로 넓힌다.
 */
@Composable
fun TdButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: Variant = Variant.Primary,
    size: Size = Size.Md,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    badge: String? = null,
    badgeDescription: String? = null,
) {
    val c = Td.colors
    val shape = if (size == Size.Lg) CircleShape else RoundedCornerShape(TdRadius.md)
    val minHeight = when (size) {
        Size.Lg -> TdSize.controlLg
        Size.Md -> TdSize.controlMd
        Size.Sm -> TdSize.controlSm
    }
    val textStyle = if (size == Size.Lg) Td.type.label.copy(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold) else Td.type.label
    val content: @Composable RowScope.() -> Unit = {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (size == Size.Lg) 22.dp else 18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            label,
            style = if (variant == Variant.Link) textStyle.copy(textDecoration = TextDecoration.Underline) else textStyle,
        )
        if (badge != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                badge,
                style = Td.type.caption.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.surfaceSunken)
                    .padding(horizontal = 6.dp)
                    .semantics { contentDescription = badgeDescription ?: badge },
            )
        }
    }
    val m = modifier.heightIn(min = minHeight)
    when (variant) {
        Variant.Primary -> Button(
            onClick = onClick, modifier = m, enabled = enabled, shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = c.ink, contentColor = c.inkInverse,
                disabledContainerColor = c.ink.copy(alpha = 0.45f), disabledContentColor = c.inkInverse.copy(alpha = 0.8f),
            ),
            contentPadding = PaddingValues(horizontal = 20.dp),
            content = content,
        )
        Variant.Secondary, Variant.Danger -> {
            val tint = if (variant == Variant.Danger) c.danger else c.ink
            OutlinedButton(
                onClick = onClick, modifier = m, enabled = enabled, shape = shape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = tint, disabledContentColor = tint.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, if (variant == Variant.Danger) c.danger else c.lineStrong),
                contentPadding = PaddingValues(horizontal = 16.dp),
                content = content,
            )
        }
        Variant.Ghost, Variant.Link -> TextButton(
            onClick = onClick, modifier = m, enabled = enabled, shape = shape,
            colors = ButtonDefaults.textButtonColors(contentColor = if (variant == Variant.Link) c.inkMuted else c.ink),
            contentPadding = PaddingValues(horizontal = if (variant == Variant.Link) 4.dp else 12.dp),
            content = content,
        )
    }
}
