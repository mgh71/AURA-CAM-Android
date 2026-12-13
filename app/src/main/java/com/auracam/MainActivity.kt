package com.auracam

import android.os.Bundle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.auracam.domain.camera.CameraAdapter
import com.auracam.data.demo.DemoCameraAdapter

private val Navy = Color(0xFF080D18)
private val Panel = Color(0xFF111A2A)
private val Panel2 = Color(0xFF172338)
private val Electric = Color(0xFF3B9DFF)
private val Mint = Color(0xFF42E0C1)
private val Muted = Color(0xFF8C9BB2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { AuraTheme { AuraApp() } } }
}

private class AuraViewModel : ViewModel() {
    val adapter: CameraAdapter = DemoCameraAdapter()
    var isFa by mutableStateOf(true)
    var tab by mutableIntStateOf(0)
    var recording by mutableStateOf(true)
    var tracking by mutableStateOf(false)
    var patrol by mutableStateOf(false)
    var speed by mutableFloatStateOf(.45f)
    var dwell by mutableIntStateOf(15)
    var presets by mutableStateOf(listOf("شمال", "ورودی", "حیاط", "پارکینگ"))
    var notice by mutableStateOf("")
    fun msg(fa: String, en: String) { notice = if (isFa) fa else en }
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
        if (vm.notice.isNotBlank()) AlertDialog(onDismissRequest = { vm.notice = "" }, confirmButton = { TextButton(onClick = { vm.notice = "" }) { Text(if(vm.isFa) "متوجه شدم" else "Got it") } }, title = { Text(if(vm.isFa) "حالت نمایشی" else "Demo mode") }, text = { Text(vm.notice) }, containerColor = Panel)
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
        item { Row(verticalAlignment=Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(if(vm.isFa) "دوربین من" else "MY CAMERA", color=Muted, fontSize=11.sp); Text("SFIORD Y335", fontSize=21.sp, fontWeight=FontWeight.Bold) }; Surface(color=Color(0xFF12352F), shape=RoundedCornerShape(30.dp)) { Row(Modifier.padding(horizontal=11.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically) { Box(Modifier.size(7.dp).clip(CircleShape).background(Mint)); Spacer(Modifier.width(6.dp)); Text(if(vm.isFa) "دمو" else "DEMO", color=Mint,fontSize=10.sp,fontWeight=FontWeight.Bold) } } } }
        item { VideoCard(vm) }
        item { SectionTitle(if(vm.isFa) "کنترل حرکت" else "PTZ CONTROL", if(vm.isFa) "حرکت و موقعیت دوربین" else "Camera movement & positions") }
        item { Row(verticalAlignment=Alignment.CenterVertically) { Joystick(vm, Modifier.weight(1f)); Column(Modifier.weight(1f), horizontalAlignment=Alignment.CenterHorizontally) { Text(if(vm.isFa) "سرعت حرکت" else "MOVE SPEED", color=Muted,fontSize=10.sp); Slider(value=vm.speed,onValueChange={vm.speed=it},colors=SliderDefaults.colors(thumbColor=Electric,activeTrackColor=Electric)); Text("${(vm.speed*100).toInt()}%",color=Electric,fontWeight=FontWeight.Bold); Row { SmallControl("⌂",if(vm.isFa) "خانه" else "Home"){vm.msg("فرمان Home در حالت نمایشی است","Home command is demo-only")}; SmallControl("＋",if(vm.isFa) "ذخیره" else "Save"){ if(vm.presets.size<8) vm.presets=vm.presets+ (if(vm.isFa) "موقعیت ${vm.presets.size+1}" else "Preset ${vm.presets.size+1}"); vm.msg("موقعیت به فهرست نمایشی افزوده شد","Preset added to demo list") } } } } }
        item { SectionTitle(if(vm.isFa) "موقعیت‌های ذخیره‌شده" else "FAVORITES",if(vm.isFa) "برای رفتن به موقعیت لمس کنید" else "Tap a saved position") }
        item { LazyRow(horizontalArrangement=Arrangement.spacedBy(9.dp)) { items(vm.presets.size) { i -> Surface(onClick={vm.msg("فراخوانی موقعیت در حالت نمایشی است","Preset recall is demo-only")}, color=Panel2, shape=RoundedCornerShape(14.dp)) { Column(Modifier.width(90.dp).padding(12.dp)) { Icon(Icons.Default.Place,null,tint=Electric); Spacer(Modifier.height(6.dp)); Text(vm.presets[i],maxLines=1,fontSize=12.sp) } } } } }
        item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) { StatusCard(if(vm.isFa) "ضبط پیوسته" else "RECORDING",if(vm.isFa) "فعال · مستقل از رویداد" else "ON · event independent", Icons.Default.FiberManualRecord,Modifier.weight(1f)); StatusCard(if(vm.isFa) "ردیابی هوشمند" else "AUTO TRACK",if(vm.isFa) "نیازمند پروتکل" else "protocol pending",Icons.Default.CenterFocusStrong,Modifier.weight(1f)) } }
        item { Surface(color=Panel,shape=RoundedCornerShape(16.dp)){Column(Modifier.padding(14.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text(if(vm.isFa) "ضبط پیوسته" else "Continuous recording",Modifier.weight(1f));Switch(checked=vm.recording,onCheckedChange={vm.recording=it;vm.msg("وضعیت ضبط فقط نمایشی است","Recording toggle is demo-only")})};HorizontalDivider(color=Color(0xFF26344A));Row(verticalAlignment=Alignment.CenterVertically){Text(if(vm.isFa) "ردیابی حرکت (انسان، خودرو، حیوان)" else "Motion tracking (person, vehicle, animal)",Modifier.weight(1f),fontSize=12.sp);Switch(checked=vm.tracking,onCheckedChange={vm.tracking=it;vm.msg("ردیابی دوربین در حالت نمایشی است","Camera tracking is demo-only")})}}} }
        item { Text(if(vm.isFa) "نمایش زنده و فرمان‌های دوربین تا زمان اتصال آداپتر پروتکل، شبیه‌سازی می‌شوند." else "Live video and camera commands are simulated until a verified protocol adapter is connected.", color=Muted,fontSize=11.sp,modifier=Modifier.padding(horizontal=4.dp)) }
    }
}

