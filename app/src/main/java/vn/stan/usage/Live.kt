package vn.stan.usage
import android.app.*
import android.content.*
import android.os.*
import androidx.glance.appwidget.*
import androidx.work.*
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit

val intervals=listOf(30,60,120,300,900)
fun Context.active()=getSystemService(PowerManager::class.java).isInteractive
fun Context.notice(text:String,channel:String="usage"):Notification{
 getSystemService(NotificationManager::class.java).createNotificationChannel(
 NotificationChannel(channel,channel,if(channel=="live")2 else 3))
 return Notification.Builder(this,channel).setSmallIcon(android.R.drawable.ic_popup_sync)
  .setContentTitle("AI Usage Widget").setContentText(text)
  .setContentIntent(PendingIntent.getActivity(this,0,Intent(this,Main::class.java),PendingIntent.FLAG_IMMUTABLE)).build()
}
fun alerts(c:Context,i:Int,ms:List<Meter>){
 for(id in c.ids()){
  val o=c.options(id)
  if(!o.on("Thông báo") || i !in o.sources())continue
  for(m in ms){
   val key="$id-$i-${m.label}"
   val level=listOf("Vàng","Đỏ").count { m.used>=o.n(it) }
   if(level>c.prefs().getInt(key,0)) c.getSystemService(NotificationManager::class.java)
    .notify(key.hashCode(),c.notice("${names[i]} • ${m.label} • ${m.used}%"))
   c.prefs().edit().putInt(key,level).apply()
  }
 }
}
suspend fun redraw(c:Context)=withContext(Dispatchers.IO){
 for(id in c.ids()){
  val gid=GlanceAppWidgetManager(c).getGlanceIdBy(id)
  updateAppWidgetState(c,gid){it[longPreferencesKey("refresh")]=System.nanoTime()}
  Usage().update(c,gid)
 }
}
suspend fun refresh(c:Context)=withContext(Dispatchers.IO){
 if(c.active() && !c.prefs().getBoolean("mock",false))Provider.sync(c)
 redraw(c)
}
class AfterUpgrade:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  if(intent.action!=Intent.ACTION_MY_PACKAGE_REPLACED)return
  val pending=goAsync()
  CoroutineScope(Dispatchers.IO).launch {
   try { redraw(context.applicationContext) } finally { pending.finish() }
  }
 }
}
class Backup(c:Context,p:WorkerParameters):CoroutineWorker(c,p){
 override suspend fun doWork():Result{
  if(applicationContext.active())refresh(applicationContext)
  return Result.success()
 }
}
class Live:Service(){
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
 private val unlock=object:BroadcastReceiver(){
  override fun onReceive(context:Context,intent:Intent){
   if(prefs().getBoolean("unlock",true))scope.launch { refresh(this@Live) }
  }
 }
 override fun onBind(intent:Intent?)=null
 override fun onCreate(){
  super.onCreate()
  startForeground(7,notice("Đang theo dõi khi màn hình bật","live"))
  registerReceiver(unlock,IntentFilter(Intent.ACTION_USER_PRESENT))
  scope.launch {
   while(isActive){
    if(active())refresh(this@Live)
    delay(intervals[prefs().getInt("interval",1)]*1000L)
   }
  }
 }
 override fun onTimeout(startId:Int,fgsType:Int){stopSelf()}
 override fun onDestroy(){
  unregisterReceiver(unlock)
  scope.cancel()
  prefs().edit().putBoolean("live",false).apply()
  super.onDestroy()
 }
}
