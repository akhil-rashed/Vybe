package com.vybe.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.vybe.app.ui.*
import com.vybe.app.ui.theme.Brand
import com.vybe.app.ui.theme.VybeTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            VybeTheme(vm.amoled) { Root(vm, resumeTick) }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.onUiStart()
    }

    override fun onStop() {
        vm.onUiStop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

@Composable
fun Root(vm: MainViewModel, resumeTick: Int) {
    val ctx = LocalContext.current
    val audioPerm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE
    fun has(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED

    var tick by remember { mutableIntStateOf(0) }
    val granted = remember(resumeTick, tick) { has(audioPerm) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }

    LaunchedEffect(Unit) {
        val need = ArrayList<String>()
        if (!has(audioPerm)) need.add(audioPerm)
        if (Build.VERSION.SDK_INT >= 33 && !has(Manifest.permission.POST_NOTIFICATIONS)) {
            need.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (need.isNotEmpty()) launcher.launch(need.toTypedArray())
    }
    LaunchedEffect(granted) { if (granted) vm.refresh() }

    if (!granted) {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Vybe", color = Brand.Mint, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(
                "Vybe needs access to the audio files on your device to build your library. Everything stays on your phone.",
                color = Brand.Muted, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { launcher.launch(arrayOf(audioPerm)) },
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Lime, contentColor = Brand.Bg)
            ) { Text("Allow access") }
            TextButton(onClick = {
                ctx.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                )
            }) { Text("Open app settings", color = Brand.Emerald) }
        }
    } else {
        MainShell(vm)
    }
}

@Composable
fun MainShell(vm: MainViewModel) {
    BackHandler(enabled = vm.detail != null) { vm.detail = null }
    BackHandler(enabled = vm.showNow) { vm.showNow = false }
    BackHandler(enabled = vm.showEq) { vm.showEq = false }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                Column {
                    if (vm.currentSong != null) MiniPlayer(vm)
                    VybeNavBar(vm)
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                val d = vm.detail
                if (d != null) DetailScreen(vm, d)
                else when (vm.tab) {
                    0 -> HomeScreen(vm)
                    1 -> LibraryScreen(vm)
                    2 -> SearchScreen(vm)
                    else -> SettingsScreen(vm)
                }
            }
        }
        AnimatedVisibility(
            visible = vm.showNow,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) { NowPlayingScreen(vm) }
        AnimatedVisibility(
            visible = vm.showEq,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) { EqualizerScreen(vm) }
        Dialogs(vm)
    }
}
