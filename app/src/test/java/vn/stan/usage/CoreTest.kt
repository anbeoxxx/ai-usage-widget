package vn.stan.usage
import org.junit.Assert.*
import org.junit.Test

class CoreTest {
 @Test fun claude(){
 val ms=parse(0,"""{"five_hour":{"utilization":45,"resets_at":"2026-01-01T00:00:00Z"},"seven_day":{"utilization":80},"seven_day_opus":null,"seven_day_sonnet":{"utilization":12}}""",0)
 assertEquals(listOf(45,80,12),ms.map{it.used})
 assertEquals(1767225600L,ms.first().reset)
 }
 @Test fun codex(){
 assertEquals(listOf(Meter("5h",33,400),Meter("Tuần",19,999)),parse(1,
 """{"rate_limit":{"primary_window":{"used_percent":33,"reset_after_seconds":300},"secondary_window":{"used_percent":19,"reset_at":999}}}""",100))
 }
 @Test fun missingWindow(){
  assertEquals(listOf(Meter("Tuần",61,0)),parse(1,
   """{"rate_limit":{"primary_window":{"used_percent":null},"secondary_window":{"used_percent":61}}}""",100))
 }
 @Test fun pacemaker(){assertEquals(.5f,pace(Meter("5h",0,9000),0),.001f)}
 @Test fun colors(){
 assertEquals(7,tint(69,70,90,7))
 assertEquals(0xffffb522.toInt(),tint(70,70,90,7))
 assertEquals(0xfffb565c.toInt(),tint(90,70,90,7))
 }
 @Test fun backoff(){
 assertEquals(60L,delaySeconds(1,null,0))
 assertEquals(180L,delaySeconds(2,"180",0))
 assertEquals(120L,delaySeconds(0,"Thu, 1 Jan 1970 00:02:00 GMT",0))
 }
}