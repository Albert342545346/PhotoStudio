package studio.lumiere

import android.app.Activity
import android.app.DatePickerDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.view.WindowInsets
import android.widget.*
import android.text.InputType
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors

class StudioActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val moscow = ZoneId.of("Europe/Moscow")
    private val clock = DateTimeFormatter.ofPattern("HH:mm").withZone(moscow)
    private var token = ""
    private var base = "http://10.0.2.2:8000"
    private lateinit var page: LinearLayout
    private lateinit var message: TextView
    private var back: (() -> Unit)? = null
    private var generation = 0
    private var sending = false
    private var reload: (() -> Unit)? = null
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        base = getPreferences(0).getString("base", base) ?: base
        login()
    }
    override fun onDestroy() { generation++; worker.shutdownNow(); super.onDestroy() }
    @Deprecated("Platform back navigation")
    override fun onBackPressed() { back?.invoke() ?: super.onBackPressed() }

    private fun screen(title: String, previous: (() -> Unit)? = null) {
        generation++; back = previous; sending = false; reload = null
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Color.rgb(248,246,239))
        page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22),dp(24),dp(22),dp(28)) }
        scroll.setOnApplyWindowInsetsListener { v, i ->
            @Suppress("DEPRECATION")
            v.setPadding(0,i.systemWindowInsetTop,0,i.systemWindowInsetBottom)
            i
        }
        scroll.addView(page); setContentView(scroll)
        label("L U M I È R E   /   S T U D I O",13)
        if(previous != null) action("← Назад", previous)
        label(title,32).typeface = Typeface.SERIF
        message = label("",15)
    }
    private fun label(text: String, size: Int) = TextView(this).apply {
        this.text=text; textSize=size.toFloat(); setTextColor(Color.rgb(44,59,50))
        setPadding(0,dp(6),0,dp(6)); page.addView(this)
    }
    private fun action(title: String, run: ()->Unit) {
        page.addView(Button(this).apply { text=title; isAllCaps=false; setTextColor(Color.rgb(37,60,47)); setOnClickListener { if(!sending) run() } })
    }
    private fun field(hint: String, type: Int) = EditText(this).apply {
        this.hint=hint; inputType=type; setSingleLine(); page.addView(this)
    }
    private fun call(path: String, body: JSONObject? = null, done: (String)->Unit) {
        if(sending)return
        val version=generation; val endpoint=base+path; val access=token
        sending=true; message.text="Загрузка…"
        worker.execute {
            try {
                val conn=URL(endpoint).openConnection() as HttpURLConnection
                val result=try {
                    conn.connectTimeout=7000; conn.readTimeout=10000
                    if(access.isNotEmpty()) conn.setRequestProperty("Authorization","Bearer "+access)
                    if(body!=null){
                        conn.requestMethod="POST"; conn.doOutput=true
                        conn.setRequestProperty("Content-Type","application/json")
                        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    }
                    val code=conn.responseCode
                    val content=(if(code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
                    if(code !in 200..299) throw IllegalStateException(if(code==401)"Проверьте почту и пароль или войдите снова." else runCatching { JSONObject(content).getString("detail") }.getOrDefault("Ошибка запроса: "+code))
                    content
                } finally { conn.disconnect() }
                runOnUiThread { if(version==generation){sending=false;message.text="";done(result)} }
            }catch(e:Exception){runOnUiThread{if(version==generation){sending=false;message.text=e.message ?: "Нет связи с сервером"}}}
        }
    }
    private fun login(){
        token="";screen("Вход в студию")
        val mail=field("Электронная почта",InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val pass=field("Пароль",InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        action("Войти"){
            val body=JSONObject().put("email",mail.text.toString().trim()).put("password",pass.text.toString())
            call("/auth/login",body){token=JSONObject(it).getString("access_token");artists()}
        }
        val device=Switch(this).apply { text="Телефон по USB"; isChecked=base.contains("127.0.0.1") }
        page.addView(device)
        device.setOnCheckedChangeListener { _,on->base=if(on)"http://127.0.0.1:8000" else "http://10.0.2.2:8000";getPreferences(0).edit().putString("base",base).apply() }
    }
    private fun artists(){
        screen("Фотографы",::login)
        action("Мои записи",::bookings)
        action("Обновить",::artists)
        call("/photographers"){raw->
            val list=JSONArray(raw)
            if(list.length()==0)label("Список фотографов пока пуст.",16)
            for(i in 0 until list.length()){
                val p=list.getJSONObject(i)
                label(p.getString("full_name"),23);label(p.optString("bio"),15)
                action("Услуги и запись"){services(p)}
            }
        }
    }
    private fun services(p: JSONObject){
        screen(p.getString("full_name"),::artists)
        action("Обновить"){services(p)}
        call("/photographers/"+p.getInt("id")+"/services"){raw->
            val list=JSONArray(raw)
            if(list.length()==0)label("Услуг пока нет.",16)
            for(i in 0 until list.length()){
                val s=list.getJSONObject(i)
                action(s.getString("title")+" · "+s.getInt("price_rub")+" ₽"){slots(p,s,LocalDate.now(moscow).plusDays(1))}
            }
        }
    }
    private fun slots(p: JSONObject,s: JSONObject,day: LocalDate){
        screen(s.getString("title"),{services(p)})
        label(p.getString("full_name")+" · "+s.getInt("duration_minutes")+" мин",17)
        action(day.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))+" · Изменить дату"){
            DatePickerDialog(this,{_,y,m,d->slots(p,s,LocalDate.of(y,m+1,d))},day.year,day.monthValue-1,day.dayOfMonth).show()
        }
        call("/photographers/"+p.getInt("id")+"/availability?service_id="+s.getInt("id")+"&day="+day){raw->
            val list=JSONArray(raw)
            if(list.length()==0)label("Свободного времени нет. Выберите другую дату.",16)
            for(i in 0 until list.length()){
                val time=list.getString(i)
                action(clock.format(Instant.parse(time))+" МСК"){
                    android.app.AlertDialog.Builder(this).setTitle("Подтвердить запись?")
                        .setMessage(p.getString("full_name")+" · "+day+" · "+clock.format(Instant.parse(time))+" МСК\n"+s.getInt("price_rub")+" ₽")
                        .setNegativeButton("Назад",null).setPositiveButton("Записаться"){_,_->
                            val body=JSONObject().put("photographer_id",p.getInt("id")).put("service_id",s.getInt("id")).put("starts_at",time)
                                .put("expected_duration_minutes",s.getInt("duration_minutes")).put("expected_price_rub",s.getInt("price_rub"))
                            call("/bookings",body){bookings()}
                        }.show()
                }
            }
        }
    }
    private fun conversation(id: Int) {
        screen("Переписка по записи", ::bookings)
        val endpoint = "/desk/bookings/$id/messages"
        action("Обновить сообщения") { conversation(id) }
        call(endpoint) { raw ->
            val messages = JSONArray(raw)
            val roles = mapOf("USER" to "Клиент", "PHOTOGRAPHER" to "Фотограф", "ADMIN" to "Администратор")
            for (i in 0 until messages.length()) {
                val item = messages.getJSONObject(i)
                label(item.getString("author") + " · " + roles[item.getString("role")], 16)
                label(item.getString("text"), 16)
            }
            if (messages.length() == 0) label("Здесь можно уточнить детали съёмки.", 16)
            val input = field("Сообщение участникам съёмки", InputType.TYPE_CLASS_TEXT)
            input.filters = arrayOf(android.text.InputFilter.LengthFilter(1000))
            action("Отправить") {
                val text = input.text.toString().trim()
                if (text.isEmpty()) input.error = "Введите сообщение."
                else call(endpoint, JSONObject().put("text", text)) { conversation(id) }
            }
        }
    }

    private fun bookings(){
        screen("Мои записи",::artists)
        action("Обновить",::bookings)
        call("/desk/bookings"){raw->
            val list=JSONArray(raw)
            if(list.length()==0)label("Записей пока нет.",16)
            for(i in 0 until list.length()){
                val b=list.getJSONObject(i)
                label(b.getString("service_title"),22)
                val date=Instant.parse(b.getString("starts_at")).atZone(moscow)
                label(date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm"))+" МСК · "+b.getString("photographer_name"),16)
                label(b.getString("address")+" · "+b.getInt("price_rub")+" ₽",15)
                action("Переписка по записи") { conversation(b.getInt("id")) }
            }
        }
    }
}
