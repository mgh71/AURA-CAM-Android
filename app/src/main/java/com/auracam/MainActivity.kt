package com.auracam

import android.os.Bundle
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.ui.viewinterop.AndroidView
import com.auracam.data.onvif.OnvifCameraAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import java.time.Instant

private val Navy = Color(0xFF080D18)
private val Panel = Color(0xFF111A2A)
private val Panel2 = Color(0xFF172338)
private val Electric = Color(0xFF3B9DFF)
private val Mint = Color(0xFF42E0C1)
private val Muted = Color(0xFF8C9BB2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { AuraTheme { AuraApp() } } }
}

private class AuraViewModel(application: Application) : AndroidViewModel(application) {
    private val camera = OnvifCameraAdapter(application)
    var isFa by mutableStateOf(true)
    var tab by mutableIntStateOf(0)
    var patrol by mutableStateOf(false)
    var dwell by mutableIntStateOf(15)
    var presets by mutableStateOf(emptyList<String>())
    var notice by mutableStateOf("")
    var discovered by mutableStateOf(emptyList<String>())
    var host by mutableStateOf("")
    var username by mutableStateOf("")
    var password by mutableStateOf("")
    var streamUri by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
    var status by mutableStateOf("")
    var monitoring by mutableStateOf(false)
    var motionMarkers by mutableStateOf(emptyList<String>())
    private var patrolJob: Job? = null
    fun msg(fa: String, en: String) { notice = if (isFa) fa else en }
    fun discover() { viewModelScope.launch { busy=true; status=if(isFa) "در حال جست‌وجوی دوربین‌های ONVIF در شبکه محلی…" else "Searching the local network for ONVIF cameras…"; try { discovered=withContext(Dispatchers.IO){camera.discover()}; status=if(discovered.isEmpty()) (if(isFa) "دوربینی پیدا نشد؛ ONVIF را در برنامه دوربین بررسی کنید." else "No camera found. Check that ONVIF is enabled in the camera app.") else if(isFa) "یک دوربین انتخاب کنید." else "Select a camera." } catch(e:Exception){status=(e.cause?.message?:e.message?:"Discovery failed")};busy=false } }
    fun connect(target:String=host) { host=target; viewModelScope.launch { busy=true;status=if(isFa) "در حال اتصال…" else "Connecting…";try{streamUri=camera.connect(host,username,password);status=if(isFa) "وصل شد · تصویر زنده آماده است" else "Connected · live stream ready";tab=0} catch(e:Exception){status=(e.cause?.message?:e.message?:"Connection failed")};busy=false} }
    fun move(direction:String) { viewModelScope.launch { try{camera.move(direction)}catch(e:Exception){msg("فرمان حرکت انجام نشد: ${e.cause?.message?:e.message}","PTZ move failed: ${e.cause?.message?:e.message}")} } }
    fun stopMove() { viewModelScope.launch { try{camera.stop()}catch(e:Exception){msg("توقف دوربین ناموفق بود","Camera stop failed")} } }
    fun savePreset() { val name=if(isFa) "موقعیت ${presets.size+1}" else "Preset ${presets.size+1}";viewModelScope.launch{try{camera.savePosition(name);presets=presets+name;msg("موقعیت ذخیره شد (تا زمان قطع اتصال)","Position saved for this connection")}catch(e:Exception){msg("ذخیره موقعیت ناموفق بود: ${e.cause?.message?:e.message}","Could not save position: ${e.cause?.message?:e.message}")}} }
    fun recallPreset(name:String) { viewModelScope.launch { try{camera.goToPosition(name)}catch(e:Exception){msg("رفتن به موقعیت ناموفق بود: ${e.cause?.message?:e.message}","Could not recall position: ${e.cause?.message?:e.message}")} } }
    fun setMotionMonitoring(enabled:Boolean) { viewModelScope.launch { try { if(enabled){camera.startMotionEvents { viewModelScope.launch { motionMarkers=(listOf(Instant.now().toString().substring(11,19))+motionMarkers).take(20) };monitoring=true;msg("دریافت رویداد حرکت ONVIF فعال شد.","ONVIF motion event subscription started.")} } else {camera.stopMotionEvents();monitoring=false;msg("دریافت رویداد حرکت متوقف شد.","Motion event subscription stopped.")} } catch(e:Exception){monitoring=false;msg("رویداد حرکت پشتیبانی یا فعال نیست: ${e.cause?.message?:e.message}","Motion events unsupported or unavailable: ${e.cause?.message?:e.message}")} } }
    fun togglePatrol(dwellMinutes:Int) {
        if (patrolJob?.isActive == true) { patrolJob?.cancel(); patrolJob=null; patrol=false; stopMove(); status=if(isFa) "گشت متوقف شد" else "Patrol stopped"; return }
        if (streamUri==null || presets.isEmpty()) { msg("ابتدا دوربین را وصل کنید و دست‌کم یک موقعیت ذخیره کنید.","Connect the camera and save at least one position first."); return }
        patrol=true
        patrolJob=viewModelScope.launch {
            try {
                while (isActive) for (name in presets) { status=if(isFa) "گشت: $name" else "Patrol: $name"; camera.goToPosition(name); delay(dwellMinutes*60_000L) }
            } catch(e:Exception) { if(e !is kotlinx.coroutines.CancellationException) msg("گشت متوقف شد: ${e.cause?.message?:e.message}","Patrol stopped: ${e.cause?.message?:e.message}") }
            finally { patrol=false }
        }
    }
}

