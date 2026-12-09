package cn.cheers.x.module.dynamicbusiness.api.operation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 跨模块提交一次业务操作的入参。
 * <p>管什么：目录编码、记录 id、操作编码、额外输入。
 * <p>不管什么：页面授权（可信入口跳过）；具体效果（在操作定义里）。
 */
@Data
public class BusinessOperationExecuteReqDTO {

    /** 记录所在目录编码（或可落到存储的目录编码）。 */
    @NotBlank
    private String entityTypeCode;

    /** 记录 id。 */
    @NotNull
    private Long entityId;

    /** 业务操作编码，禁止 create / update / delete。 */
    @NotBlank
    private String operationCode;

    /** 可编辑字段与额外输入；可空。 */
    private Map<String, Object> inputs;
}
