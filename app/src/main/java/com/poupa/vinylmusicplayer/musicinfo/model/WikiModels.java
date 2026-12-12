package com.poupa.vinylmusicplayer.musicinfo.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import com.google.gson.JsonElement;

import java.util.List;
import java.util.Map;

/** JSON of Wikidata (wbgetentities) and of the Wikipedia REST API (page summary), only the fields we use */
public final class WikiModels {
    private WikiModels() {}

    public static class Entities {
        @Nullable public Map<String, Entity> entities;
    }

    public static class Entity {
        /** Pages of the item in the Wikipedia of each language, by site, e.g. "itwiki" */
        @Nullable public Map<String, Sitelink> sitelinks;
    }

    public static class Sitelink {
        public String site;
        public String title;
    }

    public static class Summary {
        /** "standard" for an article, "disambiguation" for a page listing homonyms */
        public String type;
        public String title;
        public String extract;
        @SerializedName("content_urls")
        @Nullable public ContentUrls contentUrls;
    }

    public static class ContentUrls {
        @Nullable public PageUrl desktop;
    }

    public static class PageUrl {
        public String page;
    }

    /** wbgetclaims: the statements of one property, here P18 (image) */
    public static class Claims {
        @Nullable public Map<String, List<Claim>> claims;
    }

    public static class Claim {
        @Nullable public Snak mainsnak;
    }

    public static class Snak {
        @Nullable public DataValue datavalue;
    }

    public static class DataValue {
        /** For P18, the name of the file on Wikimedia Commons, without "File:"; other properties have objects */
        @Nullable public JsonElement value;
    }
}
