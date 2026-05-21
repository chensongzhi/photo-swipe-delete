package com.photoapp.gallery.adapter

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.photoapp.gallery.R
import com.photoapp.gallery.model.MediaItem

class ImagePagerAdapter(
    private var items: List<MediaItem>,
    private val currentPosition: Int,
    private val onPositionChanged: (Int) -> Unit,
    private val onRequestDelete: () -> Unit
) : RecyclerView.Adapter<ImagePagerAdapter.ImageViewHolder>() {

    class ImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.imageViewFull)
        val gestureOverlay: View = itemView.findViewById(R.id.gestureOverlay)
        val deleteOverlay: FrameLayout = itemView.findViewById(R.id.deleteOverlay)
        val deleteHintText: TextView = itemView.findViewById(R.id.deleteHintText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_image_full, parent, false)
        return ImageViewHolder(view)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        val item = items[position]

        // 重置视图状态，防止回收后残留动画状态
        resetViewState(holder)

        Glide.with(holder.itemView.context)
            .load(item.path)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(R.color.placeholder_color)
            .error(R.color.error_color)
            .into(holder.imageView)

        setupSwipeGesture(holder)
    }

    override fun getItemCount() = items.size

    fun updateItems(newItems: List<MediaItem>, newPosition: Int) {
        items = newItems
        notifyDataSetChanged()
        onPositionChanged(newPosition)
    }

    fun getItem(position: Int): MediaItem? {
        return if (position >= 0 && position < items.size) items[position] else null
    }

    private fun setupSwipeGesture(holder: ImageViewHolder) {
        val context = holder.itemView.context
        val displayMetrics = context.resources.displayMetrics
        val swipeThreshold = displayMetrics.heightPixels * 0.15f
        val maxTranslation = displayMetrics.heightPixels * 0.4f

        var startY = 0f
        var startX = 0f
        var isTracking = false
        var hasTriggeredHaptic = false

        holder.gestureOverlay.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startY = event.y
                    startX = event.x
                    isTracking = true
                    hasTriggeredHaptic = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!isTracking) return@setOnTouchListener false

                    val diffY = event.y - startY
                    val diffX = event.x - startX
                    val absDiffY = kotlin.math.abs(diffY)
                    val absDiffX = kotlin.math.abs(diffX)

                    // 微小移动，继续等待判断方向
                    if (absDiffY < 8 && absDiffX < 8) {
                        return@setOnTouchListener true
                    }

                    // 向下或水平滑动，放弃跟踪
                    if (diffY >= 0 || absDiffX > absDiffY) {
                        isTracking = false
                        return@setOnTouchListener false
                    }

                    // 确认是垂直向上滑动，拦截事件
                    holder.itemView.parent?.requestDisallowInterceptTouchEvent(true)

                    val clampedTranslation = kotlin.math.min(absDiffY, maxTranslation)
                    val progress = kotlin.math.min(absDiffY / swipeThreshold, 1.5f)

                    // 实时视觉反馈：图片跟随手指、透明度降低、轻微缩小
                    holder.imageView.translationY = -clampedTranslation
                    holder.imageView.alpha = 1f - progress * 0.35f
                    val scale = 1f - progress * 0.06f
                    holder.imageView.scaleX = scale
                    holder.imageView.scaleY = scale

                    // 超过阈值显示删除提示
                    if (absDiffY >= swipeThreshold) {
                        if (holder.deleteOverlay.visibility != View.VISIBLE) {
                            holder.deleteOverlay.visibility = View.VISIBLE
                        }
                        val overlayAlpha = kotlin.math.min((absDiffY - swipeThreshold) / 120f, 0.85f)
                        holder.deleteOverlay.alpha = overlayAlpha
                        holder.deleteHintText.alpha = kotlin.math.min((absDiffY - swipeThreshold) / 80f, 1f)

                        // 触觉反馈（仅触发一次）
                        if (!hasTriggeredHaptic) {
                            hasTriggeredHaptic = true
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                                holder.deleteHintText.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            } else {
                                holder.deleteHintText.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            }
                        }
                    } else {
                        if (holder.deleteOverlay.visibility == View.VISIBLE) {
                            holder.deleteOverlay.visibility = View.GONE
                        }
                        hasTriggeredHaptic = false
                    }

                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isTracking) return@setOnTouchListener false

                    isTracking = false
                    val diffY = event.y - startY
                    holder.itemView.parent?.requestDisallowInterceptTouchEvent(false)

                    if (diffY < -swipeThreshold) {
                        animateDelete(holder) {
                            onRequestDelete()
                        }
                    } else {
                        animateReset(holder)
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    if (!isTracking) return@setOnTouchListener false
                    isTracking = false
                    holder.itemView.parent?.requestDisallowInterceptTouchEvent(false)
                    animateReset(holder)
                    true
                }
                else -> false
            }
        }
    }

    private fun animateDelete(holder: ImageViewHolder, onComplete: () -> Unit) {
        val targetY = -holder.itemView.height.toFloat() * 1.2f

        holder.imageView.animate()
            .translationY(targetY)
            .alpha(0f)
            .scaleX(0.8f)
            .scaleY(0.8f)
            .setDuration(180)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction { onComplete() }
            .start()

        holder.deleteOverlay.animate()
            .alpha(0f)
            .setDuration(120)
            .start()
    }

    private fun animateReset(holder: ImageViewHolder) {
        holder.imageView.animate()
            .translationY(0f)
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(250)
            .setInterpolator(OvershootInterpolator(1.2f))
            .start()

        if (holder.deleteOverlay.visibility == View.VISIBLE) {
            holder.deleteOverlay.animate()
                .alpha(0f)
                .setDuration(150)
                .withEndAction { holder.deleteOverlay.visibility = View.GONE }
                .start()
        }
    }

    private fun resetViewState(holder: ImageViewHolder) {
        holder.imageView.animate().cancel()
        holder.imageView.translationY = 0f
        holder.imageView.alpha = 1f
        holder.imageView.scaleX = 1f
        holder.imageView.scaleY = 1f

        holder.deleteOverlay.animate().cancel()
        holder.deleteOverlay.visibility = View.GONE
        holder.deleteOverlay.alpha = 0f
    }
}
