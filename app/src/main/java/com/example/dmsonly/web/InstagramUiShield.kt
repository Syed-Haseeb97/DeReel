package com.example.dmsonly.web

import android.webkit.WebView

/**
 * DOM/CSS shielding is deliberately isolated here.
 *
 * URL-level blocking in InstagramRoutes/WebViewClient remains authoritative;
 * this shield removes Home-feed/Reels controls without mutating feed nodes.
 */
object InstagramUiShield {

    val script: String by lazy { buildScript() }

    fun install(webView: WebView) {
        webView.evaluateJavascript(script, null)
    }

    private fun buildScript(): String {
        val css = listOf(
            """a[href="/"]""",
            """a[href^="/?"]""",
            """a[href="https://www.instagram.com/"]""",
            """a[href^="/reels"]""",
            """a[href^="/feed"]""",
            """a[aria-label="Home"]""",
            """a[aria-label="Reels"]""",
            """[role="link"][aria-label="Home"]""",
            """[role="link"][aria-label="Reels"]""",
            """[role="button"][aria-label="Home"]""",
            """[role="button"][aria-label="Reels"]""",
            """[role="tab"][aria-label="Home"]""",
            """[role="tab"][aria-label="Reels"]""",
            """html[data-dms-only-home="true"] main article""",
            """html[data-dms-only-home="true"] main [role="article"]"""
        ).joinToString(",\n") + " { visibility: hidden !important; pointer-events: none !important; }"

        val segments = InstagramRoutes.BLOCKED_FIRST_SEGMENTS
            .joinToString(",") { "\"" + it + "\"" }

        val hosts = InstagramRoutes.FEED_HOSTS
            .joinToString(",") { "\"" + it + "\"" }

        return TEMPLATE
            .replace("__INBOX_URL__", InstagramRoutes.DM_INBOX)
            .replace("__BLOCKED_SEGMENTS__", segments)
            .replace("__FEED_HOSTS__", hosts)
            .replace("__CSS__", jsString(css))
    }

    private fun jsString(value: String): String =
        "\"" + value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n") + "\""

