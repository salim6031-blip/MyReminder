package com.salim_sarvarov.myreminder.activity

import android.Manifest
import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.salim_sarvarov.myreminder.R
import com.salim_sarvarov.myreminder.databinding.ActivityEditBinding
import com.salim_sarvarov.myreminder.databinding.DateDayofweekDialogBinding
import com.salim_sarvarov.myreminder.databinding.EventCodeDialogLayoutBinding
import com.salim_sarvarov.myreminder.databinding.TextInputDialogBinding
import com.squareup.picasso.Picasso
import jp.wasabeef.picasso.transformations.RoundedCornersTransformation
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.*
import kotlin.collections.ArrayList


@Suppress(
    "NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS",
    "RECEIVER_NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS", "DEPRECATION"
)
class EditActivity : AppCompatActivity() {
    private lateinit var bindingEdit: ActivityEditBinding
    private var photoFileName = ""
    private var photoName = ""
    private var id = 0
    private lateinit var imageUri: Uri
    private val reqCode = 100
    private var inputTitle = ""
    private var inputText = ""
    private var inputMode = ""
    private var monthArray = ArrayList<String>()  // 12 месяцев
    private var weekArray = ArrayList<String>()  // 7 дней недели
    private var numArray = ArrayList<String>()  // 5
    private var photoIsChanged = false
    private var dbHelper: DBHelper? = null
    private var db: SQLiteDatabase? = null
    private var cursor: Cursor? = null
    private var evId = ""
    private var evCode = ""
    private var evTitle = ""
    private var evDate = ""
    private var evDd = ""
    private var evFio = ""
    private var evDesc = ""
    private var evPhoto = ""
    private var minId = 0
    private var maxId = 0
    private var mode = "list"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bindingEdit = ActivityEditBinding.inflate(layoutInflater)
        setContentView(bindingEdit.root)

        dbHelper = DBHelper(this)
        db = dbHelper!!.writableDatabase
        setMinMaxDb()

        monthArray.addAll(resources.getStringArray(R.array.month_array))
        photoIsChanged = false
        val actionBar = supportActionBar
        actionBar?.setDisplayHomeAsUpEnabled(true)
        mode = intent.getStringExtra("mode").toString()
        if (mode == "add_new") {
            actionBar?.title = "Новая запись"
            bindingEdit.prevBtn.visibility = View.INVISIBLE
            bindingEdit.nextBtn.visibility = View.INVISIBLE
            bindingEdit.deleteBtn.visibility = View.INVISIBLE
            bindingEdit.tvId.text = "Новая запись"
        } else {  //  новая запись
            actionBar?.title = "Редактирование"
            id = (intent.getStringExtra("recordId")?.toInt() ?: foundCurrentId("")) as Int
            showDbRecord()
        }

        bindingEdit.prevBtn.setOnClickListener {
            if (id > minId) id--
            foundCurrentId("prev")
            showDbRecord()
        }

        bindingEdit.nextBtn.setOnClickListener {
            if (id < maxId) id++
            foundCurrentId("next")
            showDbRecord()
        }

        bindingEdit.nextBtn.setOnLongClickListener {
            id = maxId
            foundCurrentId("prev")
            showDbRecord()
            return@setOnLongClickListener true
        }

        bindingEdit.prevBtn.setOnLongClickListener {
            id = minId
            foundCurrentId("next")
            showDbRecord()
            return@setOnLongClickListener true
        }

        bindingEdit.tvFio0.setOnClickListener {
            inputMode = "fioMode"
            inputTitle = "Введите ФИО персоны"
            showFioDialog()
        }

        bindingEdit.tvDopBtn.setOnClickListener {
            inputMode = "DescriptionMode"
            inputTitle = "Введите доп-сведения"
            showFioDialog()
        }

        bindingEdit.tvEventBtn.setOnClickListener {
            inputMode = "EventMode"
            inputTitle = "Введите событие, напоминание"
            showFioDialog()
        }

        bindingEdit.imPhoto.setOnClickListener {
            requestStoragePermission()
            val gallery = Intent()
            gallery.type = "image/*"
            gallery.action = Intent.ACTION_GET_CONTENT
            startActivityForResult(
                Intent.createChooser(gallery, "Select picture"), 123
            )
        }

