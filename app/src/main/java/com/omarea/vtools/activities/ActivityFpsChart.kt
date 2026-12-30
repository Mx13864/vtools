package com.omarea.vtools.activities

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import com.omarea.common.ui.DialogHelper
import com.omarea.store.FpsWatchStore
import com.omarea.vtools.R
import com.omarea.vtools.popup.FloatFpsWatch
import kotlinx.android.synthetic.main.activity_fps_chart.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ActivityFpsChart : ActivityBase() {
    private var sessions = ArrayList<Long>()
    private lateinit var fpsWatchStore: FpsWatchStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_fps_chart)

        setBackArrow()

        fpsWatchStore = FpsWatchStore(this)
        loadSessions()

        fps_sessions.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {
            }

            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position >= 0 && position < sessions.size) {
                    showSession(sessions[position])
                }
            }
        }

        btn_fps_watch.setOnClickListener {
            if (FloatFpsWatch.show == true) {
                FloatFpsWatch(this).hidePopupWindow()
            } else {
                FloatFpsWatch(this).showPopupWindow()
            }
        }

        btn_delete_session.setOnClickListener {
            if (sessions.isEmpty()) {
                Toast.makeText(this, "没有可删除的记录", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val sessionId = sessions[fps_sessions.selectedItemPosition]
            DialogHelper.confirm(this, "删除记录", "确定要删除这条帧率记录吗？") {
                fpsWatchStore.deleteSession(sessionId)
                Toast.makeText(this, "已删除", Toast.LENGTH_SHORT).show()
                loadSessions()
            }
        }
    }

    private fun loadSessions() {
        sessions.clear()
        val labels = ArrayList<String>()
        val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
        for (session in fpsWatchStore.sessions()) {
            sessions.add(session.sessionId)
            labels.add(loadAppName(session.packageName) + "  " + dateFormat.format(Date(session.beginTime)))
        }
        fps_sessions.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, labels)
        if (sessions.isNotEmpty()) {
            fps_sessions.setSelection(0)
        } else {
            fps_stat.text = ""
            fps_chart_view.setData(ArrayList(), ArrayList())
        }
    }

    private fun loadAppName(packageName: String): String {
        return try {
            val installInfo = packageManager.getPackageInfo(packageName, 0)
            "" + installInfo.applicationInfo.loadLabel(packageManager)
        } catch (ex: Exception) {
            packageName
        }
    }

    private fun showSession(sessionId: Long) {
        val fps = fpsWatchStore.sessionFpsData(sessionId)
        val temperature = fpsWatchStore.sessionTemperatureData(sessionId)
        fps_chart_view.setData(fps, temperature)
        fps_stat.text = getString(R.string.fps_stat_format).format(
                fpsWatchStore.sessionAvgFps(sessionId),
                fpsWatchStore.sessionMinFps(sessionId),
                fpsWatchStore.sessionMaxFps(sessionId)
        )
    }

    override fun onResume() {
        super.onResume()
        title = getString(R.string.menu_fps_chart)
    }
}
