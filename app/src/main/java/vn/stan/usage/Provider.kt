package vn.stan.usage
import android.content.Context
import androidx.security.crypto.*
import okhttp3.*
import org.json.*
import java.time.Instant

fun now()=Instant.now().epochSecond
fun Context.prefs()=getSharedPreferences("settings",0)
fun Context.vault()=EncryptedSharedPreferences.create(this,"private",MasterKey.Builder(this)
 .setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
 EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
 EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
const val release="https://github.com/anbeoxxx/ai-usage-widget/releases/download/android-latest/"
object Provider {
 private val client=OkHttpClient.Builder().followRedirects(false).build()
 @Synchronized fun sync(c:Context){
  val p=c.prefs()
  val v=c.vault()
  for(i in names.indices){
   val cookie=v.getString("cookie$i",null) ?: continue
   if(now()<p.getLong("until$i",0)) continue
   var error="Lỗi"
   fun get(url:String,token:String?=null):String{
    val b=Request.Builder().url(url).header("User-Agent",p.getString("ua","Mozilla/5.0")!!)
    if(token==null)b.header("Cookie",cookie) else b.header("Authorization","Bearer $token")
    client.newCall(b.build()).execute().use {
     if(it.code in listOf(401,403))error="Cần đăng nhập lại"
     if(it.code==429 || it.code>=500){
      val n=p.getInt("fail$i",0)
      p.edit().putLong("until$i",now()+delaySeconds(n,it.header("Retry-After"),now())).putInt("fail$i",n+1).apply()
     }
     check(it.isSuccessful)
     return it.body!!.string()
    }
   }
   runCatching {
    val raw=if(i==0){
     val base="https://claude.ai/api/organizations"
     val id=java.util.UUID.fromString(JSONArray(get(base)).getJSONObject(0).getString("uuid"))
     get("$base/$id/usage")
    }else{
     val token=JSONObject(get("https://chatgpt.com/api/auth/session")).optString("accessToken")
     if(token.isBlank()){error="Cần đăng nhập lại";error("auth")}
     get("https://chatgpt.com/backend-api/wham/usage",token)
    }
    val meters=parse(i,raw,now())
    p.edit().putString("data$i",raw).putLong("time$i",now()).remove("err$i").remove("fail$i").apply()
    alerts(c,i,meters)
   }.onFailure { p.edit().putString("err$i",error).apply() }
  }
  if(now()-p.getLong("checked",0)>=21600){
   p.edit().putLong("checked",now()).apply()
   runCatching {
    val version=client.newBuilder().followRedirects(true).build().newCall(Request.Builder().url(release+"version.json").build())
     .execute().use { JSONObject(it.body!!.string()).getInt("versionCode") }
    p.edit().putInt("latest",version).apply()
   }
  }
 }
}
