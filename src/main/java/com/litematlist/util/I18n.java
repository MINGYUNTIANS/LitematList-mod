package com.litematlist.util;

//#if MC >= 11904
import net.minecraft.network.chat.Component;
//#else
//$$ import net.minecraft.network.chat.TranslatableComponent;
//#endif

import java.text.MessageFormat;

//#if MC < 260102
/**
 * 国际化工具类，用于按钮和界面文本的翻译。
 */
//#else
//$$ /**
 //$$ * 国际化工具类，用于按钮和界面文本的翻译。
 //$$ * 使用 MessageFormat 支持 {0}, {1} 等占位符。
 //$$ */
//#endif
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
