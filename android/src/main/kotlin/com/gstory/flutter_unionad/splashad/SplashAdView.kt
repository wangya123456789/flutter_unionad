package com.gstory.flutter_unionad.splashad

import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.bytedance.sdk.openadsdk.AdSlot
import com.bytedance.sdk.openadsdk.CSJAdError
import com.bytedance.sdk.openadsdk.CSJSplashAd
import com.bytedance.sdk.openadsdk.TTAdNative
import com.bytedance.sdk.openadsdk.TTAdSdk
import com.bytedance.sdk.openadsdk.mediation.MediationConstant
import com.bytedance.sdk.openadsdk.mediation.ad.MediationAdSlot
import com.bytedance.sdk.openadsdk.mediation.ad.MediationSplashRequestInfo
import com.gstory.flutter_unionad.EcpmUtil
import com.gstory.flutter_unionad.FlutterunionadViewConfig
import com.gstory.flutter_unionad.UIUtils
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.platform.PlatformView


/**
 * @Description: 开屏广告
 * @Author: gstory0404@gmail
 * @CreateDate: 2020/8/19 10:34
 */
internal class SplashAdView(
    var context: Context,
    var activity: Activity,
    private var messenger: BinaryMessenger,
    id: Int,
    params: Map<String?, Any?>
) : PlatformView {
    private val TAG = "SplashAdView"
    private var mContainer: FrameLayout? = null
    private var mSplashAd: CSJSplashAd? = null

    //广告所需参数
    private val mCodeId: String?
    private var supportDeepLink: Boolean? = true
    private var isShake: Boolean? = true
    private var viewWidth: Float
    private var viewHeight: Float
    private var timeout: Int = 3500

    private var channel: MethodChannel?
    // 标记 PlatformView 是否已销毁，拦截异步广告回调误操作视图或通道
    private var isDisposed = false

    init {
        mCodeId = params["androidCodeId"] as String?
        supportDeepLink = params["supportDeepLink"] as Boolean?
        isShake = params["isShake"] as Boolean?
        var width = params["width"] as Double
        var height = params["height"] as Double
        timeout = params["timeout"] as Int
        if (width == 0.0) {
            viewWidth = UIUtils.getScreenWidthDp(context)
        } else {
            viewWidth = width.toFloat()
        }
        if (height == 0.0) {
            viewHeight = UIUtils.px2dip(context, UIUtils.getRealHeight(context).toFloat())
        } else {
            viewHeight = height.toFloat()
        }
        mContainer = FrameLayout(activity)
        channel = MethodChannel(messenger, FlutterunionadViewConfig.splashAdView + "_" + id)
        loadSplashAd()
    }

    override fun getView(): View {
        return mContainer!!
    }

    /**
     * 加载开屏广告
     */
    private fun loadSplashAd() {

        val mTTAdNative = TTAdSdk.getAdManager().createAdNative(activity)
        var adSlot = AdSlot.Builder()
            .setCodeId(mCodeId)
            .setSupportDeepLink(supportDeepLink!!)
            //不区分渲染方式，要求开发者同时设置setImageAcceptedSize（单位：px）和setExpressViewAcceptedSize（单位：dp ）接口，不同时设置可能会导致展示异常。
            .setImageAcceptedSize(
                UIUtils.dip2px(context, viewWidth).toInt(),
                UIUtils.dip2px(context, viewHeight).toInt(),
            )
            .setExpressViewAcceptedSize(
                viewWidth,
                viewHeight
            )
            .setMediationAdSlot(
                MediationAdSlot.Builder()
                    .setMediationSplashRequestInfo(AdsConfig.getSplashConfig(context))
                    .setSplashShakeButton(true) //开屏摇一摇开关
                    .setSplashPreLoad(true) //开屏摇一摇开关
                    .build()
            )
            .build()
        //step4:请求广告，调用开屏广告异步请求接口，对请求回调的广告作渲染处理
        mTTAdNative.loadSplashAd(adSlot, object : TTAdNative.CSJSplashAdListener {

            override fun onSplashLoadSuccess(p0: CSJSplashAd?) {
                if (isDisposed) return
                Log.e(TAG, "开屏广告加载成功")
            }

            override fun onSplashLoadFail(p0: CSJAdError?) {
                if (isDisposed) return
                Log.e(TAG, p0?.msg.toString())
                channel?.invokeMethod("onFail", p0?.msg.toString())
            }

            override fun onSplashRenderSuccess(ad: CSJSplashAd?) {
                if (isDisposed) {
                    ad?.mediationManager?.destroy()
                    return
                }
                Log.e(TAG, "开屏广告渲染成功")
                if (ad == null) {
                    channel?.invokeMethod("onFail", "拉去广告失败")
                    return
                }
                mSplashAd = ad
                showSplashAd()
            }

            override fun onSplashRenderFail(p0: CSJSplashAd?, p1: CSJAdError?) {
                if (isDisposed) return
                Log.e(TAG, p1?.msg.toString())
                channel?.invokeMethod("onFail", p1?.msg.toString())
            }

        }, timeout)
    }

    private fun showSplashAd() {
        mSplashAd?.setSplashAdListener(object : CSJSplashAd.SplashAdListener {
            override fun onSplashAdShow(p0: CSJSplashAd?) {
                if (isDisposed) return
                Log.e(TAG, "开屏广告展示")
                channel?.invokeMethod("onShow", "开屏广告展示")
                //获取ecpm
                var ecpmMap = EcpmUtil.toMap(mSplashAd?.mediationManager?.showEcpm)
                Log.d(TAG, "开屏广告ecpm: $ecpmMap")
                channel?.invokeMethod("onEcpm", ecpmMap)
            }

            override fun onSplashAdClick(p0: CSJSplashAd?) {
                if (isDisposed) return
                Log.e(TAG, "开屏广告点击")
                channel?.invokeMethod("onClick", "开屏广告点击")
            }

            override fun onSplashAdClose(p0: CSJSplashAd?, closeType: Int) {
                if (isDisposed) return
                Log.e(TAG, "开屏广告结束$closeType")
                //closeType 1跳过 2倒计时结束
                if (closeType == 1) {
                    channel?.invokeMethod("onSkip", "开屏广告跳过")
                } else {
                    channel?.invokeMethod("onFinish", "开屏广告倒计时结束")
                }
            }
        })
        mContainer?.removeAllViews()
        val splashView = mSplashAd?.splashView
        if (splashView != null) {
            (splashView.parent as? ViewGroup)?.removeView(splashView)
            // 显式指定 MATCH_PARENT，确保 HCPP 下开屏视图填满宿主容器
            val layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
            mContainer?.addView(splashView, layoutParams)
        }
    }

    override fun dispose() {
        isDisposed = true
        channel = null
        mContainer?.removeAllViews()
        mSplashAd?.mediationManager?.destroy()
        mSplashAd = null
    }
}