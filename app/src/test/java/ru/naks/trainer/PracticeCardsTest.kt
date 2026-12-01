package ru.naks.trainer
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject

class PracticeCardsTest {
 private fun sample()="""{"schema":1,"cards":[{"id":"demo","title":"Учебная карта","source":"Пример","material":"Сталь","kss":2,"equipment":"РД","assembly":"Учебная сборка","geometry":"Учебные размеры","sequence":"Учебный порядок","notes":"Не рабочая инструкция","modes":[{"passes":"1","electrode":"2,5","current":"70–90","polarity":"Обратная"}]}]}"""
 @Test fun parsesCard(){
  val c=PracticeCards.parse(sample()).single()
  assertEquals(2,c.kss);assertEquals("70–90",c.modes.single().current)
 }
 @Test(expected=IllegalArgumentException::class) fun rejectsDuplicateIds(){
  val o=JSONObject(sample());val a=o.getJSONArray("cards");a.put(a.getJSONObject(0));PracticeCards.parse(o.toString())
 }
 @Test(expected=IllegalArgumentException::class) fun rejectsUnknownSchema(){
  PracticeCards.parse(JSONObject(sample()).put("schema",2).toString())
 }
 @Test(expected=IllegalArgumentException::class) fun rejectsEmptyModes(){
  val o=JSONObject(sample());o.getJSONArray("cards").getJSONObject(0).put("modes",org.json.JSONArray());PracticeCards.parse(o.toString())
 }
}
