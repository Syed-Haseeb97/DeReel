package com.haseeb.unplug.feed

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.haseeb.unplug.R

@Composable
fun FeedScreen(modifier: Modifier = Modifier) = Text(text = stringResource(R.string.title_feed), modifier = modifier)
