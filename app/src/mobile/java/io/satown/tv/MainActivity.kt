package io.satown.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import io.satown.tv.data.DownloadRepository
import io.satown.tv.data.JellyfinRepository
import io.satown.tv.data.JellyfinSession
import io.satown.tv.data.JellyseerrRepository
import io.satown.tv.data.JellyseerrSession
import io.satown.tv.data.MetadataCache
import io.satown.tv.ui.HomeScreen
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import io.satown.tv.ui.HomeUiState
import io.satown.tv.ui.HomeViewModel
import io.satown.tv.ui.LoginScreen
import io.satown.tv.ui.UpdateViewModel
import io.satown.tv.ui.components.UpdateDialog
import io.satown.tv.ui.components.SatownLoadingScreen
import io.satown.tv.ui.theme.SatownMobileTheme

class MainActivity : ComponentActivity() {

    // Android 13+: không có quyền này thì dịch vụ tải vẫn chạy nhưng thông báo bị ẩn khỏi khay.
    private val notificationPermission =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }

    /**
     * Có tải đang chạy thì lên foreground service; lần đầu thì xin quyền thông báo (user vừa bấm tải nên
     * đang ở foreground — đây cũng là lúc duy nhất Android 12+ cho phép khởi động foreground service).
     */
    private fun askNotificationPermissionOnFirstDownload(repo: DownloadRepository) {
        lifecycleScope.launch {
            repo.activeCount.collect { count ->
                if (count <= 0) return@collect
                if (android.os.Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                ) notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                // runCatching: bị từ chối khởi động từ nền thì tải vẫn chạy được, chỉ không có bảo vệ
                runCatching { DownloadService.start(applicationContext) }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val session = JellyfinSession(applicationContext)
        val repo = JellyfinRepository(session)
        val cache = MetadataCache(applicationContext)
        val seerrSession = JellyseerrSession(applicationContext)
        val seerrRepo = JellyseerrRepository(seerrSession)
        val downloadRepo = DownloadRepository.get(applicationContext)
        DownloadService.Holder.repo = downloadRepo
        askNotificationPermissionOnFirstDownload(downloadRepo)
        val factory = HomeViewModel.Factory(repo, session, cache, seerrRepo, downloadRepo)

        setContent {
            SatownMobileTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val vm: HomeViewModel = viewModel(factory = factory)
                    val isLoggedIn by vm.isLoggedIn.collectAsState()
                    val uiState by vm.uiState.collectAsState()

                    when {
                        !isLoggedIn -> LoginScreen(vm = vm)
                        uiState is HomeUiState.Loading -> SatownLoadingScreen()
                        else -> HomeScreen(vm = vm)
                    }
                    UpdateDialog(viewModel<UpdateViewModel>())
                }
            }
        }
    }
}