        bindingEdit.deleteBtn.setOnClickListener {
            val builder = AlertDialog.Builder(this)
            builder.setTitle("Удаление записи")
            builder.setMessage("Вы уверены, что хотите удалить запись?")
            builder.setPositiveButton("Удалить") { _, _ ->
                var vector = "next"
                if (id == maxId) vector = "prev"
                db?.delete(DBHelper.TABLE_EVENTS, DBHelper.KEY_ID + "=" + id, null)
                setMinMaxDb()
                foundCurrentId(vector)
                showDbRecord()
                Toast.makeText(this, "Запись удалена!", Toast.LENGTH_SHORT).show()
            }
            builder.setNegativeButton("Отмена") { _, _ ->
                Toast.makeText(applicationContext, "Отмена", Toast.LENGTH_SHORT).show()
            }
            builder.show()
        }

        bindingEdit.saveBtn.setOnClickListener {
            if (bindingEdit.tvCode.text.toString() == "?") {
                val builder = AlertDialog.Builder(this)
                builder.setTitle("Код записи не выбран (?)")
                builder.setMessage("Необходимо выбрать из списка тип сообщения!")
                builder.setIcon(R.drawable.ic_alert)
                builder.setNeutralButton("ОТМЕНА") { _, _ ->
                    finish()
                }
                val dialog: AlertDialog = builder.create()
                dialog.show()
            } else {
                if (mode == "add_new") {
                    insertRec()
                    Toast.makeText(applicationContext, "Новая запись добавлена", Toast.LENGTH_SHORT)
                        .show()
                } else {
                    if (photoIsChanged) saveImg()
                    updRec()
                    Toast.makeText(applicationContext, "Изменения внесены", Toast.LENGTH_SHORT).show()
                    photoIsChanged = false
                    showDbRecord()
                }
            }
        }

        bindingEdit.tvDateBtn.setOnClickListener {
            weekArray.addAll(resources.getStringArray(R.array.week_array))
            numArray.addAll(resources.getStringArray(R.array.num_array))
            if (evCode == "dayofweek") {
                val binding = DateDayofweekDialogBinding.inflate(LayoutInflater.from(this))
                val builder = AlertDialog.Builder(this)
                    .setView(binding.root)
                    .setTitle("Установите нужный день")
                val dayOfWeekDialog = builder.show()
                var num = 0
                var week = 6
                var mon = 12
                var numEnd: String
                numEnd = dateStrEnd(num, week)

                var numStr = numArray[num] + numEnd
                var weekStr = weekArray[week]
                var monStr = monthArray[mon]

                binding.sbNum.progress = num
                binding.sbWeek.progress = week
                binding.sbMon.progress = mon

                binding.sbNum.setOnSeekBarChangeListener(object :
                    SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(
                        seek: SeekBar,
                        progress: Int,
                        fromUser: Boolean
                    ) {
                        num = progress
                        numEnd = dateStrEnd(num, week)
                        numStr = numArray[num] + numEnd
                        binding.tvNum.text = numStr
                    }

                    override fun onStartTrackingTouch(seekBar: SeekBar?) {
                        // TODO("Not yet implemented")
                    }

                    override fun onStopTrackingTouch(seekBar: SeekBar?) {
                        // Toast.makeText(this@EditActivity, "Progress is " + weekDialogView.sb_num.progress + "%", Toast.LENGTH_SHORT).show()
                    }
                })

                binding.sbWeek.setOnSeekBarChangeListener(object :
                    SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(
                        seek: SeekBar,
                        progress: Int,
                        fromUser: Boolean
                    ) {
                        week = progress
                        numEnd = dateStrEnd(num, week)
                        numStr = numArray[num] + numEnd
                        binding.tvNum.text = numStr
                        weekStr = weekArray[week]
                        binding.tvDayofweek.text = weekStr
                    }

                    override fun onStartTrackingTouch(seekBar: SeekBar?) {
                        // TODO("Not yet implemented")
                    }

                    override fun onStopTrackingTouch(seekBar: SeekBar?) {
                        // Toast.makeText(this@EditActivity, "Progress is " + weekDialogView.sb_num.progress + "%", Toast.LENGTH_SHORT).show()
                    }
                })

