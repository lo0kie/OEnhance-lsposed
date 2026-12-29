package com.lookie.oenhance.inject

import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method

/**
 * 让系统网络共享把已连接的 VPN 选为上游。
 *
 * 该 Hook 常驻 tethering 进程：UpstreamNetworkMonitor 生命周期与进程一致，
 * 而功能开关可在热点开启期间切换，所以需要持续观察 VPN 并在开关变化时
 * 主动触发一次上游重选。观察器不修改系统的 mNetworkMap 或默认网络回调；
 * 功能关闭时所有被 Hook 的入口都原样调用宿主实现。
 */
internal class TetheringVpnUpstreamHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(alwaysActive = true)

    private val feature = EnhancementFeature.VPN_TETHERING
    private val observerLock = Any()

    @Volatile private var observer: VpnObserver? = null

    private var upstreamStateCtor: Constructor<*>? = null
    private var capabilitiesField: Field? = null
    private var linkPropertiesField: Field? = null
    private var eventListenerField: Field? = null
    private var eventListenerMethod: Method? = null
    private var interfaceSetFromArray: Constructor<*>? = null
    private var interfaceSetFromString: Constructor<*>? = null

    override fun onHookHost() {
        val loader = hostLoader
        val monitorClass = loadHostClass(loader, MONITOR_CLASS) ?: return
        val stateClass = loadHostClass(loader, STATE_CLASS) ?: return
        val entitlementClass = loadHostClass(loader, ENTITLEMENT_CLASS) ?: return
        val interfaceUtilsClass = loadHostClass(loader, INTERFACE_UTILS_CLASS) ?: return
        val interfaceSetClass = loadHostClass(loader, INTERFACE_SET_CLASS) ?: return

        val startTrack =
            HostReflection.findMethod(
                monitorClass,
                "startTrackDefaultNetwork",
                parameterCount = 1,
            ) { method -> method.parameterTypes[0] == entitlementClass }
        val preferredUpstream =
            HostReflection.findMethod(
                monitorClass,
                "getCurrentPreferredUpstream",
                parameterCount = 0,
            )
        val selectUpstream =
            HostReflection.findMethod(
                monitorClass,
                "selectPreferredUpstreamType",
                parameterCount = 1,
            )
        val tetheringInterfaces =
            HostReflection.findMethod(
                interfaceUtilsClass,
                "getTetheringInterfaces",
                parameterCount = 1,
            ) { method -> method.parameterTypes[0] == stateClass }
        val stateCapabilities =
            HostReflection.findField(stateClass, "networkCapabilities")
        val stateLinkProperties =
            HostReflection.findField(stateClass, "linkProperties")
        val listenerField =
            HostReflection.findField(monitorClass, "mEventListener")
        val listenerMethod =
            listenerField?.let { field ->
                HostReflection.findMethod(field.type, "onUpstreamEvent", parameterCount = 2)
            }
        val stateCtor =
            runCatching {
                    stateClass
                        .getDeclaredConstructor(
                            LinkProperties::class.java,
                            NetworkCapabilities::class.java,
                            Network::class.java,
                        )
                        .apply { isAccessible = true }
                }
                .getOrNull()

        if (
            startTrack == null ||
                preferredUpstream == null ||
                selectUpstream == null ||
                tetheringInterfaces == null ||
                stateCapabilities == null ||
                stateLinkProperties == null ||
                listenerField == null ||
                listenerMethod == null ||
                stateCtor == null
        ) {
            OEnhanceLog.w("网络共享宿主签名不匹配，VPN 上游 Hook 未安装")
            return
        }

        val namesCtor =
            runCatching {
                    interfaceSetClass
                        .getDeclaredConstructor(Array<String>::class.java)
                        .apply { isAccessible = true }
                }
                .getOrNull()
        val singleCtor =
            if (namesCtor == null) {
                runCatching {
                        interfaceSetClass
                            .getDeclaredConstructor(String::class.java)
                            .apply { isAccessible = true }
                    }
                    .getOrNull()
            } else {
                null
            }
        if (namesCtor == null && singleCtor == null) {
            OEnhanceLog.w("网络共享 InterfaceSet 构造器不匹配，VPN 上游 Hook 未安装")
            return
        }

        upstreamStateCtor = stateCtor
        capabilitiesField = stateCapabilities
        linkPropertiesField = stateLinkProperties
        eventListenerField = listenerField
        eventListenerMethod = listenerMethod
        interfaceSetFromArray = namesCtor
        interfaceSetFromString = singleCtor

        hookMethod(startTrack).intercept { param ->
            val original = param.callOriginal()
            param.instanceOrNull<Any>()?.let(::attachObserver)
            original
        }
        hookMethod(preferredUpstream).intercept { param ->
            if (session.isEffective(feature)) {
                observer?.currentState()?.let { vpnState -> return@intercept vpnState }
            }
            param.callOriginal()
        }
        hookMethod(selectUpstream).intercept { param ->
            if (session.isEffective(feature)) {
                observer?.currentState()?.let { vpnState -> return@intercept vpnState }
            }
            param.callOriginal()
        }
        hookMethod(tetheringInterfaces).intercept { param ->
            val original = param.callOriginal()
            if (original != null || !session.isEffective(feature)) {
                return@intercept original
            }
            val vpnInterface = vpnInterfaceName(param.args.getOrNull(0)) ?: return@intercept original
            createInterfaceSet(vpnInterface) ?: original
        }
        OEnhanceLog.i("网络共享 VPN 上游 Hook 已安装")
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        val wasEnabled = previous?.isFeatureEnabled(feature) ?: false
        if (wasEnabled == current.isFeatureEnabled(feature)) return
        observer?.requestReevaluate()
    }

    override fun restoreNativeState() {
        observer?.requestReevaluate()
    }

    private fun attachObserver(monitor: Any) {
        if (observer != null) return
        synchronized(observerLock) {
            if (observer != null) return
            val connectivity =
                HostReflection.readField(monitor, "mCM") as? ConnectivityManager
            val handler = HostReflection.readField(monitor, "mHandler") as? Handler
            if (connectivity == null || handler == null) {
                OEnhanceLog.w("网络共享上游监控器缺少 ConnectivityManager 或 Handler")
                return
            }
            val candidate = VpnObserver(monitor, connectivity, handler)
            runCatching { candidate.register() }
                .onSuccess {
                    observer = candidate
                    addCleanup {
                        candidate.unregister()
                        if (observer === candidate) observer = null
                    }
                    OEnhanceLog.i("网络共享 VPN 网络观察器已注册")
                }
                .onFailure { error ->
                    OEnhanceLog.w("注册网络共享 VPN 网络观察器失败，保持系统原生上游选择", error)
                }
        }
    }

    private fun vpnInterfaceName(state: Any?): String? {
        if (state == null) return null
        val capabilities =
            runCatching { capabilitiesField?.get(state) as? NetworkCapabilities }.getOrNull()
                ?: return null
        if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return null
        val linkProperties =
            runCatching { linkPropertiesField?.get(state) as? LinkProperties }.getOrNull()
                ?: return null
        return linkProperties.interfaceName?.takeIf(String::isNotBlank)
    }

    private fun createInterfaceSet(interfaceName: String): Any? {
        interfaceSetFromArray?.let { ctor ->
            runCatching { ctor.newInstance(*arrayOf<Any?>(arrayOf(interfaceName))) }
                .onSuccess { return it }
                .onFailure { error ->
                    OEnhanceLog.w("构造网络共享上游 InterfaceSet 失败", error)
                }
        }
        interfaceSetFromString?.let { ctor ->
            runCatching { ctor.newInstance(interfaceName) }
                .onSuccess { return it }
                .onFailure { error ->
                    OEnhanceLog.w("构造网络共享上游 InterfaceSet 失败", error)
                }
        }
        return null
    }

    private fun loadHostClass(loader: ClassLoader, name: String): Class<*>? =
        runCatching { loader.loadClass(name) }
            .onFailure { error -> OEnhanceLog.e("未找到网络共享宿主类：$name", error) }
            .getOrNull()

    private class NetworkEntry {
        var capabilities: NetworkCapabilities? = null
        var linkProperties: LinkProperties? = null
        var state: Any? = null
    }

    private inner class VpnObserver(
        private val monitor: Any,
        private val connectivity: ConnectivityManager,
        private val handler: Handler,
    ) {
        private val lock = Any()
        private val entries = HashMap<Network, NetworkEntry>()

        @Volatile private var activeState: Any? = null
        @Volatile private var registered = false

        private val callback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    synchronized(lock) {
                        if (network !in entries) entries[network] = NetworkEntry()
                    }
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    synchronized(lock) {
                        val entry = entries.getOrPut(network) { NetworkEntry() }
                        entry.capabilities = networkCapabilities
                        entry.state = buildState(network, entry)
                    }
                    publishIfChanged()
                }

                override fun onLinkPropertiesChanged(
                    network: Network,
                    linkProperties: LinkProperties,
                ) {
                    synchronized(lock) {
                        val entry = entries.getOrPut(network) { NetworkEntry() }
                        entry.linkProperties = linkProperties
                        entry.state = buildState(network, entry)
                    }
                    publishIfChanged()
                }

                override fun onLost(network: Network) {
                    synchronized(lock) { entries.remove(network) }
                    publishIfChanged()
                }
            }

        fun register() {
            val request =
                NetworkRequest.Builder()
                    .clearCapabilities()
                    .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                    .build()
            connectivity.registerNetworkCallback(request, callback, handler)
            registered = true
        }

        fun unregister() {
            if (!registered) return
            registered = false
            runCatching { connectivity.unregisterNetworkCallback(callback) }
                .onFailure { error ->
                    OEnhanceLog.w("注销网络共享 VPN 网络观察器失败", error)
                }
        }

        fun currentState(): Any? = activeState

        fun requestReevaluate() {
            if (!registered) return
            handler.post {
                if (registered) notifyTethering()
            }
        }

        private fun buildState(network: Network, entry: NetworkEntry): Any? {
            val capabilities = entry.capabilities ?: return null
            val linkProperties = entry.linkProperties ?: return null
            if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return null
            if (linkProperties.interfaceName.isNullOrBlank()) return null
            return runCatching {
                    upstreamStateCtor?.newInstance(linkProperties, capabilities, network)
                }
                .getOrNull()
        }

        private fun publishIfChanged() {
            val next = synchronized(lock) {
                entries.values.firstNotNullOfOrNull { entry -> entry.state }
            }
            if (next === activeState) return
            activeState = next
            if (session.isEffective(feature)) notifyTethering()
        }

        private fun notifyTethering() {
            val field = eventListenerField ?: return
            val method = eventListenerMethod ?: return
            val listener = runCatching { field.get(monitor) }.getOrNull() ?: return
            runCatching { method.invoke(listener, EVENT_UPSTREAM_RECHECK, null) }
                .onFailure { error ->
                    OEnhanceLog.w("通知网络共享重新选择上游失败", error)
                }
        }
    }

    private companion object {
        const val MONITOR_CLASS =
            "com.android.networkstack.tethering.UpstreamNetworkMonitor"
        const val STATE_CLASS =
            "com.android.networkstack.tethering.UpstreamNetworkState"
        const val ENTITLEMENT_CLASS =
            "com.android.networkstack.tethering.EntitlementManager"
        const val INTERFACE_UTILS_CLASS =
            "com.android.networkstack.tethering.TetheringInterfaceUtils"
        const val INTERFACE_SET_CLASS =
            "com.android.networkstack.tethering.util.InterfaceSet"

        // UpstreamNetworkMonitor.EVENT_DEFAULT_SWITCHED：让 Tethering 重新选择上游。
        const val EVENT_UPSTREAM_RECHECK = 4
    }
}
