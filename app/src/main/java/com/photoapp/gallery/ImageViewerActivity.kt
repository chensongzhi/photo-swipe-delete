package com.photoapp.gallery

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.photoapp.gallery.adapter.ImagePagerAdapter
import com.photoapp.gallery.model.MediaItem
import com.photoapp.gallery.utils.MediaManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ImageViewerActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var textFileName: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var mediaManager: MediaManager

    private var allMediaItems = listOf<MediaItem>()
    private var initialPosition = 0
    private var currentMediaId: Long = -1
    private var pendingDeletePosition: Int = -1

    companion object {
        private const val EXTRA_MEDIA_ID = "media_id"
        private const val REQUEST_DELETE_CODE = 1002

        fun start(context: Context, item: MediaItem) {
            val intent = Intent(context, ImageViewerActivity::class.java).apply {
                putExtra(EXTRA_MEDIA_ID, item.id)
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_image_viewer)

        // 获取传递的图片 ID
        currentMediaId = intent.getLongExtra(EXTRA_MEDIA_ID, -1)

        if (currentMediaId == -1L) {
            Toast.makeText(this, "无效的图片", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        mediaManager = MediaManager(this)

        viewPager = findViewById(R.id.viewPager)
        textFileName = findViewById(R.id.textFileName)
        progressBar = findViewById(R.id.progressBar)

        // 加载所有图片并初始化 ViewPager
        loadAllImagesAndSetup()
    }

    private fun loadAllImagesAndSetup() {
        progressBar.visibility = View.VISIBLE
        
        CoroutineScope(Dispatchers.Main).launch {
            allMediaItems = withContext(Dispatchers.IO) {
                mediaManager.loadMediaItems()
            }
            
            progressBar.visibility = View.GONE
            
            if (allMediaItems.isEmpty()) {
                Toast.makeText(this@ImageViewerActivity, "没有图片", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            
            // 找到当前图片的位置
            initialPosition = allMediaItems.indexOfFirst { it.id == currentMediaId }
            if (initialPosition < 0) {
                initialPosition = 0
            }
            
            setupViewPager()
        }
    }

    private fun setupViewPager() {
        val adapter = ImagePagerAdapter(
            allMediaItems,
            initialPosition,
            { position -> updateFileName(position) },
            { deleteCurrentImage() }
        )

        viewPager.adapter = adapter
        viewPager.setCurrentItem(initialPosition, false)

        // 监听页面切换
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateFileName(position)
            }
        })

        // 初始显示文件名
        updateFileName(initialPosition)
    }

    private fun updateFileName(position: Int) {
        val adapter = viewPager.adapter as? ImagePagerAdapter
        val item = adapter?.getItem(position)
        item?.let {
            textFileName.text = "${position + 1} / ${allMediaItems.size} - ${it.displayName}"
        }
    }

    private fun deleteCurrentImage() {
        val currentPosition = viewPager.currentItem
        val adapter = viewPager.adapter as? ImagePagerAdapter
        val item = adapter?.getItem(currentPosition) ?: return

        // Android 10+ 需要使用 createDeleteRequest，这会弹出系统确认对话框
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            deleteWithSystemDialog(item, currentPosition)
        } else {
            // Android 9-: 直接删除文件
            CoroutineScope(Dispatchers.Main).launch {
                val success = withContext(Dispatchers.IO) {
                    deleteMediaFile(item)
                }

                handleDeleteResult(success, currentPosition)
            }
        }
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun deleteWithSystemDialog(mediaItem: MediaItem, position: Int) {
        try {
            val contentResolver = contentResolver
            val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI.buildUpon()
                .appendPath(mediaItem.id.toString())
                .build()

            // 使用 createTrashRequest 将照片移动到系统回收站
            val trashRequest = MediaStore.createTrashRequest(contentResolver, listOf(uri), true)
            
            // 启动系统确认对话框
            startIntentSenderForResult(
                trashRequest.intentSender,
                REQUEST_DELETE_CODE,
                null,
                0,
                0,
                0,
                null
            )
            
            // 保存当前位置用于后续处理
            pendingDeletePosition = position
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "删除失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == REQUEST_DELETE_CODE) {
            if (resultCode == RESULT_OK) {
                // 用户确认删除，从列表中移除
                handleDeleteResult(true, pendingDeletePosition)
            } else {
                // 用户取消删除
                Toast.makeText(this, "已取消删除", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteMediaFile(mediaItem: MediaItem): Boolean {
        return try {
            val file = File(mediaItem.path)
            if (file.exists()) {
                file.delete()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun handleDeleteResult(success: Boolean, position: Int) {
        if (success) {
            Toast.makeText(this, "已删除", Toast.LENGTH_SHORT).show()

            // 从列表中移除
            allMediaItems = allMediaItems.toMutableList().also { it.removeAt(position) }

            if (allMediaItems.isEmpty()) {
                // 没有图片了，关闭页面
                setResult(RESULT_OK)
                finish()
            } else {
                // 更新 ViewPager
                val adapter = viewPager.adapter as? ImagePagerAdapter
                val newPosition = if (position >= allMediaItems.size) {
                    allMediaItems.size - 1
                } else {
                    position
                }
                adapter?.updateItems(allMediaItems, newPosition)
                viewPager.setCurrentItem(newPosition, false)
            }
        } else {
            Toast.makeText(this, "删除失败", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
}
