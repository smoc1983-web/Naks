package ru.naks.trainer
import org.junit.Test
import org.junit.Assert.*
class ExamTest{
 private val bank=(1..30).map{Question(it.toString(),it%3,"Q",listOf("A","B","C","D"),1,"E","","","",it==1)}
 @Test fun selection(){val i=Exam.build(bank,setOf(1),20,setOf("4"));assertEquals(9,i.size);assertTrue(i.all{it.id.toInt()%3==1&&it.id!="4"&&it.order.sorted()==listOf(0,1,2,3)});assertEquals(i.size,i.map{it.id}.distinct().size)}
 @Test fun score(){assertEquals(1 to 2,Exam.score(bank.associateBy{it.id},listOf(Item("1",listOf(0,1,2,3),1),Item("2",listOf(0,1,2,3),1),Item("3",listOf(0,1,2,3),0))))}
 @Test fun errors(){assertEquals(listOf("2"),Exam.build(bank,setOf(2),20,emptySet(),setOf("2")).map{it.id})}
}
