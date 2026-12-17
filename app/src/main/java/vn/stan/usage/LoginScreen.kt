package vn.stan.usage
import android.graphics.Bitmap
import android.os.Message
import android.webkit.*
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import okhttp3.Request
import org.json.JSONObject

fun cleanUA(raw:String)=raw.replace("; wv","").replace(Regex("""\s*Version/[\d.]+"""),"")
fun origin(i:Int)=if(i==0)"https://claude.ai/" else "https://chatgpt.com/"
fun sessions(i:Int,raw:String?)=raw.orEmpty().split(';').map { it.trim() }.filter {
 val name=it.substringBefore('=')
 it.substringAfter('=',"").isNotBlank() && (if(i==0)name=="sessionKey" else "session-token" in name)
}.joinToString("; ")

fun deletions(i:Int,raw:String?)=raw.orEmpty().split(';').map { it.trim().substringBefore('=') }
 .filter { it.isNotEmpty() }.distinct().flatMap { name ->
 val url=origin(i)
 val expired="$name=; Max-Age=0; Path=/; Secure; HttpOnly"
 listOf(url to expired,url to "$expired; Domain="+url.removePrefix("https://").trimEnd('/'))
}

fun logoutCookies(i:Int){
 val jar=CookieManager.getInstance()
 jar.flush()
 deletions(i,jar.getCookie(origin(i))).forEach { (url,value)->jar.setCookie(url,value) }
 jar.flush()
}

private val verifier=okhttp3.OkHttpClient.Builder().followRedirects(false).build()
private fun verified(cookie:String,ua:String)=runCatching {
 val req=Request.Builder().url("https://chatgpt.com/api/auth/session")
  .header("Cookie",cookie).header("User-Agent",ua).build()
 verifier.newCall(req).execute().use {
  it.isSuccessful && (JSONObject(it.body!!.string()).opt("accessToken") as? String)?.isNotBlank()==true
 }
}.getOrDefault(false)

@Composable fun Main.Login(i:Int,done:()->Unit){
 val jar=remember { CookieManager.getInstance().apply { setAcceptCookie(true) } }
 val ua=remember { cleanUA(WebSettings.getDefaultUserAgent(this)) }
 val stack=remember { mutableStateListOf<WebView>() }
 val events=remember { Channel<Unit>(Channel.CONFLATED) }
 var progress by remember { mutableIntStateOf(0) }
 var problem by remember { mutableStateOf<String?>(null) }
 var manual by remember { mutableStateOf(false) }
 var key by remember { mutableStateOf("") }
 var saved by remember { mutableStateOf(false) }
 fun save(cookie:String){
  if(saved)return
  saved=true
  vault().edit().putString("cookie$i",cookie).apply()
  prefs().edit().putString("ua",ua).remove("until$i").remove("fail$i").apply()
  done()
 }
 fun read():String{
  jar.flush()
  return sessions(i,jar.getCookie(origin(i)))
 }
 LaunchedEffect(manual){
  if(manual)return@LaunchedEffect
  while(isActive && !saved){
   withTimeoutOrNull(1000){events.receive()}
   val cookie=read()
   if(cookie.isEmpty())continue
   if(i==0 || withContext(Dispatchers.IO){verified(cookie,ua)}){
    if(!manual && cookie==read())save(cookie)
   }else{
    problem="Chưa xác nhận được phiên ChatGPT"
    delay(4000)
   }
  }
 }
 fun close(w:WebView){
  if(!stack.remove(w))return
  (w.parent as? FrameLayout)?.removeView(w)
  w.destroy()
  problem=null
  progress=stack.lastOrNull()?.progress ?: 0
 }
 fun back(){
  val w=stack.lastOrNull() ?: return
  if(w.canGoBack())w.goBack() else if(stack.size>1)close(w) else done()
 }
 BackHandler { back() }
 DisposableEffect(Unit){onDispose { stack.toList().asReversed().forEach { close(it) } }}
 fun open(frame:FrameLayout):WebView{
  val w=WebView(frame.context)
  w.settings.apply {
   userAgentString=ua
   javaScriptEnabled=true
   domStorageEnabled=true
   allowFileAccess=false
   allowContentAccess=false
   setSupportMultipleWindows(true)
   javaScriptCanOpenWindowsAutomatically=true
  }
  jar.setAcceptThirdPartyCookies(w,true)
  w.webViewClient=object:WebViewClient(){
   override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest)=r.url.scheme !in listOf("http","https")
   override fun onPageStarted(v:WebView,url:String,icon:Bitmap?){
    if(v===stack.lastOrNull())problem=null
   }
   override fun onPageFinished(v:WebView,url:String){events.trySend(Unit)}
   override fun onReceivedError(v:WebView,r:WebResourceRequest,e:WebResourceError){
    if(r.isForMainFrame && v===stack.lastOrNull())problem="Không tải được trang, mã "+e.errorCode
   }
   override fun onReceivedHttpError(v:WebView,r:WebResourceRequest,e:WebResourceResponse){
    if(r.isForMainFrame && v===stack.lastOrNull())problem="HTTP "+e.statusCode
   }
  }
  w.webChromeClient=object:WebChromeClient(){
   override fun onProgressChanged(v:WebView,n:Int){if(v===stack.lastOrNull())progress=n}
   override fun onCreateWindow(v:WebView,dialog:Boolean,gesture:Boolean,msg:Message):Boolean{
    if(v!==stack.lastOrNull())return false
    (msg.obj as WebView.WebViewTransport).webView=open(frame)
    msg.sendToTarget()
    return true
   }
   override fun onCloseWindow(window:WebView){if(window!==stack.firstOrNull())close(window)}
  }
  stack.add(w)
  frame.addView(w,FrameLayout.LayoutParams(-1,-1))
  return w
 }
 Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()){
  Row {
   TextButton(onClick={back()}){Text("Quay lại")}
   TextButton(onClick={problem=null;stack.lastOrNull()?.reload();events.trySend(Unit)}){Text("Tải lại")}
   TextButton(onClick=done){Text("Đóng")}
  }
  if(i==0)TextButton(onClick={manual=true}){Text("Dán sessionKey thủ công")}
  problem?.let { Text(it) }
  if(progress<100)LinearProgressIndicator(progress/100f,Modifier.fillMaxWidth())
  AndroidView(factory={ctx->FrameLayout(ctx).apply {
   open(this).loadUrl(origin(i)+if(i==0)"login" else "")
  }},modifier=Modifier.weight(1f).fillMaxWidth())
 }
 if(manual)AlertDialog(onDismissRequest={manual=false;key=""},text={
  OutlinedTextField(key,{key=it.trim().removePrefix("sessionKey=")},label={Text("sessionKey")},
   singleLine=true,visualTransformation=PasswordVisualTransformation())
 },confirmButton={
  TextButton(enabled=key.isNotEmpty() && key.all { it in '!'..'~' && it!=';' },
   onClick={save("sessionKey=$key")}){Text("Lưu")}
 })
}
