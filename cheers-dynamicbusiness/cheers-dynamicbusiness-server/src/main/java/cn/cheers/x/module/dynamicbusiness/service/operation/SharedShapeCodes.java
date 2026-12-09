package cn.cheers.x.module.dynamicbusiness.service.operation;

/**
 * 共用形状编码。几本目录共有一组字段时，业务操作挂在形状上，成员目录一起用。
 *
 * <p>管什么：形状编码常量。</p>
 * <p>不管什么：成员关系写入（迁移/配置）、操作解析。</p>
 */
public final class SharedShapeCodes {

    /** 巡检执行账生命周期：成员为 task_record_patrol、task_excution_record。 */
    public static final String PATROL_EXECUTION = "patrol_execution";

    /** 版本发布：成员是打开了版本管理的目录。字段是发布状态。 */
    public static final String RECORD_PUBLISH = "record_publish";

    private SharedShapeCodes() {
    }
}
