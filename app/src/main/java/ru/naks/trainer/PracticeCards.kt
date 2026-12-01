package ru.naks.trainer

import org.json.JSONObject

data class PracticeMode(val passes:String,val electrode:String,val current:String,val polarity:String)
data class PracticeCard(val id:String,val title:String,val source:String,val material:String,val kss:Int,
 val equipment:String,val assembly:String,val geometry:String,val sequence:String,val modes:List<PracticeMode>,val notes:String)

object PracticeCards {
 const val MAX_BYTES=1024*1024
 fun parse(raw:String):List<PracticeCard>{
  require(raw.toByteArray(Charsets.UTF_8).size<=MAX_BYTES){"Файл слишком большой"}
  val obj=JSONObject(raw.removePrefix("\uFEFF"))
  require(obj.getInt("schema")==1){"Неподдерживаемая версия формата"}
  val arr=obj.getJSONArray("cards")
  require(arr.length() in 1..200){"Допустимо от 1 до 200 карт"}
  val ids=mutableSetOf<String>()
  fun field(o:JSONObject,key:String):String=o.getString(key).also{
   require(it.isNotBlank() && it.length<=4000){"Некорректное поле: "+key}
  }
  return (0 until arr.length()).map{i->
   val o=arr.getJSONObject(i)
   val id=field(o,"id")
   require(ids.add(id)){"Повторный ID: "+id}
   val kss=o.getInt("kss")
   require(kss in 1..100){"Некорректное количество КСС"}
   val m=o.getJSONArray("modes")
   require(m.length() in 1..100){"Некорректные режимы"}
   val modes=(0 until m.length()).map{j->
    val x=m.getJSONObject(j)
    PracticeMode(field(x,"passes"),field(x,"electrode"),field(x,"current"),field(x,"polarity"))
   }
   PracticeCard(id,field(o,"title"),field(o,"source"),field(o,"material"),kss,field(o,"equipment"),
    field(o,"assembly"),field(o,"geometry"),field(o,"sequence"),modes,field(o,"notes"))
  }
 }
}