@Composable private fun AuraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Electric, secondary = Mint, background = Navy, surface = Panel, onSurface = Color.White), content = content)
}

@Composable private fun AuraApp(vm: AuraViewModel = viewModel()) {
    CompositionLocalProvider(LocalLayoutDirection provides if (vm.isFa) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Scaffold(containerColor = Navy, bottomBar = { Navigation(vm) }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 18.dp)) {
                Header(vm)
                when (vm.tab) {
                    0 -> Dashboard(vm)
                    1 -> PatrolScreen(vm)
                    2 -> SetupScreen(vm)
                    else -> SettingsScreen(vm)
                }
            }
        }
        if (vm.notice.isNotBlank()) AlertDialog(onDismissRequest = { vm.notice = "" }, confirmButton = { TextButton(onClick = { vm.notice = "" }) { Text(if(vm.isFa) "متوجه شدم" else "Got it") } }, title = { Text("AURA CAM") }, text = { Text(vm.notice) }, containerColor = Panel)
    }
}

@Composable private fun Header(vm: AuraViewModel) {
    Row(Modifier.fillMaxWidth().padding(top=14.dp,bottom=12.dp), verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Electric, Color(0xFF705CFF)))), contentAlignment=Alignment.Center) { Icon(Icons.Default.RemoveRedEye, null, tint=Color.White) }
        Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text("AURA CAM", fontWeight=FontWeight.Black, letterSpacing=1.5.sp); Text(if(vm.isFa) "کنترل هوشمند دوربین" else "SMART CAMERA CONTROL", fontSize=9.sp, color=Muted, letterSpacing=1.1.sp) }
        TextButton(onClick={ vm.isFa = !vm.isFa }) { Text(if(vm.isFa) "EN" else "فا", color=Electric, fontWeight=FontWeight.Bold) }
        IconButton(onClick={ vm.tab=3 }) { Icon(Icons.Default.Settings, null, tint=Muted) }
    }
}

