package vn.stan.usage
import android.appwidget.AppWidgetManager
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.work.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class Main:ComponentActivity(){
 override fun onCreate(state:Bundle?){
  super.onCreate(state)
  WorkManager.getInstance(this).enqueueUniquePeriodicWork("backup",ExistingPeriodicWorkPolicy.KEEP,
   PeriodicWorkRequestBuilder<Backup>(15,TimeUnit.MINUTES).build())
  setContent { Editor() }
 }
 @Composable fun Editor(){
  val p=prefs()
  val config=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1)
  val ids=ids()

  var id by remember { mutableIntStateOf(if(config>0)config else ids.firstOrNull() ?: -1) }
  var raw by remember(id){ mutableStateOf(options(id).toString()) }
  val o=JSONObject(raw)
  var revision by remember { mutableIntStateOf(0) }
  val scope=rememberCoroutineScope()
  fun reload(){scope.launch { refresh(this@Main);revision++ }}
  var login by remember { mutableIntStateOf(-1) }
  if(login>=0){
   BackHandler { login=-1 }
   Login(login){ login=-1;reload() }
   return
  }
  fun permission(){if(android.os.Build.VERSION.SDK_INT>=33)requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"),1)}
  MaterialTheme(colorScheme=darkColorScheme(primary=androidx.compose.ui.graphics.Color(0xff58e0c6))){
   Surface(Modifier.fillMaxSize()){
    BoxWithConstraints(Modifier.safeDrawingPadding().padding(16.dp)){
     val wide=maxWidth>=840.dp
     val list:@Composable ()->Unit={
      Text("AI Usage",style=MaterialTheme.typography.headlineMedium)
      Text("Widget",color=MaterialTheme.colorScheme.primary)
      if(ids.isEmpty()) Text("Thêm widget từ màn hình chính")
      for(num in ids) TextButton(onClick={id=num},enabled=config<=0 && id!=num){
       Text(listOf("Kép","Đơn","Số lớn","Dài")[kind(num)]+" #$num")
      }
     }
     val preview:@Composable ()->Unit={
      Text("Xem trước",style=MaterialTheme.typography.titleLarge)
      Image(remember(raw,revision,id){render(this@Main,o,kind(id)==3)}.asImageBitmap(),"Widget",Modifier.fillMaxWidth().heightIn(max=240.dp))
      Button(onClick={
       p.edit().putString("w$id",raw).apply()
       scope.launch {
        redraw(this@Main)
        if(config>0){
         setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id))
         finish()
        }else android.widget.Toast.makeText(this@Main,"Đã lưu",0).show()
       }
      }){Text("Áp dụng")}
     }
     val controls:@Composable ()->Unit={
      fun change(k:String,v:Any){raw=o.put(k,v).toString()}
      @Composable fun title(s:String){
       HorizontalDivider(Modifier.padding(vertical=12.dp))
       Text(s,style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
      }
      @Composable fun choice(k:String,values:String){
       val opts=values.split("/")
       Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
        Text(k)
        TextButton(onClick={
         val n=(o.n(k)+1)%opts.size
         change(k,n)
         if(k=="Thông báo" && n==1)permission()
        }){Text(opts[o.n(k)]+"  ›")}
       }
      }
      @Composable fun toggle(k:String,value:Boolean,action:(Boolean)->Unit){
       Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(k);Switch(value,action)}
      }
      title("Nội dung")
      choice("Nguồn","Cả hai/Claude/Codex")
      choice("Kiểu","Vòng/Thanh/Số lớn")
      choice("Còn lại","Đã dùng/Còn lại")
      for(k in listOf("Tuần","Opus","Sonnet","Vạch nhịp"))choice(k,"Tắt/Bật")
      choice("Giờ reset","Đếm ngược/Giờ cụ thể")
      title("Ngưỡng màu")
      for(k in listOf("Vàng","Đỏ","Trong suốt","Bo góc")){
       if(k=="Trong suốt"){
        choice("Thông báo","Tắt/Bật")
        title("Giao diện")
        choice("Nền","Tối/Sáng/Kính/Theo máy")
       }
       Text("$k · ${o.n(k)}")
       Slider(o.n(k).toFloat(),{change(k,it.toInt())},valueRange=when(k){
        "Vàng"->0f..o.n("Đỏ").toFloat()
        "Đỏ"->o.n("Vàng").toFloat()..100f
        "Bo góc"->0f..48f
        else->0f..100f
       })
      }
      choice("Cỡ chữ","S/M/L/XL")
      choice("Logo","Tắt/Bật")
      var hex by remember(id){mutableStateOf(o.getString("Màu"))}
      Row {
       for(h in listOf("#49DCC1","#A591FF","#F68E63","#69BFFF","#E97AC6","#C1EA65"))
        Box(Modifier.padding(5.dp).size(29.dp).background(androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(h)),androidx.compose.foundation.shape.CircleShape).clickable { hex=h;change("Màu",h) })
      }
      OutlinedTextField(hex,{hex=it;if(it.matches(Regex("#[0-9a-fA-F]{6}")))change("Màu",it)},label={Text("Màu nhấn #RRGGBB")})
      title("Làm mới")
      toggle("Theo dõi liên tục",p.getBoolean("live",false)){
       val service=Intent(this@Main,Live::class.java)
       if(it){permission();startForegroundService(service)}else stopService(service)
       p.edit().putBoolean("live",it).apply();revision++
      }
      val ix=p.getInt("interval",1)
      TextButton(onClick={p.edit().putInt("interval",(ix+1)%5).apply();revision++}){ Text("Chu kỳ · ${intervals[ix]} giây  ›") }
      for(k in listOf("unlock","mock"))toggle(if(k=="mock")"Dữ liệu giả" else "Khi mở khóa",p.getBoolean(k,k=="unlock")){
       p.edit().putBoolean(k,it).apply();revision++;scope.launch { redraw(this@Main) }
      }
      title("Tài khoản")
      for(i in names.indices){
       Text(names[i]+" · "+(p.getString("err$i",null) ?: if(p.getBoolean("mock",false))"Dữ liệu giả" else if(p.contains("data$i"))"Đã kết nối" else "Chưa đăng nhập"))
       Row {
        TextButton(onClick={login=i}){Text("Đăng nhập lại")}
        TextButton(onClick={
         synchronized(Provider){
          vault().edit().remove("cookie$i").apply()
          p.edit().remove("err$i").remove("data$i").apply()
         }
         CookieManager.getInstance().removeAllCookies(null)
         revision++;scope.launch { redraw(this@Main) }
        }){Text("Đăng xuất")}
       }
      }
      TextButton(onClick={reload()}){Text("Làm mới ngay")}
      if(p.getInt("latest",0)>packageManager.getPackageInfo(packageName,0).versionCode)Button(onClick={startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(release+"app-release.apk")))}){Text("Có bản mới")}
      title("Mẫu đã lưu")
      for(i in 1..3)Row {
       TextButton(onClick={p.edit().putString("preset$i",raw).apply();revision++}){Text("Lưu mẫu $i")}
       if(p.contains("preset$i"))TextButton(onClick={raw=p.getString("preset$i",raw)!!;hex=JSONObject(raw).getString("Màu")}){Text("Áp dụng")}
      }
     }
     if(wide)Row(horizontalArrangement=Arrangement.spacedBy(20.dp)){
      Column(Modifier.width(160.dp).verticalScroll(rememberScrollState())){list()}
      Column(Modifier.weight(1f)){preview()}
      Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){controls()}
     }else Column(Modifier.verticalScroll(rememberScrollState())){list();preview();controls()}
    }
   }
  }
 }
 @Composable fun Login(i:Int,done:()->Unit){
  val url=if(i==0)"https://claude.ai/login" else "https://chatgpt.com/auth/login"
  var view by remember { mutableStateOf<WebView?>(null) }
  DisposableEffect(Unit){onDispose { view?.destroy() }}
  Column(Modifier.safeDrawingPadding()){
   Button(onClick={
    val cookies=CookieManager.getInstance().getCookie(url).orEmpty().split("; ").filter {
     if(i==0)it.startsWith("sessionKey=") else it.substringBefore('=').contains("session-token")
    }.joinToString("; ")
    if(cookies.isNotEmpty()){
     vault().edit().putString("cookie$i",cookies).apply()
     prefs().edit().putString("ua",view?.settings?.userAgentString).apply()
     CookieManager.getInstance().removeAllCookies(null)
     done()
    }else android.widget.Toast.makeText(this@Main,"Chưa tìm thấy phiên đăng nhập",0).show()
   }){Text("Hoàn tất đăng nhập")}
   AndroidView(factory={WebView(it).apply{
    view=this
    settings.javaScriptEnabled=true
    settings.domStorageEnabled=true
    settings.allowFileAccess=false
    webViewClient=WebViewClient()
    loadUrl(url)
   }})
  }
 }
}