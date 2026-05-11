package com.salim_sarvarov.myreminder.activity

import android.annotation.SuppressLint
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteStatement
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Environment
import android.os.Environment.*
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.salim_sarvarov.myreminder.R
import com.salim_sarvarov.myreminder.adapter.MyAdapter
import com.salim_sarvarov.myreminder.data.MyData
import com.salim_sarvarov.myreminder.screenshot.Screenshot
import com.salim_sarvarov.myreminder.screenshot.Sharescreenshot
import kotlinx.android.synthetic.main.activity_main.*
import kotlinx.android.synthetic.main.calendar_layout.*
import kotlinx.android.synthetic.main.calendar_layout.view.*
import kotlinx.android.synthetic.main.find_dialog_layout.view.*
import org.joda.time.LocalDate
import org.joda.time.LocalDateTime.now
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException


@Suppress("DEPRECATION")
class MainActivity : AppCompatActivity() {
    private val myData = ArrayList<MyData>()    // список найденных совпадений
    private var dataDay = "01"
    private var dataMonth = "01"
    private var dataYear = "2000"
    private var daysCount = 0
    private var photoName = ""
    private var lDate = LocalDate(now())
    private var monthArray = ArrayList<String>()  // 12 месяцев
    private lateinit var screenshot: Screenshot
    private lateinit var sharescreenshot: Sharescreenshot
    private lateinit var constsView: ConstraintLayout
    private var dbHelper: DBHelper? = null
    private var db: SQLiteDatabase? = null
    private var numArray = ArrayList<String>()  // 5

    @SuppressLint("Recycle")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DBHelper(this)
        db = dbHelper?.writableDatabase
        val c: Cursor = db!!.query("events", null, null, null, null, null, null)
        if (c.count == 0) insertRecordsFromAssets()
        c.close()

        init()
        numArray.addAll(resources.getStringArray(R.array.num_array))
        showDate(0)

