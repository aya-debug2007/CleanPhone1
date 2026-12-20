package com.example.cleanphone

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.work.Constraints
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.UUID
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var btnClean: Button
    private lateinit var btnCancel: Button
    private lateinit var tvResult: TextView

    private var requestId: UUID? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnClean = findViewById(R.id.btnClean)
        btnCancel = findViewById(R.id.btnCancel)
        tvResult = findViewById(R.id.tvres)

        nettoyageHebdomadaire()

        btnClean.setOnClickListener {
            nettoyer()
        }

        btnCancel.setOnClickListener {
            annuler()
        }
    }

    private fun nettoyer() {

        val constraints = Constraints.Builder()
            .setRequiresCharging(true)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = OneTimeWorkRequestBuilder<CleanCacheWorker>()
            .setInputData(workDataOf("folder" to "images"))
            .setConstraints(constraints)
            .setInitialDelay(5, TimeUnit.SECONDS)
            .build()

        requestId = request.id

        WorkManager.getInstance(this).enqueue(request)

        btnClean.isEnabled = false

        val wm = WorkManager.getInstance(this)

        wm.getWorkInfoByIdLiveData(request.id)
            .observe(this) { info ->

                if (info == null) return@observe

                if (info.state.isFinished) {
                    btnClean.isEnabled = true
                }

                if (info.state == androidx.work.WorkInfo.State.SUCCEEDED) {
                    val deleted = info.outputData.getInt("deleted", 0)
                    tvResult.text = "$deleted fichiers supprimés"
                }
            }
    }

    private fun annuler() {

        requestId?.let {
            WorkManager.getInstance(this).cancelWorkById(it)
        }

        btnClean.isEnabled = true
    }

    override fun onResume() {
        super.onResume()

        val prefs = getSharedPreferences("CleanPhone", MODE_PRIVATE)
        val result = prefs.getString("lastResult", "aucun")

        tvResult.text = "Dernier nettoyage : $result"
    }

    private fun nettoyageHebdomadaire() {

        val request = PeriodicWorkRequestBuilder<CleanCacheWorker>(
            7, TimeUnit.DAYS
        )
            .setInputData(workDataOf("folder" to "images"))
            .build()

        WorkManager.getInstance(this).enqueue(request)
    }
}
