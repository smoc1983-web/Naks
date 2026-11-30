package ru.naks.trainer
import android.content.Context
import android.graphics.*
import android.view.View
class DiagramView(context:Context,private val q:Question):View(context){
 private val p=Paint(Paint.ANTI_ALIAS_FLAG)
 private val steel=0xffaab9c6.toInt();private val ink=0xff233e55.toInt();private val weld=0xffd89c38.toInt();private val red=0xffb34239.toInt()
 private fun r(c:Canvas,l:Float,t:Float,rr:Float,b:Float,col:Int=steel){p.color=col;p.style=Paint.Style.FILL;c.drawRect(l,t,rr,b,p)}
 private fun l(c:Canvas,x:Float,y:Float,xx:Float,yy:Float,col:Int=ink){p.color=col;p.strokeWidth=2f;c.drawLine(x,y,xx,yy,p)}
 private fun t(c:Canvas,s:String,x:Float,y:Float,col:Int=ink){p.color=col;p.textSize=12f;c.drawText(s,x,y,p)}
 private fun tri(c:Canvas,col:Int,vararg a:Float){val path=Path();path.moveTo(a[0],a[1]);for(i in 2 until a.size step 2)path.lineTo(a[i],a[i+1]);path.close();p.color=col;c.drawPath(path,p)}
 private fun circle(c:Canvas,x:Float,y:Float,rr:Float,col:Int){p.color=col;c.drawCircle(x,y,rr,p)}
 private fun dim(c:Canvas,x:Float,y:Float,xx:Float,yy:Float,s:String){l(c,x,y,xx,yy,red);if(y==yy){l(c,x,y-5,x,y+5,red);l(c,xx,yy-5,xx,yy+5,red);t(c,s,(x+xx)/2-10,y-7,red)}else{l(c,x-5,y,x+5,y,red);l(c,xx-5,yy,xx+5,yy,red);t(c,s,xx+8,(y+yy)/2+4,red)}}
 override fun onDraw(c:Canvas){
  super.onDraw(c);c.drawColor(0xffeef3f7.toInt());val s=minOf(width/340f,height/190f);c.save();c.translate((width-340*s)/2,(height-190*s)/2);c.scale(s,s)
  val v=q.options[q.correct]
  when(q.diagram){
   "offset"->{r(c,20f,65f,155f,115f);r(c,182f,80f,320f,130f);l(c,155f,65f,250f,65f);dim(c,245f,65f,245f,80f,v);t(c,"Смещение наружных поверхностей",25f,153f)}
   "fillet"->{r(c,80f,30f,105f,125f);r(c,25f,125f,305f,150f);tri(c,weld,105f,75f,155f,125f,105f,125f);dim(c,105f,165f,155f,165f,"K");dim(c,180f,75f,180f,125f,"K");t(c,"Катет",200f,50f)}
   "lap"->{r(c,20f,90f,200f,115f);r(c,130f,65f,320f,90f);tri(c,weld,130f,65f,105f,90f,130f,90f);dim(c,130f,140f,200f,140f,v);t(c,"Нахлёст листов",25f,40f)}
   "belts"->{r(c,25f,30f,315f,145f);l(c,25f,90f,315f,90f);l(c,95f,30f,95f,90f,weld);l(c,240f,90f,240f,145f,weld);dim(c,95f,162f,240f,162f,v);t(c,"Развёртка стенки",25f,20f)}
   "bottom","tank"->{circle(c,170f,90f,68f,weld);circle(c,170f,90f,49f,steel);l(c,121f,90f,219f,90f);l(c,145f,45f,145f,90f);l(c,190f,90f,190f,135f);t(c,"Днище, вид сверху",25f,17f);t(c,"Окрайка",245f,130f)}
   "annular"->{r(c,55f,120f,285f,145f,weld);r(c,205f,35f,225f,120f);dim(c,225f,160f,285f,160f,v);t(c,"Стенка",150f,30f)}
   "heat"->{circle(c,95f,90f,58f,steel);circle(c,95f,90f,43f,0xffeef3f7.toInt());for(a in 0..3){val z=a*Math.PI/2;circle(c,95f+(50*kotlin.math.cos(z)).toFloat(),90f+(50*kotlin.math.sin(z)).toFloat(),5f,red)};r(c,180f,65f,315f,125f);dim(c,180f,50f,210f,50f,"10–15");t(c,"4 точки",67f,160f);t(c,"От торца",220f,145f)}
   "seams"->{r(c,20f,45f,160f,135f);r(c,180f,45f,320f,135f);l(c,20f,65f,160f,65f,weld);l(c,180f,110f,320f,110f,weld);t(c,"Заводские швы и кольцевой стык",25f,155f)}
   "polarity","voltage","arc","electrode"->{r(c,155f,25f,175f,85f);l(c,165f,85f,175f,110f,weld);r(c,40f,115f,300f,140f);t(c,"Электрод",185f,40f);t(c,"Дуга",190f,100f);if(q.diagram=="polarity"){t(c,"+",130f,45f,red);t(c,"−",25f,130f,red)};t(c,"Изделие",135f,157f)}
   "pipe","sleeve"->{r(c,20f,60f,320f,125f);l(c,170f,60f,170f,125f,weld);if(q.diagram=="sleeve"){r(c,105f,48f,235f,60f,weld);r(c,105f,125f,235f,137f,weld)};t(c,"Кольцевое соединение трубы",40f,155f)}
   else->{r(c,20f,70f,320f,130f);tri(c,weld,130f,70f,170f,125f,210f,70f);when(q.diagram){
    "root"->l(c,170f,116f,170f,130f,red)
    "undercut"->tri(c,red,122f,70f,130f,70f,126f,82f)
    "crack"->{l(c,170f,75f,162f,90f,red);l(c,162f,90f,175f,103f,red);l(c,175f,103f,167f,120f,red)}
    "convex"->{p.color=weld;c.drawOval(130f,49f,210f,90f,p);dim(c,225f,49f,225f,70f,"h")}
    "haz"->{r(c,113f,70f,130f,130f,red);r(c,210f,70f,227f,130f,red);t(c,"ЗТВ",90f,60f)}
    "layers"->{for(y in listOf(80f,95f,110f))l(c,142f,y,198f,y)}
    "ultrasound"->{r(c,70f,50f,100f,70f,ink);l(c,85f,70f,170f,110f,red);l(c,170f,110f,240f,70f,red)}
    "repair","defects"->circle(c,170f,90f,8f,red)
   };t(c,"Поперечное сечение • учебная схема",25f,150f)}
  }
  t(c,"Не в масштабе",12f,184f);c.restore()
 }
}
