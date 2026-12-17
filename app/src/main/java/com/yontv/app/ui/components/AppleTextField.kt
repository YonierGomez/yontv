package com.yontv.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.yontv.app.ui.theme.AppleColors
import com.yontv.app.ui.theme.AppleType
import com.yontv.app.ui.theme.LocalDimens

@Composable
fun AppleTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onDone: (() -> Unit)? = null,
    password: Boolean = false,
) {
    val dimens = LocalDimens.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(if (dimens.isTv) 12.dp else 10.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = AppleType.body(dimens.body * 1.05f),
        cursorBrush = SolidColor(AppleColors.Blue),
        interactionSource = interaction,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (password) keyboardOptions.copy(keyboardType = KeyboardType.Password, autoCorrectEnabled = false) else keyboardOptions,
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }, onSearch = { onDone?.invoke() }, onGo = { onDone?.invoke() }),
        modifier = modifier
            .clip(shape)
            .background(if (focused) AppleColors.Elevated3 else AppleColors.Elevated2)
            .border(if (focused && dimens.isTv) 2.dp else 0.dp, if (focused && dimens.isTv) Color.White else Color.Transparent, shape),
        decorationBox = { inner ->
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = if (dimens.isTv) 12.dp else 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = AppleColors.SecondaryLabel, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Box {
                    if (value.isEmpty()) {
                        Text(placeholder, style = AppleType.body(dimens.body * 1.05f, AppleColors.TertiaryLabel), maxLines = 1)
                    }
                    inner()
                }
            }
        },
    )
}
