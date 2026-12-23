//#if MC == 260102
package com.litematlist.preview;

/**
 * 26.x 键盘常量：26.1.2/26.2 使用 GLFW 键码，26.3 使用 SDL 键码。
 * 26.3 有同名覆盖文件提供 SDL 值。
 */
final class PreviewKeyCodes {

    static final int ESCAPE = 256;
    static final int ENTER = 257;

    private PreviewKeyCodes() {
    }
}
//#elseif MC == 260200
package com.litematlist.preview;

/**
 * 26.x 键盘常量：26.1.2/26.2 使用 GLFW 键码，26.3 使用 SDL 键码。
 * 26.3 有同名覆盖文件提供 SDL 值。
 */
final class PreviewKeyCodes {

    static final int ESCAPE = 256;
    static final int ENTER = 257;

    private PreviewKeyCodes() {
    }
}
//#else
package com.litematlist.preview;

/** 26.3 使用 SDL 键码。 */
final class PreviewKeyCodes {

    static final int ESCAPE = 41;
    static final int ENTER = 40;

    private PreviewKeyCodes() {
    }
}
//#endif
