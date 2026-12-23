package com.litematlist;

//#if MC == 260300
public class PreTest { public static final int V = 3; }
//#elseif MC >= 260400
public class PreTest { public static final int V = 4; }
//#else
public class PreTest { public static final int V = 1; }
//#endif
