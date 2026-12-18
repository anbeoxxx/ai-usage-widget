package vn.stan.usage

import android.graphics.*
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

fun dualBitmap(width:Int,height:Int,o:JSONObject,data:List<List<Meter>>,timestamp:Long,sp:Float=1f):Bitmap {
 val w=width.coerceAtLeast(1)
 val h=height.coerceAtLeast(1)
 val bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
 val canvas=Canvas(bitmap)
 val paint=Paint(Paint.ANTI_ALIAS_FLAG)
 val wine=0xffa62c35.toInt()
 val track=0xff353538.toInt()
 val gray=0xffccccd0.toInt()
 val medium=Typeface.create("sans-serif-medium",Typeface.NORMAL)
 val unit=minOf(w/420f,h/190f)
 val radius=o.n("Bo góc")*unit
 canvas.drawRoundRect(0f,0f,w.toFloat(),h.toFloat(),radius,radius,paint)
 val pad=16*unit
 val span=w/2f-2*pad
 val font=minOf(sp,h/164f,w/235f)*(.9f+.1f*o.n("Cỡ chữ"))
 val rowHeight=h*.35f
 val gap=7*unit
 fun measure(s:String,size:Float,bold:Boolean=false):Float {
  paint.typeface=if(bold) medium else Typeface.DEFAULT
  paint.textSize=size
  return paint.measureText(s)
 }
 fun draw(s:String,x:Float,y:Float,size:Float,color:Int,bold:Boolean=false){
  measure(s,size,bold)
  paint.color=color
  canvas.drawText(s,x,y,paint)
 }
 val rows=periods.take(if(o.on("Tuần"))2 else 1)
 val cells=names.indices.map { i -> rows.map { label ->
  val meter=data[i].firstOrNull { it.label==label }
  val reset=meter?.reset ?: 0L
  val sec=(reset-timestamp).coerceAtLeast(0)
  val time=when {
   reset<=0 -> "—"
   o.on("Giờ reset") -> runCatching {
    Instant.ofEpochSecond(reset).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm dd/MM"))
   }.getOrDefault("—")
   else -> "${sec/3600}h ${sec/60%60}p"
  }
  meter to time
 }}
 val labelWidth=measure("Tuần",12*font)
 val titleSize=16*font
 val valueWidth=measure("100%",titleSize,true)
 val wrap=span<180*font || cells.flatten().any { labelWidth+valueWidth+2*gap+measure(it.second,11*font)>span }
 cells.forEachIndexed { i,column ->
  val x=i*w/2f+pad
  draw(names[i],x,h*.18f,titleSize,Color.WHITE,true)
  column.forEachIndexed { j,(meter,time) ->
   val used=meter?.used?.coerceIn(0,100)
   val value=when {
    used==null -> "—"
    o.on("Còn lại") -> "${100-used}%"
    else -> "$used%"
   }
   val barY=h*.51f+j*rowHeight
   val baseline=barY-(if(wrap) 29 else 13)*font
   draw(rows[j],x,baseline,12*font,Color.WHITE)
   draw(value,x+labelWidth+gap,baseline,titleSize,Color.WHITE,true)
   val size=11*font*minOf(1f,span/measure(time,11*font))
   if(wrap) draw(time,x,barY-8*font,size,gray)
   else draw(time,x+span-measure(time,size),baseline,size,gray)
   val r=2.5f*unit
   fun bar(length:Float,color:Int){
    paint.color=color
    canvas.drawRoundRect(x,barY,x+length,barY+2*r,r,r,paint)
   }
   bar(span,track)
   if(used!=null && used>0) bar(span*used/100f,if(used==100) wine else 0xffdedee0.toInt())
  }
 }
 return bitmap
}
