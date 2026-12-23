package info.plateaukao.einkbro.setting.screens

import android.widget.Toast
import androidx.webkit.WebViewCompat
import info.plateaukao.einkbro.R
import info.plateaukao.einkbro.setting.ActionSettingItem
import info.plateaukao.einkbro.setting.LinkSettingItem
import info.plateaukao.einkbro.setting.SettingItemInterface

fun buildAboutSettingItems(deps: SettingScreenDeps): List<SettingItemInterface> =
    LinkSettingItem.entries.filter { it != LinkSettingItem.Manual } +
        ActionSettingItem(R.string.setting_title_webview_version) {
            val info = WebViewCompat.getCurrentWebViewPackage(deps.activity)
            val text = info?.let { "${it.packageName}\n${it.versionName}" } ?: "WebView: ?"
            Toast.makeText(deps.activity, text, Toast.LENGTH_LONG).show()
        }
