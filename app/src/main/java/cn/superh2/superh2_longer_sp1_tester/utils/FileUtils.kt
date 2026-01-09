package cn.superh2.superh2_longer_sp1_tester.utils

import android.os.Environment
import com.alibaba.fastjson.JSON
import java.io.*
import kotlin.io.readLines

/**
 * Description: 文件操作工具类
 * Author: liu_ja
 * Created On: 2023/3/2115:17
 */
object FileUtils
{
    private val TAG = "FileUtils"

    /**
     * 预处理文件夹和文件
     *
     * @param folderPath 文件夹路径
     * @param fileName   文件名
     * @param createFileIfNonExistent 如果文件路径不存在，是否新建文件。默认：是
     */
    private fun preProcessFolderAndFile(folderPath: String, fileName: String, createFileIfNonExistent:Boolean = true): File?
    {
        var file: File? = null
        try
        {
            val folder = File(folderPath)
            if (!folder.exists())
            // 是否存在文件夹
                folder.mkdirs()

            val filePath = folderPath + File.separator + fileName // 文件路径
            file = File(filePath)
            // 是否存在文件
            if (!file.exists() && !file.isDirectory)
            {
                if(createFileIfNonExistent)
                    file.createNewFile()
//                else
//                    return null
            }

        }
        catch (ex: Exception)
        {
            ex.printStackTrace()
        }

        return file
    }


    /**
     * 获取json
     * @param  folderName 文件夹名
     * @param fileName 文件名
     * @return
     */
    fun getJsonFromSD(folderName: String, fileName: String): String
    {
        var fileInputStream: FileInputStream? = null
        var inputStreamReader: InputStreamReader? = null
        var bufferedReader: BufferedReader? = null
        val jsonBuilder = kotlin.text.StringBuilder()

        try
        {
            // 预处理文件夹和文件
            var filefolder = ""
            if (folderName == "") filefolder = Environment.getExternalStorageDirectory().toString() + File.separator + ConstantsUtils.SAVE_FOLDER
            else filefolder = Environment.getExternalStorageDirectory().toString() + File.separator + ConstantsUtils.SAVE_FOLDER + File.separator + folderName
            val file = preProcessFolderAndFile(filefolder, fileName)

            fileInputStream = FileInputStream(file!!)
            inputStreamReader = InputStreamReader(fileInputStream)
            bufferedReader = BufferedReader(inputStreamReader)
            for (line in bufferedReader.readLines())
            {
                jsonBuilder.append(line)
            }
        }
        catch (e: Exception)
        {
            e.printStackTrace()
        }
        finally
        {
            try
            {
                if (null != bufferedReader) bufferedReader.close()
                if (null != inputStreamReader) inputStreamReader.close()
                if (null != fileInputStream) fileInputStream.close()
            }
            catch (e: IOException)
            {
                e.printStackTrace()
            }

        }

        return jsonBuilder.toString()
    }

    /**
     * 获取文件
     * @param  folderName 文件夹名
     * @param fileName 文件名
     * @return
     */
    fun getFileFromSD(folderName: String, fileName: String): File?
    {
        var file : File? = null
        try
        {
            // 预处理文件夹和文件
            var filefolder = ""
            filefolder = if (folderName == "") Environment.getExternalStorageDirectory().toString() + File.separator + ConstantsUtils.SAVE_FOLDER
            else Environment.getExternalStorageDirectory().toString() + File.separator + ConstantsUtils.SAVE_FOLDER + File.separator + folderName

            file = preProcessFolderAndFile(filefolder, fileName, false)
        }
        catch (e: Exception)
        {
            e.printStackTrace()
        }

        return file
    }

    /**
     * 保存json
     * @param json
     * @param  folderName 文件夹名
     * @param fileName 文件名
     * @param isDeleteOld 是否删除旧版本
     * @return
     */
    fun saveJsonToSD(json: String, folderName: String, fileName: String, isDeleteOld: Boolean): Boolean
    {
        var result = true // 运行结果

        var fileWriter: FileWriter? = null
        var bufferedWriter: BufferedWriter? = null

        try
        {
            // 预处理文件夹和文件
            var filefolder = ""
            if (folderName == "") filefolder = Environment.getExternalStorageDirectory().toString() + File.separator + ConstantsUtils.SAVE_FOLDER
            else filefolder = Environment.getExternalStorageDirectory().toString() + File.separator + ConstantsUtils.SAVE_FOLDER + File.separator + folderName

            // 用新文件替换旧文件的方式更改txt内容
            var file: File?

            file = preProcessFolderAndFile(filefolder, fileName) // 先删除旧文件
            if (isDeleteOld && file!!.delete())
            {
                file = preProcessFolderAndFile(filefolder, fileName) // 重新生成新文件
            }

            val fileDescriptor = FileOutputStream(file).fd
            fileWriter = FileWriter(fileDescriptor)
            bufferedWriter = BufferedWriter(fileWriter)

            bufferedWriter.write(json)
            bufferedWriter.flush()
            // 同步到物理存储中，避免数据丢失
            fileDescriptor.sync()

            bufferedWriter.close()
        }
        catch (e: Exception)
        {
            e.printStackTrace()

            result = false
        }
        finally
        {
            try
            {
                bufferedWriter?.close()
                fileWriter?.close()
            }
            catch (e: IOException)
            {
                e.printStackTrace()
                result = false
            }

        }

        return result
    }
}
