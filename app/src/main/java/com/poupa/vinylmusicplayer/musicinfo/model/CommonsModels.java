package com.poupa.vinylmusicplayer.musicinfo.model;

import androidx.annotation.Nullable;

import java.util.List;
import java.util.Map;

/** JSON of the Action API of Wikimedia Commons (query, prop=imageinfo, formatversion=2), only the fields we use */
public final class CommonsModels {
    private CommonsModels() {}

    public static class Query {
        @Nullable public Body query;
    }

    public static class Body {
        @Nullable public List<Page> pages;
    }

    public static class Page {
        public String title;
        public boolean missing;
        @Nullable public List<ImageInfo> imageinfo;
    }

    public static class ImageInfo {
        /** Scaled to the width asked with iiurlwidth */
        public String thumburl;
        public String url;
        public String descriptionurl;
        /** Artist (HTML), LicenseShortName, LicenseUrl */
        @Nullable public Map<String, MetaValue> extmetadata;
    }

    public static class MetaValue {
        public String value;
    }
}
