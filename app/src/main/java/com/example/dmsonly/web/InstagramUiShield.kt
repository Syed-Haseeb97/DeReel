package com.example.dmsonly.web

import android.webkit.WebView

/**
 * DOM/CSS shielding is deliberately isolated here.
 *
 * URL-level blocking in InstagramRoutes/WebViewClient remains authoritative;
 * this shield blanks blocked Home/Reels/feed documents, strips Reels and feed
 * post cards inside Explore, Search, Notifications, and Profile sections, and
 * discovers the signed-in user's profile URL for the native bottom bar.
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
            """a[href*="/reels/"]""",
            """a[href$="/reels"]""",
            """a[href^="/feed"]""",
            """a[aria-label="Home"]""",
            """a[aria-label="Reels"]""",
            """[role="link"][aria-label="Home"]""",
            """[role="link"][aria-label="Reels"]""",
            """[role="button"][aria-label="Home"]""",
            """[role="button"][aria-label="Reels"]""",
            """[role="tab"][aria-label="Home"]""",
            """[role="tab"][aria-label="Reels"]""",
            """html[data-dms-only-home="true"] body""",
            """html[data-dms-only-home="true"] main article""",
            """html[data-dms-only-home="true"] main [role="article"]"""
        ).joinToString(",\n") + " { visibility: hidden !important; pointer-events: none !important; }\n" +
            "html[data-dms-only-home=\"true\"] { overflow: hidden !important; }\n" +
            "html[data-dms-only-search=\"true\"] [data-dms-search-filtered=\"true\"] { display: none !important; }\n" +
            "html[data-dms-only-explore=\"true\"] [data-dms-search-filtered=\"true\"] { display: none !important; }\n" +
            "html[data-dms-only-activity=\"true\"] [data-dms-search-filtered=\"true\"] { display: none !important; }\n" +
            "html[data-dms-only-profile=\"true\"] [data-dms-search-filtered=\"true\"] { display: none !important; }\n" +
            "html[data-dms-only-search=\"true\"] main video,\n" +
            "html[data-dms-only-explore=\"true\"] main video,\n" +
            "html[data-dms-only-activity=\"true\"] main video,\n" +
            "html[data-dms-only-profile=\"true\"] main video { display: none !important; }\n" +
            "[data-dms-chrome-hidden=\"true\"] { display: none !important; }\n" +
            "[data-dms-inline-reel-lock=\"true\"] { overflow: hidden !important; overflow-y: hidden !important; overscroll-behavior: none !important; touch-action: none !important; }\n" +
            "[data-dms-reel-extra=\"true\"] { display: none !important; visibility: hidden !important; pointer-events: none !important; }\n" +
            "#dms-only-calm-banner { margin: 16px; padding: 14px 16px; border-radius: 12px; background: rgba(128,128,128,0.12); color: inherit; font-size: 13px; line-height: 1.4; text-align: center; }\n" +
            "html[data-dms-dm-reel=\"true\"] { overscroll-behavior: none !important; }"

        val segments = InstagramRoutes.BLOCKED_FIRST_SEGMENTS
            .joinToString(",") { "\"" + it + "\"" }

        val hosts = InstagramRoutes.FEED_HOSTS
            .joinToString(",") { "\"" + it + "\"" }

        return TEMPLATE
            .replace("__INBOX_URL__", InstagramRoutes.DM_INBOX)
            .replace("__SAFE_BACK_URL__", InstagramRoutes.SAFE_BACK_URL)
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
  var SAFE_BACK_URL = "__SAFE_BACK_URL__";
  var BLOCKED_FIRST_SEGMENTS = [__BLOCKED_SEGMENTS__];
  var FEED_HOSTS = [__FEED_HOSTS__];
  var RESERVED_SEGMENTS = [
    "accounts", "challenge", "checkpoint", "consent", "direct", "explore",
    "feed", "home", "legal", "notifications", "oauth", "p", "reel", "reels", "stories",
    "timeline", "tv", "web"
  ];
  var STYLE_ID = "dms-only-shield-style";
  var BANNER_ID = "dms-only-calm-banner";
  var CSS = __CSS__;
  var lastRoutePath = location.pathname;
  var observedRoutes = [location.href];
  var observedRouteIndex = 0;
  var dmReelContextActive = false;
  var lastDmReelUrl = null;
  var dmReelOriginUrl = null;
  var reportedProfileUrl = null;
  var lastStoriesFetchAt = 0;
  var storiesFetchInFlight = false;
  var lastShieldSaveAt = 0;

  function reportShieldSave() {
    var now = Date.now();
    if (now - lastShieldSaveAt < 1000) return;
    lastShieldSaveAt = now;
    try {
      if (window.DeReelGuard && typeof window.DeReelGuard.reportShieldSave === "function") {
        window.DeReelGuard.reportShieldSave();
      }
    } catch (e) {}
  }

  try {
    var referrer = new URL(document.referrer);
    if (isDirectPath(referrer.pathname) && isIndividualReelPath(lastRoutePath)) {
      dmReelContextActive = true;
      dmReelOriginUrl = referrer.href;
      lastDmReelUrl = location.href;
      if (document.documentElement) document.documentElement.setAttribute("data-dms-dm-reel", "true");
    }
  } catch (e) {}

  function normalizedPath(path) {
    var value = String(path || "/").replace(/\/+/g, "/");
    if (value.length > 1) value = value.replace(/\/+$/, "");
    return value || "/";
  }

  function pathSegments(path) {
    return normalizedPath(path).replace(/^\//, "").split("/").filter(Boolean);
  }

  function isBlockedPath(path) {
    var normalized = normalizedPath(path);
    if (normalized === "/") return true;
    var parts = pathSegments(normalized);
    var first = parts[0] || "";
    var second = parts[1] || "";
    try { first = decodeURIComponent(first); } catch (e) {}
    try { second = decodeURIComponent(second); } catch (e) {}
    first = first.toLowerCase();
    second = second.toLowerCase();
    if (first === "explore") return !isPeopleSearchPath(normalized);
    if (BLOCKED_FIRST_SEGMENTS.indexOf(first) !== -1) return true;
    if (second === "reels" && RESERVED_SEGMENTS.indexOf(first) === -1) return true;
    return false;
  }

  function isPeopleSearchPath(path) {
    var normalized = normalizedPath(path).toLowerCase();
    return normalized === "/explore" || normalized === "/explore/search" ||
      normalized.indexOf("/explore/search/") === 0;
  }

  function isExploreRootPath(path) {
    return normalizedPath(path).toLowerCase() === "/explore";
  }

  function isActivityPath(path) {
    var normalized = normalizedPath(path).toLowerCase();
    return normalized === "/notifications" || normalized.indexOf("/notifications/") === 0 ||
      normalized === "/accounts/activity" || normalized.indexOf("/accounts/activity/") === 0;
  }

  function isProfilePagePath(path) {
    var parts = pathSegments(path);
    if (parts.length === 0) return false;
    var first = parts[0].toLowerCase();
    if (RESERVED_SEGMENTS.indexOf(first) !== -1) return false;
    if (parts.length === 1) return true;
    var second = parts[1].toLowerCase();
    return parts.length === 2 && (second === "tagged" || second === "saved" ||
      second === "followers" || second === "following");
  }

  function isStoryPath(path) {
    var normalized = normalizedPath(path).toLowerCase();
    return normalized === "/stories" || normalized.indexOf("/stories/") === 0;
  }

  function isBlockedUrl(raw) {
    try {
      var u = new URL(String(raw), location.href);
      return FEED_HOSTS.indexOf(u.hostname.toLowerCase()) !== -1 && isBlockedPath(u.pathname);
    } catch (e) {
      return false;
    }
  }

  function isSearchContentPath(path) {
    var normalized = normalizedPath(path).toLowerCase();
    return isBlockedPath(normalized) || normalized === "/reel" || normalized.indexOf("/reel/") === 0;
  }

  function setRootFlag(root, attr, active) {
    if (active) {
      if (root.getAttribute(attr) !== "true") root.setAttribute(attr, "true");
    } else if (root.hasAttribute(attr)) {
      root.removeAttribute(attr);
    }
  }

  function updateCalmBanner(message) {
    var existing = document.getElementById(BANNER_ID);
    if (!message) {
      if (existing && existing.parentNode) existing.parentNode.removeChild(existing);
      return;
    }
    var main = document.querySelector("main") || document.body;
    if (!main) return;
    if (existing) {
      if (existing.textContent !== message) existing.textContent = message;
      return;
    }
    var banner = document.createElement("div");
    banner.id = BANNER_ID;
    banner.textContent = message;
    main.appendChild(banner);
  }

  function reportProfileUrl(raw) {
    if (!raw || !window.DeReelGuard || typeof window.DeReelGuard.reportProfileUrl !== "function") return;
    try {
      var u = new URL(String(raw), location.href);
      if (FEED_HOSTS.indexOf(u.hostname.toLowerCase()) === -1) return;
      var parts = pathSegments(u.pathname);
      if (parts.length !== 1) return;
      var username = parts[0];
      if (!username || RESERVED_SEGMENTS.indexOf(username.toLowerCase()) !== -1) return;
      if (!/^[A-Za-z0-9._]{1,30}$/.test(username)) return;
      var canonical = "https://www.instagram.com/" + username + "/";
      if (canonical === reportedProfileUrl) return;
      reportedProfileUrl = canonical;
      window.DeReelGuard.reportProfileUrl(canonical);
    } catch (e) {}
  }

  function discoverOwnProfileUrl() {
    var path = normalizedPath(location.pathname).toLowerCase();
    if (path === "/accounts/edit") {
      var usernameInput = document.querySelector('input[name="username"]');
      if (usernameInput && usernameInput.value) {
        reportProfileUrl("https://www.instagram.com/" + usernameInput.value.trim() + "/");
        return;
      }
    }
    var profileLink = document.querySelector(
      'a[aria-label="Profile"][href], nav a[aria-label*="profile" i][href]'
    );
    if (profileLink) {
      reportProfileUrl(profileLink.getAttribute("href"));
      return;
    }
    var navLinks = document.querySelectorAll('a[href^="/"]');
    for (var i = 0; i < navLinks.length; i++) {
      var link = navLinks[i];
      if (link.querySelector && link.querySelector('img[alt*="profile picture" i]')) {
        var href = link.getAttribute("href");
        var parts = pathSegments(href);
        if (parts.length === 1 && RESERVED_SEGMENTS.indexOf(parts[0].toLowerCase()) === -1) {
          reportProfileUrl(href);
          return;
        }
      }
    }
  }

  function markFiltered(el) {
    if (el && el.getAttribute("data-dms-search-filtered") !== "true") {
      el.setAttribute("data-dms-search-filtered", "true");
    }
  }

  function hideDuplicateInstagramBottomChrome() {
    var vh = window.innerHeight || 0;
    var vw = window.innerWidth || 0;
    if (!vh || !vw) return;
    document.querySelectorAll("div, nav").forEach(function (el) {
      if (el.getAttribute("data-dms-chrome-hidden") === "true") return;
      var cs = window.getComputedStyle ? window.getComputedStyle(el) : null;
      if (!cs || (cs.position !== "fixed" && cs.position !== "sticky")) return;
      var r = el.getBoundingClientRect();
      if (r.bottom < vh - 140 || r.height < 20 || r.height > 100 || r.width < vw * 0.6) return;

      var isBottomTabBar = r.bottom >= vh - 24 &&
        el.querySelector('a[href="/"], svg[aria-label="Home"]') &&
        el.querySelector('a[href^="/explore"], svg[aria-label="Explore"]') &&
        el.querySelector('a[href^="/reels"], svg[aria-label="Reels"]');

      var text = (el.textContent || "").replace(/\s+/g, " ").trim().toLowerCase();
      var isUseAppBanner = el.querySelector('svg[aria-label="Close"]') &&
        (text.indexOf("use the app") !== -1 || text.indexOf("u e the app") !== -1);

      if (isBottomTabBar || isUseAppBanner) {
        el.setAttribute("data-dms-chrome-hidden", "true");
      }
    });
  }

  function isInlineReelLockedElement(node) {
    return !!(node && node.closest && node.closest('[data-dms-inline-reel-lock="true"]'));
  }

  function pauseVideosIn(el) {
    if (!el || !el.querySelectorAll) return;
    el.querySelectorAll("video").forEach(function (v) {
      try {
        v.muted = true;
        if (!v.paused) v.pause();
      } catch (e) {}
    });
  }

  function isFullScreenReelVideo(v) {
    if (!v || !v.getBoundingClientRect) return false;
    var vh = window.innerHeight || 0;
    var r = v.getBoundingClientRect();
    return vh > 0 && r.height >= vh * 0.65;
  }

  function lockInlineDmReelScrollers() {
    if (!isDirectPath(location.pathname)) return;
    var candidates = document.querySelectorAll("div, section, main");
    candidates.forEach(function (el) {
      var vids = el.querySelectorAll ? Array.from(el.querySelectorAll("video")) : [];
      if (vids.length < 2) return;
      var hasComposer = el.querySelector && el.querySelector(
        '[aria-label="Voice Clip"], [aria-label="Add Photo or Video"], [aria-label="Choose a GIF or sticker"]'
      );
      if (hasComposer) return;
      var fullHeightVids = vids.filter(isFullScreenReelVideo);
      var isLocked = el.getAttribute("data-dms-inline-reel-lock") === "true";
      if (!isLocked && fullHeightVids.length < 1) return;
      var cs = window.getComputedStyle ? window.getComputedStyle(el) : null;
      var isScrollable = cs && (cs.overflowY === "auto" || cs.overflowY === "scroll");
      if (!isLocked && (!isScrollable || el.scrollHeight <= el.clientHeight + 160)) return;

      // Ignore huge page wrappers that merely contain an inner locked reel scroller.
      if (!isLocked) {
        var innerMatch = Array.from(el.querySelectorAll("div, section")).some(function (child) {
          if (child === el) return false;
          var cv = child.querySelectorAll ? child.querySelectorAll("video") : [];
          if (cv.length < 2) return false;
          var ccs = window.getComputedStyle ? window.getComputedStyle(child) : null;
          return ccs && (ccs.overflowY === "auto" || ccs.overflowY === "scroll") &&
            child.scrollHeight > child.clientHeight + 160;
        });
        if (innerMatch) return;
      }

      el.setAttribute("data-dms-inline-reel-lock", "true");
      if (el.scrollTop !== 0) el.scrollTop = 0;
      if (!el.__dmsShieldReported) {
        el.__dmsShieldReported = true;
        reportShieldSave();
      }

      // Hide every slide/container after the very first shared Reel.
      var kids = el.children;
      if (kids && kids.length >= 2) {
        for (var i = 1; i < kids.length; i++) {
          kids[i].setAttribute("data-dms-reel-extra", "true");
          pauseVideosIn(kids[i]);
        }
      } else if (kids && kids.length === 1 && kids[0].children && kids[0].children.length >= 2) {
        var innerKids = kids[0].children;
        for (var j = 1; j < innerKids.length; j++) {
          innerKids[j].setAttribute("data-dms-reel-extra", "true");
          pauseVideosIn(innerKids[j]);
        }
      }

      // Belt-and-suspenders: also hide & pause any video after the first one
      // in case Instagram places them inside nested wrappers.
      for (var k = 1; k < vids.length; k++) {
        try {
          vids[k].muted = true;
          if (!vids[k].paused) vids[k].pause();
          vids[k].setAttribute("data-dms-reel-extra", "true");
        } catch (e) {}
      }

      if (!el.__dmsScrollLockBound) {
        el.__dmsScrollLockBound = true;
        el.addEventListener("scroll", function () {
          if (el.scrollTop !== 0) el.scrollTop = 0;
        }, { capture: true, passive: true });
      }
    });
  }

  function isAuthPath(path) {
    var normalized = normalizedPath(path).toLowerCase();
    return normalized === "/accounts/login" || normalized.indexOf("/accounts/login/") === 0 ||
      normalized === "/challenge" || normalized.indexOf("/challenge/") === 0 ||
      normalized === "/checkpoint" || normalized.indexOf("/checkpoint/") === 0 ||
      normalized === "/oauth" || normalized.indexOf("/oauth/") === 0 ||
      normalized === "/consent" || normalized.indexOf("/consent/") === 0;
  }

  function fetchStoriesTray(force) {
    if (!window.DeReelGuard || typeof window.DeReelGuard.reportStories !== "function") return;
    if (isAuthPath(location.pathname)) return;
    if (storiesFetchInFlight) return;
    var now = Date.now();
    if (!force && lastStoriesFetchAt > 0 && now - lastStoriesFetchAt < 15000) return;
    storiesFetchInFlight = true;
    lastStoriesFetchAt = now;

    fetch("https://www.instagram.com/api/v1/feed/reels_tray/", {
      method: "GET",
      credentials: "include",
      headers: {
        "X-IG-App-ID": "936619743392459",
        "X-Requested-With": "XMLHttpRequest"
      }
    }).then(function (resp) {
      if (!resp || !resp.ok) throw new Error("HTTP " + (resp ? resp.status : 0));
      return resp.json();
    }).then(function (data) {
      var tray = data && Array.isArray(data.tray) ? data.tray : [];
      var out = [];
      for (var i = 0; i < tray.length && out.length < 25; i++) {
        var entry = tray[i];
        var user = entry && entry.user;
        if (!user || !user.username) continue;
        var latest = Number(entry.latest_reel_media || 0);
        var seen = Number(entry.seen || 0);
        out.push({
          username: String(user.username),
          fullName: String(user.full_name || user.username),
          avatarUrl: String(user.profile_pic_url || ""),
          hasUnseen: latest > seen,
          isCloseFriends: Boolean(entry.has_besties_media)
        });
      }
      window.DeReelGuard.reportStories(JSON.stringify(out));
    }).catch(function () {
      // Leave previous tray intact on transient network failure.
    }).finally(function () {
      storiesFetchInFlight = false;
    });
  }

  window.__DM_ONLY_FETCH_STORIES__ = fetchStoriesTray;

  function applySearchContentFilter() {
    var root = document.documentElement;
    if (!root) return;
    var path = location.pathname;
    var searchActive = isPeopleSearchPath(path);
    var exploreActive = isExploreRootPath(path);
    var activityActive = isActivityPath(path);
    var profileActive = isProfilePagePath(path);

    setRootFlag(root, "data-dms-only-search", searchActive);
    setRootFlag(root, "data-dms-only-explore", exploreActive);
    setRootFlag(root, "data-dms-only-activity", activityActive);
    setRootFlag(root, "data-dms-only-profile", profileActive);

    document.querySelectorAll('[data-dms-search-filtered="true"]').forEach(function (item) {
      item.removeAttribute("data-dms-search-filtered");
    });

    var filteredCount = 0;
    if (searchActive || exploreActive || activityActive || profileActive) {
      document.querySelectorAll("a[href]").forEach(function (anchor) {
        try {
          var target = new URL(anchor.href, location.href);
          if (FEED_HOSTS.indexOf(target.hostname.toLowerCase()) === -1) return;
          if (!isSearchContentPath(target.pathname)) return;
          var card = anchor.closest('[role="gridcell"], article, [role="article"]') || anchor;
          markFiltered(card);
          filteredCount++;
        } catch (e) {}
      });

      if (searchActive || exploreActive || profileActive) {
        document.querySelectorAll("main video").forEach(function (video) {
          var card = video.closest('[role="gridcell"], article, [role="article"]') || video;
          markFiltered(card);
          filteredCount++;
        });
      }
    }

    if (exploreActive) {
      updateCalmBanner("Feed and Reels are hidden in Explore. Use Search to find people.");
    } else if (profileActive && filteredCount > 0) {
      updateCalmBanner("Posts and Reels grids are hidden to keep DeReel distraction-free.");
    } else {
      updateCalmBanner(null);
    }

    lockInlineDmReelScrollers();
    hideDuplicateInstagramBottomChrome();
    discoverOwnProfileUrl();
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

  function returnToDmConversation() {
    var target = dmReelOriginUrl || INBOX_URL;
    clearDmReelContext();
    location.replace(target);
  }

  function clearDmReelContext() {
    dmReelContextActive = false;
    lastDmReelUrl = null;
    dmReelOriginUrl = null;
    if (document.documentElement) document.documentElement.removeAttribute("data-dms-dm-reel");
    if (isDirectPath(location.pathname)) {
      try { if (window.DeReelGuard) window.DeReelGuard.clear(location.href); } catch (e) {}
    }
  }

  window.__DM_ONLY_PIN_DM_REEL__ = function (originUrl, reelUrl) {
    try {
      var origin = new URL(String(originUrl), location.href);
      var reel = new URL(String(reelUrl), location.href);
      if (!isDirectPath(origin.pathname) || !isIndividualReelPath(reel.pathname)) return;
      dmReelContextActive = true;
      dmReelOriginUrl = origin.href;
      lastDmReelUrl = reel.href;
      if (document.documentElement) document.documentElement.setAttribute("data-dms-dm-reel", "true");
      try { if (window.DeReelGuard) window.DeReelGuard.pin(origin.href, reel.href); } catch (e) {}
    } catch (e) {}
  };

  function routeTransitionBlocked(raw) {
    try {
      var target = new URL(String(raw), location.href);
      if (FEED_HOSTS.indexOf(target.hostname.toLowerCase()) === -1) return false;

      if (isDirectPath(lastRoutePath) && isIndividualReelPath(target.pathname)) {
        dmReelContextActive = true;
        dmReelOriginUrl = location.href;
        lastDmReelUrl = target.href;
        if (document.documentElement) document.documentElement.setAttribute("data-dms-dm-reel", "true");
        try { if (window.DeReelGuard) window.DeReelGuard.pin(dmReelOriginUrl, lastDmReelUrl); } catch (e) {}
        return false;
      }
      if (isIndividualReelPath(target.pathname)) {
        if (!dmReelContextActive) {
          reportShieldSave();
          goInbox();
          return true;
        }
        if (!sameIndividualReel(target.href, lastDmReelUrl)) {
          reportShieldSave();
          returnToDmConversation();
          return true;
        }
        lastDmReelUrl = target.href;
        return false;
      }
      if (dmReelContextActive && isFeedEscapePath(target.pathname)) {
        reportShieldSave();
        returnToDmConversation();
        return true;
      }
      if (isStoryPath(target.pathname) && isBlockedPath(lastRoutePath)) {
        var root = document.documentElement;
        if (root) root.setAttribute("data-dms-only-home", "true");
        reportShieldSave();
        goInbox();
        return true;
      }
      if (dmReelContextActive) clearDmReelContext();
      if (isBlockedUrl(target.href)) {
        reportShieldSave();
        goInbox();
        return true;
      }
      return false;
    } catch (e) {
      return false;
    }
  }

  function previousAllowedRouteIndex(startIndex) {
    for (var i = Math.min(startIndex, observedRouteIndex - 1); i >= 0; i--) {
      if (observedRoutes[i] && !isBlockedUrl(observedRoutes[i])) return i;
    }
    return -1;
  }

  function guardHistoryBack(delta) {
    if (delta >= 0) return false;
    var requestedIndex = observedRouteIndex + delta;
    var safeIndex = previousAllowedRouteIndex(requestedIndex);
    if (safeIndex >= 0) {
      originalHistoryGo.call(history, safeIndex - observedRouteIndex);
      return true;
    }
    var requestedUrl = observedRoutes[requestedIndex];
    if (isStoryPath(location.pathname) || (requestedUrl && isBlockedUrl(requestedUrl))) {
      location.replace(SAFE_BACK_URL);
      return true;
    }
    return false;
  }

  function updateRouteState() {
    var currentPath = location.pathname;
    if (isDirectPath(lastRoutePath) && isIndividualReelPath(currentPath)) {
      dmReelContextActive = true;
      dmReelOriginUrl = "https://www.instagram.com" + lastRoutePath;
      lastDmReelUrl = location.href;
      if (document.documentElement) document.documentElement.setAttribute("data-dms-dm-reel", "true");
      try { if (window.DeReelGuard) window.DeReelGuard.pin(dmReelOriginUrl, lastDmReelUrl); } catch (e) {}
    } else if (dmReelContextActive && isIndividualReelPath(currentPath)) {
      if (!sameIndividualReel(location.href, lastDmReelUrl)) {
        returnToDmConversation();
        return;
      }
      lastDmReelUrl = location.href;
    } else if (dmReelContextActive && isFeedEscapePath(currentPath)) {
      returnToDmConversation();
      return;
    } else if (dmReelContextActive) {
      clearDmReelContext();
    }
    lastRoutePath = currentPath;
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

  var filterPending = false;
  function scheduleContentFilter() {
    if (filterPending) return;
    filterPending = true;
    setTimeout(function () {
      filterPending = false;
      installStyle();
      applySearchContentFilter();
    }, 120);
  }

  if (document.documentElement) {
    new MutationObserver(scheduleContentFilter).observe(
      document.documentElement,
      { childList: true, subtree: true }
    );
  }

  function guardLocation() {
    if (dmReelContextActive && isIndividualReelPath(location.pathname) &&
        !sameIndividualReel(location.href, lastDmReelUrl)) {
      returnToDmConversation();
      return;
    }
    if (dmReelContextActive && isFeedEscapePath(location.pathname)) {
      returnToDmConversation();
      return;
    }
    if (isBlockedUrl(location.href)) goInbox();
  }

  function applyShield() {
    updateRouteState();
    installStyle();

    var root = document.documentElement;
    var homeValue = isBlockedUrl(location.href) ? "true" : null;
    if (root && root.getAttribute("data-dms-only-home") !== homeValue) {
      if (homeValue) root.setAttribute("data-dms-only-home", homeValue);
      else root.removeAttribute("data-dms-only-home");
    }

    applySearchContentFilter();
    guardLocation();
  }

  function scheduleApply() {
    if (typeof queueMicrotask === "function") queueMicrotask(applyShield);
    else setTimeout(applyShield, 0);
  }

  var originalHistoryGo = history.go;
  var originalHistoryBack = history.back;
  ["pushState", "replaceState"].forEach(function (name) {
    var original = history[name];
    history[name] = function (state, title, url) {
      var targetUrl = null;
      if (url !== undefined && url !== null) {
        targetUrl = new URL(String(url), location.href).href;
        if (routeTransitionBlocked(targetUrl)) return;
      }
      var result = original.apply(this, arguments);
      if (targetUrl !== null) {
        if (name === "pushState") {
          observedRoutes = observedRoutes.slice(0, observedRouteIndex + 1);
          observedRoutes.push(targetUrl);
          observedRouteIndex = observedRoutes.length - 1;
        } else {
          observedRoutes[observedRouteIndex] = targetUrl;
        }
      }
      scheduleApply();
      return result;
    };
  });

  try {
    var initialReferrer = new URL(document.referrer);
    if (FEED_HOSTS.indexOf(initialReferrer.hostname.toLowerCase()) !== -1 &&
        !isBlockedUrl(initialReferrer.href)) {
      observedRoutes.unshift(initialReferrer.href);
      observedRouteIndex = 1;
    }
  } catch (e) {}

  history.go = function (delta) {
    var steps = Number(delta);
    if (steps < 0 && guardHistoryBack(steps)) return;
    return originalHistoryGo.apply(this, arguments);
  };
  history.back = function () {
    if (guardHistoryBack(-1)) return;
    return originalHistoryBack.apply(this, arguments);
  };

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

  // Also guard inline DM Reel overlays (where URL stays /direct/t/<id>/ while
  // Instagram mounts a multi-video vertical scroller right over the chat).
  var inlineReelTouchStart = null;

  document.addEventListener("touchstart", function (event) {
    if (!isInlineReelLockedElement(event.target) ||
        !event.touches || event.touches.length !== 1) {
      inlineReelTouchStart = null;
    } else {
      inlineReelTouchStart = {
        x: event.touches[0].clientX,
        y: event.touches[0].clientY
      };
    }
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
    if (inlineReelTouchStart && event.touches && event.touches.length === 1) {
      var idx = event.touches[0].clientX - inlineReelTouchStart.x;
      var idy = event.touches[0].clientY - inlineReelTouchStart.y;
      if (Math.abs(idy) >= 8 && Math.abs(idy) > Math.abs(idx)) {
        if (event.cancelable) event.preventDefault();
        event.stopPropagation();
        event.stopImmediatePropagation();
        var locked = event.target && event.target.closest
          ? event.target.closest('[data-dms-inline-reel-lock="true"]')
          : null;
        if (locked && locked.scrollTop !== 0) locked.scrollTop = 0;
        reportShieldSave();
        return;
      }
    }
    if (!dmReelContextActive || !isIndividualReelPath(location.pathname) ||
        !dmReelTouchStart || !event.touches || event.touches.length !== 1) return;
    var dx = event.touches[0].clientX - dmReelTouchStart.x;
    var dy = event.touches[0].clientY - dmReelTouchStart.y;
    if (Math.abs(dy) < 22 || Math.abs(dy) <= Math.abs(dx)) return;
    if (event.cancelable) event.preventDefault();
    event.stopPropagation();
    event.stopImmediatePropagation();
    reportShieldSave();
    returnToDmConversation();
  }, { capture: true, passive: false });

  window.addEventListener("wheel", function (event) {
    if (isInlineReelLockedElement(event.target) &&
        Math.abs(event.deltaY) > Math.abs(event.deltaX)) {
      if (event.cancelable) event.preventDefault();
      event.stopPropagation();
      event.stopImmediatePropagation();
      reportShieldSave();
      return;
    }
    if (!dmReelContextActive || !isIndividualReelPath(location.pathname) ||
        Math.abs(event.deltaY) <= Math.abs(event.deltaX)) return;
    if (event.cancelable) event.preventDefault();
    event.stopPropagation();
    event.stopImmediatePropagation();
    reportShieldSave();
    returnToDmConversation();
  }, { capture: true, passive: false });

  document.addEventListener("touchend", function () {
    dmReelTouchStart = null;
    inlineReelTouchStart = null;
  }, true);

  document.addEventListener("touchcancel", function () {
    dmReelTouchStart = null;
    inlineReelTouchStart = null;
  }, true);

  window.addEventListener("popstate", function () {
    var currentUrl = location.href;
    var previousIndex = observedRoutes.lastIndexOf(currentUrl);
    if (previousIndex >= 0) observedRouteIndex = previousIndex;
    else {
      observedRoutes = observedRoutes.slice(0, observedRouteIndex + 1);
      observedRoutes.push(currentUrl);
      observedRouteIndex = observedRoutes.length - 1;
    }
    if (isBlockedUrl(currentUrl)) {
      reportShieldSave();
      var root = document.documentElement;
      if (root) root.setAttribute("data-dms-only-home", "true");
      location.replace(SAFE_BACK_URL);
      return;
    }
    applyShield();
  }, true);
  window.addEventListener("hashchange", applyShield);
  window.addEventListener("pageshow", applyShield);

  window.__DM_ONLY_APPLY__ = applyShield;
  window.__DM_ONLY_SHIELD__ = true;

  applyShield();
  setTimeout(function () { fetchStoriesTray(false); }, 600);
})();
"""
}