@Composable private fun VideoCard(vm: AuraViewModel) {
    Box(Modifier.fillMaxWidth().height(192.dp).clip(RoundedCornerShape(23.dp)).background(Brush.linearGradient(listOf(Color(0xFF162944),Color(0xFF101725),Color(0xFF26334A))))) {
        Canvas(Modifier.fillMaxSize()) { val w=size.width; val h=size.height; drawRect(Brush.verticalGradient(listOf(Color(0xFF132D49),Color(0xFF171E2B)),h*.42f,h)); drawRect(Color(0xFF1E2937),topLeft=Offset(0f,h*.70f),size=androidx.compose.ui.geometry.Size(w,h*.3f)); for(i in 0..6){val x=w*i/6; drawLine(Color(0xFF34445A),Offset(x,h*.70f),Offset(x+(w/2-x)*.30f,h),3f)}; drawLine(Color(0xFF48586A),Offset(0f,h*.77f),Offset(w,h*.77f),2f); drawCircle(Color(0xFF202D3B),radius=h*.12f,center=Offset(w*.75f,h*.54f)) }
        Row(Modifier.align(Alignment.TopStart).padding(12.dp), verticalAlignment=Alignment.CenterVertically) { Surface(color=Color(0xAA080D18),shape=RoundedCornerShape(9.dp)) { Text(if(vm.isFa) "پیش‌نمایش نمایشی" else "DEMO PREVIEW", Modifier.padding(horizontal=9.dp,vertical=6.dp),fontSize=9.sp,color=Color.White) }; Spacer(Modifier.width(7.dp)); Surface(color=Color(0xAA080D18),shape=RoundedCornerShape(9.dp)) { Text("HD", Modifier.padding(horizontal=8.dp,vertical=6.dp),fontSize=9.sp,color=Mint) } }
        Row(Modifier.align(Alignment.BottomStart).padding(12.dp),verticalAlignment=Alignment.CenterVertically) { Icon(Icons.Default.FiberManualRecord,null,tint=Color(0xFFFF5F6D),modifier=Modifier.size(11.dp)); Spacer(Modifier.width(6.dp)); Text(if(vm.isFa) "ضبط پیوسته نمایشی" else "DEMO CONTINUOUS RECORDING",color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold) }
        IconButton(onClick={vm.msg("پخش زنده تا اتصال پروتکل در دسترس نیست","Live video requires a verified camera adapter")},modifier=Modifier.align(Alignment.Center).size(48.dp).background(Color(0x993B9DFF),CircleShape)){Icon(Icons.Default.PlayArrow,null,tint=Color.White)}
    }
}

