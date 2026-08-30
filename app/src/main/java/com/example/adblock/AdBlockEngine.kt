package com.example.adblock

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.util.Locale

object AdBlockEngine {

    // Comprehensive list of ad server, tracker, and telemetric domains
    private val blockedDomains: Set<String> = hashSetOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "admob.com",
        "adnxs.com",
        "criteo.com",
        "criteo.net",
        "outbrain.com",
        "taboola.com",
        "popads.net",
        "popcash.net",
        "adcolony.com",
        "unityads.unity3d.com",
        "applovin.com",
        "vungle.com",
        "scorecardresearch.com",
        "quantserve.com",
        "zemanta.com",
        "adroll.com",
        "pubmatic.com",
        "rubiconproject.com",
        "moatads.com",
        "amazon-adsystem.com",
        "bidswitch.net",
        "openx.net",
        "smartadserver.com",
        "media.net",
        "inmobi.com",
        "ironsrc.com",
        "chartbeat.com",
        "hotjar.com",
        "clarity.ms",
        "ad-delivery.net",
        "adsystem.com",
        "yieldmo.com",
        "mgid.com",
        "revcontent.com",
        "adtechus.com",
        "adition.com",
        "adserver.com",
        "propellerads.com",
        "adsterra.com",
        "exoclick.com",
        "trafficjunky.com",
        "serving-sys.com",
        "fastclick.net",
        "adsrvr.org",
        "advertising.com",
        "adfox.ru",
        "aniview.com",
        "contextweb.com",
        "exponential.com",
        "casalemedia.com",
        "sovrn.com",
        "undertone.com",
        "zergnet.com",
        "tracking.klickly.com",
        "analytics.twitter.com",
        "ads-twitter.com",
        "adservice.google.ca",
        "adservice.google.com.br",
        "ads.youtube.com"
    )

    private val adUrlKeywords = listOf(
        "/ads/",
        "/ad-banner/",
        "/banner_ad/",
        "/pagead/",
        "/adclick.",
        "ad_type=",
        "ad_unit=",
        "/advertisement/",
        "/adserver/",
        "doubleclick",
        "googlesyndication",
        "popunder",
        "pop-up-ad",
        "banner-rotator",
        "ad-tracking",
        "/popads."
    )

    // CSS cosmetic filtering injection script
    const val COSMETIC_FILTER_JS: String = """
        (function() {
            var css = `
                .ad, .ads, .adsbox, .ad-banner, .advertisement, 
                .ad-container, .sponsored, .sponsored-post,
                [id^="google_ads_"], iframe[id^="google_ads_"],
                [class*="banner-ad"], [id*="banner-ad"],
                .taboola, .outbrain, .trc_related_container,
                .mgid, .revcontent, .zergnet,
                [class*="ad_wrapper"], [id*="ad_wrapper"],
                .ytp-ad-module, .video-ads,
                [aria-label*="advertisement" i],
                [aria-label*="anúncio" i],
                .pub_300x250, .pub_728x90, .ad-slot
                { display: none !important; visibility: hidden !important; height: 0 !important; max-height: 0 !important; opacity: 0 !important; pointer-events: none !important; }
            `;
            var style = document.createElement('style');
            style.type = 'text/css';
            style.appendChild(document.createTextNode(css));
            document.head.appendChild(style);

            // Mutation observer to remove dynamically added ad nodes
            var observer = new MutationObserver(function(mutations) {
                var adElements = document.querySelectorAll('.ad, .ads, [id^="google_ads_"], iframe[src*="doubleclick"], .advertisement, .taboola, .outbrain');
                adElements.forEach(function(el) {
                    if (el && el.parentNode) {
                        el.style.display = 'none';
                    }
                });
            });
            if (document.body) {
                observer.observe(document.body, { childList: true, subtree: true });
            }
        })();
    """

    fun isAdOrTracker(url: String?, adBlockEnabled: Boolean, trackerBlockEnabled: Boolean): Boolean {
        if (!adBlockEnabled || url.isNullOrBlank()) return false

        try {
            val uri = Uri.parse(url)
            val host = uri.host?.lowercase(Locale.ROOT) ?: return false

            // Check host or any subdomains
            for (domain in blockedDomains) {
                if (host == domain || host.endsWith(".$domain")) {
                    return true
                }
            }

            if (trackerBlockEnabled) {
                val lowerUrl = url.lowercase(Locale.ROOT)
                for (kw in adUrlKeywords) {
                    if (lowerUrl.contains(kw)) {
                        return true
                    }
                }
            }
        } catch (_: Exception) {
            // In case of malformed URLs
        }

        return false
    }

    fun createDummyBlockedResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }
}
