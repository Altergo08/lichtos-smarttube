package com.liskovsoft.youtubeapi.app.nsigsolver.impl

import com.google.gson.Gson
import com.liskovsoft.googlecommon.common.js.JsPage
import com.liskovsoft.googlecommon.common.js.JsPageException
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.youtubeapi.app.nsigsolver.common.CachedData
import com.liskovsoft.youtubeapi.app.nsigsolver.common.loadScript
import com.liskovsoft.youtubeapi.app.nsigsolver.provider.JsChallengeProviderError
import com.liskovsoft.youtubeapi.app.nsigsolver.provider.JsChallengeRequest
import com.liskovsoft.youtubeapi.app.nsigsolver.runtime.JsRuntimeChalBaseJCP
import com.liskovsoft.youtubeapi.app.nsigsolver.runtime.Script
import com.liskovsoft.youtubeapi.app.nsigsolver.runtime.ScriptSource
import com.liskovsoft.youtubeapi.app.nsigsolver.runtime.ScriptType
import com.liskovsoft.youtubeapi.app.nsigsolver.runtime.ScriptVariant
import com.liskovsoft.youtubeapi.app.nsigsolver.runtime.SolverOutput

/**
 * Ключи к видео (n и sig) считает решатель yt-dlp ejs в [JsPage]. Разобранный плеер остаётся в странице: загрузить его заново
 * намного дольше, чем посчитать ключ.
 */
internal object WebChallengeProvider: JsRuntimeChalBaseJCP() {
    private val tag = WebChallengeProvider::class.simpleName
    private val libFilenames = listOf("${libPrefix}polyfill.js", "${libPrefix}meriyah-6.1.4.min.js", "${libPrefix}astring-1.9.0.min.js")
    private val lock = Any()
    private var loadedPlayerUrl: String? = null
    /** В какой странице лежит плеер, см. [JsPage.life]. */
    private var loadedLife = 0
    private const val LOAD_CACHED = "webSolverFactory = new Function('_result', jsPage.input()); '';"
    private const val PREPROCESS = """
        (function () {
            var output = jsc({ type: 'player', player: jsPage.input(), requests: [], output_preprocessed: true });
            webSolverFactory = new Function('_result', output.preprocessed_player);
            return output.preprocessed_player;
        })();
    """
    private const val SOLVE = """
        (function (requests) {
            var solvers = { n: null, sig: null };
            webSolverFactory(solvers);
            return JSON.stringify({ type: 'result', responses: requests.map(function (request) {
                var solver = solvers[request.type];
                if (!solver) {
                    return { type: 'error', error: 'Failed to extract ' + request.type + ' function' };
                }
                try {
                    var data = {};
                    request.challenges.forEach(function (challenge) { data[challenge] = solver(challenge); });
                    return { type: 'result', data: data };
                } catch (error) {
                    return { type: 'error', error: error instanceof Error ? error.message + '\n' + error.stack : '' + error };
                }
            }) });
        })(JSON.parse(jsPage.input()));
    """

    override fun iterScriptSources(): Sequence<Pair<ScriptSource, (ScriptType) -> Script?>> = sequence {
        for ((source, func) in super.iterScriptSources()) {
            if (source == ScriptSource.WEB || source == ScriptSource.BUILTIN)
                yield(Pair(ScriptSource.BUILTIN, ::libSource))
            yield(Pair(source, func))
        }
    }

    private fun libSource(scriptType: ScriptType): Script? {
        if (scriptType != ScriptType.LIB)
            return null
        val code = loadScript(libFilenames, "Failed to read challenge solver lib script")
        return Script(scriptType, ScriptVariant.V8_NPM, ScriptSource.BUILTIN, scriptVersion, code)
    }

    override fun solvePlayer(playerUrl: String, requests: List<JsChallengeRequest>): SolverOutput = synchronized(lock) {
        try {
            val life = JsPage.life
            val reused = loadedPlayerUrl == playerUrl
            try {
                solve(playerUrl, requests)
            } catch (e: JsPageException) {
                if (!reused && life != 0 && JsPage.life == life) {
                    throw e
                }
                // Страница закрылась посреди дела, только что открылась или потеряла загруженный раньше плеер, поэтому всё сначала.
                loadedPlayerUrl = null
                solve(playerUrl, requests)
            }
        } catch (e: JsPageException) {
            loadedPlayerUrl = null
            throw JsChallengeProviderError("Solver error: ${e.message}", e)
        }
    }

    private fun solve(playerUrl: String, requests: List<JsChallengeRequest>): SolverOutput {
        if (loadedPlayerUrl != playerUrl || loadedLife != JsPage.life) {
            load(playerUrl)
        }
        return parseOutput(JsPage.run(SOLVE, Gson().toJson(toJsonRequests(requests))) ?: throw JsPageException("empty answer"))
    }

    private fun load(playerUrl: String) {
        loadedPlayerUrl = null
        val cached = ie.cache.load(cacheSection, getCacheKey(playerUrl))?.code
        if (cached == null || !loadCached(cached)) {
            // Библиотеки разбора нужны только новому плееру, готовый обходится без них.
            JsPage.run(constructCommonStdin())
            val preprocessed = JsPage.run(PREPROCESS, getPlayer(playerUrl)) ?: throw JsPageException("no preprocessed player")
            ie.cache.store(cacheSection, getCacheKey(playerUrl), CachedData(preprocessed))
        }
        loadedLife = JsPage.life
        loadedPlayerUrl = playerUrl
    }

    private fun loadCached(preprocessed: String): Boolean = try {
        JsPage.run(LOAD_CACHED, preprocessed)
        true
    } catch (e: JsPageException) {
        Log.e(tag, "Broken preprocessed player in the cache: ${e.message}")
        ie.cache.clear(cacheSection)
        false
    }
}
