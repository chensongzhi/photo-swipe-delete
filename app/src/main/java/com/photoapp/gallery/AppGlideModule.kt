package com.photoapp.gallery

import android.content.Context
import com.bumptech.glide.Glide
import com.bumptech.glide.Registry
import com.bumptech.glide.annotation.GlideModule
import com.bumptech.glide.module.AppGlideModule

@GlideModule
class AppGlideModule : AppGlideModule() {
    override fun applyOptions(context: Context, builder: com.bumptech.glide.GlideBuilder) {
        // 可选：配置缓存大小等
    }

    override fun registerComponents(context: Context, glide: Glide, registry: Registry) {
        // 可选：注册自定义组件
    }
}
