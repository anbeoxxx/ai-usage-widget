package vn.stan.usage
import org.json.JSONObject
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class Meter(val label:String,val used:Int,val reset:Long)
val names=listOf("Claude","Codex")
val periods=listOf("5h","Tuần","Opus","Sonnet")
fun parse(index:Int, json:String, now:Long):List<Meter>{
 val root=JSONObject(json)
 val data=if(index==0) root else root.getJSONObject("rate_limit")
 val keys=if(index==0) listOf("five_hour","seven_day","seven_day_opus","seven_day_sonnet") else listOf("primary_window","secondary_window")
 return keys.mapIndexedNotNull { i,key ->
  data.optJSONObject(key)?.let {
   val used=it.optDouble(if(index==0)"utilization" else "used_percent")
   if(!used.isFinite()) return@mapIndexedNotNull null
   Meter(periods[i],used.toInt(),
    if(index==0) runCatching { Instant.parse(it.getString("resets_at")).epochSecond }.getOrDefault(0L)
    else it.optLong("reset_at",if(it.isNull("reset_after_seconds")) 0L else now+it.optLong("reset_after_seconds")))
  }
 }.also { require(it.isNotEmpty()) }
}
fun pace(m:Meter,now:Long)= (1f-(m.reset-now)/(if(m.label=="5h")18000f else 604800f)).coerceIn(0f,1f)
fun tint(v:Int,y:Int,r:Int,base:Int)=when{
 v>=r -> 0xfffb565c.toInt()
 v>=y -> 0xffffb522.toInt()
 else -> base
}
fun delaySeconds(n:Int,retry:String?,now:Long)=maxOf(30L shl n.coerceIn(0,7),
 retry?.toLongOrNull() ?: runCatching { ZonedDateTime.parse(retry,DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond()-now }.getOrDefault(0L))
