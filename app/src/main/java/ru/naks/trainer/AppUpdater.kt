package ru.naks.trainer

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.security.MessageDigest

class AppUpdater(private val activity:Activity){
 private var busy=false
 private val api="https://api.github.com/repos/smoc1983-web/Naks/releases/latest"
 private fun alive()=!activity.isFinishing&&!activity.isDestroyed
 private fun message(s:String){if(alive())Toast.makeText(activity,s,Toast.LENGTH_LONG).show()}
 private fun connection(url:String):HttpsURLConnection=(URL(url).openConnection() as HttpsURLConnection).apply{
  connectTimeout=15000;readTimeout=25000;instanceFollowRedirects=true
  setRequestProperty("User-Agent","NaksTrainer/"+BuildConfig.VERSION_NAME)
 }
 fun check(manual:Boolean){
  if(busy){if(manual)message("Проверка или загрузка уже выполняется");return}
  busy=true
  if(manual)message("Проверка обновлений…")
  Thread{
   val result=runCatching{
    val c=connection(api)
    try{
     c.setRequestProperty("Accept","application/vnd.github+json")
     when(val status=c.responseCode){
      404->null
      200->UpdateCatalog.parse(c.inputStream.bufferedReader(Charsets.UTF_8).use{it.readText()},BuildConfig.VERSION_CODE)
      else->error("GitHub HTTP "+status)
     }
    }finally{c.disconnect()}
   }
   activity.runOnUiThread{
    busy=false
    if(!alive())return@runOnUiThread
    result.onSuccess{info->
     if(info==null){if(manual)message("Новой опубликованной версии нет")}
     else AlertDialog.Builder(activity).setTitle("Обновление "+info.version)
      .setMessage("Доступна новая версия. Скачивание APK из официального репозитория приложения. Ваши результаты сохранятся при совпадении подписи.")
      .setPositiveButton("Обновить"){_,_->download(info)}
      .setNegativeButton("Позже",null).show()
    }.onFailure{if(manual)message("Не удалось проверить обновления: "+(it.message?:"ошибка сети"))}
   }
  }.start()
 }
 private fun download(info:UpdateInfo){
  if(busy)return
  if(Build.VERSION.SDK_INT>=26&&!activity.packageManager.canRequestPackageInstalls()){
   AlertDialog.Builder(activity).setTitle("Разрешение на установку")
    .setMessage("Android требует разрешить установку приложений из этого источника. После разрешения снова нажмите «Проверить обновление».")
    .setPositiveButton("Настройки"){_,_->runCatching{activity.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.packageName)))}.onFailure{message("Не удалось открыть настройки")}}
    .setNegativeButton("Отмена",null).show();return
  }
  busy=true
  val progress=AlertDialog.Builder(activity).setTitle("Загрузка обновления").setMessage("Скачивание и проверка APK…").setCancelable(false).show()
  Thread{
   val dir=File(activity.cacheDir,"updates").apply{mkdirs()}
   val part=File(dir,"update.part")
   val apk=File(dir,"update.apk")
   val result=runCatching{
    val c=connection(info.url)
    val digest=MessageDigest.getInstance("SHA-256")
    var read=0L
    try{
     require(c.responseCode==200){"Ошибка скачивания HTTP "+c.responseCode}
     require(c.url.protocol=="https"){"Небезопасное перенаправление"}
     c.inputStream.use{input->part.outputStream().use{out->
      val buf=ByteArray(32768)
      while(true){
       val n=input.read(buf);if(n<0)break
       read+=n;require(read<=info.bytes){"Размер APK больше ожидаемого"}
       digest.update(buf,0,n);out.write(buf,0,n)
      }
     }}
    }finally{c.disconnect()}
    require(read==info.bytes){"Неполный APK"}
    val actual=digest.digest().joinToString(""){"%02x".format(it.toInt() and 255)}
    require(actual==info.sha256){"Контрольная сумма APK не совпадает"}
    if(apk.exists())require(apk.delete()){"Не удалось удалить старый APK"}
    require(part.renameTo(apk)){"Не удалось сохранить APK"}
    @Suppress("DEPRECATION")
    val pkg=activity.packageManager.getPackageArchiveInfo(apk.absolutePath,0)?:error("Некорректный APK")
    @Suppress("DEPRECATION")
    val code=if(Build.VERSION.SDK_INT>=28)pkg.longVersionCode else pkg.versionCode.toLong()
    require(pkg.packageName==activity.packageName && code==info.code.toLong() && code>BuildConfig.VERSION_CODE){"Неверный пакет или версия APK"}
    apk
   }
   part.delete()
   activity.runOnUiThread{
    busy=false
    if(!alive())return@runOnUiThread
    progress.dismiss()
    result.onSuccess{file->
     runCatching{
      val uri=FileProvider.getUriForFile(activity,activity.packageName+".updates",file)
      activity.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
     }.onFailure{message("Не удалось открыть установщик: "+it.message)}
    }.onFailure{message("Обновление не установлено: "+it.message)}
   }
  }.start()
 }
}