        daysCount = 0
        checkDates(daysCount)
        dateView.setOnClickListener {
            val calDialogView =
                LayoutInflater.from(this).inflate(R.layout.calendar_layout, null)
            val calBuilder = AlertDialog.Builder(this)
                .setView(calDialogView)
                .setTitle("Выберите дату")
            val calAlertDialog = calBuilder.show()
            calAlertDialog.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
                var dd = dayOfMonth.toString()
                if (dd.length == 1) dd = "0$dd"
                var mm = (month + 1).toString()
                if (month < 9) mm = "0$mm"
                val yyyy = year.toString()
                lDate = LocalDate.parse("$yyyy-$mm-$dd")
                val dToday = lDate.toString("d MMMM, EEEE")
                dateView.text = dToday
                daysCount = 0
                checkDates(daysCount)
            }
            calDialogView.show_btn.setOnClickListener {
                calAlertDialog.dismiss()
            }
        }
    }

    private fun init() {
        constsView = findViewById(R.id.ConstsView)
        screenshot = Screenshot(this)
        sharescreenshot = Sharescreenshot()
        monthArray.addAll(resources.getStringArray(R.array.month_array))
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this, RecyclerView.VERTICAL, false)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        super.onCreateOptionsMenu(menu)
        menuInflater.inflate(R.menu.main, menu)
        return true
    }

    private fun showDate(days_c: Int) {
        val dToday = lDate.plusDays(days_c).toString("d MMMM, EEEE")
        if (days_c == 0) dateView.text = "Сегодня $dToday" else dateView.text = dToday
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.day_plus -> {
                daysCount++
                showDate(daysCount)
                checkDates(daysCount)
            }

            R.id.day_minus -> {
                daysCount--
                showDate(daysCount)
                checkDates(daysCount)
            }

            R.id.add_new -> {
                val addIntent = Intent(this, EditActivity::class.java)
                addIntent.putExtra("mode", "add_new")
                startActivity(addIntent)
            }

            R.id.calendar_show -> {
                val calDialogView =
                    LayoutInflater.from(this).inflate(R.layout.calendar_layout, null)
                val calBuilder = AlertDialog.Builder(this)
                    .setView(calDialogView)
                    .setTitle("Выберите дату")
                val calAlertDialog = calBuilder.show()
                calAlertDialog.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
                    var dd = dayOfMonth.toString()
                    if (dd.length == 1) dd = "0$dd"
                    var mm = (month + 1).toString()
                    if (month < 9) mm = "0$mm"
                    val yyyy = year.toString()
                    lDate = LocalDate.parse("$yyyy-$mm-$dd")
                    val dToday = lDate.toString("d MMMM, EEEE")
                    dateView.text = dToday
                    daysCount = 0
                    checkDates(daysCount)
                }
                calDialogView.show_btn.setOnClickListener {
                    calAlertDialog.dismiss()
                }
            }

            R.id.today -> {
                daysCount = 0
                lDate = LocalDate(now())
                showDate(daysCount)
                checkDates(daysCount)
            }

            R.id.reset_data -> {
                val builder = AlertDialog.Builder(this)
                builder.setTitle("Сброс настроек")
                builder.setMessage("Настройки и база данных будут возвращены в исходное состояние. Вы уверены, что хотите выполнить операцию?")
                builder.setPositiveButton("Сбросить") { _, _ ->
                    db?.delete("events", null, null)
                    val startTime = System.currentTimeMillis()
                    insertRecordsFromAssets()
                    val diff = System.currentTimeMillis() - startTime
                    dateView.text = ("Time: $diff ms")
                    Toast.makeText(
                        this,
                        "Настройки и база данных в исходном состоянии!",
                        Toast.LENGTH_LONG
                    ).show()
                }
                builder.setNegativeButton("Отмена") { _, _ ->
                    Toast.makeText(applicationContext, "Отмена", Toast.LENGTH_LONG).show()
                }
                builder.show()
            }

            R.id.about_app -> {
//                db?.delete("events", null, null)
//                val startTime = System.currentTimeMillis()
//                insertRecords()
//                val diff = System.currentTimeMillis() - startTime
//                dateView.text = ("Time: $diff ms")
                return true
            }

            R.id.exit_app -> {
                finish()
            }

            R.id.find -> {
                val mDialogView =
                    LayoutInflater.from(this).inflate(R.layout.find_dialog_layout, null)
                val mBuilder = AlertDialog.Builder(this)
                    .setView(mDialogView)
                    .setTitle("Поиск по ФИО или событию")
                val mAlertDialog = mBuilder.show()
                mDialogView.SearchBtn.setOnClickListener {
                    val arg1 = "%${mDialogView.dialogNameEt.text}%"
                    val selectQuery = "SELECT * FROM " + DBHelper.TABLE_EVENTS + " WHERE " +
                            DBHelper.KEY_FIO + " like ?" +
                            " OR " +
                            DBHelper.KEY_TITLE + " like ?" +
                            " OR " +
                            DBHelper.KEY_DATE + " like ?" +
                            " OR " +
                            DBHelper.KEY_CODE + " like ?"
                    val argArray = arrayOf(arg1, arg1, arg1, arg1)
                    queryDB(selectQuery, argArray)
                    mAlertDialog.dismiss()
                }
                mDialogView.CheckBtn.setOnClickListener {
                    mAlertDialog.dismiss()
                }
            }

            R.id.export_data -> {
                val filepath: File = getExternalStorageDirectory()
                val dir = File(filepath.absolutePath.toString() + "/Reminder/")
                dir.mkdirs()
                val file = File(dir, "database.txt")
                try {
                    val outputStream = FileOutputStream(file)
                    val database: SQLiteDatabase = dbHelper!!.readableDatabase
                    val c =
                        database.query(DBHelper.TABLE_EVENTS, null, null, null, null, null, null)
                    if (c != null) {
                        if (c.moveToFirst()) {
                            do {
                                var str = ""
                                for (cn in 1..6) {
                                    str += c.getString(cn) + "*"
                                }
                                outputStream.write(("$str\n").toByteArray())
                            } while (c.moveToNext())
                        }
                        c.close()
                        outputStream.flush()
                    }
                } catch (e: FileNotFoundException) {
                    e.printStackTrace()
                }
                Toast.makeText(this, "База сохранена в папке 'Reminder'", Toast.LENGTH_LONG).show()
            }

            R.id.import_data -> {
                db?.delete("events", null, null)
                val startTime = System.currentTimeMillis()
                insertRecordsFromSd()
                val diff = System.currentTimeMillis() - startTime
                dateView.text = ("Time: $diff ms")
                lDate = LocalDate(now())
                checkDates(daysCount)
                Toast.makeText(this, "База импоритрована из папки 'Reminder'", Toast.LENGTH_LONG)
                    .show()
            }

            R.id.sharescreenshot -> {
                takeScreenshot()
                Toast.makeText(applicationContext, "Снимок экрана готов!", Toast.LENGTH_SHORT)
                    .show()
                shareScreenShot()
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun checkDates(days_count: Int) {
        myData.clear()
        dataDay = lDate.plusDays(days_count).toString("d")
        val ddataDay = lDate.plusDays(days_count).toString("dd")
        dataMonth = lDate.plusDays(days_count).toString("MM")
        dataYear = lDate.plusDays(days_count).toString("yyyy")

        // вычисляем номер дня недели в месяце
//        val dowStr = lDate.plusDays(days_count).toString("EEEE MMMM")
//        val n = ((dataDay.toInt()-1) / 7) + 1
//
//        val num = 0
//        val week = 6
//        //val mon = 12
//        var numEnd: String
//        numEnd = dateStrEnd(num, week)
//
//        println("dowStr == $n $dowStr")

        val arg1 = "$dataDay ${monthArray[dataMonth.toInt() - 1]}"
        val arg2 = "$ddataDay.$dataMonth%"
        val arg3 = dataDay
        val selectQuery = "SELECT * FROM " + DBHelper.TABLE_EVENTS + " WHERE " +
                DBHelper.KEY_DATE + " = ?" +
                " OR " +
                DBHelper.KEY_DATE + " like ?" +
                " OR " +
                DBHelper.KEY_DATE + " = ?"
        val argArray = arrayOf(arg1, arg2, arg3)
        queryDB(selectQuery, argArray)
    }

    @SuppressLint("SimpleDateFormat", "Range")
    private fun queryDB(selectQuery: String, argArray: Array<String>) {
        val c = db?.rawQuery(selectQuery, argArray)
        myData.clear()
        if (c != null) {
            if (c.moveToFirst()) {
                do {
                    val evCode = c.getString(c.getColumnIndex("code"))
                    var evDate = c.getString(c.getColumnIndex("date"))
                    if (evCode == "pay") evDate += " число месяца"
                    var evTitle = c.getString(c.getColumnIndex("title"))
                    val evFio = c.getString(c.getColumnIndex("fio"))
                    if ((evCode == "bday") || (evCode == "dday") || (evCode == "marriage") || (evCode == "memory")) {
                        if (evDate.length == 8) {    //   преобразуем дату дд.мм.гг в дд.мм.гггг
                            val nYear = evDate.split(".")
                            val iyy = nYear[2].toInt() + 2000
                            evDate =
                                if (iyy > dataYear.toInt()) "${nYear[0]}.${nYear[1]}.19${nYear[2]}" else "${nYear[0]}.${nYear[1]}.20${nYear[2]}"
                        }
                        val age = (dataYear.toInt() - evDate.substring(6, 10).toInt())
                        var himEventDate = " - $age л"
                        if (age % 10 in 1..4) himEventDate = " - $age г"
                        if (age in 11..14) himEventDate = " - $age л"
                        evTitle += himEventDate
                    }
                    val evDesc = c.getString(c.getColumnIndex("description"))
                    val evPhoto = c.getString(c.getColumnIndex("photo"))
                    val nPhoto = checkPhotoExist(evCode, evTitle, evPhoto)
                    val eId = c.getString(c.getColumnIndex("_id"))
                    myData.add(MyData(evCode, evTitle, evDate, evFio, evDesc, nPhoto, eId))
                } while (c.moveToNext())
            }
            c.close()
        }
        val adapter = MyAdapter(myData)
        recyclerView.adapter = adapter
    }

    private fun checkPhotoExist(ev_mode: String, ev_title: String, ev_photo: String): String {
        if ("storage" in ev_photo) {  // если есть имя файла с папки
            photoName = ev_photo
        } else {
            val mg = resources.assets
            try {
                val fileName = "$ev_photo.jpg"
                mg.open("images/$fileName")
                photoName = fileName
            } catch (ex: IOException) {
                when (ev_mode) {
                    "holiday" -> photoName = "salut.jpg"
                    "bday" -> photoName = "tort.jpg"
                    "dday" -> photoName = "calendar.jpg"
                    "memory" -> photoName = "calendar.jpg"
                    "marriage" -> photoName = "rings.jpg"
                    "pay" -> photoName = "pay.jpg"
                }
                if ("телефон" in ev_title) photoName = "smartphone_money_pay.jpg"
                if ("свет" in ev_title) photoName = "svet.jpg"
                if ("интернет" in ev_title) photoName = "internet.jpg"
                ex.printStackTrace()
            }
        }
        return photoName
    }

    private fun takeScreenshot() {
        val bitmap: Bitmap? = screenshot.getViewScreenshot(
            constsView,
            constsView.height,
            constsView.width
        )
        bitmap?.let { screenshot.saveScreenshot(it) }
    }

    private fun shareScreenShot() {
        val fileScreenshot =
            File(this.getExternalFilesDir(null)!!.absolutePath + "/Screenshot/Screenshot.jpg")
        startActivity(sharescreenshot.ShareFileScreensshot(fileScreenshot))
    }

    private fun insertRecordsFromAssets() {  //import Csv From Asset()
        val fileName = "events.csv"
        val hdList = (application.assets.open(fileName)).bufferedReader().useLines {
            it.toList()
        }
        val sql = "INSERT INTO events" + " VALUES(?,?,?,?,?,?,?);"
        val statement: SQLiteStatement = db!!.compileStatement(sql)
        db!!.beginTransaction()
        try {
            for (i in hdList.indices) {
                val stringFromFile = hdList[i]
                val strArr = stringFromFile.split(";")
                statement.clearBindings()
                statement.bindLong(1, i.toLong())
                statement.bindString(2, strArr[0])
                statement.bindString(3, strArr[1])
                statement.bindString(4, strArr[2])
                statement.bindString(5, strArr[3])
                statement.bindString(6, strArr[4])
                statement.bindString(7, strArr[5])
                statement.execute()
            }
            db!!.setTransactionSuccessful()
        } finally {
            db!!.endTransaction()
        }
    }

    private fun insertRecordsFromSd() {  //import Csv From SD()
        val filepath: File = getExternalStorageDirectory()
        val dir = File(filepath.absolutePath.toString() + "/Download/")
        val file = File(dir, "database.txt")
        val hdList = file.bufferedReader().useLines {
            it.toList()
        }
        val sql = "INSERT INTO events" + " VALUES(?,?,?,?,?,?,?);"
        val statement: SQLiteStatement = db!!.compileStatement(sql)
        db!!.beginTransaction()
        try {
            for (i in hdList.indices) {
                val stringFromFile = hdList[i]
                val strArr = stringFromFile.split("*")
                statement.clearBindings()
                statement.bindLong(1, i.toLong())
                statement.bindString(2, strArr[0])
                statement.bindString(3, strArr[1])
                statement.bindString(4, strArr[2])
                statement.bindString(5, strArr[3])
                statement.bindString(6, strArr[4])
                statement.bindString(7, strArr[5])
                statement.execute()
            }
            db!!.setTransactionSuccessful()
        } finally {
            db!!.endTransaction()
        }
    }

    override fun onRestart() {
        super.onRestart()
        checkDates(daysCount)
    }

    override fun onDestroy() {
        super.onDestroy()
        db!!.close()
    }
}




