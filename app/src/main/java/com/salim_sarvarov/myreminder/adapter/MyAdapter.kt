package com.salim_sarvarov.myreminder.adapter

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.salim_sarvarov.myreminder.R
import com.salim_sarvarov.myreminder.activity.EditActivity
import com.salim_sarvarov.myreminder.data.MyData
import com.squareup.picasso.Picasso
import jp.wasabeef.picasso.transformations.RoundedCornersTransformation
import java.io.File

class MyAdapter(private val userList: ArrayList<MyData>) : RecyclerView.Adapter<MyAdapter.ViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bindItems(userList[position])
    }

    override fun getItemCount(): Int {
        return userList.size
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bindItems(myData: MyData) {
            val tvData = itemView.findViewById(R.id.tv_data) as TextView
            tvData.text = myData.event_Date

            val tvEvent = itemView.findViewById(R.id.tv_event) as TextView
            tvEvent.text = myData.event_Title

            val tvFio = itemView.findViewById(R.id.tv_fio) as TextView
            if (myData.event_Fio.isNotEmpty()){
                tvFio.text = myData.event_Fio
            } else {
                tvFio.visibility = View.GONE
            }

            val tvRecordId = itemView.findViewById(R.id.tv_record_id) as TextView
            tvRecordId.text = myData.event_RecordId

            val tvDescription = itemView.findViewById(R.id.tv_description) as TextView
            if (myData.event_Description.isNotEmpty()){
                tvDescription.text = myData.event_Description
            } else {
                tvDescription.visibility = View.GONE
            }
           // tvDescription.text = myData.event_Photo

            val photoFileName = myData.event_Photo
            val iv = itemView.findViewById(R.id.imageView) as ImageView
            if ("storage" in photoFileName){
                val file = File(photoFileName)
                Picasso.get()
                    .load(file)
                    .transform(RoundedCornersTransformation(16, 0))
                    .into(iv)
            } else {
                Picasso.get()
                    .load("file:///android_asset/images/$photoFileName")
                    .transform(RoundedCornersTransformation(16, 0))
                    .into(iv)
            }

            itemView.setOnClickListener {
                val recId = tvRecordId.text
                val context: Context = itemView.context
                val editIntent = Intent(context, EditActivity::class.java)
                editIntent.putExtra("recordId", recId)
                editIntent.putExtra("mode", "list")
                editIntent.putExtra("photo", photoFileName)
                context.startActivity(editIntent)
            }

//            itemView.setOnLongClickListener {
//                return@setOnLongClickListener true
//            }

        }
    }
}