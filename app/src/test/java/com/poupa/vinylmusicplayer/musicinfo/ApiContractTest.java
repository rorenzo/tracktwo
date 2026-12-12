package com.poupa.vinylmusicplayer.musicinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import retrofit2.http.GET;
import retrofit2.http.Query;
import retrofit2.http.Url;

/**
 * Contracts of the HTTP APIs used by TrackTwo (VER-005, IF-02…IF-09): each OpenAPI file is valid in its form, and
 * every call the code makes, through a Retrofit interface or a URL it builds, is an operation of its contract with
 * the same path and query parameters, the literal values allowed by the contract.
 */
public class ApiContractTest {
    private static final Path CONTRACTS = Paths.get("..", "docs", "progetto", "interfacce");
    private static final String[] CONTRACT_NAMES = {
            "musicbrainz", "listenbrainz", "wikidata", "wikipedia", "coverartarchive", "lrclib", "commons"};

    /** Retrofit interface → its contract and the base URL it is created with in MusicInfoRepository */
    private static final Object[][] RETROFIT = {
            {MusicInfoServices.MusicBrainz.class, "musicbrainz", MusicInfoServices.MUSICBRAINZ_URL},
            {MusicInfoServices.ListenBrainz.class, "listenbrainz", MusicInfoServices.LISTENBRAINZ_URL},
            {MusicInfoServices.Wikidata.class, "wikidata", MusicInfoServices.WIKIDATA_URL},
            {MusicInfoServices.Commons.class, "commons", MusicInfoServices.COMMONS_URL},
            {MusicInfoServices.Lrclib.class, "lrclib", MusicInfoServices.LRCLIB_URL},
    };

