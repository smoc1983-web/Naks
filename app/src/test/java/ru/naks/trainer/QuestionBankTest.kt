package ru.naks.trainer
import org.junit.Test
import org.junit.Assert.*
import java.io.File
import org.json.JSONArray
class QuestionBankTest {
 private fun raw()=File("src/main/assets/questions.json").readText(Charsets.UTF_8)
 @Test fun bundledBankLoads(){
  val questions=QuestionBank.parse(raw())
  assertTrue(questions.size>=48)
  assertEquals("",questions.getValue("B01-2").diagram)
  assertTrue(questions.values.all{it.options.size==4 && it.correct in it.options.indices})
  assertTrue(setOf(0,1,2,4,5).all{g->questions.values.any{it.group==g}})
 }
 @Test fun missingOptionalDiagramDoesNotBreakEntireBank(){
  val array=JSONArray(raw())
  for(i in 0 until array.length())array.getJSONObject(i).remove("diagram")
  assertEquals(array.length(),QuestionBank.parse(array.toString()).size)
 }
 @Test fun nullOptionalDiagramDoesNotBreakBank(){
  val array=JSONArray(raw())
  array.getJSONObject(0).put("diagram",org.json.JSONObject.NULL)
  assertEquals("",QuestionBank.parse(array.toString()).values.first().diagram)
 }
 @Test(expected=IllegalArgumentException::class) fun rejectsInvalidAnswer(){
  val array=JSONArray(raw());array.getJSONObject(0).put("correct",4)
  QuestionBank.parse(array.toString())
 }
 @Test(expected=IllegalArgumentException::class) fun rejectsDuplicateId(){
  val array=JSONArray(raw());array.put(array.getJSONObject(0))
  QuestionBank.parse(array.toString())
 }
}
