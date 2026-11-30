package ru.naks.trainer
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
class UpdateCatalogTest{
 private fun release(code:Int=3,url:String="https://github.com/smoc1983-web/Naks/releases/download/v0.1.2/Naks-release-3.apk",digest:String="sha256:"+"a".repeat(64)):String=
  JSONObject().put("tag_name","v0.1.2").put("draft",false).put("prerelease",false).put("assets",JSONArray().put(JSONObject().put("name","Naks-release-"+code+".apk").put("browser_download_url",url).put("size",12345).put("digest",digest))).toString()
 @Test fun newer(){assertEquals(3,UpdateCatalog.parse(release(),2)?.code)}
 @Test fun same(){assertNull(UpdateCatalog.parse(release(),3))}
 @Test fun older(){assertNull(UpdateCatalog.parse(release(),4))}
 @Test(expected=IllegalArgumentException::class) fun rejectsWrongHost(){UpdateCatalog.parse(release(url="https://example.com/test.apk"),2)}
 @Test(expected=IllegalArgumentException::class) fun requiresDigest(){UpdateCatalog.parse(release(digest=""),2)}
}
