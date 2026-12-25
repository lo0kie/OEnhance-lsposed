package com.lookie.oenhance.inject

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean

private const val BUBBLE_TEXT_VIEW_CLASS = "com.android.launcher3.BubbleTextView"
private const val OPLUS_BUBBLE_TEXT_VIEW_CLASS = "com.android.launcher3.OplusBubbleTextView"

/**
 * 隐藏桌面文字：在 Launcher 的 BubbleTextView.setTextAlpha 上做拦截。
 * BubbleTextView 同时负责图标和文字，直接改 View 可见性会把图标也藏掉；
 * setTextAlpha(0) 只把文字与阴影透明化，图标和占位高度保持不变。
 */
internal class LauncherHideDesktopTextHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.HIDE_DESKTOP_TEXT)

    @Volatile private var currentSettings = EnhancementSettings()
    @Volatile private var disposed = false
    private val installedLogged = AtomicBoolean(false)
    private val mainHandler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }
    private val originalTextAlpha =
        Collections.synchronizedMap(WeakHashMap<View, Float>())
    private val idNameCache = HashMap<Int, String?>()
    private val attachedLogged = AtomicBoolean(false)
    private val textAlphaLogged = AtomicBoolean(false)
    private var setTextAlphaMethod: Method? = null

    private val bubbleTextViewClass: Class<*>? by lazy(LazyThreadSafetyMode.NONE) {
        runCatching { hostLoader.loadClass(BUBBLE_TEXT_VIEW_CLASS) }.getOrNull()
    }
    private val oplusBubbleTextViewClass: Class<*>? by lazy(LazyThreadSafetyMode.NONE) {
        runCatching { hostLoader.loadClass(OPLUS_BUBBLE_TEXT_VIEW_CLASS) }.getOrNull()
    }

    override fun onHookHost() {
        disposed = false
        currentSettings = session.snapshot()
        val bubbleClass = bubbleTextViewClass
        if (bubbleClass == null) {
            OEnhanceLog.w("未找到 $BUBBLE_TEXT_VIEW_CLASS")
            return
        }
        // 必须 hook 实际的子类 override（OplusBubbleTextView.setTextAlpha），
        // 不能 hook 父类 BubbleTextView.setTextAlpha：callOriginal 的虚派发会再次
        // 走进子类 override → super → 同一 hook，形成无限递归（StackOverflow）。
        val textAlphaClass = oplusBubbleTextViewClass ?: bubbleClass
        val setTextAlpha =
            HostReflection.findMethod(textAlphaClass, "setTextAlpha", parameterCount = 1)
        if (setTextAlpha == null) {
            OEnhanceLog.w("未找到 BubbleTextView#setTextAlpha")
            return
        }
        setTextAlphaMethod = setTextAlpha
        hookMethod(setTextAlpha).intercept { param ->
            val view = param.instanceOrNull<View>()
            if (view == null) return@intercept param.callOriginal()
            val requested = param.args.getOrNull(0) as? Float
            val target = targetOf(view)
            if (textAlphaLogged.compareAndSet(false, true)) {
                OEnhanceLog.i(
                    "桌面文字隐藏 setTextAlpha 命中：class=${view.javaClass.name}, " +
                        "id=${view.id}, target=$target, requested=$requested",
                )
            }
            if (requested != null && target != null && isHidden(target)) {
                if (!originalTextAlpha.containsKey(view)) {
                    originalTextAlpha[view] =
                        if (requested > 0f) requested else readTextAlpha(view) ?: 1f
                }
                param.args[0] = 0f
            }
            param.callOriginal()
        }
        val onAttachedToWindow =
            HostReflection.findMethod(bubbleClass, "onAttachedToWindow", parameterCount = 0)
        if (onAttachedToWindow != null) {
            hookMethod(onAttachedToWindow).intercept { param ->
                val result = param.callOriginal()
                val view = param.instanceOrNull<View>()
                if (view != null) {
                    applyToView(view)
                    if (attachedLogged.compareAndSet(false, true)) {
                        OEnhanceLog.i(
                            "桌面文字隐藏 onAttached：class=${view.javaClass.name}, " +
                                "id=${view.id}, target=${targetOf(view)}",
                        )
                    }
                }
                result
            }
        } else {
            OEnhanceLog.w("未找到 BubbleTextView#onAttachedToWindow")
        }
        mainHandler.post {
            if (!disposed) applyToAllRoots()
        }
        if (installedLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("桌面文字隐藏 Hook 安装完成")
        }
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        currentSettings = current
        OEnhanceLog.i(
            "桌面文字隐藏设置更新：enabled=${current.hideDesktopTextEnabled}, " +
                "app=${current.hideDesktopTextAppEnabled}, " +
                "folder=${current.hideDesktopTextFolderEnabled}, " +
                "folderApp=${current.hideDesktopTextFolderAppEnabled}, " +
                "widget=${current.hideDesktopTextWidgetEnabled}",
        )
        mainHandler.post {
            if (!disposed) applyToAllRoots()
        }
    }

    override fun restoreNativeState() {
        currentSettings = EnhancementSettings()
        mainHandler.post { restoreAllTracked() }
    }

    override fun onDispose() {
        disposed = true
        restoreAllTracked()
    }

    private fun isHidden(target: HideDesktopTextTarget): Boolean =
        currentSettings.hideDesktopTextEnabled &&
            currentSettings.isHideDesktopTextTargetEnabled(target)

    private fun targetOf(view: View): HideDesktopTextTarget? {
        if (bubbleTextViewClass?.isInstance(view) != true) return null
        val idName =
            idNameCache.getOrPut(view.id) {
                runCatching { view.resources.getResourceEntryName(view.id) }.getOrNull()
            }
        return when (idName) {
            "folder_icon_name" -> HideDesktopTextTarget.FOLDER
            "widget_name", "card_name" -> HideDesktopTextTarget.WIDGET
            else ->
                if (isInFolder(view)) {
                    HideDesktopTextTarget.FOLDER_APP
                } else {
                    HideDesktopTextTarget.APP
                }
        }
    }

    private fun isInFolder(view: View): Boolean {
        var parent = view.parent
        while (parent is View) {
            val name = parent.javaClass.name
            if (name.contains(".folder.") || name.contains("OplusFolder")) return true
            parent = parent.parent
        }
        return false
    }

    private fun readTextAlpha(view: View): Float? {
        var type: Class<*>? = view.javaClass
        while (type != null) {
            try {
                val field = type.getDeclaredField("mTextAlpha")
                field.isAccessible = true
                return field.getFloat(view)
            } catch (_: Throwable) {
                type = type.superclass
            }
        }
        return null
    }

    private fun hideView(view: View) {
        if (!originalTextAlpha.containsKey(view)) {
            originalTextAlpha[view] = readTextAlpha(view) ?: 1f
        }
        try {
            setTextAlphaMethod?.invoke(view, 0f)
        } catch (_: Throwable) {
        }
    }

    private fun restoreView(view: View) {
        val alpha = originalTextAlpha.remove(view) ?: return
        try {
            setTextAlphaMethod?.invoke(view, alpha)
        } catch (_: Throwable) {
        }
    }

    private fun restoreAllTracked() {
        val views = originalTextAlpha.keys.toList()
        views.forEach(::restoreView)
    }

    private fun applyToAllRoots() {
        var appCount = 0
        var folderCount = 0
        var folderAppCount = 0
        var widgetCount = 0
        var hiddenCount = 0
        for (root in windowRootViews()) {
            walkViews(root) { view ->
                val target = targetOf(view) ?: return@walkViews
                when (target) {
                    HideDesktopTextTarget.APP -> appCount++
                    HideDesktopTextTarget.FOLDER -> folderCount++
                    HideDesktopTextTarget.FOLDER_APP -> folderAppCount++
                    HideDesktopTextTarget.WIDGET -> widgetCount++
                }
                if (isHidden(target)) {
                    hideView(view)
                    hiddenCount++
                } else if (originalTextAlpha.containsKey(view)) {
                    restoreView(view)
                }
            }
        }
        OEnhanceLog.i(
            "桌面文字隐藏扫描：root=${windowRootViews().size}, app=$appCount, " +
                "folder=$folderCount, folderApp=$folderAppCount, " +
                "widget=$widgetCount, hidden=$hiddenCount",
        )
    }

    private fun applyToView(view: View) {
        val target = targetOf(view) ?: return
        if (isHidden(target)) {
            hideView(view)
        } else if (originalTextAlpha.containsKey(view)) {
            restoreView(view)
        }
    }

    private fun walkViews(view: View, visit: (View) -> Unit) {
        visit(view)
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                walkViews(view.getChildAt(index), visit)
            }
        }
    }

    private fun windowRootViews(): List<View> =
        try {
            val cls = Class.forName("android.view.WindowManagerGlobal")
            val instance = cls.getMethod("getInstance").invoke(null)
            val field = cls.getDeclaredField("mViews").apply { isAccessible = true }
            (field.get(instance) as? Collection<*>)?.filterIsInstance<View>().orEmpty()
        } catch (error: Throwable) {
            OEnhanceLog.w("桌面文字隐藏：读取 WindowManagerGlobal.mViews 失败", error)
            emptyList()
        }
}
