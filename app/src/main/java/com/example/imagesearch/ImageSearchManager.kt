package com.example.imagesearch

import java.net.URLEncoder

data class ExtractedImage(
    val url: String,
    val alt: String = "",
    val width: Int = 0,
    val height: Int = 0
)

enum class ImageSearchEngine(val displayName: String, val searchUrlTemplate: String) {
    GOOGLE_IMAGES("Google Imagens", "https://www.google.com/search?tbm=isch&q=%s"),
    UNSPLASH("Unsplash HD", "https://unsplash.com/s/photos/%s"),
    BING_IMAGES("Bing Imagens", "https://www.bing.com/images/search?q=%s"),
    DUCKDUCKGO_IMAGES("DuckDuckGo", "https://duckduckgo.com/?iax=images&ia=images&q=%s"),
    PINTEREST("Pinterest", "https://www.pinterest.com/search/pins/?q=%s");

    fun buildSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query, "UTF-8")
        return String.format(searchUrlTemplate, encoded)
    }
}

object ImageSearchManager {

    val quickImageCategories = listOf(
        "Papéis de Parede 4K" to "4k wallpapers ultra hd",
        "Natureza & Paisagens" to "nature landscapes 4k",
        "Arte Cyberpunk" to "cyberpunk futuristic art",
        "Arquitetura Moderna" to "modern architecture design",
        "Animais & Pets" to "cute animals wildlife photography",
        "Tecnologia & IA" to "artificial intelligence technology",
        "Minimalista" to "minimalist aesthetic wallpaper",
        "Texturas & Abstrato" to "abstract fluid gradient background"
    )

    // JavaScript to extract all unique visible images from the current webpage
    const val EXTRACT_IMAGES_JS: String = """
        (function() {
            var images = [];
            var seen = new Set();

            // 1. Scan <img> tags
            var imgElements = document.getElementsByTagName('img');
            for (var i = 0; i < imgElements.length; i++) {
                var el = imgElements[i];
                var src = el.currentSrc || el.src || el.getAttribute('data-src') || el.getAttribute('data-original');
                if (src && src.startsWith('http') && !seen.has(src)) {
                    var w = el.naturalWidth || el.width || 0;
                    var h = el.naturalHeight || el.height || 0;
                    // Filter out 1x1 tracking pixels
                    if (w > 30 || h > 30 || (w === 0 && h === 0)) {
                        seen.add(src);
                        images.push({
                            url: src,
                            alt: el.alt || el.title || '',
                            width: w,
                            height: h
                        });
                    }
                }
            }

            // 2. Scan background images in containers
            var allElements = document.querySelectorAll('div, section, header, a, span');
            for (var j = 0; j < Math.min(allElements.length, 100); j++) {
                var bg = window.getComputedStyle(allElements[j]).backgroundImage;
                if (bg && bg.startsWith('url(')) {
                    var cleanUrl = bg.slice(4, -1).replace(/["']/g, "");
                    if (cleanUrl.startsWith('http') && !seen.has(cleanUrl)) {
                        seen.add(cleanUrl);
                        images.push({
                            url: cleanUrl,
                            alt: 'Imagem de fundo',
                            width: 0,
                            height: 0
                        });
                    }
                }
            }

            return JSON.stringify(images);
        })();
    """

    fun buildReverseSearchUrl(imageUrl: String): String {
        val encoded = URLEncoder.encode(imageUrl, "UTF-8")
        return "https://lens.google.com/uploadbyurl?url=$encoded"
    }
}
