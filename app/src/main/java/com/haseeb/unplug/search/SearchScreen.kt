package com.haseeb.unplug.search

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.haseeb.unplug.R

@Composable
fun SearchScreen(modifier: Modifier = Modifier) = Text(text = stringResource(R.string.tab_search), modifier = modifier)
