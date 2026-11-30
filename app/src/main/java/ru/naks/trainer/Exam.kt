package ru.naks.trainer
data class Question(val id:String,val group:Int,val question:String,val options:List<String>,val correct:Int,val explanation:String,val diagram:String,val source:String,val url:String,val provisional:Boolean)
data class Item(val id:String,val order:List<Int>,val answer:Int = -1)
object Exam {
 fun build(bank:List<Question>, groups:Set<Int>, count:Int, seen:Set<String>, mistakes:Set<String>?=null):List<Item> {
  require(count>0)
  val buckets=bank.filter{it.group in groups && it.id !in seen && (mistakes==null || it.id in mistakes)}.groupBy{it.group}.mapValues{it.value.shuffled().toMutableList()}
  val result=mutableListOf<Question>()
  while(result.size<count && buckets.values.any{it.isNotEmpty()}) for(g in buckets.keys.shuffled()){
   val b=buckets.getValue(g);if(b.isNotEmpty()&&result.size<count)result.add(b.removeAt(0))
  }
  return result.shuffled().map{Item(it.id,(0..3).shuffled())}
 }
 fun score(bank:Map<String,Question>,items:List<Item>):Pair<Int,Int>{
  val checked=items.filter{bank[it.id]?.provisional==false}
  return checked.count{it.answer==bank.getValue(it.id).correct} to checked.size
 }
}
