package com.salim_sarvarov.myreminder.screenshot

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.salim_sarvarov.myreminder.R

class ShowScreenShot : AppCompatActivity() {

    private lateinit var viewscreenshot : ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_showscreenshot)
        this.title = "Мой Screenshot"
        viewscreenshot = findViewById(R.id.viewscreenshot)
        viewscreenshot.setImageBitmap(getFilescreenshoot())
    }

    fun getFilescreenshoot() : Bitmap {
        val fileScreenshot      = this.getExternalFilesDir(null)!!.absolutePath + "/Screenshot/Screenshot.jpg"
        val screenshotBitmap    = BitmapFactory.decodeFile(fileScreenshot)
        return screenshotBitmap
    }
}