                binding.sbMon.setOnSeekBarChangeListener(object :
                    SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(
                        seek: SeekBar,
                        progress: Int,
                        fromUser: Boolean
                    ) {
                        mon = progress
                        monStr = monthArray[mon]
                        binding.tvMon.text = monStr
                    }

                    override fun onStartTrackingTouch(seekBar: SeekBar?) {
                        // TODO("Not yet implemented")
                    }

                    override fun onStopTrackingTouch(seekBar: SeekBar?) {
                        // Toast.makeText(this@EditActivity, "Progress is " + weekDialogView.sb_num.progress + "%", Toast.LENGTH_SHORT).show()
                    }
                })

                binding.okBtn.setOnClickListener {
                    dayOfWeekDialog.dismiss()
                    val dateStr = "$numStr $weekStr $monStr"
                    bindingEdit.tvDate.text = dateStr
                    evDate = dateStr
                }

                binding.cancelBtn.setOnClickListener {
                    dayOfWeekDialog.dismiss()
                }

            } else {
                val c = Calendar.getInstance()
                val mYear = c.get(Calendar.YEAR)
                val mMonth = c.get(Calendar.MONTH)
                val mDay = c.get(Calendar.DAY_OF_MONTH)
                val dateSetListener =
                    DatePickerDialog.OnDateSetListener { _, year, monthOfYear, dayOfMonth ->
                        var dd = dayOfMonth.toString()
                        if (dd.length == 1) dd = "0$dd"
                        var mm = (monthOfYear + 1).toString()
                        if (monthOfYear < 9) mm = "0$mm"
                        val yyyy = year.toString()
                        var dateStr = "$dd.$mm.$yyyy"
                        if (evCode == "holiday") dateStr = "$dayOfMonth ${monthArray[monthOfYear]}"
                        if (evCode == "pay") {
                            dateStr = dayOfMonth.toString()
                            bindingEdit.tvDate.text = "$dateStr число месяца"
                        } else bindingEdit.tvDate.text = dateStr
                        evDate = dateStr
                    }
                val datePickerDialog = DatePickerDialog(
                    this,
                    dateSetListener, mYear, mMonth, mDay
                )
                datePickerDialog.show()
            }
        }

        bindingEdit.enterCodeBtn.setOnClickListener {
            inputTitle = "Выберите тип сообщения"
            showCodeDialog()
        }
    }

    @SuppressLint("Range")
    private fun setMinMaxDb() {
        cursor =
            db?.query("events", null, null, null, null, null, null)        //maxId = cursor?.count!!
        cursor?.moveToFirst()
        minId = cursor!!.getString(cursor!!.getColumnIndex("_id")).toInt()
        cursor?.moveToLast()
        maxId = cursor!!.getString(cursor!!.getColumnIndex("_id")).toInt()
        cursor?.close()
    }

    @SuppressLint("Range")
    private fun foundCurrentId(mode: String) {
        var selectQuery = "SELECT * FROM events WHERE _id = $id"
        var c = db?.rawQuery(selectQuery, null)
        while (!c!!.moveToFirst()) {
            when (mode) {
                "next" -> id++
                "prev" -> id--
            }
            selectQuery = "SELECT * FROM events WHERE _id = $id"
            c = db?.rawQuery(selectQuery, null)
        }
        c.moveToFirst()
        evId = c.getString(c.getColumnIndex("_id"))
        evCode = c.getString(c.getColumnIndex("code"))
        evDate = c.getString(c.getColumnIndex("date"))
        evTitle = c.getString(c.getColumnIndex("title"))
        evFio = c.getString(c.getColumnIndex("fio"))
        evDesc = c.getString(c.getColumnIndex("description"))
        evPhoto = c.getString(c.getColumnIndex("photo"))
        c.close()
    }

    private fun showCodeDialog() {
        val binding = EventCodeDialogLayoutBinding.inflate(LayoutInflater.from(this))
        val builder = AlertDialog.Builder(this)
            .setView(binding.root)
            .setTitle(inputTitle)
        val codeAlertDialog = builder.show()

        when (inputMode) {
            "holiday" -> binding.rbHoliday.isChecked = true
            "bday" -> binding.rbBday.isChecked = true
            "dday" -> binding.rbDday.isChecked = true
            "marriage" -> binding.rbMarriage.isChecked = true
            "pay" -> binding.rbPay.isChecked = true
            "memory" -> binding.rbMemory.isChecked = true
            "dayofweek" -> binding.rbDayOfWeek.isChecked = true
        }

        binding.okBtn.setOnClickListener {
            if (binding.rbHoliday.isChecked) inputMode = "holiday"
            if (binding.rbDayOfWeek.isChecked) inputMode = "dayofweek"
            if (binding.rbMemory.isChecked) inputMode = "memory"
            if (binding.rbBday.isChecked) {
                inputMode = "bday"
                evCode = "День рождения"
                bindingEdit.tvTitle.text = "День рождения"
                evTitle = "День рождения"
            }
            if (binding.rbDday.isChecked) {
                inputMode = "dday"
                evCode = "День памяти"
                bindingEdit.tvTitle.text = "День памяти"
                evTitle = "День памяти"
            }
            if (binding.rbMarriage.isChecked) {
                inputMode = "marriage"
                evCode = "День свадьбы"
                bindingEdit.tvTitle.text = "День свадьбы"
                evTitle = "День свадьбы"
            }
            if (binding.rbPay.isChecked) inputMode = "pay"

            bindingEdit.tvCode.text = inputMode
            evCode = inputMode

            when (evCode) {
                "bday" -> photoName = "tort.jpg"
                "dday" -> photoName = "calendar.jpg"
                "memory" -> photoName = "calendar.jpg"
                "marriage" -> photoName = "rings.jpg"
                "holiday" -> photoName = "salut.jpg"
                "pay" -> photoName = "pay.jpg"
            }
            evPhoto = photoName
            codeAlertDialog.dismiss()
        }

        binding.cancelBtn.setOnClickListener {
            codeAlertDialog.dismiss()
        }
    }

    private fun showFioDialog() {
        val binding = TextInputDialogBinding.inflate(LayoutInflater.from(this))
        val mBuilder = AlertDialog.Builder(this)
            .setView(binding.root)
            .setTitle(inputTitle)

        binding.dialogNameEt.setText(inputText)
        if (mode == "list") {
            when (inputMode) {
                "fioMode" -> {
                    binding.dialogNameEt.setText(evFio)
                }
                "DescriptionMode" -> {
                    binding.dialogNameEt.setText(evDesc)
                }
                "EventMode" -> {
                    binding.dialogNameEt.setText(evTitle)
                }
            }
        }

        val mAlertDialog = mBuilder.show()

        binding.SaveBtn.setOnClickListener {
            mAlertDialog.dismiss()
            val name = binding.dialogNameEt.text.toString()
            when (inputMode) {
                "fioMode" -> {
                    bindingEdit.tvFio.text = name
                    evFio = name
                }
                "DescriptionMode" -> {
                    bindingEdit.tvDescription.text = name
                    evDesc = name
                }
                "EventMode" -> {
                    bindingEdit.tvTitle.text = name
                    evTitle = name
                }
            }
        }
        binding.CancelBtn.setOnClickListener {
            mAlertDialog.dismiss()
        }
    }

    private fun updRec() {
        val cv = ContentValues()
        cv.put("code", evCode)
        cv.put("date", evDate)
        cv.put("fio", evFio)
        cv.put("photo", evPhoto)
        cv.put("description", evDesc)
        cv.put("title", evTitle)
        val where: String = DBHelper.KEY_ID + "=" + id
        db!!.update("events", cv, where, null)
    }

    private fun insertRec() {
        val cv = ContentValues()
        cv.put("code", evCode)
        cv.put("date", evDate)
        cv.put("fio", evFio)
        cv.put("photo", evPhoto)
        cv.put("description", evDesc)
        cv.put("title", evTitle)
        db!!.insert("events", null, cv)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 123 && resultCode == RESULT_OK) {
            imageUri = data?.data!!
            try {
                Picasso.get()
                    .load(imageUri)
                    .into(bindingEdit.imPhoto)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
            photoIsChanged = true
        }
    }

    private fun checkPhotoExist(pf: String, evc: String, evt: String): String {
        val mg = resources.assets
        try {
            val fileName = "$pf.jpg"
            mg.open("images/$fileName")
            photoName = fileName
        } catch (ex: IOException) {
            when (evc) {
                "bday" -> photoName = "tort.jpg"
                "dday" -> photoName = "calendar.jpg"
                "memory" -> photoName = "calendar.jpg"
                "marriage" -> photoName = "rings.jpg"
                "holiday" -> photoName = "salut.jpg"
                "pay" -> photoName = "pay.jpg"
            }
            if ("телефон" in evt) photoName = "smartphone_money_pay.jpg"
            if ("свет" in evt) photoName = "svet.jpg"
            if ("интернет" in evt) photoName = "internet.jpg"
        }
        return photoName
    }

    private fun showDbRecord() {
        cursor = db?.query("events", null, null, null, null, null, null)
        val recCount = cursor?.count!!
        cursor?.close()
        bindingEdit.tvId.text = "Запись: $evId  Занято: $recCount  Last: $maxId"
        val evc = evCode
        bindingEdit.tvCode.text = evc
        val evt = evTitle
        bindingEdit.tvTitle.text = evt
        bindingEdit.tvDate.text = evDate
        if (evCode == "pay") {
            bindingEdit.tvDate.text = "$evDate число месяца"
        }
        bindingEdit.tvFio.text = evFio
        bindingEdit.tvDescription.text = evDesc
        val photo = evPhoto
        if (photo.contains("storage")) {
            val file = File(photo)
            Picasso.get()
                .load(file)
                .transform(RoundedCornersTransformation(16, 0))
                .into(bindingEdit.imPhoto)
        } else {
            photoFileName = checkPhotoExist(photo, evc, evt)
            Picasso.get()
                .load("file:///android_asset/images/$photoFileName")
                .transform(RoundedCornersTransformation(16, 0))
                .into(bindingEdit.imPhoto)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    private fun requestStoragePermission() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.READ_EXTERNAL_STORAGE
            )
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                reqCode
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            reqCode -> {
                val tag = ""
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)
                    Log.d(tag, "Agree write-read permission")
                else
                    Log.d(tag, "Not agree write-read permission")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cursor?.close()
        db?.close()
    }

    private fun dateStrEnd(n: Int, w: Int): String {
        var strEnd = ""
        when (n) {
            0, 3 -> {
                when (w) {
                    0, 1, 3 -> strEnd = "ый"
                    2, 4, 5 -> strEnd = "ая"
                    6 -> strEnd = "ое"
                }
            }
            1 -> {
                when (w) {
                    0, 1, 3 -> strEnd = "ой"
                    2, 4, 5 -> strEnd = "ая"
                    6 -> strEnd = "ое"
                }
            }
            2 -> {
                when (w) {
                    0, 1, 3 -> strEnd = "ий"
                    2, 4, 5 -> strEnd = "ья"
                    6 -> strEnd = "ье"
                }
            }
            4 -> {
                when (w) {
                    0, 1, 3 -> strEnd = "ий"
                    2, 4, 5 -> strEnd = "яя"
                    6 -> strEnd = "ее"
                }
            }
        }
        return strEnd
    }

    private fun saveImg() {
        val bitmap = bindingEdit.imPhoto.drawable.toBitmap()
        val filepath: File = Environment.getExternalStorageDirectory()
        val dir = File(filepath.absolutePath.toString() + "/Reminder/")
        dir.mkdir()
        val file = File(dir, "$evFio.jpg")
        Picasso.get().invalidate(file)   //  стираем из кэша Picasso старое изображение
        val outputStream = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
        try {
            outputStream.flush()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        try {
            outputStream.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        evPhoto = file.toString()
    }
}