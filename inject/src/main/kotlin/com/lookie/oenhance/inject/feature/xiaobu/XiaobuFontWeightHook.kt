package com.lookie.oenhance.inject.feature.xiaobu

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.XiaobuFontWeightMode
import com.lookie.oenhance.contract.normalizeXiaobuFontWeight
import com.lookie.oenhance.inject.HostReflection
import com.lookie.oenhance.inject.OEnhanceHooker
import com.lookie.oenhance.inject.XiaobuMaterialSnapshot
import java.lang.reflect.Field
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import com.lookie.oenhance.inject.FeatureSpec

internal class XiaobuFontWeightHook(
    private val targets: XiaobuHostProfile = XiaobuHostProfiles.current,
) : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.XIAOBU_FONT_WEIGHT)
    private val config = CachedXiaobuFontConfig { session.xiaobuMaterialSnapshot() }
    private var settings = XiaobuMaterialSnapshot()
    private val drawCache = ConcurrentHashMap<DrawTypefaceKey, Typeface>()
    private val weightedToBase = ConcurrentHashMap<Typeface, Typeface>()
    private val candidateViews =
        Collections.synchronizedMap(WeakHashMap<View, List<Paint>>())
    private val candidateBaseTypefaces = ConcurrentHashMap<Paint, Typeface>()
    private val candidateApplied = AtomicBoolean(false)
    private val bypassPaintHook = ThreadLocal<Boolean>()
    private val inTrackedTextDraw = ThreadLocal<Boolean>()

    override fun onHookHost() {
        settings = config.value()
        installCandidateTextHooks()
        installCanvasTextHooks()
    }

    override fun restoreNativeState() {
        settings = XiaobuMaterialSnapshot()
        drawCache.clear()
        restoreCandidateTypefaces()
        candidateApplied.set(false)
        invalidateCandidateViews()
    }

    override fun onDispose() {
        restoreNativeState()
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        if (previous == null) return
        if (
            previous.xiaobuFontWeightMode != current.xiaobuFontWeightMode ||
                previous.xiaobuFontWeight != current.xiaobuFontWeight
        ) {
            config.invalidate()
            settings = config.value()
            drawCache.clear()
            if (settings.fontWeightMode != XiaobuFontWeightMode.KEYBOARD_AND_CANDIDATES) {
                val restored = restoreCandidateTypefaces()
                OEnhanceLog.i(
                    "小布输入法候选字重已恢复原生：mode=${settings.fontWeightMode} restored=$restored",
                )
            }
            invalidateCandidateViews()
            OEnhanceLog.i(
                "小布输入法字重配置已更新：mode=${settings.fontWeightMode}, " +
                    "weight=${settings.fontWeight}",
            )
        }
    }

    private fun installCandidateTextHooks() {
        installTextWeightHooks(
            targets.candidateViewClass,
            targets.candidateTextPaintFields,
            "候选视图",
        )
        installTextWeightHooks(
            targets.composingViewClass,
            targets.composingTextPaintFields,
            "原始输入视图",
        )
    }

    private fun installTextWeightHooks(
        className: String,
        paintFieldNames: List<String>,
        label: String,
    ) {
        val type =
            runCatching { hostLoader.loadClass(className) }
                .onFailure { error ->
                    OEnhanceLog.w(
                        "加载小布输入法${label}失败：$className",
                        error,
                    )
                }
                .getOrNull()
                ?: return
        val method =
            HostReflection.findMethod(
                type,
                "onDraw",
                parameterCount = 1,
            ) { candidate ->
                candidate.parameterTypes[0] == Canvas::class.java &&
                    candidate.returnType == Void.TYPE
            }
        if (method == null) {
            OEnhanceLog.w(
                "未找到小布输入法${label}绘制方法：$className#onDraw",
            )
            return
        }
        val paintFields =
            paintFieldNames.mapNotNull { name ->
                HostReflection.findField(type, name)?.takeIf { field ->
                    field.type == Paint::class.java
                }
            }
        if (paintFields.size != paintFieldNames.size) {
            OEnhanceLog.w(
                "小布输入法${label}字体字段不完整：期望 " +
                    "${paintFieldNames.size}，实际 ${paintFields.size}",
            )
        }
        if (paintFields.isEmpty()) return
        runCatching {
                hookMethod(method).intercept { param ->
                    val view = param.instanceOrNull<View>()
                    if (view != null) {
                        val paints =
                            candidateViews[view]
                                ?: resolveCandidatePaints(view, paintFields)?.also { resolved ->
                                    candidateViews[view] = resolved
                                }
                        if (paints != null) {
                            applyCandidateTypefaces(paints)
                        }
                    }
                    inTrackedTextDraw.set(java.lang.Boolean.TRUE)
                    try {
                        param.callOriginal()
                    } finally {
                        inTrackedTextDraw.remove()
                    }
                }
                OEnhanceLog.i(
                    "小布输入法${label}字重 Hook 已安装：$className#onDraw",
                )
            }
            .onFailure { error ->
                OEnhanceLog.w(
                    "安装小布输入法${label}字重 Hook 失败：$className#onDraw",
                    error,
                )
            }
    }

    private fun resolveCandidatePaints(
        view: View,
        paintFields: List<Field>,
    ): List<Paint>? =
        paintFields
            .mapNotNull { field ->
                runCatching { field.get(view) as? Paint }.getOrNull()
            }
            .takeIf { paints -> paints.isNotEmpty() }

    private fun applyCandidateTypefaces(
        paints: List<Paint>,
    ) {
        val snapshot = settings
        val applyWeight =
            snapshot.fontWeightMode == XiaobuFontWeightMode.KEYBOARD_AND_CANDIDATES
        var changed = 0
        paints.forEach { paint ->
            val current = paint.typeface
            val base =
                candidateBaseTypefaces[paint]
                    ?: current?.let { weightedToBase[it] ?: it }
                    ?: Typeface.DEFAULT
            if (applyWeight) {
                candidateBaseTypefaces.putIfAbsent(paint, base)
            }
            val target =
                if (applyWeight) {
                    drawTypeface(base, snapshot.fontWeight)
                } else {
                    base
                }
            if (target !== current) {
                paint.typeface = target
                changed++
            }
        }
        if (
            applyWeight &&
                changed > 0 &&
                candidateApplied.compareAndSet(false, true)
        ) {
            OEnhanceLog.i(
                "小布输入法候选字重已生效：weight=${snapshot.fontWeight}, paints=$changed",
            )
        }
    }

    private fun invalidateCandidateViews() {
        val views =
            synchronized(candidateViews) {
                candidateViews.keys.toList()
            }
        views.forEach { view ->
            try {
                view.postInvalidate()
            } catch (_: Throwable) {
            }
        }
    }

    private fun restoreCandidateTypefaces(): Int {
        var restored = 0
        var seen = 0
        var missingBase = 0
        val cachedPaints =
            synchronized(candidateViews) {
                candidateViews.values.toList()
            }
        cachedPaints.forEach { paints ->
            paints.forEach paintLoop@{ paint ->
                seen++
                val current = paint.typeface ?: return@paintLoop
                val base =
                    candidateBaseTypefaces[paint]
                        ?: weightedToBase[current]
                        ?: run {
                            missingBase++
                            return@paintLoop
                        }
                if (current === base) return@paintLoop
                paint.typeface = base
                restored++
            }
        }
        OEnhanceLog.i(
            "restoreCandidateTypefaces: views=${cachedPaints.size} paints=$seen " +
                "missingBase=$missingBase restored=$restored",
        )
        return restored
    }

    private fun installCanvasTextHooks() {
        val methods =
            listOf(
                "drawText",
                "drawTextRun",
                "drawTextOnPath",
            ).flatMap { name ->
                Canvas::class.java.declaredMethods.filter { method ->
                    method.name == name &&
                        method.returnType == Void.TYPE &&
                        method.parameterTypes.lastOrNull() == Paint::class.java
                }
            }
        if (methods.isEmpty()) {
            OEnhanceLog.w("未找到小布输入法 Canvas.drawText 重载")
            return
        }
        methods.forEach { method ->
            runCatching {
                    hookMethod(method).intercept { param ->
                        val paint = param.args.lastOrNull() as? Paint
                        val swap = paint?.let(::adjustPaintTypeface)
                        try {
                            param.callOriginal()
                        } finally {
                            if (paint != null && swap != null) {
                                bypassPaintHook.set(java.lang.Boolean.TRUE)
                                try {
                                    paint.typeface = swap.original
                                } finally {
                                    bypassPaintHook.remove()
                                }
                            }
                        }
                    }
                    OEnhanceLog.i(
                        "小布输入法字重绘制 Hook 已安装：" +
                            method.parameterTypes.joinToString { it.simpleName },
                    )
                }
                .onFailure { error ->
                    OEnhanceLog.w("安装小布输入法字重绘制 Hook 失败：${method.name}", error)
                }
        }
    }

    private fun adjustPaintTypeface(paint: Paint): PaintSwap? {
        if (bypassPaintHook.get() == java.lang.Boolean.TRUE) return null
        val snapshot = settings
        if (snapshot.fontWeightMode == XiaobuFontWeightMode.OFF) {
            return null
        }
        if (
            snapshot.fontWeightMode == XiaobuFontWeightMode.KEYBOARD_ONLY &&
                isCandidateDraw()
        ) {
            return null
        }
        val current = paint.typeface
        val base =
            current?.let { typeface ->
                weightedToBase[typeface] ?: typeface
            } ?: Typeface.DEFAULT
        val target = drawTypeface(base, snapshot.fontWeight)
        if (target === current) return null
        bypassPaintHook.set(java.lang.Boolean.TRUE)
        try {
            paint.typeface = target
        } finally {
            bypassPaintHook.remove()
        }
        return PaintSwap(current)
    }

    private fun isCandidateDraw(): Boolean {
        if (inTrackedTextDraw.get() == java.lang.Boolean.TRUE) return true
        val stack = Thread.currentThread().stackTrace
        for (element in stack) {
            val name = element.className
            if (
                name.startsWith("com.oplus.keyboard.input.view.head.") ||
                    name.contains("Candidate") ||
                    name.contains("CandView")
            ) {
                return true
            }
        }
        return false
    }

    private fun drawTypeface(
        base: Typeface,
        weight: Int,
    ): Typeface {
        val normalized = normalizeXiaobuFontWeight(weight)
        val italic = base.style and Typeface.ITALIC != 0
        val key = DrawTypefaceKey(base, normalized, italic)
        return drawCache.getOrPut(key) {
            val weighted = createWeightedTypeface(base, normalized, italic)
            if (weighted !== base) {
                weightedToBase[weighted] = base
            }
            weighted
        }
    }

    private fun createWeightedTypeface(
        base: Typeface,
        weight: Int,
        italic: Boolean,
    ): Typeface =
        runCatching {
                val weightApi =
                    Typeface::class.java.getDeclaredMethod(
                        "create",
                        Typeface::class.java,
                        Int::class.javaPrimitiveType,
                        Boolean::class.javaPrimitiveType,
                    )
                weightApi.invoke(null, base, weight, italic) as Typeface
            }
            .getOrElse { error ->
                OEnhanceLog.w("调整小布输入法字重失败：$weight", error)
                base
            }

    private data class DrawTypefaceKey(
        val base: Typeface,
        val weight: Int,
        val italic: Boolean,
    )

    private data class PaintSwap(
        val original: Typeface?,
    )
}

private class CachedXiaobuFontConfig(
    private val ttlMillis: Long = 250L,
    private val load: () -> XiaobuMaterialSnapshot,
) {
    @Volatile private var checkedAt = 0L
    @Volatile private var cached = XiaobuMaterialSnapshot()

    fun value(): XiaobuMaterialSnapshot {
        val now = android.os.SystemClock.elapsedRealtime()
        if (checkedAt != 0L && now - checkedAt < ttlMillis) return cached
        synchronized(this) {
            val current = android.os.SystemClock.elapsedRealtime()
            if (checkedAt != 0L && current - checkedAt < ttlMillis) return cached
            cached = runCatching(load).getOrDefault(XiaobuMaterialSnapshot())
            checkedAt = current
            return cached
        }
    }

    fun invalidate() {
        synchronized(this) {
            checkedAt = 0L
        }
    }
}