@Composable private fun Joystick(vm: AuraViewModel, modifier: Modifier=Modifier) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.aspectRatio(1f).padding(8.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF1A2C44),Color(0xFF101827)))).border(1.dp,Color(0xFF253651),CircleShape).pointerInput(Unit){ detectDragGestures(onDragEnd={knob=Offset.Zero;vm.msg("جوی‌استیک نمایشی متوقف شد","Demo joystick stopped")},onDrag={c,delta->c.consume();knob=Offset((knob.x+delta.x).coerceIn(-50f,50f),(knob.y+delta.y).coerceIn(-50f,50f))}) }, contentAlignment=Alignment.Center) {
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
        Button(onClick={vm.patrol=!vm.patrol;vm.msg("زمان‌بندی فقط در رابط نمایشی ذخیره شد؛ اجرای مستقل به آداپتر دوربین یا سرویس میزبان نیاز دارد.","Schedule saved in demo UI only; unattended operation needs a verified camera adapter or always-on host.")},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Electric)){Text(if(vm.patrol) if(vm.isFa) "توقف گشت" else "STOP PATROL" else if(vm.isFa) "شروع گشت نمایشی" else "START DEMO PATROL")}
        Text(if(vm.isFa) "در حالت واقعی، پس از پایان Auto Tracking دوربین به Patrol بازمی‌گردد. اجرای گشت حتی با خاموش‌بودن گوشی نیازمند پشتیبانی دوربین یا کنترل‌کننده همیشه‌روشن است." else "In the intended behavior, Patrol resumes after Auto Tracking. Running with the phone off requires camera support or an always-on controller.",color=Muted,fontSize=12.sp)
    }
}

@Composable private fun SetupScreen(vm:AuraViewModel){
    var ssid by remember{mutableStateOf("")}; var password by remember{mutableStateOf("")}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
        ScreenHeading(if(vm.isFa) "افزودن دوربین" else "ADD CAMERA",if(vm.isFa) "اتصال امن در شبکه محلی یا اینترنت" else "Secure setup for LAN or remote access")
        Surface(color=Panel,shape=RoundedCornerShape(22.dp)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){Text(if(vm.isFa) "راه‌اندازی Wi‑Fi با QR" else "WI-FI QR PROVISIONING",color=Electric,fontSize=11.sp,fontWeight=FontWeight.Bold);Text(if(vm.isFa) "نام و رمز شبکه را وارد کنید. برای نمایش QR واقعی، قالب رسمی CareCam Pro لازم است." else "Enter Wi-Fi credentials. The official CareCam Pro QR format is required to generate a real pairing code.",fontSize=12.sp,color=Muted);OutlinedTextField(ssid,{ssid=it},label={Text(if(vm.isFa) "نام شبکه Wi-Fi" else "Wi-Fi network name")},singleLine=true);OutlinedTextField(password,{password=it},label={Text(if(vm.isFa) "رمز شبکه Wi-Fi" else "Wi-Fi password")},singleLine=true,visualTransformation=PasswordVisualTransformation());Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF0C1422)),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.QrCode2,null,tint=Muted,modifier=Modifier.size(42.dp));Text(if(vm.isFa) "QR واقعی پس از دریافت پروتکل رسمی" else "Real QR pending official format",color=Muted,fontSize=10.sp,textAlign=TextAlign.Center)}};Button(onClick={vm.msg("اطلاعات شبکه فقط در فرم باقی می‌ماند؛ کد جفت‌سازی ساخته یا ارسال نشد.","Credentials stay in the form; no pairing code was generated or sent.")},modifier=Modifier.fillMaxWidth(),enabled=ssid.isNotBlank()&&password.isNotBlank()){Text(if(vm.isFa) "ساخت کد جفت‌سازی" else "GENERATE PAIRING CODE")}}
        }
        Surface(color=Panel,shape=RoundedCornerShape(22.dp)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(if(vm.isFa) "اتصال LAN / راه دور" else "LAN / REMOTE CONNECTION",color=Electric,fontWeight=FontWeight.Bold);Text(if(vm.isFa) "کشف ONVIF و RTSP تا زمان آزمایش روی Y335 غیرفعال است. برای دسترسی اینترنتی، طراحی نهایی باید از TLS و احراز هویت امن استفاده کند؛ بازکردن مستقیم پورت دوربین توصیه نمی‌شود." else "ONVIF and RTSP discovery remain unverified on Y335. Remote access must use TLS and secure authentication; direct camera port forwarding is not recommended.",color=Muted,fontSize=12.sp)}}
    }
}

