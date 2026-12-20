package com.gstory.flutter_unionad.splashad

import android.content.Context
import android.util.Log
import com.bytedance.sdk.openadsdk.mediation.MediationConstant
import com.bytedance.sdk.openadsdk.mediation.ad.MediationSplashRequestInfo
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

class AdsConfig {

    companion object {
        private const val CONFIG_DIR = "ads_config"

        private val configFileMap = mapOf(
            "com.yyybabc" to "yinbiao",
            "com.yuyao.gaokao" to "gaokao",
            "com.yuyao.xingainianyingyu" to "xingainianyingyu",
            "com.yuyao.tangshi" to "tangshi"
        )

        fun getAdsConfig(context: Context): JSONObject {
            val packageName = context.packageName
            val fileName = configFileMap[packageName]
            if (fileName == null) {
                Log.w("TAG", "未找到包名对应的广告配置文件: $packageName")
                return JSONObject()
            }

            var rawConfig = ""
            val configJsonObj = try {
                rawConfig = context.assets.open("$CONFIG_DIR/$fileName")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                JSONObject(rawConfig)
            } catch (e: IOException) {
                Log.e("TAG", "读取广告配置文件失败: $CONFIG_DIR/$fileName", e)
                JSONObject()
            } catch (e: JSONException) {
                Log.e("TAG", "解析广告配置文件失败: $CONFIG_DIR/$fileName", e)
                JSONObject()
            }

            Log.i("TAG", "广告配置信息: packageName=$packageName, file=$fileName, length=${rawConfig.length}")
            return configJsonObj
        }

        fun getSplashConfig(context: Context): MediationSplashRequestInfo {
            val packageName = context.packageName
            val csjSplashRequestInfo: MediationSplashRequestInfo

            if (packageName == "com.yyybabc") {
                csjSplashRequestInfo = object : MediationSplashRequestInfo(
                    MediationConstant.ADN_PANGLE,  // 穿山甲
                    "861569839",  // adn开屏广告代码位Id，注意不是聚合广告位Id
                    "5411278",  // adn应用id，注意要跟初始化传入的保持一致
                    "" // adn没有appKey时，传入空即可
                ) {}
            } else {
                csjSplashRequestInfo = object : MediationSplashRequestInfo(
                    MediationConstant.ADN_PANGLE,  // 穿山甲
                    "",  // adn开屏广告代码位Id，注意不是聚合广告位Id
                    "",  // adn应用id，注意要跟初始化传入的保持一致
                    "" // adn没有appKey时，传入空即可
                ) {}
            }
            //第一步、创建开屏自定义兜底对象

            return csjSplashRequestInfo
        }
    }
}