    private const val TEMPLATE = """
(function () {
  "use strict";
  if (window.top !== window) return;
  if (window.__DM_ONLY_SHIELD__) {
    if (window.__DM_ONLY_APPLY__) window.__DM_ONLY_APPLY__();
    return;
  }

  var INBOX_URL = "__INBOX_URL__";
  var BLOCKED_FIRST_SEGMENTS = [__BLOCKED_SEGMENTS__];
  var FEED_HOSTS = [__FEED_HOSTS__];
  var STYLE_ID = "dms-only-shield-style";
  var CSS = __CSS__;
  var lastRoutePath = location.pathname;
  var dmReelContextActive = false;
  var lastDmReelUrl = null;

  try {
    var referrer = new URL(document.referrer);
    if (isDirectPath(referrer.pathname) && isIndividualReelPath(lastRoutePath)) {
      dmReelContextActive = true;
      lastDmReelUrl = location.href;
    }
  } catch (e) {}

  function normalizedPath(path) {
    var value = String(path || "/").replace(/\/+/g, "/");
    if (value.length > 1) value = value.replace(/\/+$/, "");
    return value || "/";
  }

  function isBlockedPath(path) {
    var normalized = normalizedPath(path);
    if (normalized === "/") return true;
    var first = normalized.replace(/^\//, "").split("/")[0];
    try { first = decodeURIComponent(first); } catch (e) {}
    return BLOCKED_FIRST_SEGMENTS.indexOf(first.toLowerCase()) !== -1;
  }

  function isBlockedUrl(raw) {
    try {
      var u = new URL(String(raw), location.href);
      return FEED_HOSTS.indexOf(u.hostname.toLowerCase()) !== -1 && isBlockedPath(u.pathname);
    } catch (e) {
      return false;
    }
  }

  function isDirectPath(path) {
    var normalized = normalizedPath(path);
    return normalized === "/direct" || normalized.indexOf("/direct/") === 0;
  }

  function isIndividualReelPath(path) {
    var normalized = normalizedPath(path);
    return normalized === "/reel" || normalized.indexOf("/reel/") === 0;
  }

  function reelId(path) {
    var parts = normalizedPath(path).split("/");
    return parts[1] === "reel" && parts[2] ? parts[2] : null;
  }

  function sameIndividualReel(raw, reference) {
    try {
      var target = new URL(String(raw), location.href);
      var original = new URL(String(reference), location.href);
      return FEED_HOSTS.indexOf(target.hostname.toLowerCase()) !== -1 &&
        FEED_HOSTS.indexOf(original.hostname.toLowerCase()) !== -1 &&
        reelId(target.pathname) !== null &&
        reelId(target.pathname) === reelId(original.pathname);
    } catch (e) {
      return false;
    }
  }

  function isFeedEscapePath(path) {
    return isBlockedPath(path);
  }

  function goInbox() {
    if (location.href !== INBOX_URL) location.replace(INBOX_URL);
  }

  function returnToDmReel() {
    if (lastDmReelUrl) location.replace(lastDmReelUrl);
    else goInbox();
  }

  function clearDmReelContext() {
    dmReelContextActive = false;
    lastDmReelUrl = null;
  }

  function routeTransitionBlocked(raw) {
    try {
      var target = new URL(String(raw), location.href);
      if (FEED_HOSTS.indexOf(target.hostname.toLowerCase()) === -1) return false;

      if (isDirectPath(lastRoutePath) && isIndividualReelPath(target.pathname)) {
        dmReelContextActive = true;
        lastDmReelUrl = target.href;
        return false;
      }
      if (isIndividualReelPath(target.pathname)) {
        if (!dmReelContextActive) {
          goInbox();
          return true;
        }
        if (!sameIndividualReel(target.href, lastDmReelUrl)) {
          returnToDmReel();
          return true;
        }
        lastDmReelUrl = target.href;
        return false;
      }
      if (dmReelContextActive && isFeedEscapePath(target.pathname)) {
        returnToDmReel();
        return true;
      }
      if (dmReelContextActive) clearDmReelContext();
      if (isBlockedUrl(target.href)) {
        goInbox();
        return true;
      }
      return false;
    } catch (e) {
      return false;
    }
  }

  function updateRouteState() {
    var currentPath = location.pathname;
    if (isDirectPath(lastRoutePath) && isIndividualReelPath(currentPath)) {
      dmReelContextActive = true;
      lastDmReelUrl = location.href;
    } else if (dmReelContextActive && isIndividualReelPath(currentPath)) {
      if (!sameIndividualReel(location.href, lastDmReelUrl)) {
        returnToDmReel();
        return;
      }
      lastDmReelUrl = location.href;
    } else if (dmReelContextActive && isFeedEscapePath(currentPath)) {
      returnToDmReel();
      return;
    } else if (dmReelContextActive) {
      clearDmReelContext();
    }
    lastRoutePath = currentPath;
  }

  function isHomePath() {
    return FEED_HOSTS.indexOf(location.hostname.toLowerCase()) !== -1 &&
      (location.pathname === "/" || location.pathname === "");
  }

  function installStyle() {
    if (document.getElementById(STYLE_ID)) return;
    var root = document.head || document.documentElement;
    if (!root) return;
    var style = document.createElement("style");
    style.id = STYLE_ID;
    style.textContent = CSS;
    root.appendChild(style);
  }

  var stylePending = false;
  function scheduleStyle() {
    if (stylePending || document.getElementById(STYLE_ID)) return;
    stylePending = true;
    setTimeout(function () {
      stylePending = false;
      installStyle();
    }, 100);
  }

  if (document.documentElement) {
    new MutationObserver(scheduleStyle).observe(
      document.documentElement,
      { childList: true, subtree: true }
    );
  }

  function guardLocation() {
    if (dmReelContextActive && isIndividualReelPath(location.pathname) &&
        !sameIndividualReel(location.href, lastDmReelUrl)) {
      returnToDmReel();
      return;
    }
    if (dmReelContextActive && isFeedEscapePath(location.pathname)) {
      returnToDmReel();
      return;
    }
    if (isBlockedUrl(location.href)) goInbox();
  }

  function applyShield() {
    updateRouteState();
    installStyle();

    var root = document.documentElement;
    var homeValue = isHomePath() ? "true" : null;
    if (root && root.getAttribute("data-dms-only-home") !== homeValue) {
      if (homeValue) root.setAttribute("data-dms-only-home", homeValue);
      else root.removeAttribute("data-dms-only-home");
    }

    guardLocation();
  }

  function scheduleApply() {
    if (typeof queueMicrotask === "function") queueMicrotask(applyShield);
    else setTimeout(applyShield, 0);
  }

  ["pushState", "replaceState"].forEach(function (name) {
    var original = history[name];
    history[name] = function (state, title, url) {
      if (url !== undefined && url !== null && routeTransitionBlocked(url)) return;
      var result = original.apply(this, arguments);
      scheduleApply();
      return result;
    };
  });

  document.addEventListener("click", function (event) {
    var target = event.target;
    var anchor = target && target.closest ? target.closest("a[href]") : null;
    if (anchor && routeTransitionBlocked(anchor.getAttribute("href"))) {
      event.preventDefault();
      event.stopPropagation();
      event.stopImmediatePropagation();
    }
  }, true);

  // The DM-shared individual Reel is allowed, but vertical gestures must not
  // turn that entry point into an endless generic Reels feed.
  var dmReelTouchStart = null;

  document.addEventListener("touchstart", function (event) {
    if (!dmReelContextActive || !isIndividualReelPath(location.pathname) ||
        !event.touches || event.touches.length !== 1) {
      dmReelTouchStart = null;
      return;
    }
    dmReelTouchStart = {
      x: event.touches[0].clientX,
      y: event.touches[0].clientY
    };
  }, { capture: true, passive: true });

  document.addEventListener("touchmove", function (event) {
    if (!dmReelContextActive || !isIndividualReelPath(location.pathname) ||
        !dmReelTouchStart || !event.touches || event.touches.length !== 1) return;
    var dx = event.touches[0].clientX - dmReelTouchStart.x;
    var dy = event.touches[0].clientY - dmReelTouchStart.y;
    if (Math.abs(dy) < 22 || Math.abs(dy) <= Math.abs(dx)) return;
    if (event.cancelable) event.preventDefault();
    event.stopPropagation();
    event.stopImmediatePropagation();
  }, { capture: true, passive: false });

  document.addEventListener("touchend", function () {
    dmReelTouchStart = null;
  }, true);

  document.addEventListener("touchcancel", function () {
    dmReelTouchStart = null;
  }, true);

  window.addEventListener("popstate", applyShield);
  window.addEventListener("hashchange", applyShield);
  window.addEventListener("pageshow", applyShield);

  window.__DM_ONLY_APPLY__ = applyShield;
  window.__DM_ONLY_SHIELD__ = true;

  applyShield();
})();
"""
}
