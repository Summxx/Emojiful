package com.gtnewhorizons.emojiful;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.gtnewhorizons.emojiful.api.Emoji;

public class Constants {

    public static final String MOD_ID = "emojiful";
    public static final String MOD_NAME = "Emojiful";
    public static final Logger LOG = LogManager.getLogger(MOD_NAME);

    public static final Map<String, List<Emoji>> EMOJI_MAP = new HashMap<>();
    public static final List<Emoji> EMOJI_LIST = new ArrayList<>();
    public static boolean error = false;
}
