package com.omarea.vtools.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.omarea.common.shared.FileWrite
import com.omarea.common.shell.KeepShellPublic
import com.omarea.common.ui.DialogHelper
import com.omarea.vtools.R
import kotlinx.android.synthetic.main.activity_custom_command.*
import java.io.File
import java.net.URLEncoder
import java.nio.charset.Charset

class ActivityCustomCommand : ActivityBase() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_custom_command)

        setBackArrow()

        btn_run.setOnClickListener {
            runCommand()
        }

        btn_confirm.setOnClickListener {
            val title = command_title.text?.toString()
            val script = command_script.text?.toString()
            if (title.isNullOrEmpty()) {
                Toast.makeText(this, "先输入一个标题吧！", Toast.LENGTH_SHORT).show()
            } else if (script.isNullOrEmpty()) {
                Toast.makeText(this, "脚本内容不能为空哦！", Toast.LENGTH_SHORT).show()
            } else {
                saveCommand(title, script)
            }
        }
    }

    private fun runCommand() {
        val script = command_script.text?.toString()
        if (script.isNullOrEmpty()) {
            Toast.makeText(this, "脚本内容不能为空哦！", Toast.LENGTH_SHORT).show()
            return
        }

        val fileName = "custom-command/tmp-run.sh"
        val bytes = script.replace(Regex("\r\n"), "\n").toByteArray(Charset.defaultCharset())
        if (!FileWrite.writePrivateFile(bytes, fileName, this)) {
            Toast.makeText(this, "写入临时脚本失败！", Toast.LENGTH_SHORT).show()
            return
        }

        val fullPath = FileWrite.getPrivateFilePath(context, fileName)
        Thread {
            try {
                val output = KeepShellPublic.doCmdSync("sh \"$fullPath\"")
                val display = when {
                    output.isBlank() -> "(执行完成，无输出)"
                    output.length > 4000 -> output.substring(0, 4000) + "\n...(输出过长，已截断)"
                    else -> output
                }
                runOnUiThread {
                    DialogHelper.helpInfo(this, "执行结果", display)
                }
            } catch (ex: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "执行失败：" + ex.message, Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun saveCommand(title: String, script: String, replace: Boolean = false) {
        val fileContent = script.replace(Regex("\r\n"), "\n").replace(Regex("\r\t"), "\t").toByteArray(Charset.defaultCharset())
        val fileName = "custom-command/" + URLEncoder.encode(title) + ".sh"
        val fullPath = FileWrite.getPrivateFilePath(context, fileName)

        if (File(fullPath).exists() && !replace) {
            val current = File(fullPath).readText(Charset.defaultCharset())
            DialogHelper.confirmBlur(this, "要覆盖已存在的同名命令？", "已存在同名命令，内容为：\n" + current, {
                saveCommand(title, script, true)
            })
        } else {
            if (FileWrite.writePrivateFile(fileContent, fileName, this)) {
                setResult(RESULT_OK, Intent().apply {
                    putExtra("path", fullPath)
                })
                finish()
                Toast.makeText(this, "添加成功！", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "保存失败！", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        title = getString(R.string.menu_custom_command)
    }

    override fun onPause() {
        super.onPause()
    }
}
