package com.mindmirror.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

// 0 = العربية، 1 = English، 2 = Français
var lang by mutableIntStateOf(0)

fun tr(ar: String, en: String, fr: String) = when (lang) {
    1 -> en
    2 -> fr
    else -> ar
}
