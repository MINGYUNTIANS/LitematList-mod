package com.litematlist.util;

//#if MC != 11701
import net.minecraft.network.chat.Component;
//#else
//$$ import net.minecraft.network.chat.TranslatableComponent;
//#endif

import java.text.MessageFormat;

/**
 * 国际化工具类，用于按钮和界面文本的翻译。
 */
public class I18n {
    public static String tr(String key, Object... args) {
//#if MC >= 11904 && MC < 260102
        String template = Component.translatable(key).getString();
//#elseif MC == 11701
        //$$ String template = new TranslatableComponent(key).getString();
//#endif
//#if MC < 260102
        if (args.length == 0) {
            return template;
        }
        return MessageFormat.format(template, args);
//#else
        //$$ String pattern = Component.translatable(key).getString();
        //$$ if (args.length > 0) {
            //$$ return MessageFormat.format(pattern, args);
        //$$ }
        //$$ return pattern;
//#endif
    }
}
