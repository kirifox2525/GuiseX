package com.houvven.guise.ui.components.simplify

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import com.houvven.guise.ui.components.miuix.CheckOption
import top.yukonga.miuix.kmp.basic.RadioButton

@Composable
fun <T> SimplifyRadioButton(value: T, state: MutableState<T>) {
    RadioButton(state.value == value, { state.value = value })
}

@Composable
fun SimplifyCheckBox(state: MutableState<Boolean>) {
    CheckOption(state.value, { state.value = !state.value })
}
