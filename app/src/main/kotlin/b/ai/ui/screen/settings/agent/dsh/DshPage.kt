/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.agent.dsh

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import b.ai.App
import b.ai.R
import b.ai.core.data.log.Logs
import b.ai.core.dsh.sdk.DshCore
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.core.se.*
import b.ai.ui.screen.settings.core.ui.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.ia.hub.*
import b.ai.ui.screen.settings.ia.term.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.kit.sec.*
import b.ai.ui.screen.settings.model.card.prov.*
import b.ai.ui.screen.settings.model.card.sec.*
import b.ai.ui.screen.settings.model.local.*
import b.ai.ui.screen.settings.model.local.dlg.*
import b.ai.ui.screen.settings.model.setup.*
import b.ai.ui.screen.settings.model.setup.pick.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DshPage(
    fullScreen: Boolean = false,
    autoStart: Boolean = false,
    onBack: (() -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(App.self.getString(R.string.b4_not_started)) }
    var running by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    var pct by remember { mutableIntStateOf(0) }
    var loaded by remember { mutableStateOf(false) }
    var mainErr by remember { mutableStateOf(false) }
    var logOpen by remember { mutableStateOf(false) }
    var logTick by remember { mutableIntStateOf(0) }

    val webView = remember {
        val w = WebView(ctx)
        w.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true
        w.settings.databaseEnabled = true
        w.settings.allowFileAccess = false
        w.settings.mediaPlaybackRequiresUserGesture = false
        w.webViewClient =
            object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    pct = 0
                    loaded = false
                    mainErr = false
                    Logs.i(TAG_WEB, "onPageStarted $url")
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    Logs.i(TAG_WEB, "onPageFinished $url")
                    loaded = !mainErr
                    applyLayoutFix(view)
                    probeWeb(view, "t0")
                    android.os
                        .Handler(android.os.Looper.getMainLooper())
                        .postDelayed({ probeWeb(view, "t2s") }, 2_000L)
                    android.os
                        .Handler(android.os.Looper.getMainLooper())
                        .postDelayed({ probeWeb(view, "t5s") }, 5_000L)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    val msg = "${request?.url} code=${error?.errorCode} ${error?.description}"
                    Logs.e(TAG_WEB, "onReceivedError $msg")
                    if (request?.isForMainFrame == true) {
                        mainErr = true
                        loaded = false
                        err = ctx.getString(R.string.dh_page_load_failed, msg)
                    }
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val u = request?.url?.toString().orEmpty()
                    return if (u.startsWith("http://127.0.0.1") || u.startsWith("http://localhost"))
                        false
                    else {
                        Logs.i(TAG_WEB, App.self.getString(R.string.b5_ext_browser, u))
                        runCatching {
                            ctx.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    request?.url,
                                ),
                            )
                        }
                        true
                    }
                }
            }
        w.webChromeClient =
            object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    pct = newProgress
                }

                override fun onConsoleMessage(m: ConsoleMessage?): Boolean {
                    if (m == null) return false
                    val text =
                        "[${m.messageLevel()}] ${m.message()} @${m.sourceId()}:${m.lineNumber()}"
                    if (m.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                        Logs.e(TAG_WEB, "console $text")
                        if (err.isBlank())
                            err = ctx.getString(R.string.dh_page_script_error, m.message())
                    } else {
                        Logs.d(TAG_WEB, "console $text")
                    }
                    return true
                }
            }
        w
    }

    fun boot() {
        if (loading) return
        loading = true
        err = ""
        state = App.self.getString(R.string.b4_dsh_booting)
        scope.launch {
            val buff = StringBuilder()
            val ok = DshCore.start { line ->
                buff.append(line).append('\n')
                val txt = buff.toString().takeLast(300)
                scope.launch { state = txt }
            }
            loading = false
            running = ok
            if (ok) {
                val url = DshCore.webUrl()
                Logs.i(TAG_WEB, App.self.getString(R.string.b5_loading_entry, url.take(80)))
                webView.loadUrl(url)
                state = App.self.getString(R.string.b5_running_at, DshCore.status())
            } else {
                val st = DshCore.status()
                val tail = DshCore.logs().takeLast(800)
                err =
                    ctx.getString(
                        R.string.dh_state_start_failed,
                        st["error"] ?: ctx.getString(R.string.dh_unknown_reason),
                    )
                state = tail
                Logs.e(TAG_WEB, "启动失败 ${st["error"]}\n$tail")
            }
        }
    }

    fun shutdown() {
        if (loading) return
        scope.launch {
            DshCore.stop()
            running = false
            state = App.self.getString(R.string.b4_stopped)
        }
    }

    if (autoStart) {
        LaunchedEffect(Unit) { boot() }
    } else if (onBack == null) {
        LaunchedEffect(Unit) {
            val url = runCatching { DshCore.webUrl() }.getOrDefault("http://127.0.0.1:3080")
            webView.loadUrl(url)
            if (state == App.self.getString(R.string.b4_not_started))
                state = App.self.getString(R.string.b5_entry_url, url)
        }
    }

    val logText by
        produceState(ctx.getString(R.string.dh_reading), logOpen, logTick) {
            value =
                if (!logOpen) ""
                else
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val day =
                                Logs.days().lastOrNull()
                                    ?: return@runCatching ctx.getString(
                                        R.string.dh_log_empty,
                                        Logs.root().absolutePath,
                                    )
                            "文件 ${day}.log\n\n" + Logs.read(day).takeLast(12_000)
                        }
                            .getOrElse { ctx.getString(R.string.dh_log_read_failed, it.message) }
                    }
        }

    val root =
        if (fullScreen)
            Modifier.fillMaxSize().background(BgGray).windowInsetsPadding(WindowInsets.safeDrawing)
        else Modifier.fillMaxSize().background(BgGray)

    val stateText =
        when {
            state.startsWith(App.self.getString(R.string.b4_entry)) ->
                stringResource(
                    R.string.dh_state_entry,
                    state.removePrefix(App.self.getString(R.string.b4_entry)),
                )
            state == App.self.getString(R.string.b4_not_started) ->
                stringResource(R.string.dh_not_started)
            state.startsWith(App.self.getString(R.string.b4_starting)) ->
                stringResource(R.string.dh_state_starting)
            state.startsWith(App.self.getString(R.string.b6_running_dot)) ->
                stringResource(
                    R.string.dh_state_running,
                    state.removePrefix(App.self.getString(R.string.b6_running_dot)),
                )
            state == App.self.getString(R.string.b4_stopped) ->
                stringResource(R.string.dh_state_stopped)
            state.startsWith(App.self.getString(R.string.b4_start_failed)) ->
                stringResource(
                    R.string.dh_state_start_failed,
                    state.removePrefix(App.self.getString(R.string.b4_start_failed)),
                )
            else -> state
        }

    Column(modifier = root.padding(if (fullScreen) 0.dp else 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                Text(
                    stringResource(R.string.dh_back_arrow),
                    fontSize = 13.sp,
                    color = AccentBlue,
                    modifier = Modifier.tap { onBack() }.padding(end = 10.dp),
                )
            }
            Text(
                if (running) stringResource(R.string.dh_running)
                else stringResource(R.string.dh_not_running),
                fontSize = 13.sp,
                color = if (running) OkGreen else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            GhostButton(stringResource(R.string.dh_log), modifier = Modifier.height(30.dp)) {
                logOpen = !logOpen
                logTick++
            }
            GhostButton(
                if (loading) stringResource(R.string.dh_starting)
                else if (running) stringResource(R.string.dh_stop)
                else stringResource(R.string.dh_start),
                modifier = Modifier.height(30.dp),
            ) {
                if (loading) return@GhostButton
                if (running) shutdown() else boot()
            }
        }

        if (err.isNotBlank()) {
            Text(
                err,
                fontSize = 10.sp,
                color = DangerRed,
                fontFamily = FontFamily.Monospace,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            )
        }
        if (stateText.isNotBlank()) {
            Text(
                stateText,
                fontSize = 10.sp,
                color = TextPrimary,
                fontFamily = FontFamily.Monospace,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            )
        }

        if (logOpen) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.dh_log_repo, pct),
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                GhostButton(stringResource(R.string.dh_reload), modifier = Modifier.height(28.dp)) {
                    webView.reload()
                }
                GhostButton(stringResource(R.string.dh_fit), modifier = Modifier.height(28.dp)) {
                    toggleLayoutFix(webView)
                    logTick++
                }
                GhostButton(stringResource(R.string.dh_sample), modifier = Modifier.height(28.dp)) {
                    applyLayoutFix(webView)
                    probeWeb(webView, "manual")
                    logTick++
                }
                GhostButton(stringResource(R.string.dh_copy), modifier = Modifier.height(28.dp)) {
                    copy(ctx, logText)
                }
            }
            Text(
                logText,
                fontSize = 9.sp,
                color = TextPrimary,
                fontFamily = FontFamily.Monospace,
                modifier =
                    Modifier.fillMaxWidth()
                        .weight(0.45f)
                        .background(SurfaceMuted)
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
            )
        }

        WebPane(fullScreen) {
            Box(webModifier(fullScreen)) {
                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize(),
                ) { _ ->
                }
                if (!loaded) {
                    Box(Modifier.fillMaxSize().background(BgGray)) {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                when {
                                    loading -> stringResource(R.string.dh_loading)
                                    err.isNotBlank() || mainErr ->
                                        stringResource(R.string.dh_start_failed_title)
                                    running -> stringResource(R.string.dh_loading)
                                    else -> stringResource(R.string.dh_not_started_title)
                                },
                                fontSize = 14.sp,
                                color = TextPrimary,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                (err.ifBlank { stateText }).take(200),
                                fontSize = 10.sp,
                                color = if (err.isNotBlank()) DangerRed else TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GhostButton(
                                    if (running) stringResource(R.string.dh_reload)
                                    else stringResource(R.string.dh_start),
                                    modifier = Modifier.height(32.dp),
                                ) {
                                    if (running) webView.reload() else boot()
                                }
                                Spacer(Modifier.width(10.dp))
                                GhostButton(
                                    stringResource(R.string.dh_log),
                                    modifier = Modifier.height(32.dp),
                                ) {
                                    logOpen = true
                                    logTick++
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ColumnScope.WebPane(fullScreen: Boolean, content: @Composable ColumnScope.() -> Unit) {
    content()
}

@Composable
internal fun ColumnScope.webModifier(fullScreen: Boolean): Modifier =
    if (fullScreen) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth().height(460.dp)

internal fun copy(ctx: Context, text: String) {
    runCatching {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("dsh-log", text))
    }
}

internal fun applyLayoutFix(view: WebView?) {
    val js =
        """
        (function(){try{
          if(window.__baicodeFixNow){window.__baicodeFixNow();return 'refresh';}
          var set=function(e,k,v){if(e&&e.style)e.style.setProperty(k,v,'important');};
          var now=function(){
            if(window.__baicodeFixOff) return;
            var H=window.innerHeight+'px';
            var h=document.documentElement,b=document.body,r=document.getElementById('root');
            set(h,'height',H); set(h,'min-height',H);
            set(b,'height',H); set(b,'min-height',H);
            if(r){set(r,'height',H); set(r,'min-height',H);}
          };
          window.__baicodeFixNow=now;
          now();
          window.addEventListener('resize',now,{passive:true});
          if(window.visualViewport) window.visualViewport.addEventListener('resize',now,{passive:true});
          return 'installed ih='+window.innerHeight;
        }catch(e){return 'fixerr:'+e}})()
        """
            .trimIndent()
    view?.evaluateJavascript(js) { r -> Logs.i(TAG_WEB, "layoutFix $r") }
}

internal fun toggleLayoutFix(view: WebView?) {
    val js =
        """
        (function(){try{
          window.__baicodeFixOff=!window.__baicodeFixOff;
          if(!window.__baicodeFixOff){
            if(window.__baicodeFixNow) window.__baicodeFixNow();
            return 'on';
          }
          var h=document.documentElement,b=document.body,r=document.getElementById('root');
          [h,b,r].forEach(function(e){
            if(e&&e.style){e.style.removeProperty('height');e.style.removeProperty('min-height');}
          });
          return 'off';
        }catch(e){return 'togerr:'+e}})()
        """
            .trimIndent()
    view?.evaluateJavascript(js) { r -> Logs.i(TAG_WEB, "layoutToggle $r") }
}

internal fun probeWeb(view: WebView?, tag: String) {
    val js =
        """
        (function(){try{
          var out=[];
          var d=document.documentElement,b=document.body,r=document.getElementById('root');
          out.push('vp='+window.innerWidth+'x'+window.innerHeight+' dpr='+window.devicePixelRatio);
          var items=[['html',d],['body',b],['root',r]];
          for(var i=0;i<items.length;i++){
            var n=items[i][0],e=items[i][1];
            if(!e){out.push(n+'=null');continue;}
            var c=getComputedStyle(e),q=e.getBoundingClientRect();
            out.push(n+': '+Math.round(q.width)+'x'+Math.round(q.height)
              +' op='+c.opacity+' vis='+c.visibility+' disp='+c.display
              +' ov='+c.overflow+' bg='+c.backgroundColor+' fg='+c.color);
          }
          out.push('plat='+((d.getAttribute('data-platform'))||'-')
            +' theme='+((d.getAttribute('data-theme'))||(d.className||'-')));
          if(b){
            var kids=[];
            for(var j=0;j<b.children.length && j<8;j++){
              var k=b.children[j],kq=k.getBoundingClientRect();
              kids.push((k.tagName+(k.id?'#'+k.id:''))+'@'+Math.round(kq.width)+'x'+Math.round(kq.height));
            }
            out.push('kids='+kids.join(','));
            out.push('txt='+b.innerText.replace(/\s+/g,' ').slice(0,120));
            var t=document.createElement('div');
            t.style.cssText='position:absolute;left:-9999px;top:0;width:1px;height:100dvh';
            b.appendChild(t);
            var dvh=t.getBoundingClientRect().height;
            t.style.height='100vh';
            var vh=t.getBoundingClientRect().height;
            b.removeChild(t);
            out.push('dvh='+Math.round(dvh)+' vh='+Math.round(vh));
            var ovl=[],all=b.getElementsByTagName('*'),n2=0;
            for(var i2=0;i2<all.length&&n2<6;i2++){
              var e2=all[i2],c2=getComputedStyle(e2);
              if((c2.position==='fixed'||c2.position==='absolute')&&c2.zIndex!=='auto'){
                var q2=e2.getBoundingClientRect();
                if(q2.width>40&&q2.height>=0){
                  ovl.push((e2.className||e2.tagName).toString().slice(0,26)
                    +'@'+Math.round(q2.top)+'/'+Math.round(q2.height)
                    +' mh='+c2.maxHeight+' '+c2.position+' z='+c2.zIndex);
                  n2++;
                }
              }
            }
            out.push('ovl='+(ovl.length?ovl.join(' ; '):'-'));
          }
          return out.join(' || ');
        }catch(e){return 'evalerr:'+e}})()
        """
            .trimIndent()
    view?.evaluateJavascript(js) { r -> Logs.i(TAG_WEB, "probe[$tag] $r") }
}

@Composable
fun DshScreen(onBack: () -> Unit, backProgress: Float = 0f) {
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            translationX = size.width * 0.22f * backProgress
            scaleX = 1f - 0.05f * backProgress
            scaleY = 1f - 0.05f * backProgress
            alpha = (1f - 0.55f * backProgress).coerceIn(0f, 1f)
        },
    ) {
        DshPage(fullScreen = true, autoStart = true, onBack = onBack)
    }
}

internal const val TAG_WEB = "dsh-web"
