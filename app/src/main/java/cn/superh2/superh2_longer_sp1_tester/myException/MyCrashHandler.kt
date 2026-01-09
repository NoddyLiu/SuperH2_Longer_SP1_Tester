package cn.superh2.superh2_longer_sp1_tester.myException

import android.util.Log
import cn.superh2.superh2_longer_sp1_tester.utils.ConstantsUtils
import cn.superh2.superh2_longer_sp1_tester.utils.DateHelper
import cn.superh2.superh2_longer_sp1_tester.utils.FileUtils
import java.text.SimpleDateFormat
import java.util.*

/**
 * Description: 异常处理
 * Author: liu_ja
 * Created On: 2025/11/17 15:17
 */
class MyCrashHandler : Thread.UncaughtExceptionHandler
{
    override fun uncaughtException(t: Thread, e: Throwable)
    {
        // 异常日志
        FileUtils.saveJsonToSD(DateHelper.getNow() + "\n" + e.message.toString() + "\n" + Log.getStackTraceString(e), ConstantsUtils.FOLDER_ERROR, SimpleDateFormat("yyyyMMdd").format(Date()), true)
    }
}