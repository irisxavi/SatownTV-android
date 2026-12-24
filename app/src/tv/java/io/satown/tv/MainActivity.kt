package io.satown.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import io.satown.tv.data.JellyfinRepository
import io.satown.tv.data.JellyfinSession
import io.satown.tv.data.MetadataCache
import io.satown.tv.ui.HomeScreen
import io.satown.tv.ui.HomeViewModel
import io.satown.tv.ui.LoginScreen
import io.satown.tv.ui.UpdateViewModel
import io.satown.tv.ui.components.UpdateDialog
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.SatownTvTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalTvMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val session = JellyfinSession(applicationContext)
        val repo = JellyfinRepository(session)
        val cache = MetadataCache(applicationContext)
        val factory = HomeViewModel.Factory(repo, session, cache)

        setContent {
            SatownTvTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    colors = SurfaceDefaults.colors(containerColor = Bg),
                ) {
                    val vm: HomeViewModel = viewModel(factory = factory)
                    val isLoggedIn by vm.isLoggedIn.collectAsState()
                    if (isLoggedIn) {
                        HomeScreen(vm = vm)
                    } else {
                        LoginScreen(vm = vm)
                    }
                    UpdateDialog(viewModel<UpdateViewModel>())
                }
            }
        }
    }
}
