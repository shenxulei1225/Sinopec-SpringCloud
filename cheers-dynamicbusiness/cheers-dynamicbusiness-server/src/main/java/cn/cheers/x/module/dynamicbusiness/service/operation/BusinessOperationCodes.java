package cn.cheers.x.module.dynamicbusiness.service.operation;

import java.util.Set;

/** 默认操作的编码。每本目录天然都有，不为每本目录存一行。 */
public final class BusinessOperationCodes {

    public static final String CREATE = "create";
    public static final String UPDATE = "update";
    public static final String DELETE = "delete";

    /** 这三个编码走通用保存，不能从业务操作执行入口提交。 */
    public static final Set<String> DEFAULTS = Set.of(CREATE, UPDATE, DELETE);

    private BusinessOperationCodes() {
    }
}
