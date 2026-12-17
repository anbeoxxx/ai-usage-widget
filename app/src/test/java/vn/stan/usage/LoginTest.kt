package vn.stan.usage
import org.junit.Assert.*
import org.junit.Test
class LoginTest {
 @Test fun ua(){
  assertEquals("(Android) Chrome/123 Mobile",cleanUA("(Android; wv) Version/4.0 Chrome/123 Mobile"))
 }
 @Test fun cookies(){
  val raw="sessionKey=a=b;other=session-token; sessionKey2=b; __Secure-session-token.0=x; session-token.1=y"
  assertEquals("sessionKey=a=b",sessions(0,raw))
  assertEquals("__Secure-session-token.0=x; session-token.1=y",sessions(1,raw))
  assertEquals("",sessions(1,"session-token="))
 }
 @Test fun logout(){
  for(i in 0..1){
   val ops=deletions(i,"foo=a; __Host-bar=b")
   assertEquals(4,ops.size)
   assertTrue(ops.all { (url,value)->url==origin(i) && url!=origin(1-i) &&
    "Max-Age=0" in value && origin(1-i).split('/')[2] !in value })
  }
 }
}
