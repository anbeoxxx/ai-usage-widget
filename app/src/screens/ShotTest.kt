package vn.stan.usage
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File

class ShotApp:android.app.Application(){
 override fun onCreate(){
  super.onCreate()
  prefs().edit().putBoolean("mock",true).apply()
  androidx.work.WorkManager.initialize(this,androidx.work.Configuration.Builder().build())
 }
}
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application=ShotApp::class,sdk=[34], qualifiers="w1200dp-h960dp-mdpi")
class ShotTest{
 @get:Rule val rule=createAndroidComposeRule<Main>()
 fun save(name:String,b:Bitmap){
  val dir=File("../docs/screenshots").apply { mkdirs() }
  File(dir,"$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
 }
 @Test fun preview(){
  val c=rule.activity
  val o=defaults(0)
  save("dual-portrait",render(c,o,false,true,420,224))
  save("dual-landscape",render(c,o,false,true,500,193))
  val s11=render(c,o,false,true,500,220)
  save("dual-s11",s11)
  for(x in listOf(0,250)){
   fun ink(left:Int,top:Int)= (top until top+20).count { y ->
    (x+left until x+110).any { xx -> android.graphics.Color.red(s11.getPixel(xx,y))>=128 }
   }
   val title=ink(18,24)
   Assert.assertTrue(title in 11..13)
   for(top in listOf(84,161)){
    val percent=ink(53,top)
    Assert.assertEquals(title.toDouble(),percent.toDouble(),1.0)
   }
  }
  save("dual-narrow",dualBitmap(250,165,defaults(0).put("Giờ reset",1).put("Còn lại",1),
   List(2){listOf(Meter("5h",0,604799),Meter("Tuần",100,604799))},0))
  val edge=dualBitmap(320,180,o,listOf(
   listOf(Meter("5h",0,18000),Meter("Tuần",100,604799)),
   listOf(Meter("Tuần",39,0))),0)
  save("dual-edge",edge)
  Assert.assertEquals(0xff353538.toInt(),edge.getPixel(30,93))
  Assert.assertEquals(0xffa62c35.toInt(),edge.getPixel(145,156))
  Assert.assertEquals(0xff353538.toInt(),edge.getPixel(190,93))
  Assert.assertEquals(0xffdedee0.toInt(),edge.getPixel(190,156))
  Assert.assertEquals(0xff353538.toInt(),edge.getPixel(280,156))
  rule.waitForIdle()
  listOf("dual","single","number","strip").forEachIndexed { i,name->save(name,render(c,defaults(i),i==3,i==0)) }
  rule.runOnIdle {
   val view=c.window.decorView
   val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
   view.draw(android.graphics.Canvas(b))
   save("editor",b)
  }
 }
}
