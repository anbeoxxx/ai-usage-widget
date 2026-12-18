package vn.stan.usage
import android.appwidget.AppWidgetManager
import android.content.*
import android.graphics.*
import android.graphics.Color
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color as UiColor
import androidx.glance.*
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.*
import androidx.glance.action.*
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import org.json.JSONObject
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

val kinds=listOf(Dual::class.java,Single::class.java,Number::class.java,Strip::class.java)
fun Context.ids()=kinds.flatMap { AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this,it)).toList() }
fun Context.kind(id:Int)=kinds.indexOfFirst { it.name==AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider?.className }.coerceAtLeast(0)
fun defaults(k:Int)=JSONObject().put("Nguồn",if(k==0)0 else 1).put("Kiểu",listOf(0,1,2,1)[k])
 .put("Tuần",1).put("Vạch nhịp",1).put("Logo",1).put("Vàng",70).put("Đỏ",90).put("Bo góc",20).put("Cỡ chữ",1).put("Màu","#49DCC1")
fun Context.options(id:Int)=prefs().getString("w$id",null)?.let(::JSONObject) ?: defaults(kind(id))

fun JSONObject.n(key:String)=optInt(key)
fun JSONObject.on(key:String)=n(key)==1
fun JSONObject.sources()=names.indices.filter { n("Nguồn")==0 || n("Nguồn")==it+1 }
fun Context.meters(i:Int,o:JSONObject):List<Meter>{
 val p=prefs()
 val all=if(p.getBoolean("mock",false)) periods.take(if(i==0)4 else 2).mapIndexed { j,l ->
 Meter(l,listOf(43,78,22,55)[j]+i*14,now()+if(j==0)7200 else 172800)
 } else if(p.contains("err$i")) emptyList() else runCatching { parse(i,p.getString("data$i","")!!,p.getLong("time$i",0)) }.getOrDefault(emptyList())
 return all.filter { it.label=="5h" || o.on(it.label) }
}
fun light(c:Context,o:JSONObject)=o.n("Nền")==1 || (o.n("Nền")==3 && c.resources.configuration.uiMode and 48==16)
fun render(c:Context,o:JSONObject,strip:Boolean,dual:Boolean=false,wPx:Int=960,hPx:Int=420):Bitmap {
 val sources=o.sources()
 if(dual && sources.size==2) return dualBitmap(wPx,hPx,o,sources.map { c.meters(it,o) },now(),
  android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,12f,c.resources.displayMetrics)/12f)
 val w=if(strip || sources.size==2)960 else 480
 val h=if(strip)160 else 420
 val bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
 val canvas=Canvas(bitmap)
 val p=Paint(Paint.ANTI_ALIAS_FLAG)
 val fg=if(light(c,o))Color.BLACK else Color.WHITE
 p.color=if(light(c,o))0xfff2f6fa.toInt() else 0xff141925.toInt()
 p.alpha=((100-o.n("Trong suốt"))*(if(o.n("Nền")==2)1.45 else 2.55)).toInt()
 val r=o.n("Bo góc")*3f
 canvas.drawRoundRect(0f,0f,w.toFloat(),h.toFloat(),r,r,p)
 val width=w.toFloat()/sources.size
 fun label(s:String,x:Float,y:Float,size:Float,color:Int=fg){
  p.color=color;p.style=Paint.Style.FILL;p.textSize=size*(.86f+o.n("Cỡ chữ")*.12f)
  p.isFakeBoldText=size>=36
  canvas.drawText(s,x,y,p)
 }
 sources.forEachIndexed { col,i ->
  val x=width*col+30
  val ms=c.meters(i,o)
  label((if(o.on("Logo"))listOf("✳ ","◎ ")[i] else "")+names[i],x,if(strip)88f else 53f,36f)
  if(ms.isEmpty())label(c.prefs().getString("err$i","Chưa đăng nhập")!!,if(strip)x+210 else x,if(strip)88f else 210f,24f)
  ms.forEachIndexed { j,m ->
   val value=if(o.on("Còn lại"))100-m.used else m.used
   val color=tint(m.used,o.n("Vàng"),o.n("Đỏ"),Color.parseColor(o.getString("Màu")))
   val sec=(m.reset-now()).coerceAtLeast(0)
   val time=when{
    m.reset<=0 -> "—"
    o.on("Giờ reset")->Instant.ofEpochSecond(m.reset).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm dd/MM"))
    else -> "${sec/3600}h ${sec/60%60}p"
   }
   val ring=!strip && o.n("Kiểu")==0
   val step=310f/ms.size
   val y=if(strip) 78f+(j-(ms.size-1)/2f)*minOf(55f,135f/ms.size) else 90f+j*step+step*.42f
   val left=when { strip->x+195;ring->x+212;else->x }
   val right=x+width-60
   if(ring){
    val radius=90f-j*21
    p.style=Paint.Style.STROKE;p.strokeWidth=15f;p.strokeCap=Paint.Cap.ROUND
    for(track in listOf(true,false)){
     p.color=if(track)0x42888888 else color
     canvas.drawArc(x+95-radius,235-radius,x+95+radius,235+radius,-90f,if(track)360f else 3.6f*value,false,p)
    }
   }
   val big=o.n("Kiểu")==2 && !strip
   label(m.label,left,y,28f)
   label("$value%",left+if(big)115 else 96,y,if(big)minOf(82f,step*.55f) else 38f,color)
   if(!strip)label(time,if(big)left+115 else if(ring)left else right-147,y+if(ring || big)30 else 0,21f)
   if(!ring && !big){
    val a=if(strip)left+210 else left
    val b=if(strip)y-10 else y+25
    p.color=0x56888888;canvas.drawRoundRect(a,b,right,b+12,6f,6f,p)
    p.color=color;canvas.drawRoundRect(a,b,a+(right-a)*value/100,b+12,6f,6f,p)
    if(o.on("Vạch nhịp") && m.reset>0){
     val z=a+(right-a)*(if(o.on("Còn lại"))1-pace(m,now()) else pace(m,now()))
     p.color=fg;canvas.drawRect(z-2,b-5,z+2,b+17,p)
    }
   }
  }
 }
 return bitmap
}
class Usage:GlanceAppWidget(){
 override val sizeMode=SizeMode.Exact
 override suspend fun provideGlance(context:Context,id:GlanceId){
  val num=GlanceAppWidgetManager(context).getAppWidgetId(id)
  provideContent {
   currentState(longPreferencesKey("refresh"))
   val o=context.options(num)
   val kind=context.kind(num)
   val strip=kind==3
   val size=LocalSize.current
   val density=context.resources.displayMetrics.density
   val dual=kind==0 && o.sources().size==2
   Column(GlanceModifier.fillMaxSize().clickable(actionRunCallback<Refresh>())){
    val bitmap=render(context,o,strip,dual,(size.width.value*density).roundToInt(),(size.height.value*density).roundToInt())
    Image(ImageProvider(bitmap),"Mức sử dụng. Chạm để làm mới",GlanceModifier.fillMaxWidth().defaultWeight(),contentScale=if(dual)ContentScale.Fit else ContentScale.FillBounds)
    if(!strip && !dual) Text(if(context.prefs().getBoolean("mock",false))"Dữ liệu giả" else "Chạm để làm mới",style=TextStyle(color=ColorProvider(UiColor.Gray),fontSize=10.sp))
   }
  }
 }
}
abstract class Base:GlanceAppWidgetReceiver(){
 override val glanceAppWidget=Usage()
 override fun onDeleted(context:Context,appWidgetIds:IntArray){
  super.onDeleted(context,appWidgetIds)
  appWidgetIds.forEach { context.prefs().edit().remove("w$it").apply() }
 }
}
class Dual:Base()
class Single:Base()
class Number:Base()
class Strip:Base()
class Refresh:ActionCallback{
 override suspend fun onAction(context:Context,glanceId:GlanceId,parameters:ActionParameters){ refresh(context) }
}
