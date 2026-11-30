package ru.naks.trainer
import org.json.JSONObject
data class UpdateInfo(val code:Int,val version:String,val url:String,val bytes:Long,val sha256:String)
object UpdateCatalog {
 fun parse(json:String,currentCode:Int):UpdateInfo?{
  val o=JSONObject(json)
  if(o.optBoolean("draft")||o.optBoolean("prerelease"))return null
  val version=o.getString("tag_name").removePrefix("v")
  require(Regex("[0-9]+\\.[0-9]+\\.[0-9]+").matches(version)){"Неизвестный формат версии"}
  val assets=o.getJSONArray("assets")
  val pattern=Regex("Naks-release-([0-9]+)\\.apk")
  for(i in 0 until assets.length()){
   val a=assets.getJSONObject(i)
   val name=a.getString("name")
   val code=pattern.matchEntire(name)?.groupValues?.get(1)?.toIntOrNull()?:continue
   if(code<=currentCode)continue
   val url=a.getString("browser_download_url")
   val expected="https://github.com/smoc1983-web/Naks/releases/download/v"+version+"/"+name
   require(url==expected){"Недопустимый адрес APK"}
   val size=a.getLong("size");require(size in 1..(100L*1024*1024)){"Недопустимый размер APK"}
   val hash=a.optString("digest","").removePrefix("sha256:")
   require(Regex("[0-9a-fA-F]{64}").matches(hash)){"Нет контрольной суммы APK"}
   return UpdateInfo(code,version,url,size,hash.lowercase())
  }
  return null
 }
}
