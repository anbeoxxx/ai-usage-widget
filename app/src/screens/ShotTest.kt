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
  rule.runOnIdle { }
  rule.waitForIdle()
  listOf("dual","single","number","strip").forEachIndexed { i,name->save(name,render(c,defaults(i),i==3)) }
  rule.runOnIdle {
   val view=c.window.decorView
   val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
   view.draw(android.graphics.Canvas(b))
   save("editor",b)
  }
 }
}