@Composable private fun Dashboard(vm: AuraViewModel) {
    LazyColumn(verticalArrangement=Arrangement.spacedBy(14.dp), contentPadding=PaddingValues(bottom=18.dp)) {
        item { Row(verticalAlignment=Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(if(vm.isFa) "دوربین من" else "MY CAMERA", color=Muted, fontSize=11.sp); Text("SFIORD Y335", fontSize=21.sp, fontWeight=FontWeight.Bold) }; Surface(color=if(vm.streamUri!=null) Color(0xFF12352F) else Panel2, shape=RoundedCornerShape(30.dp)) { Row(Modifier.padding(horizontal=11.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically) { Box(Modifier.size(7.dp).clip(CircleShape).background(if(vm.streamUri!=null) Mint else Muted)); Spacer(Modifier.width(6.dp)); Text(if(vm.streamUri!=null) if(vm.isFa) "متصل" else "CONNECTED" else if(vm.isFa) "قطع" else "OFFLINE", color=if(vm.streamUri!=null) Mint else Muted,fontSize=10.sp,fontWeight=FontWeight.Bold) } } } }
        item { VideoCard(vm) }
        item { SectionTitle(if(vm.isFa) "کنترل حرکت" else "PTZ CONTROL", if(vm.isFa) "حرکت و موقعیت دوربین" else "Camera movement & positions") }
        item { Row(verticalAlignment=Alignment.CenterVertically) { Joystick(vm, Modifier.weight(1f)); Column(Modifier.weight(1f), horizontalAlignment=Alignment.CenterHorizontally) { Text(if(vm.isFa) "کنترل PTZ" else "PTZ CONTROL", color=Muted,fontSize=10.sp); Text(if(vm.isFa) "رها کنید تا متوقف شود" else "Release to stop",fontSize=10.sp,color=Muted,textAlign=TextAlign.Center); Spacer(Modifier.height(9.dp)); Row { SmallControl("⌂",if(vm.isFa) "خانه" else "Home"){ if(vm.presets.isNotEmpty()) vm.recallPreset(vm.presets.first()) else vm.msg("ابتدا یک موقعیت ذخیره کنید","Save a position first") }; SmallControl("＋",if(vm.isFa) "ذخیره" else "Save"){ if(vm.presets.size<8) vm.savePreset() } } } } }
        item { SectionTitle(if(vm.isFa) "موقعیت‌های ذخیره‌شده" else "FAVORITES",if(vm.isFa) "برای رفتن به موقعیت لمس کنید" else "Tap a saved position") }
        item { LazyRow(horizontalArrangement=Arrangement.spacedBy(9.dp)) { items(vm.presets.size) { i -> Surface(onClick={vm.recallPreset(vm.presets[i])}, color=Panel2, shape=RoundedCornerShape(14.dp)) { Column(Modifier.width(90.dp).padding(12.dp)) { Icon(Icons.Default.Place,null,tint=Electric); Spacer(Modifier.height(6.dp)); Text(vm.presets[i],maxLines=1,fontSize=12.sp) } } } } }
        item { Surface(color=Panel,shape=RoundedCornerShape(16.dp)){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text(if(vm.isFa) "رویدادهای حرکت" else "MOTION EVENTS",Modifier.weight(1f),fontSize=11.sp,fontWeight=FontWeight.Bold);Switch(checked=vm.monitoring,onCheckedChange={vm.setMotionMonitoring(it)})};Text(if(vm.isFa) "نشانگرها از رویداد عمومی حرکت ONVIF ساخته می‌شوند، اگر Y335 این رویداد را ارائه دهد. ضبط پیوسته روی کارت SD باید جداگانه در CareCam Pro فعال باشد." else "Markers come from generic ONVIF motion events if this Y335 exposes them. Enable continuous SD-card recording separately in CareCam Pro.",fontSize=10.sp,color=Muted);vm.motionMarkers.forEach{ Text("• $it  ${if(vm.isFa) "حرکت" else "Motion"}",fontSize=10.sp,color=Mint) };Text(if(vm.isFa) "تعقیب/تشخیص انسان، خودرو و حیوان هنوز به SDK رسمی یا قابلیت دوربین نیاز دارد." else "Person, vehicle, and animal detection/tracking still needs the vendor SDK or confirmed camera-side support.",fontSize=10.sp,color=Muted)}} }
        item { Text(vm.status.ifBlank { if(vm.isFa) "برای تصویر زنده و PTZ، از بخش افزودن دوربین، دوربین را در شبکه محلی پیدا و وصل کنید." else "To enable live video and PTZ, discover and connect to the camera from Setup on the same local network." }, color=Muted,fontSize=11.sp,modifier=Modifier.padding(horizontal=4.dp)) }
    }
}