@Composable private fun SettingsScreen(vm:AuraViewModel){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){ScreenHeading(if(vm.isFa) "تنظیمات" else "SETTINGS",if(vm.isFa) "زبان و قابلیت‌های دوربین" else "Language and camera capabilities");Surface(color=Panel,shape=RoundedCornerShape(20.dp)){Column(Modifier.padding(18.dp)){Text(if(vm.isFa) "زبان برنامه" else "APP LANGUAGE",color=Muted,fontSize=10.sp);Row(verticalAlignment=Alignment.CenterVertically){Text(if(vm.isFa) "فارسی" else "Persian",Modifier.weight(1f));Switch(checked=!vm.isFa,onCheckedChange={vm.isFa=!it}) ;Text("English")}}};Surface(color=Panel,shape=RoundedCornerShape(20.dp)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Text(if(vm.isFa) "وضعیت سازگاری دوربین" else "CAMERA CAPABILITIES",fontWeight=FontWeight.Bold);listOf(if(vm.isFa) "تصویر زنده · بررسی‌نشده" else "Live video · unverified",if(vm.isFa) "کنترل PTZ · بررسی‌نشده" else "PTZ control · unverified",if(vm.isFa) "ضبط و نشانگر رویداد · بررسی‌نشده" else "Recording & event markers · unverified",if(vm.isFa) "تشخیص و ردیابی حرکت · بررسی‌نشده" else "Motion detection & tracking · unverified").forEach{Row{Icon(Icons.Default.HelpOutline,null,tint=Electric,modifier=Modifier.size(17.dp));Spacer(Modifier.width(8.dp));Text(it,fontSize=12.sp,color=Muted)}}}};Text(if(vm.isFa) "آداپترها تا دریافت SDK رسمی یا گذراندن آزمون ONVIF/RTSP ساخته نشده‌اند. نسخه فعلی رابط و گردش‌کار نمایشی است." else "Adapters are pending an official SDK or verified ONVIF/RTSP tests. This version demonstrates UI and workflows only.",color=Muted,fontSize=12.sp)}}

@Composable private fun ScreenHeading(title:String,subtitle:String){Column(Modifier.padding(top=8.dp,bottom=8.dp)){Text(title,fontWeight=FontWeight.Black,fontSize=23.sp);Spacer(Modifier.height(3.dp));Text(subtitle,color=Muted,fontSize=12.sp)}}
@Composable private fun Navigation(vm:AuraViewModel){NavigationBar(containerColor=Panel){val items=if(vm.isFa) listOf("دوربین","گشت","افزودن","تنظیمات") else listOf("Camera","Patrol","Setup","Settings");val icons=listOf(Icons.Default.Videocam,Icons.Default.Route,Icons.Default.AddLink,Icons.Default.Settings);items.forEachIndexed{i,label->NavigationBarItem(selected=vm.tab==i,onClick={vm.tab=i},icon={Icon(icons[i],null)},label={Text(label,fontSize=9.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Electric,selectedTextColor=Electric,unselectedIconColor=Muted,unselectedTextColor=Muted,indicatorColor=Color(0xFF1A2B43)))}}}
