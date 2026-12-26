//#if MC >= 260102
//$$ package com.litematlist.preview;
//$$
//#endif
//#if MC >= 260102 && MC < 260300
//$$ /**
 //$$ * 26.x 键盘常量：26.1.2/26.2 使用 GLFW 键码，26.3 使用 SDL 键码。
 //$$ * 26.3 有同名覆盖文件提供 SDL 值。
 //$$ */
//#endif
//#if MC >= 260102
//$$ final class PreviewKeyCodes {
//$$
//#endif
//#if MC >= 260102 && MC < 260300
    //$$ static final int ESCAPE = 256;
    //$$ static final int ENTER = 257;
//#elseif MC >= 260300
    //$$ static final int ESCAPE = 41;
    //$$ static final int ENTER = 40;
//#endif
//#if MC >= 260102
//$$
    //$$ private PreviewKeyCodes() {}
//$$ }
//#endif