@Composable private fun VideoCard(vm: AuraViewModel) {
    Box(Modifier.fillMaxWidth().height(192.dp).clip(RoundedCornerShape(23.dp)).background(Brush.linearGradient(listOf(Color(0xFF162944),Color(0xFF101725),Color(0xFF26334A))))) {
        if (vm.streamUri != null) {
            val context = LocalContext.current
            val uri = vm.streamUri!!
            val exoPlayer = remember(uri) { ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(uri)); prepare(); playWhenReady = true } }
            DisposableEffect(exoPlayer) { onDispose { exoPlayer.release() } }
            AndroidView(factory = { PlayerView(it).apply { this.player = exoPlayer; useController = true } }, modifier = Modifier.fillMaxSize())
        } else {
            Canvas(Modifier.fillMaxSize()) { val w=size.width; val h=size.height; drawRect(Brush.verticalGradient(listOf(Color(0xFF132D49),Color(0xFF171E2B)),h*.42f,h)); drawRect(Color(0xFF1E2937),topLeft=Offset(0f,h*.70f),size=androidx.compose.ui.geometry.Size(w,h*.3f)); for(i in 0..6){val x=w*i/6; drawLine(Color(0xFF34445A),Offset(x,h*.70f),Offset(x+(w/2-x)*.30f,h),3f)}; drawLine(Color(0xFF48586A),Offset(0f,h*.77f),Offset(w,h*.77f),2f); drawCircle(Color(0xFF202D3B),radius=h*.12f,center=Offset(w*.75f,h*.54f)) }
        }
        Row(Modifier.align(Alignment.TopStart).padding(12.dp), verticalAlignment=Alignment.CenterVertically) { Surface(color=Color(0xAA080D18),shape=RoundedCornerShape(9.dp)) { Text(if(vm.streamUri==null) if(vm.isFa) "آماده اتصال" else "READY TO CONNECT" else "SFIORD Y335", Modifier.padding(horizontal=9.dp,vertical=6.dp),fontSize=9.sp,color=Color.White) }; Spacer(Modifier.width(7.dp)); Surface(color=Color(0xAA080D18),shape=RoundedCornerShape(9.dp)) { Text("ONVIF", Modifier.padding(horizontal=8.dp,vertical=6.dp),fontSize=9.sp,color=Mint) } }
        Row(Modifier.align(Alignment.BottomStart).padding(12.dp),verticalAlignment=Alignment.CenterVertically) { Box(Modifier.size(7.dp).clip(CircleShape).background(if(vm.streamUri!=null) Mint else Color(0xFFFF5F6D))); Spacer(Modifier.width(6.dp)); Text(if(vm.streamUri!=null) if(vm.isFa) "تصویر زنده" else "LIVE" else if(vm.isFa) "بدون اتصال" else "NOT CONNECTED",color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold) }
        if(vm.streamUri==null) IconButton(onClick={vm.tab=2},modifier=Modifier.align(Alignment.Center).size(48.dp).background(Color(0x993B9DFF),CircleShape)){Icon(Icons.Default.AddLink,null,tint=Color.White)}
    }
}

@Composable private fun Joystick(vm: AuraViewModel, modifier: Modifier=Modifier) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    var activeDirection by remember { mutableStateOf("") }
    Box(modifier.aspectRatio(1f).padding(8.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF1A2C44),Color(0xFF101827)))).border(1.dp,Color(0xFF253651),CircleShape).pointerInput(Unit){ detectDragGestures(onDragEnd={knob=Offset.Zero;activeDirection="";vm.stopMove()},onDragCancel={knob=Offset.Zero;activeDirection="";vm.stopMove()},onDrag={c,delta->c.consume();knob=Offset((knob.x+delta.x).coerceIn(-50f,50f),(knob.y+delta.y).coerceIn(-50f,50f));val direction=if(kotlin.math.abs(delta.x)>kotlin.math.abs(delta.y)){if(delta.x>0)"RIGHT" else "LEFT"}else{if(delta.y>0)"DOWN" else "UP"};if(direction!=activeDirection){activeDirection=direction;vm.move(direction)}}) }, contentAlignment=Alignment.Center) {
        Column(horizontalAlignment=Alignment.CenterHorizontally) { Icon(Icons.Default.KeyboardArrowUp,null,tint=Muted); Row(verticalAlignment=Alignment.CenterVertically) { Icon(Icons.Default.KeyboardArrowLeft,null,tint=Muted); Spacer(Modifier.width(40.dp)); Icon(Icons.Default.KeyboardArrowRight,null,tint=Muted) }; Icon(Icons.Default.KeyboardArrowDown,null,tint=Muted) }
        Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(knob.x.toInt(),knob.y.toInt()) }.size(55.dp).shadow(9.dp,CircleShape).background(Brush.linearGradient(listOf(Electric,Color(0xFF2064D8))),CircleShape),contentAlignment=Alignment.Center){ Icon(Icons.Default.ControlCamera,null,tint=Color.White) }
    }
}

