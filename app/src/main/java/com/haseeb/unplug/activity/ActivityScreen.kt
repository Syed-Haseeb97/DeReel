package com.haseeb.unplug.activity

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.haseeb.unplug.R

@Composable
fun ActivityScreen(modifier: Modifier = Modifier) = Text(text = stringResource(R.string.tab_activity), modifier = modifier)
