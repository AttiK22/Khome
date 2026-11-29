package lab.dlstub

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val got = intent?.dataString ?: "(nothing)"
        Log.i("DLSTUB", "received $got")
        setContentView(TextView(this).apply { text = "Downloader (lab) received:\n$got"; textSize = 32f; setPadding(80, 80, 80, 80) })
    }
}
