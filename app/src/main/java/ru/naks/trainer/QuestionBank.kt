package ru.naks.trainer
import org.json.JSONArray
object QuestionBank {
 fun parse(raw:String):Map<String,Question>{
  val array=JSONArray(raw.removePrefix("\uFEFF"))
  require(array.length()>0){"База вопросов пуста"}
  val result=linkedMapOf<String,Question>()
  for(i in 0 until array.length()){
   val o=array.getJSONObject(i)
   val id=o.getString("id")
   require(id.isNotBlank() && id !in result){"Повторный или пустой ID: "+id}
   val group=o.getInt("group")
   val question=o.getString("question")
   val arr=o.getJSONArray("options")
   val opts=(0 until arr.length()).map{arr.getString(it)}
   val correct=o.getInt("correct")
   val explanation=o.getString("explanation")
   val source=o.getString("source")
   require(group in 0..13 && question.isNotBlank() && opts.size==4 && opts.all{it.isNotBlank()} && opts.distinct().size==4 && correct in opts.indices && explanation.isNotBlank() && source.isNotBlank()){"Некорректный вопрос: "+id}
   val diagram=if(o.isNull("diagram"))"" else o.optString("diagram","")
   result[id]=Question(id,group,question,opts,correct,explanation,diagram,source,o.optString("url",""),o.getBoolean("provisional"))
  }
  return result
 }
}