@Composable private fun SmallControl(icon:String,label:String,onClick:()->Unit){ Column(Modifier.padding(5.dp).clip(RoundedCornerShape(11.dp)).background(Panel2).clickable(onClick=onClick).padding(horizontal=11.dp,vertical=8.dp), horizontalAlignment=Alignment.CenterHorizontally){Text(icon,color=Electric,fontSize=18.sp);Text(label,color=Muted,fontSize=9.sp)} }
@Composable private fun SectionTitle(title:String,subtitle:String){ Column(Modifier.padding(top=2.dp,bottom=2.dp)){Text(title,fontSize=14.sp,fontWeight=FontWeight.Bold);Text(subtitle,fontSize=10.sp,color=Muted)} }
@Composable private fun StatusCard(title:String,subtitle:String,icon:androidx.compose.ui.graphics.vector.ImageVector,modifier:Modifier){ Surface(modifier,color=Panel,shape=RoundedCornerShape(16.dp)){Column(Modifier.padding(13.dp)){Icon(icon,null,tint=Electric,modifier=Modifier.size(19.dp));Spacer(Modifier.height(8.dp));Text(title,fontWeight=FontWeight.Bold,fontSize=11.sp);Text(subtitle,color=Muted,fontSize=9.sp)}} }

@Composable private fun PatrolScreen(vm:AuraViewModel){
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(15.dp)){
        ScreenHeading(if(vm.isFa) "گشت هوشمند" else "SMART PATROL",if(vm.isFa) "چرخه مستقل میان موقعیت‌های منتخب" else "Cycle through saved camera positions")
        Surface(color=Panel,shape=RoundedCornerShape(22.dp)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){Text(if(vm.isFa) "مسیر گشت" else "PATROL ROUTE",color=Muted,fontSize=10.sp);vm.presets.take(4).forEachIndexed{i,p->Row(verticalAlignment=Alignment.CenterVertically){Text("0${i+1}",color=Electric,fontWeight=FontWeight.Bold);Spacer(Modifier.width(12.dp));Text(p,Modifier.weight(1f));Text("${vm.dwell} ${if(vm.isFa) "دقیقه" else "min"}",color=Muted,fontSize=11.sp)}};HorizontalDivider(color=Color(0xFF26344A));Text(if(vm.isFa) "مدت مکث در هر موقعیت" else "DWELL PER POSITION",fontSize=10.sp,color=Muted);Row(verticalAlignment=Alignment.CenterVertically){listOf(15,20,30).forEach{n->FilterChip(selected=vm.dwell==n,onClick={vm.dwell=n},label={Text("$n ${if(vm.isFa) "دقیقه" else "min"}")})}}}}
        Button(onClick={vm.togglePatrol(vm.dwell)},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Electric)){Text(if(vm.patrol) if(vm.isFa) "توقف گشت" else "STOP PATROL" else if(vm.isFa) "شروع گشت" else "START PATROL")}
        Text(if(vm.isFa) "این چرخه تا وقتی برنامه در حال اجرا باشد بین موقعیت‌های ذخیره‌شده حرکت می‌کند. خاموش‌بودن کامل گوشی یا توقف فرایند برنامه، گشت را متوقف می‌کند؛ برای اجرای مستقل باید خود دوربین Preset Tour را پشتیبانی کند یا از کنترل‌کننده همیشه‌روشن استفاده شود." else "The patrol cycles through saved positions while this app process is running. Powering off the phone or stopping the app stops it; unattended patrol requires a camera-side preset tour or an always-on controller.",color=Muted,fontSize=12.sp)
    }
}

