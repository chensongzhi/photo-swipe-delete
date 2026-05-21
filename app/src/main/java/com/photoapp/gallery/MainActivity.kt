package com.photoapp.gallery

import android.Manifest
import android.content.ContentResolver
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.provider.MediaStore
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.photoapp.gallery.adapter.MediaAdapter
import com.photoapp.gallery.model.MediaItem
import com.photoapp.gallery.utils.MediaManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var fabUndo: FloatingActionButton
    private lateinit var mediaAdapter: MediaAdapter
    private lateinit var mediaManager: MediaManager
    
    private var allMediaItems = listOf<MediaItem>()
    private var contentObserver: ContentObserver? = null
    
    companion object {
        private const val PERMISSION_REQUEST_CODE = 100
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        setSupportActionBar(findViewById(R.id.toolbar))
        
        recyclerView = findViewById(R.id.recyclerView)
        emptyText = findViewById(R.id.emptyText)
        fabUndo = findViewById(R.id.fabUndo)
        
        mediaManager = MediaManager(this)
        
        setupRecyclerView()
        setupContentObserver()
        setupFabUndo()
        
        checkPermissions()
    }
    
    override fun onResume() {
        super.onResume()
        // 每次回到页面时重新加载，确保显示最新数据
        loadMediaItems()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // 取消注册内容观察者
        contentObserver?.let {
            contentResolver.unregisterContentObserver(it)
        }
    }
    
    private fun setupContentObserver() {
        contentObserver = object : ContentObserver(Handler(mainLooper)) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                // 当系统相册数据变化时，重新加载
                runOnUiThread {
                    loadMediaItems()
                }
            }
        }
        
        // 注册内容观察者，监听系统相册变化
        contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            contentObserver!!
        )
    }
    
    private fun setupRecyclerView() {
        mediaAdapter = MediaAdapter(emptyList()) { item ->
            // 点击打开大图预览，只传递图片 ID（避免 Binder 事务过大）
            ImageViewerActivity.start(this, item)
        }
        
        recyclerView.layoutManager = GridLayoutManager(this, 3)
        recyclerView.adapter = mediaAdapter
    }
    
    private fun onSwipeUp() {
        if (allMediaItems.isEmpty()) {
            Toast.makeText(this, "没有可删除的项目", Toast.LENGTH_SHORT).show()
            return
        }
        
        val firstVisiblePosition = (recyclerView.layoutManager as GridLayoutManager)
            .findFirstVisibleItemPosition()
        
        if (firstVisiblePosition == RecyclerView.NO_POSITION || firstVisiblePosition >= allMediaItems.size) {
            return
        }
        
        val itemToDelete = allMediaItems[firstVisiblePosition]
        
        // 上滑删除功能已移除，因为现在使用系统回收站 API（需要用户确认）
        Toast.makeText(this, "请在大图预览模式下上滑删除", Toast.LENGTH_SHORT).show()
    }
    
    private fun setupFabUndo() {
        // 撤销功能已移除，因为现在使用系统回收站
        fabUndo.visibility = View.GONE
    }
    
    private fun checkPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO
            )
        } else {
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        }
        
        val permissionsToRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        
        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                permissionsToRequest.toTypedArray(),
                PERMISSION_REQUEST_CODE
            )
        } else {
            loadMediaItems()
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                loadMediaItems()
            } else {
                Toast.makeText(this, "需要存储权限才能访问照片", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun loadMediaItems() {
        CoroutineScope(Dispatchers.Main).launch {
            val items = withContext(Dispatchers.IO) {
                mediaManager.loadMediaItems(MediaManager.MediaType.ALL)
            }
            
            allMediaItems = items
            mediaAdapter.updateItems(items)
            updateEmptyState()
        }
    }
    
    private fun updateEmptyState() {
        emptyText.visibility = if (allMediaItems.isEmpty()) View.VISIBLE else View.GONE
        recyclerView.visibility = if (allMediaItems.isEmpty()) View.GONE else View.VISIBLE
    }
}