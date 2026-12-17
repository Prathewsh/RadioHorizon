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
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
    val hopMode by viewModel.hopMode.collectAsState()
    val globeGlow by viewModel.globeGlow.collectAsState()
    val stationWeather by viewModel.stationWeather.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.loadGlobeData()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF03050A)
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
                        text = "RADIO HORIZON",
                        style = MetaSm.copy(color = Color(0xFF00FF7F), letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Explorer",
                        style = TitleLg.copy(color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    )
                    if (globeQuality == "high") {
                        Text(
                            text = "High Fidelity mode enabled",
                            style = MetaSm.copy(color = Color(0xFF00FF7F), fontWeight = FontWeight.Medium)
                        )
                    }
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E1E24))
                            .clickable { viewModel.playRandomStation() },
                        contentAlignment = Alignment.Center
                    ) {
                        ShuffleIcon(
                            tint = Color(0xFF00FF7F),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E1E24))
                            .clickable { onSettingsClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // 3D Globe Explorer
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF03050A))
            ) {
                val context = LocalContext.current
                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                val currentStations by rememberUpdatedState(globeStations)
                val currentOnStationSelect by rememberUpdatedState(onStationSelect)
                val currentQuality by rememberUpdatedState(globeQuality)
                
                val signalDataRef = remember { java.util.concurrent.atomic.AtomicReference("[]") }
                val arcDataRef = remember { java.util.concurrent.atomic.AtomicReference("[]") }
                val ringDataRef = remember { java.util.concurrent.atomic.AtomicReference("[]") }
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
                                scope.launch(Dispatchers.Main) {
                                    isWebViewLoaded = true
                                }
                            }
                            @JavascriptInterface
                            fun getSignalData(): String {
                                return signalDataRef.get()
                            }
                            @JavascriptInterface
                            fun getArcData(): String {
                                return arcDataRef.get()
                            }
                            @JavascriptInterface
                            fun getRingData(): String {
                                return ringDataRef.get()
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
                                    body {
                                        margin: 0; padding: 0;
                                        background-color: #03050a;
                                        background-image:
                                            radial-gradient(1px 1px at 12% 18%, rgba(255, 255, 255, 0.7), transparent),
                                            radial-gradient(1px 1px at 28% 72%, rgba(255, 255, 255, 0.55), transparent),
                                            radial-gradient(1.5px 1.5px at 45% 32%, rgba(200, 225, 255, 0.65), transparent),
                                            radial-gradient(1px 1px at 63% 84%, rgba(255, 255, 255, 0.5), transparent),
                                            radial-gradient(1.5px 1.5px at 78% 24%, rgba(255, 255, 255, 0.75), transparent),
                                            radial-gradient(1px 1px at 89% 61%, rgba(200, 225, 255, 0.55), transparent),
                                            radial-gradient(circle at 20% 20%, rgba(16, 32, 68, 0.28) 0%, transparent 45%),
                                            radial-gradient(circle at 80% 75%, rgba(10, 42, 36, 0.2) 0%, transparent 50%);
                                        overflow: hidden; width: 100vw; height: 100vh;
                                    }
                                    #starsBg { position: fixed; inset: 0; width: 100%; height: 100%; pointer-events: none; z-index: 0; }
                                    #globeViz { position: relative; width: 100%; height: 100%; z-index: 1; }
                                </style>
                                <script src="https://unpkg.com/three"></script>
                                <script src="https://unpkg.com/globe.gl"></script>
                            </head>
                            <body>
                            <canvas id="starsBg"></canvas>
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
                                            .showAtmosphere(${if (globeGlow) "true" else "false"})
                                            .atmosphereColor('#00FF7F')
                                            .atmosphereAltitude(0.18)
                                            .pointOfView({ lat: 20, lng: 78, altitude: 2.5 })
                                            .pointAltitude(0.01)
                                            .pointRadius(0.12)
                                            .pointColor(() => '#00FF7F')
                                            .pointResolution(res)
                                            .pointLabel('name')
                                            .pointLat('lat')
                                            .pointLng('lng')
                                            .ringLat('lat')
                                            .ringLng('lng')
                                            .ringColor(function() { return function(t) { return 'rgba(0, 255, 127, ' + (1 - t) + ')'; }; })
                                            .ringMaxRadius(2.5)
                                            .ringPropagationSpeed(2.2)
                                            .ringRepeatPeriod(1100)
                                            .arcStartLat('startLat')
                                            .arcStartLng('startLng')
                                            .arcEndLat('endLat')
                                            .arcEndLng('endLng')
                                            .arcColor(function() { return ['rgba(255, 140, 0, 0.9)', 'rgba(255, 59, 48, 0.45)']; })
                                            .arcDashLength(0.45)
                                            .arcDashGap(0.25)
                                            .arcDashAnimateTime(1800)
                                            .arcStroke(0.6)
                                            .onArcClick(function(arc) {
                                                if (window.AndroidInterface && arc && arc.targetId) {
                                                    window.AndroidInterface.onPointClick(arc.targetId);
                                                }
                                            });
                                            
                                        if (isHighRes) {
                                            world.bumpImageUrl('https://unpkg.com/three-globe/example/img/earth-topology.png');
                                            world.onZoom(pov => {
                                                const baseRadius = 0.05;
                                                const dynamicRadius = baseRadius * pov.altitude;
                                                const finalRadius = Math.max(0.02, Math.min(0.2, dynamicRadius));
                                                world.pointRadius(finalRadius);
                                            });
                                        }

                                        world.controls().autoRotate = false;
                                        world.controls().enableDamping = true;
                                        world.controls().dampingFactor = 0.05;
                                        world.controls().rotateSpeed = 0.5;
                                        
                                        if (window.AndroidInterface) {
                                            window.AndroidInterface.onGlobeReady();
                                            syncSignals();
                                            syncArcs();
                                            syncRings();
                                        }
                                    } catch(e) { document.body.innerHTML = e.message; }
                                }

                                function syncArcs() {
                                    if (!world || !window.AndroidInterface) return;
                                    try {
                                        const arcs = JSON.parse(window.AndroidInterface.getArcData() || '[]');
                                        world.arcsData(arcs);
                                    } catch(e) {}
                                }

                                function syncRings() {
                                    if (!world || !window.AndroidInterface) return;
                                    try {
                                        const rings = JSON.parse(window.AndroidInterface.getRingData() || '[]');
                                        world.ringsData(rings);
                                    } catch(e) {}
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
                                function syncStars() {
                                    const canvas = document.getElementById('starsBg');
                                    if (!canvas) return;
                                    const ctx = canvas.getContext('2d');
                                    let w = canvas.width = window.innerWidth;
                                    let h = canvas.height = window.innerHeight;
                                    const staticStars = Array.from({ length: 90 }, () => ({
                                        x: Math.random() * w,
                                        y: Math.random() * h,
                                        r: Math.random() * 1.1 + 0.3,
                                        a: Math.random() * 0.55 + 0.2
                                    }));
                                    const shooters = [];
                                    let nextSpawn = performance.now() + 800 + Math.random() * 2000;
                                    function spawnStar() {
                                        const fromTop = Math.random() < 0.7;
                                        const x = fromTop ? Math.random() * w : -20;
                                        const y = fromTop ? -20 : Math.random() * h * 0.6;
                                        const angle = Math.PI / 6 + Math.random() * (Math.PI / 5);
                                        const speed = 7 + Math.random() * 6;
                                        shooters.push({
                                            x: x,
                                            y: y,
                                            vx: Math.cos(angle) * speed,
                                            vy: Math.sin(angle) * speed,
                                            length: 60 + Math.random() * 70,
                                            alpha: 0.9,
                                            decay: 0.015 + Math.random() * 0.015
                                        });
                                    }
                                    function draw(now) {
                                        ctx.clearRect(0, 0, w, h);
                                        for (const st of staticStars) {
                                            ctx.fillStyle = 'rgba(255,255,255,' + st.a + ')';
                                            ctx.beginPath();
                                            ctx.arc(st.x, st.y, st.r, 0, Math.PI * 2);
                                            ctx.fill();
                                        }
                                        if (now >= nextSpawn) {
                                            spawnStar();
                                            nextSpawn = now + 1500 + Math.random() * 3000;
                                        }
                                        for (let i = shooters.length - 1; i >= 0; i--) {
                                            const s = shooters[i];
                                            s.x += s.vx;
                                            s.y += s.vy;
                                            s.alpha -= s.decay;
                                            if (s.alpha <= 0) { shooters.splice(i, 1); continue; }
                                            const mag = Math.hypot(s.vx, s.vy);
                                            const tx = s.x - (s.vx / mag) * s.length;
                                            const ty = s.y - (s.vy / mag) * s.length;
                                            const grad = ctx.createLinearGradient(s.x, s.y, tx, ty);
                                            grad.addColorStop(0, 'rgba(255, 255, 255, ' + s.alpha + ')');
                                            grad.addColorStop(0.3, 'rgba(180, 230, 255, ' + (s.alpha * 0.5) + ')');
                                            grad.addColorStop(1, 'rgba(180, 230, 255, 0)');
                                            ctx.strokeStyle = grad;
                                            ctx.lineWidth = 1.5;
                                            ctx.beginPath();
                                            ctx.moveTo(s.x, s.y);
                                            ctx.lineTo(tx, ty);
                                            ctx.stroke();
                                        }
                                        requestAnimationFrame(draw);
                                    }
                                    requestAnimationFrame(draw);
                                }
                                window.onload = function() { syncStars(); init(); };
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

                LaunchedEffect(globeGlow, isWebViewLoaded) {
                    if (isWebViewLoaded) {
                        webView.evaluateJavascript("if(typeof world !== 'undefined') world.showAtmosphere(${if (globeGlow) "true" else "false"});", null)
                    }
                }

                LaunchedEffect(hopMode, playingStation, globeStations, isWebViewLoaded) {
                    val current = playingStation
                    val mappedOrigin = current?.let { st ->
                        if (st.lat != null && st.lng != null) st.lat to st.lng
                        else globeStations.find { it.stationuuid == st.stationuuid && it.lat != null && it.lng != null }?.let { it.lat!! to it.lng!! }
                            ?: globeStations.find { !st.country.isNullOrBlank() && it.country.equals(st.country, ignoreCase = true) && it.lat != null && it.lng != null }?.let { it.lat!! to it.lng!! }
                            ?: lookupCountryCoords(st.country)
                    }

                    // Update active station pulsing ring
                    val ringArr = JSONArray()
                    if (mappedOrigin != null) {
                        ringArr.put(JSONObject().apply {
                            put("lat", mappedOrigin.first.toDouble())
                            put("lng", mappedOrigin.second.toDouble())
                        })
                    }
                    ringDataRef.set(ringArr.toString())

                    if (!hopMode || current == null || mappedOrigin == null) {
                        arcDataRef.set("[]")
                    } else {
                        val activeTags = current.tags.split(",").map { it.trim().lowercase() }.filter { it.length > 2 }.toSet()
                        val activeLang = current.language?.trim()?.lowercase() ?: ""
                        val currentCountry = current.country?.trim()?.lowercase() ?: ""

                        val matches = mutableListOf<RadioStation>()
                        for (st in globeStations) {
                            if (st.stationuuid == current.stationuuid) continue
                            if (st.lat == null || st.lng == null) continue
                            val stCountry = st.country?.trim()?.lowercase() ?: ""
                            if (currentCountry.isNotBlank() && stCountry == currentCountry) continue

                            val stTags = st.tags.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }
                            val sharedTag = activeTags.any { stTags.contains(it) }
                            val sharedLang = activeLang.isNotBlank() && (st.language?.lowercase()?.contains(activeLang) == true)
                            if (sharedTag || sharedLang) {
                                matches.add(st)
                            }
                            if (matches.size >= 6) break
                        }
                        if (matches.isEmpty()) {
                            globeStations.filter { st ->
                                st.stationuuid != current.stationuuid && st.lat != null && st.lng != null &&
                                    (currentCountry.isBlank() || !st.country.equals(current.country, ignoreCase = true))
                            }.take(6).let { matches.addAll(it) }
                        }

                        val arr = JSONArray()
                        matches.forEach { target ->
                            arr.put(JSONObject().apply {
                                put("startLat", mappedOrigin.first.toDouble())
                                put("startLng", mappedOrigin.second.toDouble())
                                put("endLat", target.lat!!.toDouble())
                                put("endLng", target.lng!!.toDouble())
                                put("targetId", target.stationuuid)
                            })
                        }
                        arcDataRef.set(arr.toString())
                    }

                    if (isWebViewLoaded) {
                        webView.evaluateJavascript("if(typeof syncRings === 'function') syncRings(); if(typeof syncArcs === 'function') syncArcs();", null)
                    }
                }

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
                        if (playingStation != null && stationWeather != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val w = stationWeather!!
                            val timeStr = remember(w.timezone) { formatLocalTime(w.timezone) }
                            Text(
                                text = "${if (timeStr.isNotEmpty()) "$timeStr · " else ""}${w.temp}°C ${w.label.uppercase()}",
                                style = MetaSm.copy(color = Color(0xFF00FF7F), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            )
                        }
                        if (globeStations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "${globeStations.size} ACTIVE NODES MAPPED", 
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

private fun formatLocalTime(timezone: String): String {
    return try {
        val tz = java.util.TimeZone.getTimeZone(timezone)
        val sdf = java.text.SimpleDateFormat("h:mm a", java.util.Locale.US)
        sdf.timeZone = tz
        sdf.format(java.util.Date())
    } catch (_: Exception) {
        ""
    }
}

private fun lookupCountryCoords(country: String?): Pair<Float, Float>? {
    if (country.isNullOrBlank()) return null
    val key = country.trim().lowercase()
    return when {
        key.contains("india") -> 20.59f to 78.96f
        key.contains("united states") || key == "usa" || key == "us" -> 39.83f to -98.58f
        key.contains("united kingdom") || key == "uk" || key == "gb" -> 55.38f to -3.44f
        key.contains("germany") -> 51.17f to 10.45f
        key.contains("france") -> 46.23f to 2.21f
        key.contains("japan") -> 36.20f to 138.25f
        key.contains("brazil") -> -14.24f to -51.93f
        key.contains("united arab emirates") || key == "uae" -> 23.42f to 53.85f
        key.contains("canada") -> 56.13f to -106.35f
        key.contains("australia") -> -25.27f to 133.78f
        key.contains("spain") -> 40.46f to -3.75f
        key.contains("italy") -> 41.87f to 12.57f
        else -> null
    }
}

@Composable
private fun ShuffleIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Top-left to bottom-right curve + arrowhead
        val p1 = Path().apply {
            moveTo(w * 0.15f, h * 0.28f)
            lineTo(w * 0.38f, h * 0.28f)
            lineTo(w * 0.62f, h * 0.72f)
            lineTo(w * 0.85f, h * 0.72f)
        }
        drawPath(p1, color = tint, style = stroke)
        // Bottom-left to top-right curve + arrowhead
        val p2 = Path().apply {
            moveTo(w * 0.15f, h * 0.72f)
            lineTo(w * 0.38f, h * 0.72f)
            lineTo(w * 0.62f, h * 0.28f)
            lineTo(w * 0.85f, h * 0.28f)
        }
        drawPath(p2, color = tint, style = stroke)
        // Top-right arrowhead
        val a1 = Path().apply {
            moveTo(w * 0.73f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.28f)
            lineTo(w * 0.73f, h * 0.40f)
        }
        drawPath(a1, color = tint, style = stroke)
        // Bottom-right arrowhead
        val a2 = Path().apply {
            moveTo(w * 0.73f, h * 0.60f)
            lineTo(w * 0.86f, h * 0.72f)
            lineTo(w * 0.73f, h * 0.84f)
        }
        drawPath(a2, color = tint, style = stroke)
    }
}