@Composable private fun SetupScreen(vm:AuraViewModel){
    var ssid by remember{mutableStateOf("")}; var wifiPassword by remember{mutableStateOf("")}; var xaddr by remember{mutableStateOf("")}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
        ScreenHeading(if(vm.isFa) "افزودن دوربین" else "ADD CAMERA",if(vm.isFa) "اتصال محلی؛ دسترسی بیرونی فقط از VPN" else "Local connection; use a VPN for remote access")
        Surface(color=Panel,shape=RoundedCornerShape(22.dp)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text(if(vm.isFa) "اتصال واقعی ONVIF در شبکه محلی" else "LOCAL ONVIF CAMERA CONNECTION",color=Electric,fontSize=11.sp,fontWeight=FontWeight.Bold)
            OutlinedTextField(vm.username,{vm.username=it},label={Text(if(vm.isFa) "نام کاربری ONVIF" else "ONVIF username")},singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(vm.password,{vm.password=it},label={Text(if(vm.isFa) "رمز عبور ONVIF" else "ONVIF password")},singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())
            Button(onClick={vm.discover()},enabled=!vm.busy,modifier=Modifier.fillMaxWidth()){Text(if(vm.busy) if(vm.isFa) "لطفاً صبر کنید…" else "Please wait…" else if(vm.isFa) "پیدا کردن دوربین در شبکه" else "DISCOVER CAMERAS ON LAN")}
            if(vm.status.isNotBlank()) Text(vm.status,color=Muted,fontSize=11.sp)
            vm.discovered.forEach { foundHost -> Surface(color=Panel2,shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth().clickable { vm.connect(foundHost) }) { Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Videocam,null,tint=Mint);Spacer(Modifier.width(10.dp));Text(foundHost,Modifier.weight(1f),fontSize=12.sp);TextButton(onClick={vm.connect(foundHost)}){Text(if(vm.isFa) "اتصال" else "Connect")}} } }
            OutlinedTextField(xaddr,{xaddr=it},label={Text(if(vm.isFa) "نشانی کامل ONVIF از Onvier (اختیاری)" else "Full ONVIF service URL from Onvier (optional)")},singleLine=true,modifier=Modifier.fillMaxWidth())
            if(xaddr.isNotBlank()) OutlinedButton(onClick={vm.connect(xaddr.trim())},enabled=!vm.busy&&vm.username.isNotBlank()&&vm.password.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text(if(vm.isFa) "اتصال به نشانی واردشده" else "CONNECT TO SERVICE URL")}
            Text(if(vm.isFa) "گوشی باید موقتاً به همان Wi‑Fi دوربین وصل باشد. اطلاعات ورود فقط در حافظه برنامه نگه داشته می‌شود و هنگام بستن برنامه پاک می‌شود." else "Phone must be on the camera's Wi-Fi for local discovery. Credentials are kept in app memory only and cleared when the app process ends.",color=Muted,fontSize=10.sp)
        }}
        Surface(color=Panel,shape=RoundedCornerShape(22.dp)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){Text(if(vm.isFa) "راه‌اندازی Wi‑Fi با QR" else "WI-FI QR PROVISIONING",color=Electric,fontSize=11.sp,fontWeight=FontWeight.Bold);Text(if(vm.isFa) "نام و رمز شبکه را وارد کنید. برای نمایش QR واقعی، قالب رسمی CareCam Pro لازم است." else "Enter Wi-Fi credentials. The official CareCam Pro QR format is required to generate a real pairing code.",fontSize=12.sp,color=Muted);OutlinedTextField(ssid,{ssid=it},label={Text(if(vm.isFa) "نام شبکه Wi-Fi" else "Wi-Fi network name")},singleLine=true);OutlinedTextField(wifiPassword,{wifiPassword=it},label={Text(if(vm.isFa) "رمز شبکه Wi-Fi" else "Wi-Fi password")},singleLine=true,visualTransformation=PasswordVisualTransformation());Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF0C1422)),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.QrCode2,null,tint=Muted,modifier=Modifier.size(42.dp));Text(if(vm.isFa) "QR واقعی پس از دریافت پروتکل رسمی" else "Real QR pending official format",color=Muted,fontSize=10.sp,textAlign=TextAlign.Center)}};Button(onClick={vm.msg("اطلاعات شبکه فقط در فرم باقی می‌ماند؛ کد جفت‌سازی ساخته یا ارسال نشد.","Credentials stay in the form; no pairing code was generated or sent.")},modifier=Modifier.fillMaxWidth(),enabled=ssid.isNotBlank()&&wifiPassword.isNotBlank()){Text(if(vm.isFa) "ساخت کد جفت‌سازی" else "GENERATE PAIRING CODE")}}
        }
        Surface(color=Panel,shape=RoundedCornerShape(22.dp)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(if(vm.isFa) "دسترسی بیرونی" else "REMOTE ACCESS",color=Electric,fontWeight=FontWeight.Bold);Text(if(vm.isFa) "اتصال اینترنتی ابری CareCam در این نسخه پیاده نشده است. در صورت تنظیم VPN روی روتر یا گوشی، از همان آدرس شبکه محلی دوربین استفاده کنید. پورت‌های ONVIF/RTSP را مستقیماً روی اینترنت باز نکنید." else "CareCam cloud access is not implemented. If your router/phone VPN is configured, use the camera's LAN address through the VPN. Do not expose ONVIF/RTSP ports directly to the internet.",color=Muted,fontSize=12.sp)}}
    }
}

