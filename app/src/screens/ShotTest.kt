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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[34], qualifiers="w1200dp-h960dp-mdpi")
class ShotTest{
 @get:Rule val rule=createAndroidComposeRule<Main>()
 fun save(name:String,b:Bitmap){
  val dir=File("../docs/screenshots").apply { mkdirs() }
  File(dir,"$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
 }
 @Test fun preview(){
  val c=rule.activity
  rule.runOnIdle { c.prefs().edit().putBoolean("mock",true).apply(); c.setContent { androidx.compose.runtime.key("mock") { c.Editor() } } }
  rule.waitForIdle()
  listOf("dual","single","number","strip").forEachIndexed { i,name->save(name,render(c,defaults(i),i==3)) }
  save("editor",rule.onRoot().captureToImage().asAndroidBitmap())
 }
}