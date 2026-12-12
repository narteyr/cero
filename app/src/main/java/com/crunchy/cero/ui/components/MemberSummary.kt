package com.crunchy.cero.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.crunchy.cero.R

@Composable
fun memberSummary(names: List<String>): String = when (names.size) {
    0 -> stringResource(R.string.members_just_you)
    1 -> stringResource(R.string.members_you_and_one, names[0])
    else -> stringResource(R.string.members_you_and_many, names.dropLast(1).joinToString(", "), names.last())
}
