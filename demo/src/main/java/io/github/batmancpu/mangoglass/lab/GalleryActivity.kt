package io.github.batmancpu.mangoglass.lab

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView

/** Offline component index for the downloadable lab. */
class GalleryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(24,48,24,24) }
        fun entry(label: String, target: Class<out Activity>) {
            list.addView(Button(this).apply {
                text=label
                setOnClickListener { startActivity(Intent(this@GalleryActivity,target)) }
            })
        }
        entry("Lens and source",LabActivity::class.java)
        entry("Menus",MenuLabActivity::class.java)
        entry("Navigation rail",RailLabActivity::class.java)
        entry("Controls and sheets",ControlLabActivity::class.java)
        entry("Video pose",VideoLabActivity::class.java)
        setContentView(ScrollView(this).apply { addView(list) })
    }
}
