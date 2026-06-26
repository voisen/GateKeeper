package com.voisen.gatekeeper.enums;

/**
 * 路由路径匹配方式，与 nginx location 修饰符对应。
 */
public enum PathMatchType {
    /** 前缀匹配，对应 nginx {@code location /prefix/} */
    PREFIX,
    /** 精确匹配，对应 nginx {@code location = /path} */
    EXACT,
    /** 前缀优先（停止正则搜索），对应 nginx {@code location ^~ /prefix/} */
    PREFIX_PRIORITY,
    /** 正则匹配（区分大小写），对应 nginx {@code location ~ pattern} */
    REGEX,
    /** 正则匹配（忽略大小写），对应 nginx {@code location ~* pattern} */
    REGEX_IGNORE_CASE
}
