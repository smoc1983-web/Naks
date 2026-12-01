package ru.naks.trainer
import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

class MainActivity:Activity(){
 private val updater by lazy{AppUpdater(this)}
 private val prefs by lazy{getSharedPreferences("naks_v1",MODE_PRIVATE)}
 private lateinit var root:LinearLayout
 private lateinit var bank:Map<String,Question>
 private var items=mutableListOf<Item>()
 private var index=0
 private var page="home"
 private val groups=linkedSetOf(0,1,2,5)
 private var count=20
 private fun dp(n:Int)=(n*resources.displayMetrics.density+0.5f).toInt()
 private fun groupName(g:Int)=when(g){0->"Общий экзамен";1->"НГДО-1 • строительство и капремонт";2->"НГДО-2 • текущий ремонт";3->"НГДО-3 • газопроводы";4->"НГДО-4 • технологические трубопроводы";5->"НГДО-5 • резервуары";else->"НГДО-"+g}
 override fun onCreate(state:Bundle?){
  super.onCreate(state);window.statusBarColor=0xff193c58.toInt()
  bank=try{
   QuestionBank.parse(assets.open("questions.json").bufferedReader(Charsets.UTF_8).use{it.readText()})
  }catch(e:Exception){
   android.util.Log.e("NaksQuestionBank","Cannot load bundled questions",e)
   layout("Ошибка базы");label("Не удалось прочитать вопросы.");label(e.javaClass.simpleName+": "+(e.message ?: "Неизвестная ошибка"),14)
   button("Повторить"){recreate()}
   button("Проверить обновление"){updater.check(true)}
   return
  }
  groups.clear();groups.addAll(prefs.getString("groups","0,1,2,5")!!.split(",").mapNotNull{it.toIntOrNull()}.filter{it in 0..13})
  count=prefs.getInt("count",20)
  items=runCatching{decode(JSONArray(prefs.getString("active","[]")!!))}.getOrDefault(mutableListOf())
  index=prefs.getInt("index",0).coerceIn(0,(items.size-1).coerceAtLeast(0))
  home()
  if(state==null)updater.check(false)
 }
 private fun layout(title:String){
  val scroll=ScrollView(this);scroll.isFillViewport=true
  root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(20),dp(18),dp(24));setBackgroundColor(0xfff5f7fa.toInt())}
  scroll.addView(root);setContentView(scroll);label(title,25,true)
 }
 private fun label(s:String,size:Int=16,bold:Boolean=false,color:Int=0xff193249.toInt()){
  root.addView(TextView(this).apply{text=s;textSize=size.toFloat();setTextColor(color);setPadding(0,dp(7),0,dp(7));if(bold)setTypeface(null,Typeface.BOLD)})
 }
 private fun button(s:String,enabled:Boolean=true,action:()->Unit){root.addView(Button(this).apply{text=s;isAllCaps=false;isEnabled=enabled;setOnClickListener{action()}})}
 private fun sets(k:String)=prefs.getStringSet(k,emptySet())?.toSet()?:emptySet()
 private fun config(){prefs.edit().putString("groups",groups.joinToString(",")).putInt("count",count).apply()}
 private fun encode(list:List<Item>)=JSONArray().apply{list.forEach{i->put(JSONObject().put("id",i.id).put("order",JSONArray(i.order)).put("answer",i.answer))}}
 private fun decode(a:JSONArray):MutableList<Item> = (0 until a.length()).map{a.getJSONObject(it)}.mapNotNull{o->
  val id=o.getString("id");val arr=o.getJSONArray("order");val order=(0 until arr.length()).map{arr.getInt(it)};val answer=o.getInt("answer")
  if(id !in bank||order.sorted()!=listOf(0,1,2,3)||answer !in -1..3)null else Item(id,order,answer)
 }.toMutableList()
 private fun save(){prefs.edit().putString("active",encode(items).toString()).putInt("index",index).apply()}
 private fun home(){
  page="home";layout("НАКС • Тренажёр");label("I уровень · РД · НГДО",18,true)
  label("Учебная база, не официальный экзамен. Непроверенные ключи не включаются в подтверждённый результат.",13)
  if(items.isNotEmpty())button("Продолжить • "+items.count{it.answer>=0}+"/"+items.size){exam()}
  label("Выберите направления",19,true)
  for(g in 0..13)root.addView(CheckBox(this).apply{
   text=groupName(g)+" · "+bank.values.count{it.group==g}+" вопросов";isChecked=g in groups
   setOnCheckedChangeListener{_,checked->if(checked)groups.add(g)else groups.remove(g);config()}
  })
  label("Количество вопросов",18,true)
  val sizes=RadioGroup(this).apply{orientation=RadioGroup.HORIZONTAL}
  for(n in listOf(10,20,30))sizes.addView(RadioButton(this).apply{id=View.generateViewId();text=n.toString();isChecked=n==count;setOnClickListener{count=n;config()}})
  root.addView(sizes)
  button("Начать экзамен"){start(false)}
  button("Работа над ошибками"){start(true)}
  button("История результатов"){history()}
  button("Практический экзамен • техкарты"){practice()}
  button("Проверить обновление"){updater.check(true)}
  label("Версия "+BuildConfig.VERSION_NAME,13)
  button("Разрешить повторение вопросов"){AlertDialog.Builder(this).setMessage("Сбросить список пройденных вопросов? История останется.").setPositiveButton("Сбросить"){_,_->prefs.edit().remove("seen").apply();home()}.setNegativeButton("Отмена",null).show()}
 }
 private fun start(review:Boolean){
  if(items.isNotEmpty())AlertDialog.Builder(this).setMessage("Заменить незавершённый экзамен?").setPositiveButton("Да"){_,_->newExam(review)}.setNegativeButton("Отмена",null).show()else newExam(review)
 }
 private fun newExam(review:Boolean){
  val missing=groups.filter{g->bank.values.none{it.group==g}}
  if(missing.isNotEmpty()){AlertDialog.Builder(this).setMessage("Нет вопросов: "+missing.joinToString{groupName(it)}+". Снимите эти пункты.").setPositiveButton("OK",null).show();return}
  val selected=Exam.build(bank.values.toList(),groups,count,if(review)emptySet()else sets("seen"),if(review)sets("mistakes")else null)
  if(selected.isEmpty()){AlertDialog.Builder(this).setMessage("Нет доступных вопросов. Измените выбор или разрешите повторение.").setPositiveButton("OK",null).show();return}
  val go={items=selected.toMutableList();index=0;save();exam()}
  if(selected.size<count)AlertDialog.Builder(this).setMessage("Доступно "+selected.size+" из "+count+". Начать сокращённый билет?").setPositiveButton("Начать"){_,_->go()}.setNegativeButton("Отмена",null).show()else go()
 }
 private fun exam(){
  if(items.isEmpty()){home();return}
  page="exam";val i=items[index];val q=bank.getValue(i.id);layout("Вопрос "+(index+1)+" / "+items.size)
  label(groupName(q.group)+" • Отвечено "+items.count{it.answer>=0},14)
  root.addView(ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{max=items.size;progress=items.count{it.answer>=0}})
  label(q.question,21,true)
  val rg=RadioGroup(this)
  for((pos,original) in i.order.withIndex())rg.addView(RadioButton(this).apply{
   id=View.generateViewId();text="ABCD"[pos]+". "+q.options[original];textSize=17f;setPadding(0,dp(12),0,dp(12));isChecked=original==i.answer
   setOnClickListener{items[index]=items[index].copy(answer=original);save()}
  })
  root.addView(rg)
  button("Следующий",index<items.lastIndex){index++;save();exam()}
  button("Предыдущий",index>0){index--;save();exam()}
  button("Завершить экзамен"){if(items.any{it.answer<0})AlertDialog.Builder(this).setMessage("Ответьте на все вопросы.").setPositiveButton("К пропущенному"){_,_->index=items.indexOfFirst{it.answer<0};save();exam()}.setNegativeButton("Отмена",null).show()else finishExam()}
  button("Сохранить и выйти"){save();home()}
 }
 private fun finishExam(){
  val done=items.toList();val hist=runCatching{JSONArray(prefs.getString("history","[]")!!)}.getOrDefault(JSONArray())
  hist.put(JSONObject().put("date",System.currentTimeMillis()).put("items",encode(done)))
  val mistakes=sets("mistakes").toMutableSet()
  for(i in done){val q=bank.getValue(i.id);if(!q.provisional){if(i.answer==q.correct)mistakes.remove(i.id)else mistakes.add(i.id)}}
  prefs.edit().putString("history",hist.toString()).putStringSet("seen",sets("seen")+done.map{it.id}).putStringSet("mistakes",mistakes).remove("active").remove("index").apply()
  items.clear();index=0;result(done,false)
 }
 private fun result(done:List<Item>,errorsOnly:Boolean){
  page="result";layout("Результаты")
  val(good,total)=Exam.score(bank,done);val pct=if(total>0)good*100/total else 0
  val passed=total>0&&good*5>=total*4
  label(if(total==0)"Нет проверяемых вопросов" else good.toString()+"/"+total+" • "+pct+"%",30,true,if(passed)0xff16734b.toInt()else 0xffae3232.toInt())
  label(if(total==0)"Оценка не рассчитана" else if(passed)"Учебный порог 80% пройден" else "Учебный порог 80% не пройден")
  if(done.size>total)label("Не включено в оценку: "+(done.size-total)+" предварительных ключей",14)
  button(if(errorsOnly)"Все ответы" else "Только ошибки"){result(done,!errorsOnly)}
  for(i in done){
   val q=bank.getValue(i.id);val ok=i.answer==q.correct
   if(errorsOnly&&ok&&!q.provisional)continue
   label(groupName(q.group)+" • "+(if(q.provisional)"Предварительный ключ" else if(ok)"Верно"else "Ошибка"),17,true,if(q.provisional)0xff936520.toInt()else if(ok)0xff16734b.toInt()else 0xffae3232.toInt())
   label(q.question,18,true);label("Ваш ответ: "+q.options.getOrElse(i.answer){"Нет ответа"})
   label((if(q.provisional)"Учебный ключ: "else "Правильный ответ: ")+q.options[q.correct],16,true);label(q.explanation)
   if(q.diagram.isNotEmpty())root.addView(DiagramView(this,q).apply{contentDescription="Учебная схема: "+q.explanation},LinearLayout.LayoutParams(-1,dp(190)))
   label(q.source,13)
   if(q.url.startsWith("https://"))button("Открыть источник"){runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(q.url)))}.onFailure{Toast.makeText(this,"Нет браузера",Toast.LENGTH_SHORT).show()}}
   label("────────────────────",12)
  }
  button("На главный экран"){home()}
 }
 private fun history(){
  page="history";layout("История экзаменов")
  val h=runCatching{JSONArray(prefs.getString("history","[]")!!)}.getOrDefault(JSONArray())
  if(h.length()==0)label("Завершённых экзаменов пока нет.")
  for(n in h.length()-1 downTo 0){val e=h.getJSONObject(n);val done=decode(e.getJSONArray("items"));val(g,t)=Exam.score(bank,done);button(DateFormat.getDateTimeInstance().format(Date(e.getLong("date")))+" • "+g+"/"+t){result(done,false)}}
  button("Назад"){home()}
 }
 private val practiceFile by lazy{android.util.AtomicFile(java.io.File(noBackupFilesDir,"practice_cards.json"))}
 private fun practice(){
  page="practice";layout("Практический экзамен")
  label("Личные учебные технологические карты. Данные хранятся на устройстве; не заменяют утверждённые оригиналы.",14)
  button("Импортировать карты JSON"){
   val intent=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="*/*";putExtra(Intent.EXTRA_MIME_TYPES,arrayOf("application/json","text/plain","application/octet-stream"))}
   runCatching{startActivityForResult(intent,701)}.onFailure{Toast.makeText(this,"Нет приложения для выбора файла",Toast.LENGTH_LONG).show()}
  }
  val cards=try{if(practiceFile.baseFile.exists())PracticeCards.parse(practiceFile.readFully().toString(Charsets.UTF_8))else emptyList()}catch(e:Exception){label("Не удалось прочитать карты: "+e.message,14);emptyList()}
  label("Карт: "+cards.size+" • КСС: "+cards.sumOf{it.kss},18,true)
  if(cards.isEmpty())label("Выберите полученный файл naks_practice_cards.json. Новый импорт заменяет весь предыдущий набор.",14)
  for(card in cards)button(card.title){practiceDetail(card)}
  button("Назад"){home()}
 }
 private fun practiceDetail(c:PracticeCard){
  page="practiceDetail";layout(c.title)
  label("Материал: "+c.material);label("Количество КСС: "+c.kss)
  label(c.equipment)
  label("Сборка",19,true);label(c.assembly)
  label("Размеры и допуски",19,true);label(c.geometry)
  label("Порядок сварки",19,true);label(c.sequence)
  label("Режимы сварки",19,true)
  for(m in c.modes){label("Валики "+m.passes+" • Ø"+m.electrode+" мм • "+m.current+" А",17,true);label(m.polarity,14)}
  label("Источник и ограничения",19,true);label(c.source,14);label(c.notes,14)
  button("К списку карт"){practice()}
 }
 @Deprecated("Legacy document picker")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
  super.onActivityResult(requestCode,resultCode,data)
  if(requestCode!=701||resultCode!=RESULT_OK)return
  val uri=data?.data?:return
  try{
   val bytes=contentResolver.openInputStream(uri)?.use{input->
    val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
    while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=PracticeCards.MAX_BYTES){"Файл слишком большой"};out.write(buffer,0,n)}
    out.toByteArray()
   }?:error("Файл не читается")
   val cards=PracticeCards.parse(bytes.toString(Charsets.UTF_8))
   AlertDialog.Builder(this).setTitle("Импорт карт").setMessage("Заменить текущий набор на "+cards.size+" карт?").setPositiveButton("Импортировать"){_,_->
    try{
     val stream=practiceFile.startWrite()
     try{stream.write(bytes);practiceFile.finishWrite(stream)}catch(e:Exception){practiceFile.failWrite(stream);throw e}
     practice()
    }catch(e:Exception){AlertDialog.Builder(this).setMessage("Ошибка сохранения: "+e.message).setPositiveButton("OK",null).show()}
   }.setNegativeButton("Отмена",null).show()
  }catch(e:Exception){AlertDialog.Builder(this).setMessage("Ошибка импорта: "+e.message).setPositiveButton("OK",null).show()}
 }
 @Deprecated("Legacy navigation") override fun onBackPressed(){if(page=="practiceDetail")practice()else if(page=="home")super.onBackPressed()else{if(page=="exam")save();home()}}
}
