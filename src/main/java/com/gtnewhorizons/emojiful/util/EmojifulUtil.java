package com.gtnewhorizons.emojiful.util;

import java.io.IOException;
import java.io.StringReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

import com.esotericsoftware.yamlbeans.YamlException;
import com.esotericsoftware.yamlbeans.YamlReader;
import com.google.common.collect.Lists;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.api.Emoji;

public class EmojifulUtil {

    public static String readStringFromURL(String requestURL) {
        try {
            try (Scanner scanner = new Scanner(new URL(requestURL).openStream(), StandardCharsets.UTF_8.name())) {
                scanner.useDelimiter("\\A");
                return scanner.hasNext() ? scanner.next() : "";
            }
        } catch (IOException e) {
            Constants.LOG.warn("Could not read " + requestURL, e);
        }
        return "";
    }

    public static JsonElement readJsonFromUrl(String url) {
        return new JsonParser().parse(readStringFromURL(url));
    }

    public static List<Emoji> readCategory(String cat) throws YamlException {
        YamlReader categoryReader = new YamlReader(
                new StringReader(
                        readStringFromURL(
                                "https://raw.githubusercontent.com/InnovativeOnlineIndustries/emojiful-assets/master/"
                                        + cat)));
        return Lists.newArrayList(categoryReader.read(Emoji[].class));
    }
}