@Composable private fun SettingsScreen(vm:AuraViewModel){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){ScreenHeading(if(vm.isFa) "تنظیمات" else "SETTINGS",if(vm.isFa) "زبان و قابلیت‌های دوربین" else "Language and camera capabilities");Surface(color=Panel,shape=RoundedCornerShape(20.dp)){Column(Modifier.padding(18.dp)){Text(if(vm.isFa) "زبان برنامه" else "APP LANGUAGE",color=Muted,fontSize=10.sp);Row(verticalAlignment=Alignment.CenterVertically){Text(if(vm.isFa) "فارسی" else "Persian",Modifier.weight(1f));Switch(checked=!vm.isFa,onCheckedChange={vm.isFa=!it}) ;Text("English")}}};Surface(color=Panel,shape=RoundedCornerShape(20.dp)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Text(if(vm.isFa) "وضعیت قابلیت‌ها" else "CAPABILITY STATUS",fontWeight=FontWeight.Bold);listOf(if(vm.isFa) "ONVIF discovery / PTZ · پیاده‌سازی شده؛ Y335 نیازمند آزمون" else "ONVIF discovery / PTZ · implemented; Y335 test pending",if(vm.isFa) "تصویر زنده RTSP · پیاده‌سازی شده؛ Y335 نیازمند آزمون" else "RTSP live video · implemented; Y335 test pending",if(vm.isFa) "رویداد عمومی حرکت · در صورت پشتیبانی ONVIF" else "Generic motion event · if camera exposes ONVIF event",if(vm.isFa) "ضبط مداوم / تشخیص هدف / ردیابی · نیازمند SDK یا API دوربین" else "Continuous recording / object detection / tracking · vendor API required").forEach{Row{Icon(Icons.Default.HelpOutline,null,tint=Electric,modifier=Modifier.size(17.dp));Spacer(Modifier.width(8.dp));Text(it,fontSize=12.sp,color=Muted)}}}};Text(if(vm.isFa) "سازگاری این مدل و نسخه Firmware هنوز روی خود دوربین آزمایش نشده است." else "This model and firmware have not yet been tested on the physical camera.",color=Muted,fontSize=12.sp)}}

@Composable private fun ScreenHeading(title:String,subtitle:String){Column(Modifier.padding(top=8.dp,bottom=8.dp)){Text(title,fontWeight=FontWeight.Black,fontSize=23.sp);Spacer(Modifier.height(3.dp));Text(subtitle,color=Muted,fontSize=12.sp)}}
@Composable private fun Navigation(vm:AuraViewModel){NavigationBar(containerColor=Panel){val items=if(vm.isFa) listOf("دوربین","گشت","افزودن","تنظیمات") else listOf("Camera","Patrol","Setup","Settings");val icons=listOf(Icons.Default.Videocam,Icons.Default.Route,Icons.Default.AddLink,Icons.Default.Settings);items.forEachIndexed{i,label->NavigationBarItem(selected=vm.tab==i,onClick={vm.tab=i},icon={Icon(icons[i],null)},label={Text(label,fontSize=9.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Electric,selectedTextColor=Electric,unselectedIconColor=Muted,unselectedTextColor=Muted,indicatorColor=Color(0xFF1A2B43)))}}}
