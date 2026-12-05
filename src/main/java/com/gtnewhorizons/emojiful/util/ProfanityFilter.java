package com.gtnewhorizons.emojiful.util;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.FileUtils;

import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.EmojifulConfig;

import cpw.mods.fml.common.Loader;

public class ProfanityFilter {

    private static final String WORD_LIST_URL = "https://docs.google.com/spreadsheets/d/1Ufoero85kpr4caXLLaPpcgwB4tX44GgoGJ4F-bVfdI8/export?format=csv";
    private static final String CACHE_NAME = "profanity.csv";

    static final Map<String, String[]> words = new HashMap<>();

    static int largestWordLength = 0;

    private static String source = "unavailable";

    public static void loadConfigs() {
        loadConfigs(false);
    }

    /**
     * @param refresh true to download the word list again, false to use the cached copy when there is one
     */
    public static void loadConfigs(boolean refresh) {
        File custom = getConfiguredFile();
        if (custom != null) {
            if (custom.isFile()) {
                parse(custom, "local file");
            } else {
                clear("local file missing");
                Constants.LOG.warn(
                        "The profanity word list set in the config does not exist at " + custom.getAbsolutePath());
            }
            return;
        }
        File cache = getCacheFile();
        if (!EmojifulConfig.downloadWordList()) {
            if (cache.isFile()) {
                parse(cache, "cached list");
            } else {
                clear("no word list available");
                Constants.LOG.info(
                        "The word list download is disabled and there is no cached copy at " + cache.getAbsolutePath());
            }
            return;
        }
        if (!refresh && cache.isFile()) {
            parse(cache, "cached list");
            return;
        }
        if (download(cache)) {
            parse(cache, "downloaded list");
            return;
        }
        if (cache.isFile()) {
            Constants.LOG.warn("Could not refresh the profanity word list, using the cached copy");
            parse(cache, "cached list");
            return;
        }
        clear("no word list available");
        Constants.LOG.warn("No profanity word list available, the filter stays inactive");
    }

    /**
     * @return a short description of the loaded word list, for the startup log
     */
    public static String describe() {
        if (!EmojifulConfig.getProfanityFilter()) {
            return "disabled";
        }
        if (words.isEmpty()) {
            return source;
        }
        return words.size() + " words from " + source;
    }

    private static void clear(String reason) {
        words.clear();
        largestWordLength = 0;
        source = reason;
    }

    private static File getConfiguredFile() {
        String configured = EmojifulConfig.getWordListPath();
        if (configured == null || configured.trim().isEmpty()) {
            return null;
        }
        File file = new File(configured.trim());
        return file.isAbsolute() ? file : new File(Loader.instance().getConfigDir(), configured.trim());
    }

    private static File getCacheFile() {
        File directory = new File(Loader.instance().getConfigDir(), Constants.MOD_ID);
        if (!directory.isDirectory()) {
            directory.mkdirs();
        }
        return new File(directory, CACHE_NAME);
    }

    private static boolean download(File cache) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(WORD_LIST_URL).openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(20000);
            connection.connect();
            if (connection.getResponseCode() / 100 != 2) {
                Constants.LOG
                        .warn("Unexpected response " + connection.getResponseCode() + " for the profanity word list");
                return false;
            }
            FileUtils.copyInputStreamToFile(connection.getInputStream(), cache);
            return true;
        } catch (IOException e) {
            Constants.LOG.warn("Could not download the profanity word list", e);
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static void parse(File file, String label) {
        clear(label);
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            int counter = 0;
            while ((line = reader.readLine()) != null) {
                counter++;
                try {
                    String[] content = line.split(",");
                    if (content.length == 0) {
                        continue;
                    }
                    String word = content[0];
                    String[] ignored = new String[] {};
                    if (content.length > 1) {
                        ignored = content[1].split("_");
                    }
                    if (word.length() > largestWordLength) {
                        largestWordLength = word.length();
                    }
                    words.put(word.replaceAll(" ", ""), ignored);
                } catch (Exception e) {
                    Constants.LOG.error("An exception was caught while reading a filtered word!", e);
                }
            }
            Constants.LOG.info("Loaded " + counter + " words to filter out from " + file.getName());
        } catch (IOException e) {
            Constants.LOG.error("Could not read the profanity word list at " + file.getAbsolutePath(), e);
        }
    }

    public static ArrayList<String> badWordsFound(String input) {
        if (input == null) {
            return new ArrayList<>();
        }
        ArrayList<String> badWords = new ArrayList<>();
        for (final String word : input.split(" ")) {
            for (int start = 0; start < word.length(); ++start) {
                for (int offset = 1; offset < word.length() + 1 - start && offset < largestWordLength; ++offset) {
                    String wordToCheck = word.substring(start, start + offset);
                    wordToCheck = wordToCheck.replaceAll("1", "i").replaceAll("!", "i").replaceAll("3", "e")
                            .replaceAll("4", "a").replaceAll("@", "a").replaceAll("5", "s").replaceAll("7", "t")
                            .replaceAll("0", "o").replaceAll("9", "g");
                    wordToCheck = wordToCheck.toLowerCase().replaceAll("[^a-zA-Z]", "");
                    if (words.containsKey(wordToCheck)) {
                        String[] ignored = words.get(wordToCheck);
                        boolean ignore = false;
                        for (String ignoreCheck : ignored) {
                            if (input.contains(ignoreCheck)) {
                                ignore = true;
                                break;
                            }
                        }
                        if (!ignore) {
                            badWords.add(word.substring(start, start + offset));
                        }
                    }
                }
            }
        }
        return badWords;
    }

    public static String filterText(String input) {
        List<String> badWords = badWordsFound(input);
        if (badWords.size() > 0) {
            for (String badWord : badWords) {
                input = input.replaceAll(EmojiUtil.cleanStringForRegex(badWord), EmojifulConfig.getReplacementString());
            }
        }
        return input;
    }
}
