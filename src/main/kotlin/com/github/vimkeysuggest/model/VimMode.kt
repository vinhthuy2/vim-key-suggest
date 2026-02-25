package com.github.vimkeysuggest.model

enum class VimMode(val displayName: String) {
    NORMAL("NORMAL"),
    VISUAL("VISUAL"),
    VISUAL_LINE("V-LINE"),
    VISUAL_BLOCK("V-BLOCK"),
    INSERT("INSERT"),
    COMMAND_LINE("COMMAND"),
    OPERATOR_PENDING("OP-PENDING"),
    REPLACE("REPLACE");
}
