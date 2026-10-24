package com.haseeb.unplug.profile

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.haseeb.unplug.R

@Composable
fun EditProfileScreen(modifier: Modifier = Modifier) =
    Text(text = stringResource(R.string.title_edit_profile), modifier = modifier)
