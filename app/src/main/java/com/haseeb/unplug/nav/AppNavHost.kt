package com.haseeb.unplug.nav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.haseeb.unplug.app.AppContainer
import com.haseeb.unplug.auth.AuthViewModel
import com.haseeb.unplug.auth.AuthViewModelFactory
import com.haseeb.unplug.auth.SignInScreen
import com.haseeb.unplug.core.ui.UiState
import com.haseeb.unplug.R

private data class Tab(val labelRes: Int, val route: Any, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private val tabs = listOf(
    Tab(R.string.tab_home, HomeRoute, Icons.Default.Home),
    Tab(R.string.tab_search, SearchRoute, Icons.Default.Search),
    Tab(R.string.tab_post, PostRoute, Icons.Default.AddCircle),
    Tab(R.string.tab_activity, ActivityRoute, Icons.Default.Notifications),
    Tab(R.string.tab_profile, ProfileRoute, Icons.Default.Person),
)

@Composable
fun AppNavHost(container: AppContainer, modifier: Modifier = Modifier) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val showTabs = tabs.any { entry?.destination?.hasRoute(it.route::class) == true }
    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showTabs) NavigationBar {
                tabs.forEach { tab ->
                    val selected = entry?.destination?.hasRoute(tab.route::class) == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { nav.navigate(tab.route) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = AuthRoute,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            composable<AuthRoute> {
                val vm: AuthViewModel = viewModel(factory = AuthViewModelFactory(container.authRepository))
                val state by vm.state.collectAsState()
                LaunchedEffect(state) {
                    if ((state as? UiState.Content)?.data?.authenticated == true) nav.navigate(HomeRoute) { popUpTo<AuthRoute> { inclusive = true } }
                }
                SignInScreen(state, vm)
            }
            composable<HomeRoute> { Placeholder(R.string.tab_home) }
            composable<SearchRoute> { Placeholder(R.string.tab_search) }
            composable<PostRoute> { Placeholder(R.string.tab_post) }
            composable<ActivityRoute> { Placeholder(R.string.tab_activity) }
            composable<ProfileRoute> { Placeholder(R.string.tab_profile) }
        }
    }
}

@Composable
private fun Placeholder(titleRes: Int) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(stringResource(titleRes))
    }
}
