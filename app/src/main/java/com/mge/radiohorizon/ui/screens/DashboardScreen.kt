package com.mge.radiohorizon.ui.screens

import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mge.radiohorizon.ui.theme.*
import com.mge.radiohorizon.ui.viewmodel.RadioViewModel
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: RadioViewModel,
    playingStation: RadioStation?,
    isBuffering: Boolean,
    onStationSelect: (RadioStation) -> Unit,
    onSettingsClick: () -> Unit
) {
    val globeStations by viewModel.globeStations.collectAsState()
    val isScanningMode by viewModel.isScanning.collectAsState()
    val globeQuality by viewModel.globeQuality.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.loadGlobeData()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF070709)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
        ) {
            // Premium Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "RADIO",
                        style = MetaSm.copy(color = Color(0xFF00FF7F), letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Horizon Explorer",
                        style = TitleLg.copy(color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    )
                }
                
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable { onSettingsClick() }
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Settings, 
                        contentDescription = "Settings", 
                        tint = Color.White.copy(alpha = 0.4f), 
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // 3D Globe Explorer
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(48.dp))
                    .background(Color(0xFF070709))
            ) {
                val context = LocalContext.current
                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                val currentStations by rememberUpdatedState(globeStations)
                val currentOnStationSelect by rememberUpdatedState(onStationSelect)
                val currentQuality by rememberUpdatedState(globeQuality)
                
                val signalDataRef = remember { java.util.concurrent.atomic.AtomicReference("[]") }
                var isWebViewLoaded by remember { mutableStateOf(false) }

                val webView = remember {
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = true
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        
                        addJavascriptInterface(object : Any() {
                            @JavascriptInterface
                            fun onPointClick(id: String) {
                                scope.launch(Dispatchers.Main) {
                                    val station = currentStations.find { it.stationuuid == id }
                                    if (station != null) {
                                        currentOnStationSelect(station)
                                    }
                                }
                            }
                            @JavascriptInterface
                            fun onGlobeReady() {
                                isWebViewLoaded = true
                            }
                            @JavascriptInterface
                            fun getSignalData(): String {
                                return signalDataRef.get()
                            }
                        }, "AndroidInterface")
                        
                        val res = when(currentQuality) {
                            "low" -> 6
                            "medium" -> 16
                            else -> 32
                        }
                        val isHighQuality = currentQuality == "high"

                        val html = """
                            <!DOCTYPE html>
                            <html>
                            <head>
                                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
                                <style> 
                                    body { margin: 0; padding: 0; background-color: transparent; overflow: hidden; width: 100vw; height: 100vh; } 
                                    #globeViz { width: 100%; height: 100%; }
                                </style>
                                <script src="https://unpkg.com/three"></script>
                                <script src="https://unpkg.com/globe.gl"></script>
                            </head>
                            <body>
                            <div id="globeViz"></div>
                            <script>
                                 let world;
                                function init() {
                                    try {
                                        const res = $res;
                                        const isHighRes = $isHighQuality;
                                        
                                        world = Globe()(document.getElementById('globeViz'))
                                            .globeImageUrl('https://unpkg.com/three-globe/example/img/earth-blue-marble.jpg')
                                            .backgroundColor('rgba(0,0,0,0)')
                                            .showAtmosphere(true)
                                            .atmosphereColor('#00FF7F')
                                            .atmosphereAltitude(0.15)
                                            .pointOfView({ lat: 20, lng: 78, altitude: 2.5 })
                                            .pointAltitude(0.01)
                                            .pointRadius(0.12)
                                            .pointColor(() => '#00FF7F')
                                            .pointResolution(res)
                                            .pointLabel('name')
                                            .pointLat('lat')
                                            .pointLng('lng');
                                            
                                        if (isHighRes) {
                                            world.bumpImageUrl('https://unpkg.com/three-globe/example/img/earth-topology.png');
                                            world.onZoom(pov => {
                                                const baseRadius = 0.05;
                                                const dynamicRadius = baseRadius * pov.altitude;
                                                const finalRadius = Math.max(0.02, Math.min(0.2, dynamicRadius));
                                                world.pointRadius(finalRadius);
                                            });
                                        }

                                        world.controls().enableDamping = true;
                                        world.controls().dampingFactor = 0.05;
                                        world.controls().rotateSpeed = 0.5;
                                        
                                        if (window.AndroidInterface) {
                                            window.AndroidInterface.onGlobeReady();
                                        }
                                    } catch(e) { document.body.innerHTML = e.message; }
                                }
                            
                                function syncSignals() {
                                    if (!world || !window.AndroidInterface) {
                                        setTimeout(syncSignals, 500);
                                        return;
                                    }
                                    const jsonStr = window.AndroidInterface.getSignalData();
                                    const data = JSON.parse(jsonStr);
                                    world.pointsData(data).onPointClick((point) => { window.AndroidInterface.onPointClick(point.id); });
                                }
                                window.onload = init;
                            </script>
                            </body>
                            </html>
                        """.trimIndent()
                        loadDataWithBaseURL("https://localhost", html, "text/html", "UTF-8", null)
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        when (event) {
                            androidx.lifecycle.Lifecycle.Event.ON_RESUME -> webView.onResume()
                            androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> webView.onPause()
                            else -> {}
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)

                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        webView.stopLoading()
                        webView.loadUrl("about:blank")
                        webView.clearHistory()
                        webView.removeAllViews()
                        webView.destroy()
                    }
                }

                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize()
                )

                // Update signalJson and trigger sync
                LaunchedEffect(globeStations, isWebViewLoaded) {
                    if (globeStations.isNotEmpty() && isWebViewLoaded) {
                        val safeJson = withContext(Dispatchers.Default) {
                            // Only process top 1000 stations for performance
                            val filteredStations = globeStations.take(1000)
                            val jsonArray = JSONArray()
                            filteredStations.forEach {
                                val obj = JSONObject()
                                obj.put("id", it.stationuuid)
                                obj.put("lat", it.lat)
                                obj.put("lng", it.lng)
                                obj.put("name", it.name)
                                jsonArray.put(obj)
                            }
                            jsonArray.toString()
                        }
                        
                        if (signalDataRef.get() != safeJson) {
                            signalDataRef.set(safeJson)
                            webView.evaluateJavascript("syncSignals()", null) 
                        }
                    }
                }
                
                // Loading Overlay (Only if no stations yet)
                if (globeStations.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFF00FF7F), strokeWidth = 2.dp)
                    }
                }
                
                // Glass Overlay: Top Control Info
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = Color(0xFF00FF7F).copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PINCH TO LOCATE SIGNALS", style = MetaSm.copy(color = Color.White.copy(alpha = 0.4f), letterSpacing = 1.sp))
                    }
                }
                
                // Glass Overlay: Signal Status
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 32.dp, end = 32.dp, top = 32.dp, bottom = 140.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(24.dp)
                ) {
                    Text(
                        "SIGNAL ANALYZER", 
                        style = MetaSm.copy(color = Color(0xFF00FF7F).copy(alpha = 0.7f), letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        if (isScanningMode) "SCANNING GLOBAL FREQUENCIES..." 
                        else if (isBuffering) "STABILIZING CONNECTION..." 
                        else if (playingStation != null) "OSCILLATING: ${playingStation.name.uppercase()}" 
                        else if (globeStations.isEmpty()) "INITIALIZING SIGNAL ARRAY..."
                        else "READY - SELECT NODE ON GLOBE", 
                        style = TitleMd.copy(
                            color = Color.White, 
                            fontSize = 14.sp, 
                            fontWeight = FontWeight.Medium
                        )
                    )
                    
                    if (globeStations.isNotEmpty() || isScanningMode) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { if (isScanningMode) 0.3f else 1f },
                            modifier = Modifier.fillMaxWidth(0.6f).height(2.dp).clip(CircleShape),
                            color = Color(0xFF00FF7F),
                            trackColor = Color.White.copy(alpha = 0.1f)
                        )
                        if (globeStations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "${globeStations.size} ACTIVE NODES MAPED", 
                                style = MetaSm.copy(color = Color.White.copy(alpha = 0.4f), fontSize = 9.sp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "FOR FULL LIST VISIT STATION SECTIONS", 
                                style = MetaSm.copy(color = Color(0xFF00FF7F).copy(alpha = 0.4f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(110.dp))
        }
    }
}

