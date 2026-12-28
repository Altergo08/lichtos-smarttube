package com.liskovsoft.googlecommon.common.js

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.youtubeapi.app.AppService
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

internal class JsPageException(message: String, cause: Throwable? = null): RuntimeException(message, cause)

/**
 * Выполняет скрипты в невидимой странице системного WebView. Сети у страницы нет, а код YouTube живёт в отдельном процессе.
 * Страница одна на всех и остаётся между скриптами вместе с их глобальными переменными. Без дела закрывается сама, см. [keep].
 * Из главного потока звать нельзя: WebView работает в нём же, и ответа не дождаться.
 */
internal object JsPage {
    private const val TAG = "JsPage"
    private const val TITLE = "JsPage"
    private const val OPEN_SEC = 20L
    /** Разбор плеера YouTube на слабом процессоре идёт долго. */
    private const val RUN_SEC = 90L
    /** Процесс страницы занимает заметную часть памяти приставки, а открыть её снова недолго. */
    private const val IDLE_MS = 60_000L
    private const val RUNNER = """
        (function () {
            try {
                var result = (0, eval)(jsPage.script());
                jsPage.done(result === undefined || result === null ? null : String(result));
            } catch (e) {
                jsPage.failed(e instanceof Error ? e.name + ': ' + e.message : String(e));
            }
        })();
    """

    private class Job(val script: String, val input: String) {
        val over = CountDownLatch(1)
        @Volatile var result: String? = null
        @Volatile var error: String? = null

        fun fail(why: String) {
            error = why
            over.countDown()
        }
    }

    /** Всё, что странице видно снаружи. Большие тексты идут через него, а не внутри скрипта: так их не приходится разбирать. */
    private class Bridge {
        @Volatile var job: Job? = null

        @JavascriptInterface
        fun script(): String = job?.script ?: ""

        @JavascriptInterface
        fun input(): String = job?.input ?: ""

        @JavascriptInterface
        fun done(result: String?) {
            job?.let {
                it.result = result
                it.over.countDown()
            }
        }

        @JavascriptInterface
        fun failed(why: String?) {
            job?.fail(why ?: "unknown")
        }
    }

    private val main = Handler(Looper.getMainLooper())
    private val lock = Any()
    private val bridge = Bridge()
    private val closeIdle = Runnable { if (bridge.job == null && !isKept) page?.let { drop(it) } }
    @Volatile private var isKept = false
    /** Меняется только в главном потоке. */
    @Volatile private var page: WebView? = null

    /** Номер страницы. Сменился — прежние глобальные переменные пропали. 0 — страницы нет. */
    val life: Int
        get() = if (page == null) 0 else opened
    @Volatile private var opened = 0

    /** Не закрывать страницу без дела: скоро снова понадобится. */
    fun keep(isKept: Boolean) {
        this.isKept = isKept
        main.removeCallbacks(closeIdle)
        main.postDelayed(closeIdle, IDLE_MS)
    }

    /** Отдаёт значение последнего выражения. Скрипт читает input вызовом jsPage.input(). */
    fun run(script: String, input: String = ""): String? {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            throw JsPageException("not for the main thread")
        }

        synchronized(lock) {
            main.removeCallbacks(closeIdle)
            val job = Job(script, input)
            bridge.job = job
            try {
                val web = page ?: open()
                main.post { if (page === web) web.evaluateJavascript(RUNNER, null) else job.fail("the page is gone") }
                if (!job.over.await(RUN_SEC, TimeUnit.SECONDS)) {
                    main.post { drop(web) }
                    throw JsPageException("no answer in $RUN_SEC s")
                }
            } finally {
                bridge.job = null
                main.removeCallbacks(closeIdle)
                main.postDelayed(closeIdle, IDLE_MS)
            }
            job.error?.let { throw JsPageException(it) }
            return job.result
        }
    }

    /** Кусок чужого кода: его переменные не остаются в странице. */
    fun evaluate(source: String): String? = run("(function (source) { return eval(source); })(jsPage.input());", source)

    fun evaluateOrNull(source: String): String? = try {
        evaluate(source)
    } catch (e: JsPageException) {
        Log.e(TAG, "Script failed: ${e.message}")
        null
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun open(): WebView {
        val ready = CountDownLatch(1)
        var made: WebView? = null
        var error: Throwable? = null
        main.post {
            try {
                val web = WebView(AppService.instance().context)
                made = web
                web.settings.javaScriptEnabled = true
                web.settings.blockNetworkLoads = true
                web.addJavascriptInterface(bridge, "jsPage")
                web.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        // Конец загрузки приходит и для пустой страницы, которую WebView показывает до нашей: посчитанное в ней пропадает.
                        web.evaluateJavascript("document.title") { title ->
                            if (page == null && title == "\"$TITLE\"") {
                                page = web
                                opened++
                                ready.countDown()
                            }
                        }
                    }

                    // Решатель ключей присваивает location адрес видео. Здесь это настоящий переход: страница ушла бы, а с ней и плеер.
                    @Deprecated("Deprecated in Java")
                    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean = true

                    // Без ответа true система закрыла бы вместе со страницей всю программу.
                    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                        drop(web)
                        bridge.job?.fail("the page's process is gone")
                        return true
                    }
                }
                web.loadDataWithBaseURL("https://www.youtube.com/", "<!doctype html><title>$TITLE</title>", "text/html", "utf-8", null)
            } catch (e: Throwable) {
                // Сломанный или обновляющийся WebView бросает и ошибки, а не только исключения.
                error = e
                ready.countDown()
            }
        }
        val came = ready.await(OPEN_SEC, TimeUnit.SECONDS)
        val web = page
        if (!came || web == null) {
            main.post { made?.let { drop(it) } }
            throw JsPageException("the page didn't open", error)
        }
        return web
    }

    private fun drop(web: WebView) {
        if (page === web) {
            page = null
        }
        web.destroy()
    }
}