    private static JsonObject contract(final String name) throws IOException {
        final Path file = CONTRACTS.resolve(name + ".openapi.yaml");
        // Written in JSON syntax, which is valid YAML (README, adaptations)
        return JsonParser.parseString(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    public void everyContractIsAValidOpenApiDocument() throws IOException {
        for (final String name : CONTRACT_NAMES) {
            final JsonObject doc = contract(name);
            assertTrue(name + ": openapi 3.x", doc.get("openapi").getAsString().startsWith("3."));
            assertFalse(name + ": info.version", doc.getAsJsonObject("info").get("version").getAsString().isEmpty());
            assertTrue(name + ": servers", doc.getAsJsonArray("servers").size() > 0);
            assertNotNull(name + ": security declared", doc.get("security"));
            final JsonObject paths = doc.getAsJsonObject("paths");
            assertTrue(name + ": paths", paths.size() > 0);
            for (final Map.Entry<String, JsonElement> path : paths.entrySet()) {
                assertTrue(name + ": path starts with /", path.getKey().startsWith("/"));
                for (final Map.Entry<String, JsonElement> op : path.getValue().getAsJsonObject().entrySet()) {
                    final JsonObject operation = op.getValue().getAsJsonObject();
                    assertTrue(name + " " + path.getKey() + ": responses", operation.getAsJsonObject("responses").size() > 0);
                    for (final JsonElement p : parameters(operation)) {
                        final JsonObject parameter = p.getAsJsonObject();
                        assertNotNull(name + ": parameter name", parameter.get("name"));
                        assertTrue(name + ": parameter in", parameter.get("in").getAsString().matches("query|path|header"));
                        assertNotNull(name + ": parameter schema", parameter.get("schema"));
                        if ("path".equals(parameter.get("in").getAsString())) {
                            assertTrue(name + ": path parameter in the template", path.getKey().contains("{" + parameter.get("name").getAsString() + "}"));
                        }
                    }
                }
            }
        }
    }

    @Test
    public void everyRetrofitCallIsAnOperationOfItsContract() throws IOException {
        int checked = 0;
        for (final Object[] row : RETROFIT) {
            final Class<?> service = (Class<?>) row[0];
            final JsonObject doc = contract((String) row[1]);
            for (final Method method : service.getDeclaredMethods()) {
                final GET get = method.getAnnotation(GET.class);
                assertNotNull(service.getSimpleName() + "." + method.getName() + " is a GET", get);
                final String[] pathAndQuery = get.value().split("\\?", 2);
                final Map<String, String> literal = (pathAndQuery.length > 1) ? query(pathAndQuery[1]) : new LinkedHashMap<>();
                final Map<String, String> queried = new LinkedHashMap<>(literal);
                for (final Annotation[] annotations : method.getParameterAnnotations()) {
                    for (final Annotation annotation : annotations) {
                        if (annotation instanceof Query) {queried.put(((Query) annotation).value(), null);}
                        assertFalse("no @Url in " + service.getSimpleName(), annotation instanceof Url);
                    }
                }
                final String where = service.getSimpleName() + "." + method.getName();
                checkCall(where, doc, row[2] + pathAndQuery[0], queried);
                checked++;
            }
        }
        assertTrue("calls checked", checked >= 11);
    }

    /** The calls of Wikidata, Wikipedia and the Cover Art Archive whose URL is built by MusicInfoLookup */
    @Test
    public void everyBuiltUrlIsAnOperationOfItsContract() throws IOException {
        checkUrl("wikidata", MusicInfoLookup.wikidataSitelinksUrl("Q42", "it"));
        checkUrl("wikipedia", MusicInfoLookup.wikipediaSummaryUrl("it", "Pinguini Tattici Nucleari"));
        checkUrl("coverartarchive", MusicInfoLookup.coverArtUrl("0b2fd4c1-4b8c-4e2d-9a4f-1d3b7b2f6a10"));
    }

    private static void checkUrl(final String contractName, final String url) throws IOException {
        final URI uri = URI.create(url);
        final String base = uri.getScheme() + "://" + uri.getRawAuthority() + uri.getRawPath();
        checkCall(url, contract(contractName), base, (uri.getRawQuery() == null) ? new LinkedHashMap<>() : query(uri.getRawQuery()));
    }

    /**
     * @param fullPath the URL without query, with Retrofit placeholders {name} or with real values
     * @param queried  the query parameters sent: name → literal value, or null when the caller gives it
     */
    private static void checkCall(final String where, final JsonObject doc, final String fullPath, final Map<String, String> queried) {
        JsonObject operation = null;
        for (final JsonElement server : doc.getAsJsonArray("servers")) {
            final String serverPattern = templateToRegex(server.getAsJsonObject().get("url").getAsString());
            for (final Map.Entry<String, JsonElement> path : doc.getAsJsonObject("paths").entrySet()) {
                if (fullPath.matches(serverPattern + templateToRegex(path.getKey()))) {
                    operation = path.getValue().getAsJsonObject().getAsJsonObject("get");
                }
            }
        }
        assertNotNull(where + ": no GET operation of the contract for " + fullPath, operation);
        final Map<String, JsonObject> declared = new HashMap<>();
        for (final JsonElement p : parameters(operation)) {
            final JsonObject parameter = p.getAsJsonObject();
            if ("query".equals(parameter.get("in").getAsString())) {declared.put(parameter.get("name").getAsString(), parameter);}
        }
        for (final Map.Entry<String, String> sent : queried.entrySet()) {
            final JsonObject parameter = declared.get(sent.getKey());
            if (parameter == null) {fail(where + ": query parameter " + sent.getKey() + " not in the contract");}
            final JsonArray allowed = parameter.getAsJsonObject("schema").getAsJsonArray("enum");
            if ((sent.getValue() != null) && (allowed != null)) {
                boolean ok = false;
                for (final JsonElement value : allowed) {ok |= value.getAsString().equals(sent.getValue());}
                assertTrue(where + ": " + sent.getKey() + "=" + sent.getValue() + " not allowed by the contract", ok);
            }
        }
        for (final JsonObject parameter : declared.values()) {
            final boolean required = parameter.has("required") && parameter.get("required").getAsBoolean();
            if (required) {
                assertTrue(where + ": required parameter " + parameter.get("name").getAsString() + " not sent",
                        queried.containsKey(parameter.get("name").getAsString()));
            }
        }
    }

    private static JsonArray parameters(final JsonObject operation) {
        return operation.has("parameters") ? operation.getAsJsonArray("parameters") : new JsonArray();
    }

    /** "https://{lang}.wikipedia.org/x/{title}" → a regex where each {…} is one segment and the rest is literal */
    private static String templateToRegex(final String template) {
        final StringBuilder regex = new StringBuilder();
        final Matcher matcher = Pattern.compile("\\{[^}]+}").matcher(template);
        int last = 0;
        while (matcher.find()) {
            regex.append(Pattern.quote(template.substring(last, matcher.start()))).append("[^/]+");
            last = matcher.end();
        }
        return regex.append(Pattern.quote(template.substring(last))).toString();
    }

    private static Map<String, String> query(final String rawQuery) {
        final Map<String, String> result = new LinkedHashMap<>();
        for (final String pair : rawQuery.split("&")) {
            if (pair.isEmpty()) {continue;}
            final String[] kv = pair.split("=", 2);
            // Retrofit sends a literal "+" as is: MusicBrainz reads it as the separator of the inc values
            result.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    (kv.length > 1) ? URLDecoder.decode(kv[1].replace("+", "%2B"), StandardCharsets.UTF_8) : "");
        }
        return result;
    }

    @Test
    public void theTemplateMatchingIsStrict() {
        assertTrue("https://it.wikipedia.org/api/rest_v1/page/summary/X".matches(
                templateToRegex("https://{lang}.wikipedia.org/api/rest_v1") + templateToRegex("/page/summary/{title}")));
        assertFalse("https://it.wikipedia.org/api/rest_v1/page/summary/X/extra".matches(
                templateToRegex("https://{lang}.wikipedia.org/api/rest_v1") + templateToRegex("/page/summary/{title}")));
        assertEquals("a+b", query("inc=a+b").get("inc"));
    }
}
